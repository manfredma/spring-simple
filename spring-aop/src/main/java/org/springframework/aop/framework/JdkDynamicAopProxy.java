package org.springframework.aop.framework;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;

/**
 * JDK 动态代理实现（JdkDynamicAopProxy），基于 {@link java.lang.reflect.Proxy} 创建代理对象。
 * <p>
 * 要求目标类必须实现至少一个接口。代理对象实现目标类的所有接口，
 * 方法调用通过 {@link InvocationHandler#invoke} 拦截并执行拦截器链。
 */
public class JdkDynamicAopProxy implements AopProxy, InvocationHandler {

    /** 代理配置，包含目标对象、拦截器列表和方法匹配器 */
    private final AdvisedSupport advised;

    /**
     * 构造 JdkDynamicAopProxy。
     *
     * @param advised 代理配置（非 null）
     */
    public JdkDynamicAopProxy(AdvisedSupport advised) {
        this.advised = advised;
    }

    @Override
    public Object getProxy() {
        return getProxy(Thread.currentThread().getContextClassLoader());
    }

    @Override
    public Object getProxy(ClassLoader classLoader) {
        Class<?>[] proxiedInterfaces = advised.getTargetSource().getClass().getInterfaces();
        return Proxy.newProxyInstance(classLoader, proxiedInterfaces, this);
    }

    /**
     * 拦截代理对象上的方法调用。
     * <ol>
     *   <li>获取匹配当前方法的拦截器链。</li>
     *   <li>若链为空，直接反射调用目标方法。</li>
     *   <li>若链非空，创建 {@link ReflectiveMethodInvocation} 并执行拦截器链。</li>
     * </ol>
     *
     * @param proxy  代理对象
     * @param method 被调用的方法
     * @param args   方法参数
     * @return 方法调用的结果
     * @throws Throwable 目标方法或拦截器抛出的任何异常
     */
    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        Object target = advised.getTargetSource();
        Class<?> targetClass = target.getClass();

        // 获取匹配当前方法的拦截器链
        List<Object> chain = advised.getInterceptorsAndDynamicInterceptionAdvice(method, targetClass);

        if (chain.isEmpty()) {
            // 拦截器链为空，直接反射调用目标方法
            method.setAccessible(true);
            try {
                return method.invoke(target, args);
            } catch (java.lang.reflect.InvocationTargetException ex) {
                throw ex.getTargetException();
            }
        }

        // 拦截器链非空，通过 ReflectiveMethodInvocation 执行链
        ReflectiveMethodInvocation invocation =
                new ReflectiveMethodInvocation(proxy, target, method, args, chain);
        return invocation.proceed();
    }
}
