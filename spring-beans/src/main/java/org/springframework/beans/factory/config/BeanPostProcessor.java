package org.springframework.beans.factory.config;

import org.springframework.beans.BeansException;

/**
 * Bean 后处理器接口。
 * 在 Bean 初始化前后（{@link #postProcessBeforeInitialization} 和
 * {@link #postProcessAfterInitialization}）提供扩展点，可以修改或替换 Bean 实例。
 *
 * <p>AOP 代理的创建就是通过实现此接口的
 * {@code postProcessAfterInitialization} 完成的。
 */
public interface BeanPostProcessor {

    /**
     * 在 Bean 初始化（afterPropertiesSet / init-method）之前调用。
     *
     * @param bean     当前 Bean 实例
     * @param beanName Bean 名称
     * @return 要使用的 Bean 实例（可以是原始实例或包装后的实例），不能返回 null
     * @throws BeansException 处理失败时抛出
     */
    default Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        return bean;
    }

    /**
     * 在 Bean 初始化（afterPropertiesSet / init-method）之后调用。
     *
     * @param bean     当前 Bean 实例
     * @param beanName Bean 名称
     * @return 要使用的 Bean 实例（可以是代理对象），不能返回 null
     * @throws BeansException 处理失败时抛出
     */
    default Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        return bean;
    }
}
