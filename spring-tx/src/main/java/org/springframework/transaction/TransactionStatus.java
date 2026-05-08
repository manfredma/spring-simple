package org.springframework.transaction;

/**
 * 事务状态接口，表示当前事务的运行状态。
 * 由 {@link PlatformTransactionManager} 的 getTransaction 方法返回，
 * 用于后续的 commit 和 rollback 操作。
 */
public interface TransactionStatus {

    /**
     * 返回当前事务是否为新建事务（而不是加入已有事务）。
     */
    boolean isNewTransaction();

    /**
     * 返回当前事务是否持有保存点（用于嵌套事务）。
     */
    boolean hasSavepoint();

    /**
     * 将当前事务标记为只能回滚。
     * 这指示事务管理器在提交时执行回滚，而不是正常提交。
     */
    void setRollbackOnly();

    /**
     * 返回当前事务是否被标记为只能回滚。
     */
    boolean isRollbackOnly();

    /**
     * 返回当前事务是否已经完成（已提交或已回滚）。
     */
    boolean isCompleted();
}
