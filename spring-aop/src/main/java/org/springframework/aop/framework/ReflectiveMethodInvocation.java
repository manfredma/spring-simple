package org.springframework.aop.framework;

import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;

import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Method;
import java.util.List;

/**
 * 反射方法调用（ReflectiveMethodInvocation），负责执行拦截器链并最终反射调用目标方法。
 * <p>
 * 拦截器链执行逻辑：
 * <ol>
 *   <li>currentInterceptorIndex 从 -1 开始，每次 proceed() 递增。</li>
 *   <li>当 index 到达链末尾时，反射调用目标方法。</li>
 *   <li>每个拦截器通过调用 invocation.proceed() 将控制权传递给下一个拦截器。</li>
 * </ol>
 */
public class ReflectiveMethodInvocation implements MethodInvocation {

    /** 代理对象 */
    protected final Object proxy;

    /** 目标对象（被代理的原始对象） */
    protected final Object target;

    /** 被调用的方法 */
    protected final Method method;

    /** 方法调用参数 */
    protected Object[] arguments;

    /** 拦截器链（包含 MethodInterceptor 和动态匹配对象） */
    private final List<Object> interceptorsAndDynamicMethodMatchers;

    /** 当前执行的拦截器索引，从 -1 开始 */
    private int currentInterceptorIndex = -1;

    /**
     * 构造 ReflectiveMethodInvocation。
     *
     * @param proxy                                代理对象
     * @param target                               目标对象
     * @param method                               被调用的方法
     * @param arguments                            方法参数
     * @param interceptorsAndDynamicMethodMatchers 拦截器链
     */
    public ReflectiveMethodInvocation(Object proxy, Object target, Method method,
                                      Object[] arguments,
                                      List<Object> interceptorsAndDynamicMethodMatchers) {
        this.proxy = proxy;
        this.target = target;
        this.method = method;
        this.arguments = arguments != null ? arguments : new Object[0];
        this.interceptorsAndDynamicMethodMatchers = interceptorsAndDynamicMethodMatchers;
    }

    /**
     * 执行拦截器链中的下一个拦截器，或在链末尾反射调用目标方法。
     *
     * @return 目标方法的返回值
     * @throws Throwable 目标方法或拦截器抛出的任何异常
     */
    @Override
    public Object proceed() throws Throwable {
        // 如果拦截器链已执行完毕，反射调用目标方法
        if (this.currentInterceptorIndex == this.interceptorsAndDynamicMethodMatchers.size() - 1) {
            return invokeJoinpoint();
        }

        // 递增索引，获取下一个拦截器
        Object interceptorOrInterceptionAdvice =
                this.interceptorsAndDynamicMethodMatchers.get(++this.currentInterceptorIndex);

        // 执行拦截器
        if (interceptorOrInterceptionAdvice instanceof MethodInterceptor) {
            MethodInterceptor dm = (MethodInterceptor) interceptorOrInterceptionAdvice;
            return dm.invoke(this);
        } else {
            // 跳过不支持的类型，继续执行链
            return proceed();
        }
    }

    /**
     * 通过反射调用目标方法（连接点）。
     * 自动解包 InvocationTargetException，保持原始异常类型。
     *
     * @return 目标方法的返回值
     * @throws Throwable 目标方法抛出的任何异常
     */
    protected Object invokeJoinpoint() throws Throwable {
        method.setAccessible(true);
        try {
            return method.invoke(target, arguments);
        } catch (java.lang.reflect.InvocationTargetException ex) {
            // 解包 InvocationTargetException，保持原始异常类型传播
            throw ex.getTargetException();
        }
    }

    @Override
    public Method getMethod() {
        return this.method;
    }

    @Override
    public Object[] getArguments() {
        return this.arguments;
    }

    @Override
    public Object getThis() {
        return this.target;
    }

    @Override
    public AccessibleObject getStaticPart() {
        return this.method;
    }
}
