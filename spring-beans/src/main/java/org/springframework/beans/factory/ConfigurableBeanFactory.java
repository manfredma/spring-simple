package org.springframework.beans.factory;

import org.springframework.beans.factory.config.BeanPostProcessor;

/**
 * 可配置的 BeanFactory 扩展接口，提供框架内部使用的配置方法。
 */
public interface ConfigurableBeanFactory extends HierarchicalBeanFactory {

    /**
     * 设置加载 Bean 类的 ClassLoader。
     */
    void setBeanClassLoader(ClassLoader beanClassLoader);

    /**
     * 添加一个 BeanPostProcessor，在 Bean 初始化前后回调。
     */
    void addBeanPostProcessor(BeanPostProcessor beanPostProcessor);

    /**
     * 手动注册一个已存在的单例对象到容器中。
     */
    void registerSingleton(String beanName, Object singletonObject);

    /**
     * 销毁所有单例 Bean（触发 DisposableBean.destroy 和 destroy-method）。
     */
    void destroySingletons();
}
