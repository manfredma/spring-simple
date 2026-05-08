package org.springframework.beans.factory;

/**
 * Bean 初始化回调接口。
 * 实现此接口的 Bean 在属性注入完成后会调用 {@link #afterPropertiesSet()} 方法。
 */
public interface InitializingBean {

    /**
     * 属性注入完成后的初始化回调。
     *
     * @throws Exception 初始化过程中的异常
     */
    void afterPropertiesSet() throws Exception;
}
