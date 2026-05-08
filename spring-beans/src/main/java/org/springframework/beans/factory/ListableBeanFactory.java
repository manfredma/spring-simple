package org.springframework.beans.factory;

import org.springframework.beans.BeansException;

import java.util.Map;

/**
 * 可枚举所有 Bean 的 BeanFactory 扩展接口。
 */
public interface ListableBeanFactory extends BeanFactory {

    /**
     * 容器中是否包含给定名称的 BeanDefinition。
     */
    boolean containsBeanDefinition(String beanName);

    /**
     * 返回容器中 BeanDefinition 的数量。
     */
    int getBeanDefinitionCount();

    /**
     * 返回所有 BeanDefinition 的名称数组。
     */
    String[] getBeanDefinitionNames();

    /**
     * 返回所有与给定类型匹配的 Bean 名称数组。
     */
    String[] getBeanNamesForType(Class<?> type);

    /**
     * 返回所有与给定类型匹配的 Bean（名称 → 实例）Map。
     */
    <T> Map<String, T> getBeansOfType(Class<T> type) throws BeansException;
}
