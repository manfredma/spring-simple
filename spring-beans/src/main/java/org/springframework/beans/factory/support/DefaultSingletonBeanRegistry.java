package org.springframework.beans.factory.support;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.ObjectFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 三级缓存单例注册表核心实现。
 *
 * <ul>
 *   <li>一级缓存 {@code singletonObjects}：已完整初始化的单例 Bean。</li>
 *   <li>二级缓存 {@code earlySingletonObjects}：已实例化但尚未完成属性注入的早期引用（可能是代理）。</li>
 *   <li>三级缓存 {@code singletonFactories}：ObjectFactory，延迟决策是否需要创建 AOP 代理。</li>
 * </ul>
 */
public class DefaultSingletonBeanRegistry {

    // ------------------------------------------------------------------ 三级缓存

    /** 一级缓存：完整单例 Bean */
    private final Map<String, Object> singletonObjects = new ConcurrentHashMap<>(256);

    /** 二级缓存：早期暴露对象（已实例化，尚未属性注入，可能是代理） */
    private final Map<String, Object> earlySingletonObjects = new ConcurrentHashMap<>(16);

    /** 三级缓存：ObjectFactory，用于生成早期引用（支持 AOP 代理） */
    private final Map<String, ObjectFactory<?>> singletonFactories = new HashMap<>(16);

    // ------------------------------------------------------------------ 辅助状态

    /** 当前正在创建中的单例 Bean 名称集合（用于循环依赖检测） */
    private final Set<String> singletonsCurrentlyInCreation = Collections.synchronizedSet(new LinkedHashSet<>());

    /** 可销毁的 Bean（按注册顺序，销毁时倒序执行） */
    private final Map<String, Object> disposableBeans = new LinkedHashMap<>();

    // ------------------------------------------------------------------ 查询方法

    /**
     * 按三级缓存顺序查找单例 Bean。
     * 若 Bean 正在创建中且三级缓存有工厂，则提升到二级缓存并返回早期引用。
     *
     * @param beanName Bean 名称
     * @return 单例对象，找不到返回 null
     */
    public Object getSingleton(String beanName) {
        // 先查一级缓存
        Object singletonObject = singletonObjects.get(beanName);
        if (singletonObject == null && isSingletonCurrentlyInCreation(beanName)) {
            // 查二级缓存
            singletonObject = earlySingletonObjects.get(beanName);
            if (singletonObject == null) {
                // 查三级缓存
                synchronized (singletonFactories) {
                    ObjectFactory<?> singletonFactory = singletonFactories.get(beanName);
                    if (singletonFactory != null) {
                        // 调用工厂生成早期引用（可能触发 AOP 代理创建）
                        singletonObject = singletonFactory.getObject();
                        // 提升到二级缓存，删除三级缓存（同一 Bean 只需生成一次早期引用）
                        earlySingletonObjects.put(beanName, singletonObject);
                        singletonFactories.remove(beanName);
                    }
                }
            }
        }
        return singletonObject;
    }

    /**
     * 获取或创建单例 Bean。
     * 若一级缓存中不存在，则通过 singletonFactory 创建，并注册到一级缓存。
     *
     * @param beanName         Bean 名称
     * @param singletonFactory 创建 Bean 的工厂
     * @return 单例 Bean 实例
     */
    public Object getSingleton(String beanName, ObjectFactory<?> singletonFactory) {
        synchronized (singletonObjects) {
            Object singletonObject = singletonObjects.get(beanName);
            if (singletonObject == null) {
                beforeSingletonCreation(beanName);
                try {
                    singletonObject = singletonFactory.getObject();
                } catch (BeansException ex) {
                    throw ex;
                } catch (Exception ex) {
                    throw new BeansException("Failed to create singleton bean '" + beanName + "'", ex);
                } finally {
                    afterSingletonCreation(beanName);
                }
                addSingleton(beanName, singletonObject);
            }
            return singletonObject;
        }
    }

    // ------------------------------------------------------------------ 注册方法

    /**
     * 将完整初始化的单例 Bean 放入一级缓存，并清除二、三级缓存。
     */
    protected void addSingleton(String beanName, Object singletonObject) {
        synchronized (singletonObjects) {
            singletonObjects.put(beanName, singletonObject);
            earlySingletonObjects.remove(beanName);
            singletonFactories.remove(beanName);
        }
    }

    /**
     * 将 ObjectFactory 放入三级缓存（在 Bean 实例化完成、属性注入开始之前调用）。
     * 同时从二级缓存中移除该 Bean（若存在）。
     */
    protected void addSingletonFactory(String beanName, ObjectFactory<?> singletonFactory) {
        synchronized (singletonObjects) {
            if (!singletonObjects.containsKey(beanName)) {
                singletonFactories.put(beanName, singletonFactory);
                earlySingletonObjects.remove(beanName);
            }
        }
    }

    /**
     * 手动注册一个已存在的单例对象（直接放入一级缓存）。
     */
    public void registerSingleton(String beanName, Object singletonObject) {
        synchronized (singletonObjects) {
            Object existing = singletonObjects.get(beanName);
            if (existing != null) {
                throw new BeansException("Could not register singleton bean '" + beanName
                        + "': there is already object [" + existing + "] bound");
            }
            addSingleton(beanName, singletonObject);
        }
    }

    /**
     * 一级缓存中是否已包含该单例。
     */
    public boolean containsSingleton(String beanName) {
        return singletonObjects.containsKey(beanName);
    }

    // ------------------------------------------------------------------ 创建状态

    /**
     * 给定名称的 Bean 是否正在创建中（用于循环依赖检测）。
     */
    public boolean isSingletonCurrentlyInCreation(String beanName) {
        return singletonsCurrentlyInCreation.contains(beanName);
    }

    /**
     * 标记 Bean 开始创建（放入创建中集合）。
     */
    protected void beforeSingletonCreation(String beanName) {
        if (!singletonsCurrentlyInCreation.add(beanName)) {
            throw new BeansException("Bean '" + beanName + "' is currently in creation: "
                    + "Is there an unresolvable circular reference?");
        }
    }

    /**
     * 取消 Bean 的创建中标记。
     */
    protected void afterSingletonCreation(String beanName) {
        singletonsCurrentlyInCreation.remove(beanName);
    }

    // ------------------------------------------------------------------ 销毁方法

    /**
     * 注册一个可销毁的 Bean（实现了 DisposableBean 或配置了 destroy-method）。
     */
    public void registerDisposableBean(String beanName, DisposableBean bean) {
        synchronized (disposableBeans) {
            disposableBeans.put(beanName, bean);
        }
    }

    /**
     * 销毁所有已注册的单例 Bean（倒序执行，以遵循依赖关系）。
     */
    public void destroySingletons() {
        List<String> beanNames;
        synchronized (disposableBeans) {
            beanNames = new ArrayList<>(disposableBeans.keySet());
        }
        // 倒序销毁
        for (int i = beanNames.size() - 1; i >= 0; i--) {
            String beanName = beanNames.get(i);
            Object disposableBean;
            synchronized (disposableBeans) {
                disposableBean = disposableBeans.remove(beanName);
            }
            if (disposableBean instanceof DisposableBean) {
                try {
                    ((DisposableBean) disposableBean).destroy();
                } catch (Exception e) {
                    System.err.println("Destroy method on bean with name '" + beanName + "' threw an exception: " + e);
                }
            }
        }
        // 清空三级缓存
        synchronized (singletonObjects) {
            singletonObjects.clear();
            earlySingletonObjects.clear();
            singletonFactories.clear();
        }
        singletonsCurrentlyInCreation.clear();
    }
}
