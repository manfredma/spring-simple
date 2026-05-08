package org.springframework.beans.factory.support;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.beans.factory.ConfigurableBeanFactory;
import org.springframework.beans.factory.config.BeanPostProcessor;

import java.util.ArrayList;
import java.util.List;

/**
 * BeanFactory 的抽象基类，提供模板方法骨架：
 * <ol>
 *   <li>优先从三级缓存中查找单例；</li>
 *   <li>缓存未命中时委托子类 {@link #createBean} 创建；</li>
 *   <li>Prototype 作用域每次调用 {@link #createBean}。</li>
 * </ol>
 *
 * <p>子类需实现：
 * <ul>
 *   <li>{@link #getBeanDefinition(String)} — 从注册表获取元数据；</li>
 *   <li>{@link #createBean(String, BeanDefinition)} — 实例化 + 注入 + 初始化。</li>
 * </ul>
 */
public abstract class AbstractBeanFactory extends DefaultSingletonBeanRegistry
        implements ConfigurableBeanFactory {

    /** BeanPostProcessor 列表 */
    private final List<BeanPostProcessor> beanPostProcessors = new ArrayList<>();

    /** 用于加载 Bean 类的 ClassLoader */
    private ClassLoader beanClassLoader = Thread.currentThread().getContextClassLoader();

    /** 父容器 */
    private BeanFactory parentBeanFactory;

    // ------------------------------------------------------------------ BeanFactory

    @Override
    public Object getBean(String name) throws BeansException {
        return doGetBean(name);
    }

    @Override
    public <T> T getBean(String name, Class<T> requiredType) throws BeansException {
        Object bean = doGetBean(name);
        if (requiredType != null && !requiredType.isInstance(bean)) {
            throw new BeansException("Bean named '" + name + "' is expected to be of type '" +
                    requiredType.getName() + "' but was actually of type '" +
                    bean.getClass().getName() + "'");
        }
        return requiredType.cast(bean);
    }

    @Override
    public <T> T getBean(Class<T> requiredType) throws BeansException {
        // 委托给 DefaultListableBeanFactory 实现，此处仅做基础处理
        throw new BeansException("getBean(Class) must be implemented by subclass");
    }

    @Override
    public boolean containsBean(String name) {
        return containsBeanDefinition(name) || containsSingleton(name);
    }

    @Override
    public boolean isSingleton(String name) throws BeansException {
        BeanDefinition bd = getBeanDefinition(name);
        return bd.isSingleton();
    }

    @Override
    public boolean isPrototype(String name) throws BeansException {
        BeanDefinition bd = getBeanDefinition(name);
        return bd.isPrototype();
    }

    @Override
    public Class<?> getType(String name) throws BeansException {
        BeanDefinition bd = getBeanDefinition(name);
        return bd.getBeanClass();
    }

    // ------------------------------------------------------------------ HierarchicalBeanFactory

    @Override
    public BeanFactory getParentBeanFactory() {
        return parentBeanFactory;
    }

    public void setParentBeanFactory(BeanFactory parentBeanFactory) {
        this.parentBeanFactory = parentBeanFactory;
    }

    // ------------------------------------------------------------------ ConfigurableBeanFactory

    @Override
    public void setBeanClassLoader(ClassLoader beanClassLoader) {
        this.beanClassLoader = (beanClassLoader != null) ? beanClassLoader
                : Thread.currentThread().getContextClassLoader();
    }

    @Override
    public void addBeanPostProcessor(BeanPostProcessor beanPostProcessor) {
        // 保证幂等：先移除再添加，避免重复
        beanPostProcessors.remove(beanPostProcessor);
        beanPostProcessors.add(beanPostProcessor);
    }

    // ------------------------------------------------------------------ 核心模板方法

    /**
     * 真正的 getBean 逻辑：
     * <ol>
     *   <li>查三级缓存（单例）；</li>
     *   <li>缓存未命中则通过 BeanDefinition 创建；</li>
     *   <li>Prototype 每次新建。</li>
     * </ol>
     */
    protected Object doGetBean(String name) {
        // 1. 先查缓存（含三级缓存）
        Object sharedInstance = getSingleton(name);
        if (sharedInstance != null) {
            return sharedInstance;
        }

        // 2. 获取 BeanDefinition
        BeanDefinition bd = getBeanDefinition(name);

        // 3. 根据作用域创建 Bean
        if (bd.isSingleton()) {
            sharedInstance = getSingleton(name, () -> {
                try {
                    return createBean(name, bd);
                } catch (Exception e) {
                    // 移除三级缓存中的残留，避免后续 getBean 拿到半初始化对象
                    throw new BeansException("Failed to create bean with name '" + name + "'", e);
                }
            });
            return sharedInstance;
        } else if (bd.isPrototype()) {
            // Prototype：每次都创建新实例
            try {
                return createBean(name, bd);
            } catch (BeansException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new BeansException("Failed to create prototype bean with name '" + name + "'", ex);
            }
        } else {
            throw new BeansException("Unknown scope for bean '" + name + "': " + bd.getScope());
        }
    }

    // ------------------------------------------------------------------ 子类钩子

    /**
     * 根据 BeanDefinition 创建 Bean 实例（实例化 + 属性注入 + 初始化）。
     * 由 {@link AbstractAutowireCapableBeanFactory} 实现。
     */
    protected abstract Object createBean(String beanName, BeanDefinition mbd) throws BeansException;

    /**
     * 从注册表获取 BeanDefinition，不存在时抛出异常。
     * 由 {@link DefaultListableBeanFactory} 实现。
     */
    public abstract BeanDefinition getBeanDefinition(String beanName) throws BeansException;

    /**
     * 子类用于判断是否存在 BeanDefinition（由 DefaultListableBeanFactory 实现）。
     */
    protected abstract boolean containsBeanDefinition(String beanName);

    // ------------------------------------------------------------------ Getter

    public List<BeanPostProcessor> getBeanPostProcessors() {
        return beanPostProcessors;
    }

    public ClassLoader getBeanClassLoader() {
        return beanClassLoader;
    }
}
