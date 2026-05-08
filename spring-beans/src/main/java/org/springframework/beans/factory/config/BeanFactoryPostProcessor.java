package org.springframework.beans.factory.config;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

/**
 * BeanFactory 后处理器接口。
 * 在 BeanFactory 加载完所有 BeanDefinition 之后、实例化任何 Bean 之前调用，
 * 允许修改容器中的 BeanDefinition 元数据。
 */
public interface BeanFactoryPostProcessor {

    /**
     * 对已加载完毕的 BeanFactory 进行后处理。
     *
     * @param beanFactory 已加载 BeanDefinition 的 BeanFactory
     * @throws BeansException 处理失败时抛出
     */
    void postProcessBeanFactory(DefaultListableBeanFactory beanFactory) throws BeansException;
}
