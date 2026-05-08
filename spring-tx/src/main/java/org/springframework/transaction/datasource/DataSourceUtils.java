package org.springframework.transaction.datasource;

import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * JDBC 数据源工具类，提供事务感知的连接获取和释放方法。
 * <p>
 * 获取连接时，优先从 {@link TransactionSynchronizationManager} 中查找当前线程绑定的连接，
 * 从而确保同一事务内的所有操作使用同一个数据库连接。
 */
public abstract class DataSourceUtils {

    /**
     * 从数据源获取连接。
     * <p>
     * 如果当前线程已绑定了该数据源的 {@link ConnectionHolder}，则直接返回其中的连接（事务复用）；
     * 否则从数据源创建新连接。
     *
     * @param dataSource 数据源（非 null）
     * @return JDBC 连接
     * @throws TransactionException 如果获取连接失败
     */
    public static Connection getConnection(DataSource dataSource) {
        ConnectionHolder holder = (ConnectionHolder) TransactionSynchronizationManager.getResource(dataSource);
        if (holder != null && holder.isTransactionActive()) {
            holder.requested();
            return holder.getConnection();
        }
        // 没有绑定的事务连接，创建新连接
        try {
            return dataSource.getConnection();
        } catch (SQLException ex) {
            throw new TransactionException("Could not get JDBC Connection from DataSource", ex);
        }
    }

    /**
     * 释放连接。
     * <p>
     * 如果该连接绑定在当前线程的事务中，只减少引用计数而不真正关闭；
     * 否则直接关闭连接。
     *
     * @param con        要释放的连接（可为 null，此时不做任何操作）
     * @param dataSource 连接来自的数据源
     */
    public static void releaseConnection(Connection con, DataSource dataSource) {
        if (con == null) {
            return;
        }
        if (dataSource != null) {
            ConnectionHolder holder = (ConnectionHolder) TransactionSynchronizationManager.getResource(dataSource);
            if (holder != null && holder.getConnection() == con) {
                // 连接属于当前事务，只减引用计数，不关闭
                holder.released();
                return;
            }
        }
        // 非事务连接，直接关闭
        doCloseConnection(con);
    }

    /**
     * 直接关闭 JDBC 连接，忽略 SQLException。
     *
     * @param con 要关闭的连接
     */
    public static void doCloseConnection(Connection con) {
        try {
            con.close();
        } catch (SQLException ex) {
            // 忽略关闭异常
        }
    }
}
