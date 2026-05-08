package org.springframework.context;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.Aware;

/**
 * 希望获得其所在 {@link ApplicationContext} 引用的 Bean 实现此接口。
 *
 * <p>容器在 Bean 初始化前（postProcessBeforeInitialization 阶段）通过
 * {@link #setApplicationContext} 将 ApplicationContext 注入。
 *
 * <p>通常不建议直接依赖 ApplicationContext，优先使用具体的 Aware 接口
 * （如 BeanFactoryAware、ResourceLoaderAware 等）。
 */
public interface ApplicationContextAware extends Aware {

    /**
     * 设置运行此 Bean 的 ApplicationContext。
     *
     * @param applicationContext 此对象所在的 ApplicationContext
     * @throws BeansException 若设置失败
     */
    void setApplicationContext(ApplicationContext applicationContext) throws BeansException;
}
