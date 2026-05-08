package org.springframework.beans.factory;

import org.springframework.beans.BeansException;

/**
 * Aware 接口，Bean 实现此接口后容器会在初始化时注入所属的 {@link BeanFactory}。
 */
public interface BeanFactoryAware extends Aware {

    /**
     * 由容器调用，注入 Bean 所属的 BeanFactory。
     *
     * @param beanFactory 所属的 BeanFactory
     * @throws BeansException 注入失败时抛出
     */
    void setBeanFactory(BeanFactory beanFactory) throws BeansException;
}
