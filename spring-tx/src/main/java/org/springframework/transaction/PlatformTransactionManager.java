package org.springframework.transaction;

/**
 * 平台事务管理器接口，定义事务管理的核心操作。
 * 不同的数据访问技术（JDBC、JPA 等）提供各自的实现。
 */
public interface PlatformTransactionManager {

    /**
     * 根据给定的事务定义获取事务状态对象。
     * 如果当前线程存在活跃事务，则根据传播行为决定是加入还是新建事务。
     *
     * @param definition 事务定义（传播行为、隔离级别等），可以为 null（使用默认值）
     * @return 事务状态对象，用于后续的 commit/rollback 操作
     * @throws TransactionException 如果获取事务失败
     */
    TransactionStatus getTransaction(TransactionDefinition definition) throws TransactionException;

    /**
     * 提交给定事务状态对应的事务。
     * 如果事务被标记为只能回滚（rollbackOnly），则执行回滚而非提交。
     *
     * @param status 由 getTransaction 返回的事务状态对象
     * @throws TransactionException 如果提交失败
     */
    void commit(TransactionStatus status) throws TransactionException;

    /**
     * 回滚给定事务状态对应的事务。
     *
     * @param status 由 getTransaction 返回的事务状态对象
     * @throws TransactionException 如果回滚失败
     */
    void rollback(TransactionStatus status) throws TransactionException;
}
