package org.springframework.context.support;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.event.ApplicationEvent;
import org.springframework.context.event.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.PayloadApplicationEvent;
import org.springframework.context.event.SimpleApplicationEventMulticaster;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * ApplicationContext 的抽象基类，实现了标准的 {@code refresh()} 流程。
 *
 * <p>子类需要实现 {@link #loadBeanDefinitions(DefaultListableBeanFactory)} 方法，
 * 提供具体的 BeanDefinition 加载策略（XML 解析、注解扫描等）。
 *
 * <p>{@code refresh()} 遵循 Spring 标准的十二步刷新流程（此处实现核心九步）：
 * <ol>
 *   <li>{@link #prepareRefresh()} — 设置启动时间和活跃标志；</li>
 *   <li>{@link #obtainFreshBeanFactory()} — 创建 BeanFactory 并加载 BeanDefinition；</li>
 *   <li>{@link #prepareBeanFactory(DefaultListableBeanFactory)} — 注册基础 BeanPostProcessor；</li>
 *   <li>{@link #invokeBeanFactoryPostProcessors(DefaultListableBeanFactory)} — 执行 BeanFactoryPostProcessor；</li>
 *   <li>{@link #registerBeanPostProcessors(DefaultListableBeanFactory)} — 注册 BeanPostProcessor；</li>
 *   <li>{@link #initApplicationEventMulticaster()} — 初始化事件广播器；</li>
 *   <li>{@link #registerListeners()} — 注册事件监听器；</li>
 *   <li>{@link #finishBeanFactoryInitialization(DefaultListableBeanFactory)} — 预实例化单例；</li>
 *   <li>{@link #finishRefresh()} — 发布 ContextRefreshedEvent。</li>
 * </ol>
 */
public abstract class AbstractApplicationContext implements ConfigurableApplicationContext {

    /** 内部 BeanFactory */
    private DefaultListableBeanFactory beanFactory;

    /** 手动注册的 BeanFactoryPostProcessor 列表 */
    private final List<BeanFactoryPostProcessor> beanFactoryPostProcessors = new ArrayList<>();

    /** 事件广播器 */
    private SimpleApplicationEventMulticaster applicationEventMulticaster;

    /** 手动注册的 ApplicationListener 集合 */
    private final Set<ApplicationListener<?>> applicationListeners = new LinkedHashSet<>();

    /** 上下文启动时间戳 */
    private long startupDate;

    /** 上下文是否处于活跃状态 */
    private boolean active = false;

    // ------------------------------------------------------------------ 生命周期

    /**
     * 刷新容器：加载配置、实例化 Bean、发布事件。
     */
    @Override
    public void refresh() throws BeansException {
        // 1. 准备刷新环境
        prepareRefresh();

        // 2. 获取（创建）BeanFactory 并加载 BeanDefinition
        DefaultListableBeanFactory beanFactory = obtainFreshBeanFactory();

        // 3. 对 BeanFactory 进行基础配置
        prepareBeanFactory(beanFactory);

        // 4. 执行 BeanFactoryPostProcessor
        invokeBeanFactoryPostProcessors(beanFactory);

        // 5. 注册 BeanPostProcessor
        registerBeanPostProcessors(beanFactory);

        // 6. 初始化事件广播器
        initApplicationEventMulticaster();

        // 7. 注册监听器
        registerListeners();

        // 8. 预实例化所有非懒加载单例
        finishBeanFactoryInitialization(beanFactory);

        // 9. 完成刷新，发布 ContextRefreshedEvent
        finishRefresh();
    }

    /**
     * 关闭容器：发布关闭事件、销毁单例、标记非活跃。
     */
    @Override
    public void close() {
        // 发布 ContextClosedEvent
        publishEvent(new ContextClosedEvent(this));

        // 销毁所有单例 Bean
        beanFactory.destroySingletons();

        // 标记非活跃
        active = false;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    // ------------------------------------------------------------------ refresh 各步骤

    /**
     * 步骤 1：准备刷新环境。
     */
    protected void prepareRefresh() {
        startupDate = System.currentTimeMillis();
        active = true;
    }

    /**
     * 步骤 2：创建并初始化 BeanFactory。
     */
    protected DefaultListableBeanFactory obtainFreshBeanFactory() {
        refreshBeanFactory();
        return getBeanFactory();
    }

    /**
     * 创建新的 {@link DefaultListableBeanFactory} 并调用 {@link #loadBeanDefinitions}。
     */
    protected void refreshBeanFactory() throws BeansException {
        DefaultListableBeanFactory beanFactory = createBeanFactory();
        loadBeanDefinitions(beanFactory);
        this.beanFactory = beanFactory;
    }

    /**
     * 创建内部使用的 BeanFactory 实例。子类可覆盖以使用自定义实现。
     */
    protected DefaultListableBeanFactory createBeanFactory() {
        return new DefaultListableBeanFactory();
    }

    /**
     * 步骤 3：对 BeanFactory 进行基础配置。
     *
     * <p>注册 {@link ApplicationContextAwareProcessor}，使 Bean 能够获取 ApplicationContext。
     */
    protected void prepareBeanFactory(DefaultListableBeanFactory beanFactory) {
        beanFactory.addBeanPostProcessor(new ApplicationContextAwareProcessor(this));
    }

    /**
     * 步骤 4：执行所有已注册的 {@link BeanFactoryPostProcessor}。
     *
     * <p>先执行手动注册的，再执行从容器中获取的。
     */
    protected void invokeBeanFactoryPostProcessors(DefaultListableBeanFactory beanFactory) {
        // 执行手动注册的 BeanFactoryPostProcessor
        for (BeanFactoryPostProcessor postProcessor : beanFactoryPostProcessors) {
            postProcessor.postProcessBeanFactory(beanFactory);
        }

        // 从容器中获取并执行 BeanFactoryPostProcessor 类型的 Bean
        Map<String, BeanFactoryPostProcessor> beansOfType =
                beanFactory.getBeansOfType(BeanFactoryPostProcessor.class);
        for (BeanFactoryPostProcessor postProcessor : beansOfType.values()) {
            postProcessor.postProcessBeanFactory(beanFactory);
        }
    }

    /**
     * 步骤 5：从容器中获取所有 {@link BeanPostProcessor} 并注册到 BeanFactory。
     */
    protected void registerBeanPostProcessors(DefaultListableBeanFactory beanFactory) {
        Map<String, BeanPostProcessor> beansOfType =
                beanFactory.getBeansOfType(BeanPostProcessor.class);
        for (BeanPostProcessor postProcessor : beansOfType.values()) {
            beanFactory.addBeanPostProcessor(postProcessor);
        }
    }

    /**
     * 步骤 6：初始化应用事件广播器。
     */
    protected void initApplicationEventMulticaster() {
        applicationEventMulticaster = new SimpleApplicationEventMulticaster();
    }

    /**
     * 步骤 7：注册事件监听器。
     *
     * <p>先注册手动添加的监听器，再注册容器中所有 {@link ApplicationListener} 类型的 Bean。
     */
    @SuppressWarnings("rawtypes")
    protected void registerListeners() {
        // 注册手动添加的监听器
        for (ApplicationListener<?> listener : applicationListeners) {
            applicationEventMulticaster.addApplicationListener(listener);
        }

        // 从容器中获取并注册 ApplicationListener 类型的 Bean
        Map<String, ApplicationListener> beansOfType =
                beanFactory.getBeansOfType(ApplicationListener.class);
        for (ApplicationListener<?> listener : beansOfType.values()) {
            applicationEventMulticaster.addApplicationListener(listener);
        }
    }

    /**
     * 步骤 8：预实例化所有非懒加载的单例 Bean。
     */
    protected void finishBeanFactoryInitialization(DefaultListableBeanFactory beanFactory) {
        beanFactory.preInstantiateSingletons();
    }

    /**
     * 步骤 9：完成刷新，发布 ContextRefreshedEvent。
     */
    protected void finishRefresh() {
        publishEvent(new ContextRefreshedEvent(this));
    }

    // ------------------------------------------------------------------ 事件发布

    /**
     * 发布应用事件。
     *
     * <p>若传入的是 {@link ApplicationEvent} 实例则直接广播；
     * 否则将其包装为 {@link PayloadApplicationEvent}。
     *
     * @param event 要发布的事件
     */
    @Override
    public void publishEvent(Object event) {
        ApplicationEvent applicationEvent;
        if (event instanceof ApplicationEvent) {
            applicationEvent = (ApplicationEvent) event;
        } else {
            applicationEvent = new PayloadApplicationEvent<>(this, event);
        }
        applicationEventMulticaster.multicastEvent(applicationEvent);
    }

    // ------------------------------------------------------------------ BeanFactory 委托

    @Override
    public Object getBean(String name) throws BeansException {
        return getBeanFactory().getBean(name);
    }

    @Override
    public <T> T getBean(String name, Class<T> requiredType) throws BeansException {
        return getBeanFactory().getBean(name, requiredType);
    }

    @Override
    public <T> T getBean(Class<T> requiredType) throws BeansException {
        return getBeanFactory().getBean(requiredType);
    }

    @Override
    public boolean containsBean(String name) {
        return getBeanFactory().containsBean(name);
    }

    @Override
    public boolean isSingleton(String name) throws BeansException {
        return getBeanFactory().isSingleton(name);
    }

    @Override
    public boolean isPrototype(String name) throws BeansException {
        return getBeanFactory().isPrototype(name);
    }

    @Override
    public Class<?> getType(String name) throws BeansException {
        return getBeanFactory().getType(name);
    }

    @Override
    public boolean containsBeanDefinition(String beanName) {
        return getBeanFactory().containsBeanDefinition(beanName);
    }

    @Override
    public int getBeanDefinitionCount() {
        return getBeanFactory().getBeanDefinitionCount();
    }

    @Override
    public String[] getBeanDefinitionNames() {
        return getBeanFactory().getBeanDefinitionNames();
    }

    @Override
    public String[] getBeanNamesForType(Class<?> type) {
        return getBeanFactory().getBeanNamesForType(type);
    }

    @Override
    public <T> Map<String, T> getBeansOfType(Class<T> type) throws BeansException {
        return getBeanFactory().getBeansOfType(type);
    }

    // ------------------------------------------------------------------ ApplicationContext

    @Override
    public String getApplicationName() {
        return "";
    }

    @Override
    public long getStartupDate() {
        return startupDate;
    }

    // ------------------------------------------------------------------ ConfigurableApplicationContext

    @Override
    public DefaultListableBeanFactory getBeanFactory() throws IllegalStateException {
        if (beanFactory == null) {
            throw new IllegalStateException(
                    "BeanFactory not initialized or already closed - call 'refresh' before accessing beans");
        }
        return beanFactory;
    }

    // ------------------------------------------------------------------ 手动注册支持

    /**
     * 手动添加 {@link BeanFactoryPostProcessor}，在 {@code refresh()} 之前调用。
     *
     * @param postProcessor 要添加的 BeanFactoryPostProcessor
     */
    public void addBeanFactoryPostProcessor(BeanFactoryPostProcessor postProcessor) {
        beanFactoryPostProcessors.add(postProcessor);
    }

    /**
     * 手动添加 {@link ApplicationListener}。
     *
     * @param listener 要添加的监听器
     */
    public void addApplicationListener(ApplicationListener<?> listener) {
        applicationListeners.add(listener);
    }

    // ------------------------------------------------------------------ 抽象方法

    /**
     * 加载 BeanDefinition 到给定的 BeanFactory。
     *
     * <p>子类通过此方法提供具体的 BeanDefinition 来源（注解扫描、XML 解析等）。
     *
     * @param beanFactory 目标 BeanFactory
     * @throws BeansException 若加载失败
     */
    protected abstract void loadBeanDefinitions(DefaultListableBeanFactory beanFactory)
            throws BeansException;
}
