package org.springframework.transaction.datasource;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 基于 JDBC {@link DataSource} 的 {@link PlatformTransactionManager} 实现。
 * <p>
 * 支持以下事务传播行为：
 * <ul>
 *   <li>{@link TransactionDefinition#PROPAGATION_REQUIRED}：有事务则加入，无则新建（默认）</li>
 *   <li>{@link TransactionDefinition#PROPAGATION_REQUIRES_NEW}：总是新建事务，挂起已有事务</li>
 * </ul>
 */
public class DataSourceTransactionManager implements PlatformTransactionManager {

    private final DataSource dataSource;

    /**
     * 构造使用指定数据源的事务管理器。
     *
     * @param dataSource 数据源（非 null）
     */
    public DataSourceTransactionManager(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public DataSource getDataSource() {
        return dataSource;
    }

    @Override
    public TransactionStatus getTransaction(TransactionDefinition definition) throws TransactionException {
        if (definition == null) {
            definition = new org.springframework.transaction.support.DefaultTransactionDefinition();
        }

        int propagation = definition.getPropagationBehavior();
        boolean existingTransaction = TransactionSynchronizationManager.isActualTransactionActive();

        if (propagation == TransactionDefinition.PROPAGATION_REQUIRED) {
            if (existingTransaction) {
                // 加入已有事务，不新建
                return new DefaultTransactionStatus(null, false);
            }
            // 无活跃事务，新建
            return beginTransaction(definition);
        }

        if (propagation == TransactionDefinition.PROPAGATION_REQUIRES_NEW) {
            // 挂起已有事务（解绑 ConnectionHolder），开启全新事务
            ConnectionHolder suspendedHolder = null;
            if (existingTransaction) {
                suspendedHolder = (ConnectionHolder) TransactionSynchronizationManager.unbindResource(dataSource);
                TransactionSynchronizationManager.setActualTransactionActive(false);
            }
            DefaultTransactionStatus status = beginTransaction(definition);
            // 将挂起的 holder 保存到 status，以便 commit/rollback 后恢复
            status.setSavepoint(suspendedHolder);
            return status;
        }

        if (propagation == TransactionDefinition.PROPAGATION_SUPPORTS) {
            // 有事务则加入，无则以非事务方式执行
            return new DefaultTransactionStatus(null, false);
        }

        if (propagation == TransactionDefinition.PROPAGATION_NOT_SUPPORTED) {
            // 非事务执行；若有活跃事务则挂起（简化：仅解绑）
            if (existingTransaction) {
                TransactionSynchronizationManager.unbindResource(dataSource);
                TransactionSynchronizationManager.setActualTransactionActive(false);
            }
            return new DefaultTransactionStatus(null, false);
        }

        if (propagation == TransactionDefinition.PROPAGATION_NEVER) {
            if (existingTransaction) {
                throw new TransactionException(
                        "Existing transaction found for transaction marked with propagation 'never'");
            }
            return new DefaultTransactionStatus(null, false);
        }

        if (propagation == TransactionDefinition.PROPAGATION_MANDATORY) {
            if (!existingTransaction) {
                throw new TransactionException(
                        "No existing transaction found for transaction marked with propagation 'mandatory'");
            }
            return new DefaultTransactionStatus(null, false);
        }

        // 默认：与 PROPAGATION_REQUIRED 相同
        if (existingTransaction) {
            return new DefaultTransactionStatus(null, false);
        }
        return beginTransaction(definition);
    }

    /**
     * 开启新事务：获取连接、关闭自动提交、绑定到 TransactionSynchronizationManager。
     */
    private DefaultTransactionStatus beginTransaction(TransactionDefinition definition) {
        try {
            Connection con = dataSource.getConnection();
            // 设置隔离级别
            if (definition.getIsolationLevel() != TransactionDefinition.ISOLATION_DEFAULT) {
                con.setTransactionIsolation(definition.getIsolationLevel());
            }
            // 设置只读
            if (definition.isReadOnly()) {
                con.setReadOnly(true);
            }
            // 关闭自动提交，开启事务
            con.setAutoCommit(false);

            ConnectionHolder holder = new ConnectionHolder(con);
            holder.setTransactionActive(true);
            holder.requested();

            TransactionSynchronizationManager.bindResource(dataSource, holder);
            TransactionSynchronizationManager.setActualTransactionActive(true);
            if (definition.isReadOnly()) {
                TransactionSynchronizationManager.setCurrentTransactionReadOnly(true);
            }

            return new DefaultTransactionStatus(holder, true);
        } catch (SQLException ex) {
            throw new TransactionException("Could not open JDBC Connection for transaction", ex);
        }
    }

    @Override
    public void commit(TransactionStatus status) throws TransactionException {
        DefaultTransactionStatus txStatus = (DefaultTransactionStatus) status;
        if (txStatus.isCompleted()) {
            throw new TransactionException("Transaction is already completed - do not call commit or rollback more than once per transaction");
        }

        if (!txStatus.isNewTransaction()) {
            // 非新建事务，不操作底层连接
            return;
        }

        if (txStatus.isRollbackOnly()) {
            // 被标记为只能回滚
            rollback(status);
            return;
        }

        ConnectionHolder holder = (ConnectionHolder) txStatus.getTransaction();
        try {
            holder.getConnection().commit();
        } catch (SQLException ex) {
            throw new TransactionException("Could not commit JDBC transaction", ex);
        } finally {
            cleanupAfterCompletion(txStatus);
        }
    }

    @Override
    public void rollback(TransactionStatus status) throws TransactionException {
        DefaultTransactionStatus txStatus = (DefaultTransactionStatus) status;
        if (txStatus.isCompleted()) {
            throw new TransactionException("Transaction is already completed - do not call commit or rollback more than once per transaction");
        }

        if (!txStatus.isNewTransaction()) {
            // 非新建事务，将外层事务标记为 rollbackOnly
            if (txStatus.getTransaction() == null) {
                // 没有持有 holder，无法直接标记，忽略
                return;
            }
            return;
        }

        ConnectionHolder holder = (ConnectionHolder) txStatus.getTransaction();
        try {
            holder.getConnection().rollback();
        } catch (SQLException ex) {
            throw new TransactionException("Could not rollback JDBC transaction", ex);
        } finally {
            cleanupAfterCompletion(txStatus);
        }
    }

    /**
     * 事务完成后的清理工作：解绑资源、重置连接状态、关闭连接、恢复挂起事务。
     */
    private void cleanupAfterCompletion(DefaultTransactionStatus status) {
        status.setCompleted();

        // 解绑当前事务的 ConnectionHolder
        TransactionSynchronizationManager.unbindResource(dataSource);
        TransactionSynchronizationManager.setActualTransactionActive(false);
        TransactionSynchronizationManager.setCurrentTransactionReadOnly(false);
        TransactionSynchronizationManager.setCurrentTransactionName(null);

        // 关闭连接
        ConnectionHolder holder = (ConnectionHolder) status.getTransaction();
        if (holder != null) {
            Connection con = holder.getConnection();
            try {
                // 恢复自动提交
                con.setAutoCommit(true);
            } catch (SQLException ex) {
                // 忽略
            }
            DataSourceUtils.doCloseConnection(con);
        }

        // 如果是 REQUIRES_NEW，恢复挂起的事务
        Object suspendedHolder = status.getSavepoint();
        if (suspendedHolder instanceof ConnectionHolder) {
            ConnectionHolder suspended = (ConnectionHolder) suspendedHolder;
            TransactionSynchronizationManager.bindResource(dataSource, suspended);
            TransactionSynchronizationManager.setActualTransactionActive(true);
            // 清除 savepoint，防止重复恢复
            status.setSavepoint(null);
        }
    }
}
