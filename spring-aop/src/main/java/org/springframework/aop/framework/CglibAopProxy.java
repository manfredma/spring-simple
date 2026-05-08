package org.springframework.aop.framework;

import net.sf.cglib.proxy.Enhancer;
import net.sf.cglib.proxy.MethodProxy;

import java.lang.reflect.Method;
import java.util.List;

/**
 * CGLIB 代理实现（CglibAopProxy），基于 {@link Enhancer} 通过字节码生成目标类的子类代理。
 * <p>
 * 不要求目标类实现接口，但目标类不能是 final 类，被代理的方法不能是 final 方法。
 * 方法调用通过 {@link net.sf.cglib.proxy.MethodInterceptor} 拦截并执行拦截器链。
 */
public class CglibAopProxy implements AopProxy {

    /** 代理配置，包含目标对象、拦截器列表和方法匹配器 */
    private final AdvisedSupport advised;

    /**
     * 构造 CglibAopProxy。
     *
     * @param advised 代理配置（非 null）
     */
    public CglibAopProxy(AdvisedSupport advised) {
        this.advised = advised;
    }

    @Override
    public Object getProxy() {
        return getProxy(Thread.currentThread().getContextClassLoader());
    }

    @Override
    public Object getProxy(ClassLoader classLoader) {
        Class<?> targetClass = advised.getTargetSource().getClass();

        Enhancer enhancer = new Enhancer();
        enhancer.setSuperclass(targetClass);
        enhancer.setClassLoader(classLoader);
        enhancer.setCallback(new DynamicAdvisedInterceptor(advised));
        return enhancer.create();
    }

    /**
     * CGLIB 方法拦截器，负责执行拦截器链。
     */
    private static class DynamicAdvisedInterceptor implements net.sf.cglib.proxy.MethodInterceptor {

        private final AdvisedSupport advised;

        DynamicAdvisedInterceptor(AdvisedSupport advised) {
            this.advised = advised;
        }

        /**
         * 拦截代理对象上的方法调用。
         * <ol>
         *   <li>获取匹配当前方法的拦截器链。</li>
         *   <li>若链为空，直接通过 CGLIB 的 MethodProxy 调用目标方法（避免反射开销）。</li>
         *   <li>若链非空，创建 {@link CglibMethodInvocation} 并执行拦截器链。</li>
         * </ol>
         *
         * @param proxy       代理对象
         * @param method      被调用的方法
         * @param args        方法参数
         * @param methodProxy CGLIB 方法代理（用于调用父类方法，避免无限递归）
         * @return 方法调用的结果
         * @throws Throwable 目标方法或拦截器抛出的任何异常
         */
        @Override
        public Object intercept(Object proxy, Method method, Object[] args, MethodProxy methodProxy) throws Throwable {
            Object target = advised.getTargetSource();
            Class<?> targetClass = target.getClass();

            // 获取匹配当前方法的拦截器链
            List<Object> chain = advised.getInterceptorsAndDynamicInterceptionAdvice(method, targetClass);

            if (chain.isEmpty()) {
                // 拦截器链为空，直接调用目标对象的方法（通过 invokeSuper 避免无限递归）
                return methodProxy.invoke(target, args);
            }

            // 拦截器链非空，通过 CglibMethodInvocation 执行链
            CglibMethodInvocation invocation =
                    new CglibMethodInvocation(proxy, target, method, args, chain, methodProxy);
            return invocation.proceed();
        }
    }

    /**
     * CGLIB 方法调用实现，重写 invokeJoinpoint 以使用 CGLIB 的 MethodProxy 调用目标方法，
     * 从而避免反射调用并提升性能。
     */
    private static class CglibMethodInvocation extends ReflectiveMethodInvocation {

        private final MethodProxy methodProxy;

        CglibMethodInvocation(Object proxy, Object target, Method method,
                               Object[] arguments, List<Object> interceptorsAndDynamicMethodMatchers,
                               MethodProxy methodProxy) {
            super(proxy, target, method, arguments, interceptorsAndDynamicMethodMatchers);
            this.methodProxy = methodProxy;
        }

        @Override
        protected Object invokeJoinpoint() throws Throwable {
            return this.methodProxy.invoke(this.target, this.arguments);
        }
    }
}
