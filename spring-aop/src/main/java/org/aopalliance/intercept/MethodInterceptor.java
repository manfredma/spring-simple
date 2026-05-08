package org.aopalliance.intercept;

/**
 * 方法拦截器（MethodInterceptor）接口，在方法调用前后执行额外逻辑。
 * 实现类通过调用 {@link MethodInvocation#proceed()} 将控制权传递给下一个拦截器或目标方法。
 * 这是 AOP Alliance 标准接口。
 */
public interface MethodInterceptor extends Interceptor {

    /**
     * 实现此方法以在调用之前和之后执行额外的处理。
     * 正确的实现必须调用 {@link MethodInvocation#proceed()} 来继续执行拦截器链。
     *
     * @param invocation 方法调用的描述
     * @return 调用的结果，即 {@link MethodInvocation#proceed()} 的返回值，
     *         若拦截器实现了自己的返回策略则可能是不同的值
     * @throws Throwable 如果拦截器或目标对象抛出异常
     */
    Object invoke(MethodInvocation invocation) throws Throwable;
}
