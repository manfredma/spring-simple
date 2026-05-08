package org.springframework.test.tx;

import org.aopalliance.intercept.MethodInterceptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.AdvisedSupport;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.datasource.DataSourceTransactionManager;
import org.springframework.transaction.interceptor.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 事务管理集成测试
 *
 * 覆盖场景：
 * - 编程式事务：getTransaction / commit / rollback
 * - 声明式事务：@Transactional 方法正常提交
 * - 声明式事务：RuntimeException 触发回滚
 * - 事务传播：REQUIRED（加入现有事务 / 新建事务）
 * - 事务传播：REQUIRES_NEW（挂起并新建独立事务）
 * - ThreadLocal 资源隔离（同一事务内共用同一 Connection）
 */
@DisplayName("事务管理集成测试")
class TransactionTest {

    private DataSource dataSource;
    private DataSourceTransactionManager txManager;

    @BeforeEach
    void setUp() throws Exception {
        // 使用 H2 内存数据库
        org.h2.jdbcx.JdbcDataSource h2 = new org.h2.jdbcx.JdbcDataSource();
        h2.setURL("jdbc:h2:mem:txtest;DB_CLOSE_DELAY=-1;MODE=MySQL");
        h2.setUser("sa");
        h2.setPassword("");
        dataSource = h2;

        // 创建测试表
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS t_user (id INT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(50))");
            stmt.execute("DELETE FROM t_user");
        }

