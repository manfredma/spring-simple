package org.springframework.transaction.support;

import org.springframework.transaction.TransactionStatus;

/**
 * {@link TransactionStatus} 的默认实现，持有底层事务对象及其状态。
 */
public class DefaultTransactionStatus implements TransactionStatus {

    /** 底层事务对象（如 ConnectionHolder），可为 null（非事务执行时）。 */
    private final Object transaction;

    /** 是否为新建事务（而非加入已有事务）。 */
    private final boolean newTransaction;

    /** 是否被标记为只能回滚。 */
    private boolean rollbackOnly = false;

    /** 事务是否已完成（已提交或已回滚）。 */
    private boolean completed = false;

    /** 保存点对象，用于嵌套事务（当前简化实现暂不使用）。 */
    private Object savepoint;

    /**
     * 构造事务状态对象。
     *
     * @param transaction    底层事务对象
     * @param newTransaction 是否为新建事务
     */
    public DefaultTransactionStatus(Object transaction, boolean newTransaction) {
        this.transaction = transaction;
        this.newTransaction = newTransaction;
    }

    /**
     * 返回底层事务对象。
     */
    public Object getTransaction() {
        return transaction;
    }

    @Override
    public boolean isNewTransaction() {
        return newTransaction;
    }

    @Override
    public boolean hasSavepoint() {
        return savepoint != null;
    }

    @Override
    public void setRollbackOnly() {
        this.rollbackOnly = true;
    }

    @Override
    public boolean isRollbackOnly() {
        return rollbackOnly;
    }

    @Override
    public boolean isCompleted() {
        return completed;
    }

    /**
     * 将事务标记为已完成。
     */
    public void setCompleted() {
        this.completed = true;
    }

    public Object getSavepoint() {
        return savepoint;
    }

    public void setSavepoint(Object savepoint) {
        this.savepoint = savepoint;
    }

    @Override
    public String toString() {
        return "DefaultTransactionStatus{" +
                "newTransaction=" + newTransaction +
                ", rollbackOnly=" + rollbackOnly +
                ", completed=" + completed +
                '}';
    }
}
