package org.springframework.beans.factory;

/**
 * Aware 接口，Bean 实现此接口后容器会在初始化时注入 Bean 的名称。
 */
public interface BeanNameAware extends Aware {

    /**
     * 由容器调用，注入 Bean 在容器中注册的名称。
     *
     * @param name Bean 名称
     */
    void setBeanName(String name);
}
