package org.springframework.transaction.interceptor;

import org.springframework.transaction.TransactionDefinition;

/**
 * 事务属性接口，扩展 {@link TransactionDefinition}，增加了异常回滚规则判断。
 */
public interface TransactionAttribute extends TransactionDefinition {

    /**
     * 判断给定异常是否应该触发事务回滚。
     *
     * @param ex 方法执行过程中抛出的异常
     * @return 若应回滚则返回 true，否则返回 false（提交事务）
     */
    boolean rollbackOn(Throwable ex);
}
