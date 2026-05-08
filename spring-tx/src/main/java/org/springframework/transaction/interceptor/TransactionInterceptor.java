package org.springframework.transaction.interceptor;

import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import java.lang.reflect.Method;

/**
 * AOP 方法拦截器，实现声明式事务管理。
 * <p>
 * 根据 {@link TransactionAttributeSource} 解析的事务属性，在方法执行前开启事务，
 * 方法正常返回后提交，方法抛出异常时根据回滚规则决定回滚或提交。
 */
public class TransactionInterceptor implements MethodInterceptor {

    private final PlatformTransactionManager transactionManager;
    private final TransactionAttributeSource transactionAttributeSource;

    /**
     * 构造事务拦截器。
     *
     * @param transactionManager       事务管理器（非 null）
     * @param transactionAttributeSource 事务属性来源（非 null）
     */
    public TransactionInterceptor(PlatformTransactionManager transactionManager,
                                   TransactionAttributeSource transactionAttributeSource) {
        this.transactionManager = transactionManager;
        this.transactionAttributeSource = transactionAttributeSource;
    }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        Method method = invocation.getMethod();
        Class<?> targetClass = (invocation.getThis() != null)
                ? invocation.getThis().getClass()
                : null;

        // 获取事务属性
        TransactionAttribute txAttr = transactionAttributeSource.getTransactionAttribute(method, targetClass);

        // 没有事务属性，直接执行（非事务方法）
        if (txAttr == null) {
            return invocation.proceed();
        }

        // 获取/开启事务
        TransactionStatus status = transactionManager.getTransaction(txAttr);

        Object retVal;
        try {
            retVal = invocation.proceed();
        } catch (Throwable ex) {
            // 根据回滚规则决定回滚还是提交
            completeTransactionAfterThrowing(txAttr, status, ex);
            throw ex;
        }

        // 正常完成，提交事务
        commitTransactionAfterReturning(status);
        return retVal;
    }

    /**
     * 方法正常返回后提交事务。
     */
    private void commitTransactionAfterReturning(TransactionStatus status) {
        transactionManager.commit(status);
    }

    /**
     * 方法抛出异常后，根据回滚规则决定回滚或提交事务。
     *
     * @param txAttr 事务属性（含回滚规则）
     * @param status 事务状态
     * @param ex     方法抛出的异常
     */
    private void completeTransactionAfterThrowing(TransactionAttribute txAttr,
                                                   TransactionStatus status,
                                                   Throwable ex) {
        if (txAttr.rollbackOn(ex)) {
            transactionManager.rollback(status);
        } else {
            // 不满足回滚条件，仍然提交事务
            transactionManager.commit(status);
        }
    }

    public PlatformTransactionManager getTransactionManager() {
        return transactionManager;
    }

    public TransactionAttributeSource getTransactionAttributeSource() {
        return transactionAttributeSource;
    }
}
