package org.springframework.context;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

/**
 * 可配置的 ApplicationContext 扩展接口，提供框架内部使用的生命周期控制方法。
 *
 * <p>此接口不应由应用代码直接使用，而是供框架内部调用。
 */
public interface ConfigurableApplicationContext extends ApplicationContext {

    /**
     * 加载或刷新容器的配置。
     *
     * <p>这是容器启动的核心方法，执行以下步骤：
     * <ol>
     *   <li>准备刷新环境；</li>
     *   <li>创建并加载 BeanFactory；</li>
     *   <li>执行 BeanFactoryPostProcessor；</li>
     *   <li>注册 BeanPostProcessor；</li>
     *   <li>初始化事件广播器；</li>
     *   <li>注册监听器；</li>
     *   <li>预实例化所有非懒加载单例；</li>
     *   <li>发布 ContextRefreshedEvent。</li>
     * </ol>
     *
     * @throws BeansException 若刷新失败
     */
    void refresh() throws BeansException;

    /**
     * 关闭此应用上下文，释放所有资源并销毁所有单例 Bean。
     *
     * <p>关闭前会发布 {@link org.springframework.context.event.ContextClosedEvent}。
     */
    void close();

    /**
     * 返回此上下文当前是否处于活动状态（已刷新且未关闭）。
     */
    boolean isActive();

    /**
     * 返回此上下文内部使用的 {@link DefaultListableBeanFactory}。
     *
     * @throws IllegalStateException 若 BeanFactory 尚未初始化
     */
    DefaultListableBeanFactory getBeanFactory() throws IllegalStateException;
}