        txManager = new DataSourceTransactionManager(dataSource);
    }

    @AfterEach
    void tearDown() {
        // 清理 ThreadLocal，防止污染
        TransactionSynchronizationManager.clear();
    }

    // -----------------------------------------------------------------------
    // 1. 编程式事务 - 提交
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("编程式事务：commit 后数据持久化")
    void testProgrammatic_commit() throws Exception {
        DefaultTransactionDefinition def = new DefaultTransactionDefinition();
        TransactionStatus status = txManager.getTransaction(def);

        // 在事务中插入数据
        insertUser("Alice");

        txManager.commit(status);

        // 验证数据已提交
        assertEquals(1, countUsers(), "commit 后数据应该持久化");
    }

    // -----------------------------------------------------------------------
    // 2. 编程式事务 - 回滚
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("编程式事务：rollback 后数据回退")
    void testProgrammatic_rollback() throws Exception {
        DefaultTransactionDefinition def = new DefaultTransactionDefinition();
        TransactionStatus status = txManager.getTransaction(def);

        // 在事务中插入数据
        insertUser("Bob");

        // 设置回滚
        txManager.rollback(status);

        // 验证数据被回滚
        assertEquals(0, countUsers(), "rollback 后数据应该回退");
    }

    // -----------------------------------------------------------------------
    // 3. 声明式事务 - @Transactional 正常提交
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("@Transactional：方法正常执行后事务提交")
    void testDeclarative_commit() throws Exception {
        UserService proxy = createTransactionalProxy(new UserServiceImpl(dataSource));

        proxy.createUser("Charlie");

        assertEquals(1, countUsers(), "@Transactional 方法正常完成后数据应被提交");
    }

    // -----------------------------------------------------------------------
    // 4. 声明式事务 - RuntimeException 触发回滚
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("@Transactional：RuntimeException 触发回滚")
    void testDeclarative_rollback_onRuntimeException() {
        UserService proxy = createTransactionalProxy(new UserServiceImpl(dataSource));

        assertThrows(RuntimeException.class,
                () -> proxy.createUserAndFail("Dave"),
                "RuntimeException 应该抛出");

        try {
            assertEquals(0, countUsers(), "RuntimeException 后数据应被回滚");
        } catch (Exception e) {
            fail("Count query failed: " + e.getMessage());
        }
    }

    // -----------------------------------------------------------------------
    // 5. 同一事务内共用同一 Connection（ThreadLocal 绑定）
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("同一事务内 DataSourceUtils 返回同一 Connection")
    void testTransactionSynchronization_sameConnection() throws Exception {
        DefaultTransactionDefinition def = new DefaultTransactionDefinition();
        TransactionStatus status = txManager.getTransaction(def);

        // 验证事务处于活跃状态
        assertTrue(TransactionSynchronizationManager.isActualTransactionActive(),
                "事务开启后，TransactionSynchronizationManager 应该标记为活跃");

        // 两次获取 Connection 应该是同一个
        Connection conn1 = org.springframework.transaction.datasource.DataSourceUtils
                .getConnection(dataSource);
        Connection conn2 = org.springframework.transaction.datasource.DataSourceUtils
                .getConnection(dataSource);

        assertSame(conn1, conn2, "同一事务内应该共用同一个 Connection");

        txManager.commit(status);

        assertFalse(TransactionSynchronizationManager.isActualTransactionActive(),
                "事务提交后，TransactionSynchronizationManager 应该变为非活跃");
    }

    // -----------------------------------------------------------------------
    // 6. 事务传播 - PROPAGATION_REQUIRED
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("PROPAGATION_REQUIRED：无外层事务时新建事务")
    void testPropagation_REQUIRED_noOuterTransaction_createsNew() throws Exception {
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive(),
                "测试开始时不应有活跃事务");

        DefaultTransactionDefinition def = new DefaultTransactionDefinition();
        def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        TransactionStatus status = txManager.getTransaction(def);

        assertTrue(status.isNewTransaction(), "没有外层事务时，REQUIRED 应新建事务");
        assertTrue(TransactionSynchronizationManager.isActualTransactionActive());

        txManager.commit(status);
    }

    @Test
    @DisplayName("PROPAGATION_REQUIRED：有外层事务时加入现有事务")
    void testPropagation_REQUIRED_withOuterTransaction_joinsExisting() throws Exception {
        // 开启外层事务
        DefaultTransactionDefinition outerDef = new DefaultTransactionDefinition();
        TransactionStatus outerStatus = txManager.getTransaction(outerDef);

        // 内层 REQUIRED
        DefaultTransactionDefinition innerDef = new DefaultTransactionDefinition();
        innerDef.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        TransactionStatus innerStatus = txManager.getTransaction(innerDef);

        assertFalse(innerStatus.isNewTransaction(),
                "有外层事务时，REQUIRED 应加入现有事务（newTransaction=false）");

        txManager.commit(innerStatus);
        txManager.commit(outerStatus);
    }

    // -----------------------------------------------------------------------
    // 7. 事务传播 - PROPAGATION_REQUIRES_NEW
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("PROPAGATION_REQUIRES_NEW：挂起外层事务，创建独立新事务")
    void testPropagation_REQUIRES_NEW_suspends_outerTransaction() throws Exception {
        // 开启外层事务
        DefaultTransactionDefinition outerDef = new DefaultTransactionDefinition();
        TransactionStatus outerStatus = txManager.getTransaction(outerDef);
        insertUser("outer-user");

        // 内层 REQUIRES_NEW（独立事务）
        DefaultTransactionDefinition innerDef = new DefaultTransactionDefinition();
        innerDef.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        TransactionStatus innerStatus = txManager.getTransaction(innerDef);

        assertTrue(innerStatus.isNewTransaction(),
                "REQUIRES_NEW 应创建新事务（newTransaction=true）");

        // 回滚内层事务
        txManager.rollback(innerStatus);

        // 外层事务提交
        txManager.commit(outerStatus);

        // 外层提交的数据应该存在
        assertEquals(1, countUsers(),
                "外层事务提交的数据应保留（内层回滚不影响外层）");
    }

    // -----------------------------------------------------------------------
    // 辅助方法
    // -----------------------------------------------------------------------

    private void insertUser(String name) throws Exception {
        // 使用事务绑定的 Connection 插入数据
        Connection conn = org.springframework.transaction.datasource.DataSourceUtils
                .getConnection(dataSource);
        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO t_user (name) VALUES (?)")) {
            ps.setString(1, name);
            ps.executeUpdate();
        }
    }

    private int countUsers() throws Exception {
        // 直接从 DataSource 获取新连接查询（不受事务影响）
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM t_user")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /**
     * 为目标 Service 创建带事务拦截器的代理。
     */
    private UserService createTransactionalProxy(UserService target) {
        TransactionInterceptor txInterceptor = new TransactionInterceptor(
                txManager, new AnnotationTransactionAttributeSource());

        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(target);
        advisedSupport.addMethodInterceptor(txInterceptor);

        ProxyFactory proxyFactory = new ProxyFactory(advisedSupport);
        return (UserService) proxyFactory.getProxy();
    }

    // -----------------------------------------------------------------------
    // 测试 Service 接口和实现
    // -----------------------------------------------------------------------

    public interface UserService {
        void createUser(String name);
        void createUserAndFail(String name);
    }

    public static class UserServiceImpl implements UserService {
        private final DataSource dataSource;

        public UserServiceImpl(DataSource dataSource) {
            this.dataSource = dataSource;
        }

        @Override
        @Transactional
        public void createUser(String name) {
            try {
                Connection conn = org.springframework.transaction.datasource.DataSourceUtils
                        .getConnection(dataSource);
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO t_user (name) VALUES (?)")) {
                    ps.setString(1, name);
                    ps.executeUpdate();
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to create user", e);
            }
        }

        @Override
        @Transactional
        public void createUserAndFail(String name) {
            try {
                Connection conn = org.springframework.transaction.datasource.DataSourceUtils
                        .getConnection(dataSource);
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO t_user (name) VALUES (?)")) {
                    ps.setString(1, name);
                    ps.executeUpdate();
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to insert", e);
            }
            // 插入后模拟业务失败
            throw new RuntimeException("Simulated business failure");
        }
    }
}
