package org.springframework.aop.framework;

/**
 * AOP 代理工厂接口，用于创建代理对象。
 * 不同的实现类对应不同的代理策略（JDK 动态代理或 CGLIB 代理）。
 */
public interface AopProxy {

    /**
     * 使用默认类加载器（通常是线程上下文类加载器）创建代理对象。
     *
     * @return 代理对象
     */
    Object getProxy();

    /**
     * 使用指定类加载器创建代理对象。
     *
     * @param classLoader 用于创建代理的类加载器
     * @return 代理对象
     */
    Object getProxy(ClassLoader classLoader);
}
