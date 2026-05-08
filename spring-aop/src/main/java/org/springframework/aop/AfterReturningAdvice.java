package org.springframework.aop;

import java.lang.reflect.Method;

/**
 * 返回后通知（AfterReturningAdvice）接口，在目标方法成功返回后执行通知逻辑。
 * 注意：此通知仅在方法正常返回时触发，若方法抛出异常则不触发。
 */
public interface AfterReturningAdvice extends AfterAdvice {

    /**
     * 在给定方法成功返回后执行通知逻辑。
     *
     * @param returnValue 方法的返回值（void 方法为 null）
     * @param method      被调用的方法
     * @param args        方法调用的参数
     * @param target      目标对象（可能为 null，例如静态方法）
     * @throws Throwable 若此方法抛出异常，则该异常将向上传播（替代正常返回值）
     */
    void afterReturning(Object returnValue, Method method, Object[] args, Object target) throws Throwable;
}
