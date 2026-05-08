package org.springframework.beans.factory.support;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ConfigurableBeanFactory;
import org.springframework.beans.factory.ListableBeanFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Spring IoC 容器的核心完整实现，继承自 {@link AbstractAutowireCapableBeanFactory}，
 * 同时实现 {@link BeanDefinitionRegistry} 和 {@link ListableBeanFactory}。
 *
 * <p>职责：
 * <ul>
 *   <li>管理 BeanDefinition 注册表；</li>
 *   <li>实现按类型查找 Bean 等枚举方法；</li>
 *   <li>提供 {@link #preInstantiateSingletons()} 预实例化入口。</li>
 * </ul>
 */
public class DefaultListableBeanFactory extends AbstractAutowireCapableBeanFactory
        implements BeanDefinitionRegistry, ListableBeanFactory {

    /** BeanDefinition 注册表 */
    private final Map<String, BeanDefinition> beanDefinitionMap = new ConcurrentHashMap<>(256);

    // ------------------------------------------------------------------ BeanDefinitionRegistry

    @Override
    public void registerBeanDefinition(String beanName, BeanDefinition beanDefinition) {
        beanDefinitionMap.put(beanName, beanDefinition);
    }

    @Override
    public BeanDefinition getBeanDefinition(String beanName) throws BeansException {
        BeanDefinition bd = beanDefinitionMap.get(beanName);
        if (bd == null) {
            throw new BeansException("No bean named '" + beanName + "' is defined");
        }
        return bd;
    }

    @Override
    public boolean containsBeanDefinition(String beanName) {
        return beanDefinitionMap.containsKey(beanName);
    }

    @Override
    public String[] getBeanDefinitionNames() {
        return beanDefinitionMap.keySet().toArray(new String[0]);
    }

    // ------------------------------------------------------------------ ListableBeanFactory

    @Override
    public int getBeanDefinitionCount() {
        return beanDefinitionMap.size();
    }

    @Override
    public String[] getBeanNamesForType(Class<?> type) {
        List<String> result = new ArrayList<>();
        for (Map.Entry<String, BeanDefinition> entry : beanDefinitionMap.entrySet()) {
            if (type.isAssignableFrom(entry.getValue().getBeanClass())) {
                result.add(entry.getKey());
            }
        }
        return result.toArray(new String[0]);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> Map<String, T> getBeansOfType(Class<T> type) throws BeansException {
        Map<String, T> result = new HashMap<>();
        for (Map.Entry<String, BeanDefinition> entry : beanDefinitionMap.entrySet()) {
            String beanName = entry.getKey();
            BeanDefinition bd = entry.getValue();
            if (type.isAssignableFrom(bd.getBeanClass())) {
                result.put(beanName, (T) getBean(beanName));
            }
        }
        return result;
    }

    // ------------------------------------------------------------------ BeanFactory 扩展

    /**
     * 按类型获取唯一 Bean。
     * 若存在多个匹配且没有 primary Bean，则抛出异常。
     */
    @Override
    public <T> T getBean(Class<T> requiredType) throws BeansException {
        List<String> candidateNames = new ArrayList<>();
        for (Map.Entry<String, BeanDefinition> entry : beanDefinitionMap.entrySet()) {
            if (requiredType.isAssignableFrom(entry.getValue().getBeanClass())) {
                candidateNames.add(entry.getKey());
            }
        }

        if (candidateNames.isEmpty()) {
            throw new BeansException("No qualifying bean of type '" + requiredType.getName() + "' available");
        }

        if (candidateNames.size() == 1) {
            return getBean(candidateNames.get(0), requiredType);
        }

        // 多个候选，优先选 primary
        for (String candidateName : candidateNames) {
            BeanDefinition bd = beanDefinitionMap.get(candidateName);
            if (bd != null && bd.isPrimary()) {
                return getBean(candidateName, requiredType);
            }
        }

        throw new BeansException("No unique bean of type '" + requiredType.getName() +
                "' is defined: expected single matching bean but found " + candidateNames.size() +
                ": " + candidateNames);
    }

    // ------------------------------------------------------------------ 预实例化

    /**
     * 预实例化所有非懒加载的单例 Bean。
     * 通常在 ApplicationContext.refresh() 的最后阶段调用。
     */
    public void preInstantiateSingletons() throws BeansException {
        // 使用快照，避免并发修改
        List<String> beanNames = new ArrayList<>(beanDefinitionMap.keySet());
        for (String beanName : beanNames) {
            BeanDefinition bd = beanDefinitionMap.get(beanName);
            if (bd != null && bd.isSingleton() && !bd.isLazyInit()) {
                getBean(beanName);
            }
        }
    }
}
