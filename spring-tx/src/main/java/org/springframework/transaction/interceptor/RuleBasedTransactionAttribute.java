package org.springframework.transaction.interceptor;

import org.springframework.transaction.support.DefaultTransactionDefinition;

/**
 * 基于规则的事务属性实现，支持 rollbackFor 和 noRollbackFor 规则配置。
 * <p>
 * 回滚规则优先级（从高到低）：
 * <ol>
 *   <li>noRollbackFor：匹配则不回滚</li>
 *   <li>rollbackFor：匹配则回滚</li>
 *   <li>默认规则：{@link RuntimeException} 和 {@link Error} 回滚</li>
 * </ol>
 */
public class RuleBasedTransactionAttribute extends DefaultTransactionDefinition
        implements TransactionAttribute {

    /** 触发回滚的异常类型列表。 */
    @SuppressWarnings("unchecked")
    private Class<? extends Throwable>[] rollbackFor = new Class[0];

    /** 不触发回滚的异常类型列表。 */
    @SuppressWarnings("unchecked")
    private Class<? extends Throwable>[] noRollbackFor = new Class[0];

    /**
     * 无参构造，使用默认事务定义值。
     */
    public RuleBasedTransactionAttribute() {
        super();
    }

    /**
     * 设置触发回滚的异常类型。
     */
    public void setRollbackFor(Class<? extends Throwable>[] rollbackFor) {
        this.rollbackFor = rollbackFor != null ? rollbackFor : new Class[0];
    }

    /**
     * 返回触发回滚的异常类型列表。
     */
    public Class<? extends Throwable>[] getRollbackFor() {
        return rollbackFor;
    }

    /**
     * 设置不触发回滚的异常类型。
     */
    public void setNoRollbackFor(Class<? extends Throwable>[] noRollbackFor) {
        this.noRollbackFor = noRollbackFor != null ? noRollbackFor : new Class[0];
    }

    /**
     * 返回不触发回滚的异常类型列表。
     */
    public Class<? extends Throwable>[] getNoRollbackFor() {
        return noRollbackFor;
    }

    /**
     * 判断给定异常是否应该触发回滚。
     * <p>
     * 优先检查 noRollbackFor（不回滚规则），再检查 rollbackFor（回滚规则），
     * 最后使用默认规则：{@link RuntimeException} 和 {@link Error} 触发回滚。
     *
     * @param ex 抛出的异常
     * @return 是否应该回滚
     */
    @Override
    public boolean rollbackOn(Throwable ex) {
        // 1. 检查 noRollbackFor：匹配则不回滚
        for (Class<? extends Throwable> noRollbackType : noRollbackFor) {
            if (noRollbackType.isInstance(ex)) {
                return false;
            }
        }

        // 2. 检查 rollbackFor：匹配则回滚
        for (Class<? extends Throwable> rollbackType : rollbackFor) {
            if (rollbackType.isInstance(ex)) {
                return true;
            }
        }

        // 3. 默认规则：RuntimeException 和 Error 触发回滚
        return (ex instanceof RuntimeException || ex instanceof Error);
    }

    @Override
    public String toString() {
        return "RuleBasedTransactionAttribute{" +
                "propagation=" + getPropagationBehavior() +
                ", isolation=" + getIsolationLevel() +
                ", timeout=" + getTimeout() +
                ", readOnly=" + isReadOnly() +
                '}';
    }
}
