package org.springframework.aop.framework;

import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.aop.MethodMatcher;
import org.springframework.aop.Pointcut;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * 代理配置持有者（AdvisedSupport），集中管理 AOP 代理所需的所有配置信息：
 * <ul>
 *   <li>目标对象（targetSource）</li>
 *   <li>方法拦截器列表（methodInterceptors）</li>
 *   <li>方法匹配器（methodMatcher）</li>
 *   <li>是否强制使用 CGLIB（proxyTargetClass）</li>
 * </ul>
 */
public class AdvisedSupport {

    /**
     * 目标对象（被代理的原始对象）。
     */
    private Object targetSource;

    /**
     * 方法拦截器列表（AOP Alliance 标准拦截器）。
     */
    private List<MethodInterceptor> methodInterceptors = new ArrayList<>();

    /**
     * 方法匹配器，用于判断目标方法是否需要被拦截。
     */
    private MethodMatcher methodMatcher;

    /**
     * 是否强制使用 CGLIB 代理（即使目标类实现了接口）。
     * 默认为 false，即优先使用 JDK 动态代理。
     */
    private boolean proxyTargetClass = false;

    public AdvisedSupport() {
    }

    /**
     * 获取目标对象。
     *
     * @return 目标对象
     */
    public Object getTargetSource() {
        return targetSource;
    }

    /**
     * 设置目标对象。
     *
     * @param targetSource 目标对象
     */
    public void setTargetSource(Object targetSource) {
        this.targetSource = targetSource;
    }

    /**
     * 获取方法拦截器列表。
     *
     * @return 方法拦截器列表（非 null）
     */
    public List<MethodInterceptor> getMethodInterceptors() {
        return methodInterceptors;
    }

    /**
     * 设置方法拦截器列表。
     *
     * @param methodInterceptors 方法拦截器列表
     */
    public void setMethodInterceptors(List<MethodInterceptor> methodInterceptors) {
        this.methodInterceptors = methodInterceptors != null ? methodInterceptors : new ArrayList<>();
    }

    /**
     * 添加单个方法拦截器。
     *
     * @param methodInterceptor 方法拦截器
     */
    public void addMethodInterceptor(MethodInterceptor methodInterceptor) {
        this.methodInterceptors.add(methodInterceptor);
    }

    /**
     * 获取方法匹配器。
     *
     * @return 方法匹配器
     */
    public MethodMatcher getMethodMatcher() {
        return methodMatcher;
    }

    /**
     * 设置方法匹配器。
     *
     * @param methodMatcher 方法匹配器
     */
    public void setMethodMatcher(MethodMatcher methodMatcher) {
        this.methodMatcher = methodMatcher;
    }

    /**
     * 是否强制使用 CGLIB 代理。
     *
     * @return 若为 true，则强制使用 CGLIB；否则根据目标类是否有接口自动选择
     */
    public boolean isProxyTargetClass() {
        return proxyTargetClass;
    }

    /**
     * 设置是否强制使用 CGLIB 代理。
     *
     * @param proxyTargetClass 是否强制使用 CGLIB
     */
    public void setProxyTargetClass(boolean proxyTargetClass) {
        this.proxyTargetClass = proxyTargetClass;
    }

    /**
     * 获取匹配给定方法的拦截器列表。
     * <p>
     * 若 methodMatcher 为 null 或方法匹配，则返回所有拦截器；否则返回空列表。
     *
     * @param method      目标方法
     * @param targetClass 目标类
     * @return 匹配的拦截器列表
     */
    public List<Object> getInterceptorsAndDynamicInterceptionAdvice(Method method, Class<?> targetClass) {
        List<Object> interceptorList = new ArrayList<>();
        for (MethodInterceptor interceptor : this.methodInterceptors) {
            if (this.methodMatcher == null || this.methodMatcher.matches(method, targetClass)) {
                interceptorList.add(interceptor);
            }
        }
        return interceptorList;
    }
}
