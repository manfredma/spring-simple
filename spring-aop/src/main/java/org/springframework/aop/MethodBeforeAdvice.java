package org.springframework.aop;

import java.lang.reflect.Method;

/**
 * 方法前置通知（MethodBeforeAdvice）接口，在目标方法调用之前执行通知逻辑。
 * 实现此接口可以在方法调用前插入自定义逻辑，例如日志记录、权限校验等。
 * <p>
 * 注意：前置通知无法阻止方法调用，除非抛出异常。
 */
public interface MethodBeforeAdvice extends BeforeAdvice {

    /**
     * 在给定方法调用之前执行通知逻辑。
     *
     * @param method 被调用的方法
     * @param args   方法调用的参数
     * @param target 目标对象（可能为 null，例如静态方法）
     * @throws Throwable 若此方法抛出异常，则方法调用将被中止并向上传播该异常
     */
    void before(Method method, Object[] args, Object target) throws Throwable;
}
