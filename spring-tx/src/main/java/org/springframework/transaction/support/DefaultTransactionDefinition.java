package org.springframework.transaction.support;

import org.springframework.transaction.TransactionDefinition;

/**
 * {@link TransactionDefinition} 的默认实现，提供可变属性的 setter 方法。
 * 可作为编程式事务管理的基类使用。
 */
public class DefaultTransactionDefinition implements TransactionDefinition {

    private int propagationBehavior = PROPAGATION_REQUIRED;
    private int isolationLevel = ISOLATION_DEFAULT;
    private int timeout = TIMEOUT_DEFAULT;
    private boolean readOnly = false;
    private String name;

    /**
     * 无参构造，使用所有默认值。
     */
    public DefaultTransactionDefinition() {
    }

    /**
     * 使用指定传播行为构造。
     *
     * @param propagationBehavior 传播行为常量（见 {@link TransactionDefinition}）
     */
    public DefaultTransactionDefinition(int propagationBehavior) {
        this.propagationBehavior = propagationBehavior;
    }

    @Override
    public int getPropagationBehavior() {
        return propagationBehavior;
    }

    public void setPropagationBehavior(int propagationBehavior) {
        this.propagationBehavior = propagationBehavior;
    }

    @Override
    public int getIsolationLevel() {
        return isolationLevel;
    }

    public void setIsolationLevel(int isolationLevel) {
        this.isolationLevel = isolationLevel;
    }

    @Override
    public int getTimeout() {
        return timeout;
    }

    public void setTimeout(int timeout) {
        this.timeout = timeout;
    }

    @Override
    public boolean isReadOnly() {
        return readOnly;
    }

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return "DefaultTransactionDefinition{" +
                "propagation=" + propagationBehavior +
                ", isolation=" + isolationLevel +
                ", timeout=" + timeout +
                ", readOnly=" + readOnly +
                ", name='" + name + '\'' +
                '}';
    }
}
