package org.springframework.transaction;

/**
 * 事务定义接口，定义事务的传播行为、隔离级别、超时时间和只读标志等属性。
 */
public interface TransactionDefinition {

    // ---- 传播行为常量 ----

    /** 如果当前存在事务则加入，否则新建事务（默认）。 */
    int PROPAGATION_REQUIRED = 0;

    /** 如果当前存在事务则加入，否则以非事务方式执行。 */
    int PROPAGATION_SUPPORTS = 1;

    /** 必须在现有事务中执行，否则抛出异常。 */
    int PROPAGATION_MANDATORY = 2;

    /** 总是新建事务，如果当前存在事务则挂起当前事务。 */
    int PROPAGATION_REQUIRES_NEW = 3;

    /** 以非事务方式执行，如果当前存在事务则挂起当前事务。 */
    int PROPAGATION_NOT_SUPPORTED = 4;

    /** 以非事务方式执行，如果当前存在事务则抛出异常。 */
    int PROPAGATION_NEVER = 5;

    /** 如果当前存在事务则在嵌套事务中执行，否则行为与 PROPAGATION_REQUIRED 相同。 */
    int PROPAGATION_NESTED = 6;

    // ---- 隔离级别常量 ----

    /** 使用底层数据库的默认隔离级别。 */
    int ISOLATION_DEFAULT = -1;

    /** 读未提交：允许读取未提交的数据，可能出现脏读、不可重复读和幻读。 */
    int ISOLATION_READ_UNCOMMITTED = 1;

    /** 读已提交：只能读取已提交的数据，防止脏读，但可能出现不可重复读和幻读。 */
    int ISOLATION_READ_COMMITTED = 2;

    /** 可重复读：同一事务内多次读取同一数据结果一致，防止脏读和不可重复读，但可能出现幻读。 */
    int ISOLATION_REPEATABLE_READ = 4;

    /** 串行化：最高隔离级别，完全防止脏读、不可重复读和幻读，但并发性能最差。 */
    int ISOLATION_SERIALIZABLE = 8;

    // ---- 超时常量 ----

    /** 使用底层事务系统的默认超时时间，或者无超时限制。 */
    int TIMEOUT_DEFAULT = -1;

    // ---- 默认方法 ----

    /**
     * 返回事务的传播行为，默认为 {@link #PROPAGATION_REQUIRED}。
     */
    default int getPropagationBehavior() {
        return PROPAGATION_REQUIRED;
    }

    /**
     * 返回事务的隔离级别，默认为 {@link #ISOLATION_DEFAULT}。
     */
    default int getIsolationLevel() {
        return ISOLATION_DEFAULT;
    }

    /**
     * 返回事务的超时时间（秒），默认为 {@link #TIMEOUT_DEFAULT}。
     */
    default int getTimeout() {
        return TIMEOUT_DEFAULT;
    }

    /**
     * 返回是否为只读事务，默认为 false。
     */
    default boolean isReadOnly() {
        return false;
    }
}
