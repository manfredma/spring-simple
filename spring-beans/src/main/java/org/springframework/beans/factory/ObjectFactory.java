package org.springframework.beans.factory;

import org.springframework.beans.BeansException;

/**
 * 对象工厂接口，用于三级缓存中延迟生成早期引用（支持 AOP 代理）。
 *
 * @param <T> 对象类型
 */
@FunctionalInterface
public interface ObjectFactory<T> {

    /**
     * 获取对象实例。
     *
     * @return 对象实例
     * @throws BeansException 创建失败时抛出
     */
    T getObject() throws BeansException;
}
