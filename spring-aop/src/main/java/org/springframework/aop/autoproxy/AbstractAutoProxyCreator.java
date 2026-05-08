package org.springframework.aop.autoproxy;

import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.aop.Advisor;
import org.springframework.aop.PointcutAdvisor;
import org.springframework.aop.framework.AdvisedSupport;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.config.SmartInstantiationAwareBeanPostProcessor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 自动代理创建器抽象基类（AbstractAutoProxyCreator），实现 {@link SmartInstantiationAwareBeanPostProcessor}。
 * <p>
 * 在 Bean 初始化完成后（{@link #postProcessAfterInitialization}），
 * 检查是否需要为该 Bean 创建代理，若需要则通过 {@link ProxyFactory} 创建并返回代理对象。
 * <p>
 * 为了支持循环依赖场景，实现了 {@link #getEarlyBeanReference}：
 * 在三级缓存中提前暴露 Bean 时，若需要代理则提前创建代理并记录到 earlyProxyReferences，
 * 防止 {@link #postProcessAfterInitialization} 中重复创建代理。
 */
public abstract class AbstractAutoProxyCreator implements SmartInstantiationAwareBeanPostProcessor, BeanFactoryAware {

    /**
     * 记录已提前代理的 Bean（用于循环依赖场景）。
     * key: Bean 实例，value: beanName 或标记对象
     */
    private final Map<Object, Object> earlyProxyReferences = new ConcurrentHashMap<>(16);

    /** 持有 BeanFactory 引用，用于查找 Advisor Bean */
    protected BeanFactory beanFactory;

    @Override
    public void setBeanFactory(BeanFactory beanFactory) throws BeansException {
        this.beanFactory = beanFactory;
    }

    /**
     * 三级缓存调用路径：在 Bean 完成实例化但尚未属性注入时，提前暴露早期引用。
     * 若需要代理，此处提前创建代理并记录到 earlyProxyReferences。
     *
     * @param bean     已实例化但尚未完成属性注入的 Bean
     * @param beanName Bean 名称
     * @return 代理对象（若需要代理），或原始 bean
     * @throws BeansException 处理失败时抛出
     */
    @Override
    public Object getEarlyBeanReference(Object bean, String beanName) throws BeansException {
        Object cacheKey = getCacheKey(bean.getClass(), beanName);
        this.earlyProxyReferences.put(cacheKey, bean);
        return wrapIfNecessary(bean, beanName);
    }

    /**
     * Bean 初始化完成后的后处理钩子。
     * 若该 Bean 已在 earlyProxyReferences 中（循环依赖场景，已提前代理），则直接返回；
     * 否则调用 {@link #wrapIfNecessary} 判断是否需要创建代理。
     *
     * @param bean     已完成初始化的 Bean
     * @param beanName Bean 名称
     * @return 代理对象（若需要代理），或原始 bean
     * @throws BeansException 处理失败时抛出
     */
    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        Object cacheKey = getCacheKey(bean.getClass(), beanName);
        if (this.earlyProxyReferences.remove(cacheKey) == bean) {
            // 已在 getEarlyBeanReference 中提前代理，直接返回原始 bean（代理已在缓存中）
            return bean;
        }
        return wrapIfNecessary(bean, beanName);
    }

    /**
     * 若该 Bean 需要被代理，则创建并返回代理对象；否则返回原始 bean。
     *
     * @param bean     Bean 实例
     * @param beanName Bean 名称
     * @return 代理对象或原始 bean
     */
    protected Object wrapIfNecessary(Object bean, String beanName) {
        Object[] specificInterceptors = getAdvicesAndAdvisorsForBean(bean.getClass(), beanName);
        if (specificInterceptors != null && specificInterceptors.length > 0) {
            return createProxy(bean, beanName, specificInterceptors);
        }
        return bean;
    }

    /**
     * 创建代理对象。
     * 将 specificInterceptors 中的 Advisor/MethodInterceptor 封装到 {@link AdvisedSupport} 中，
     * 然后通过 {@link ProxyFactory} 创建代理。
     *
     * @param bean                Bean 实例（目标对象）
     * @param beanName            Bean 名称
     * @param specificInterceptors 匹配该 Bean 的 Advisor 或 MethodInterceptor 数组
     * @return 代理对象
     */
    protected Object createProxy(Object bean, String beanName, Object[] specificInterceptors) {
        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(bean);

        // 将 Advisor/MethodInterceptor 添加到 AdvisedSupport
        List<MethodInterceptor> interceptors = buildInterceptors(specificInterceptors);
        advisedSupport.setMethodInterceptors(interceptors);

        return new ProxyFactory(advisedSupport).getProxy();
    }

    /**
     * 将 Advisor 和 MethodInterceptor 数组转换为 MethodInterceptor 列表。
     *
     * @param specificInterceptors Advisor 或 MethodInterceptor 数组
     * @return MethodInterceptor 列表
     */
    private List<MethodInterceptor> buildInterceptors(Object[] specificInterceptors) {
        List<MethodInterceptor> interceptors = new ArrayList<>();
        for (Object interceptor : specificInterceptors) {
            if (interceptor instanceof MethodInterceptor) {
                interceptors.add((MethodInterceptor) interceptor);
            } else if (interceptor instanceof Advisor) {
                Advisor advisor = (Advisor) interceptor;
                if (advisor.getAdvice() instanceof MethodInterceptor) {
                    interceptors.add((MethodInterceptor) advisor.getAdvice());
                }
            }
        }
        return interceptors;
    }

    /**
     * 生成缓存 key，用于 earlyProxyReferences 映射。
     *
     * @param beanClass Bean 类型
     * @param beanName  Bean 名称
     * @return 缓存 key
     */
    private Object getCacheKey(Class<?> beanClass, String beanName) {
        return beanName != null && !beanName.isEmpty() ? beanName : beanClass;
    }

    /**
     * 查找适用于给定 Bean 的通知和 Advisor。
     * 子类实现此方法以确定哪些拦截器应应用于给定 Bean。
     *
     * @param beanClass Bean 的类型
     * @param beanName  Bean 名称
     * @return 适用的 Advisor/MethodInterceptor 数组，若无需代理则返回 null 或空数组
     */
    protected abstract Object[] getAdvicesAndAdvisorsForBean(Class<?> beanClass, String beanName);
}
