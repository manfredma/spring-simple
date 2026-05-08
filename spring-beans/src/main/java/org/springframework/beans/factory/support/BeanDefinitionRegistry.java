package org.springframework.beans.factory.support;

import org.springframework.beans.BeansException;

/**
 * BeanDefinition 注册中心接口，定义注册、查询和移除 BeanDefinition 的方法。
 */
public interface BeanDefinitionRegistry {

    /**
     * 注册一个 BeanDefinition。
     *
     * @param beanName        Bean 名称
     * @param beanDefinition  Bean 元数据
     */
    void registerBeanDefinition(String beanName, BeanDefinition beanDefinition);

    /**
     * 根据名称获取 BeanDefinition，不存在时抛出异常。
     *
     * @param beanName Bean 名称
     * @return 对应的 BeanDefinition
     * @throws BeansException 不存在时抛出
     */
    BeanDefinition getBeanDefinition(String beanName) throws BeansException;

    /**
     * 容器中是否包含给定名称的 BeanDefinition。
     */
    boolean containsBeanDefinition(String beanName);

    /**
     * 返回所有已注册的 Bean 名称数组。
     */
    String[] getBeanDefinitionNames();
}
