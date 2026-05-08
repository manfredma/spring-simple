package org.springframework.beans.factory.config;

import org.springframework.beans.BeansException;

/**
 * {@link InstantiationAwareBeanPostProcessor} 的扩展接口，
 * 提供 {@link #getEarlyBeanReference} 方法，用于在三级缓存中暴露早期引用。
 *
 * <p>AOP 自动代理创建器（AbstractAutoProxyCreator）实现此接口，
 * 在存在循环依赖时提前为 Bean 创建代理对象。
 */
public interface SmartInstantiationAwareBeanPostProcessor extends InstantiationAwareBeanPostProcessor {

    /**
     * 获取 Bean 的早期引用（用于解决循环依赖）。
     * 若有 AOP 代理需求，在此处创建代理并返回；否则直接返回原始 bean。
     *
     * @param bean     已实例化但尚未完成属性注入的 Bean
     * @param beanName Bean 名称
     * @return 早期暴露的引用（可能是代理对象）
     * @throws BeansException 处理失败时抛出
     */
    default Object getEarlyBeanReference(Object bean, String beanName) throws BeansException {
        return bean;
    }
}
