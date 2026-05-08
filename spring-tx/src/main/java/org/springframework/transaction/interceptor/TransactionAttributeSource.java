package org.springframework.transaction.interceptor;

import java.lang.reflect.Method;

/**
 * 事务属性来源接口，负责从方法或类上解析 {@link TransactionAttribute}。
 */
public interface TransactionAttributeSource {

    /**
     * 获取给定方法的事务属性。
     *
     * @param method      目标方法（非 null）
     * @param targetClass 目标类（可为 null，此时使用方法的声明类）
     * @return 事务属性，若该方法不需要事务管理则返回 null
     */
    TransactionAttribute getTransactionAttribute(Method method, Class<?> targetClass);
}
