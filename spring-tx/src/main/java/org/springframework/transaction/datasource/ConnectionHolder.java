package org.springframework.transaction.datasource;

import java.sql.Connection;

/**
 * 持有 JDBC {@link Connection} 及其事务状态的包装类。
 * 由 {@link org.springframework.transaction.support.TransactionSynchronizationManager}
 * 绑定到当前线程，供 {@link DataSourceUtils} 和事务管理器使用。
 */
public class ConnectionHolder {

    /** 持有的 JDBC 连接。 */
    private Connection connection;

    /** 当前连接是否处于事务中。 */
    private boolean transactionActive = false;

    /** 引用计数，记录有多少代码路径正在使用此连接。 */
    private int referenceCount = 0;

    /** 是否应该回滚。 */
    private boolean rollbackOnly = false;

    /**
     * 构造持有指定连接的 ConnectionHolder。
     *
     * @param connection JDBC 连接（非 null）
     */
    public ConnectionHolder(Connection connection) {
        this.connection = connection;
    }

    /**
     * 返回持有的 JDBC 连接。
     */
    public Connection getConnection() {
        return connection;
    }

    /**
     * 设置持有的 JDBC 连接。
     */
    public void setConnection(Connection connection) {
        this.connection = connection;
    }

    /**
     * 返回当前连接是否处于活跃事务中。
     */
    public boolean isTransactionActive() {
        return transactionActive;
    }

    /**
     * 设置当前连接的事务活跃状态。
     */
    public void setTransactionActive(boolean transactionActive) {
        this.transactionActive = transactionActive;
    }

    /**
     * 返回当前引用计数。
     */
    public int getReferenceCount() {
        return referenceCount;
    }

    /**
     * 增加引用计数（获取连接时调用）。
     */
    public void requested() {
        this.referenceCount++;
    }

    /**
     * 减少引用计数（释放连接时调用）。
     */
    public void released() {
        this.referenceCount--;
    }

    /**
     * 返回是否被标记为只能回滚。
     */
    public boolean isRollbackOnly() {
        return rollbackOnly;
    }

    /**
     * 将此连接持有者标记为只能回滚。
     */
    public void setRollbackOnly(boolean rollbackOnly) {
        this.rollbackOnly = rollbackOnly;
    }

    @Override
    public String toString() {
        return "ConnectionHolder{" +
                "transactionActive=" + transactionActive +
                ", referenceCount=" + referenceCount +
                ", rollbackOnly=" + rollbackOnly +
                '}';
    }
}
