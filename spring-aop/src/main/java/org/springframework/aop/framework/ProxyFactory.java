package org.springframework.aop.framework;

/**
 * 编程式代理创建工厂（ProxyFactory），继承 {@link AdvisedSupport}，
 * 根据目标类是否有接口以及 proxyTargetClass 标志自动选择代理策略：
 * <ul>
 *   <li>目标类没有接口，或 proxyTargetClass=true → {@link CglibAopProxy}</li>
 *   <li>目标类有接口，且 proxyTargetClass=false（默认）→ {@link JdkDynamicAopProxy}</li>
 * </ul>
 */
public class ProxyFactory extends AdvisedSupport {

    public ProxyFactory() {
    }

    /**
     * 使用已有的 {@link AdvisedSupport} 配置构造 ProxyFactory。
     *
     * @param advisedSupport 代理配置
     */
    public ProxyFactory(AdvisedSupport advisedSupport) {
        setTargetSource(advisedSupport.getTargetSource());
        setMethodInterceptors(advisedSupport.getMethodInterceptors());
        setMethodMatcher(advisedSupport.getMethodMatcher());
        setProxyTargetClass(advisedSupport.isProxyTargetClass());
    }

    /**
     * 根据配置创建代理对象。
     * <p>
     * 选择策略：
     * <ul>
     *   <li>若 proxyTargetClass=true，强制使用 CGLIB。</li>
     *   <li>若目标类没有实现任何接口，使用 CGLIB。</li>
     *   <li>否则使用 JDK 动态代理。</li>
     * </ul>
     *
     * @return 代理对象
     */
    public Object getProxy() {
        return createAopProxy().getProxy();
    }

    /**
     * 根据配置创建合适的 {@link AopProxy} 实例。
     *
     * @return JDK 动态代理或 CGLIB 代理
     */
    private AopProxy createAopProxy() {
        if (isProxyTargetClass() || !hasInterfaces()) {
            return new CglibAopProxy(this);
        }
        return new JdkDynamicAopProxy(this);
    }

    /**
     * 判断目标类是否实现了至少一个接口。
     *
     * @return 若目标类有接口则返回 true，否则返回 false
     */
    private boolean hasInterfaces() {
        Object target = getTargetSource();
        if (target == null) {
            return false;
        }
        Class<?>[] interfaces = target.getClass().getInterfaces();
        return interfaces != null && interfaces.length > 0;
    }
}
