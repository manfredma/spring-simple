package org.springframework.beans.factory;

import org.springframework.beans.BeansException;

/**
 * IoC 容器的顶层接口，定义获取 Bean 的基本方法。
 */
public interface BeanFactory {

    /**
     * 按名称获取 Bean。
     */
    Object getBean(String name) throws BeansException;

    /**
     * 按名称和类型获取 Bean，若类型不匹配则抛出异常。
     */
    <T> T getBean(String name, Class<T> requiredType) throws BeansException;

    /**
     * 按类型获取唯一匹配的 Bean。
     * 若存在多个匹配 Bean 则抛出异常。
     */
    <T> T getBean(Class<T> requiredType) throws BeansException;

    /**
     * 容器中是否包含给定名称的 Bean。
     */
    boolean containsBean(String name);

    /**
     * 给定名称的 Bean 是否是单例作用域。
     */
    boolean isSingleton(String name) throws BeansException;

    /**
     * 给定名称的 Bean 是否是原型作用域。
     */
    boolean isPrototype(String name) throws BeansException;

    /**
     * 获取给定名称 Bean 的类型。
     */
    Class<?> getType(String name) throws BeansException;
}
