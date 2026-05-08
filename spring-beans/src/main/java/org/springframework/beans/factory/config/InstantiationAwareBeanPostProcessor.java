package org.springframework.beans.factory.config;

import org.springframework.beans.BeansException;
import org.springframework.beans.PropertyValues;

/**
 * {@link BeanPostProcessor} 的扩展接口，在 Bean 实例化前后提供额外的扩展点。
 *
 * <p>典型用途：在实例化之前返回代理对象（短路后续实例化流程），
 * 或在实例化之后决定是否继续进行属性注入。
 */
public interface InstantiationAwareBeanPostProcessor extends BeanPostProcessor {

    /**
     * 在 Bean 实例化之前调用。
     * 若返回非 null 对象，则跳过后续实例化及属性注入，直接进入初始化后处理阶段。
     *
     * @param beanClass Bean 的类型
     * @param beanName  Bean 名称
     * @return 代理对象，或 null（表示继续正常实例化）
     * @throws BeansException 处理失败时抛出
     */
    default Object postProcessBeforeInstantiation(Class<?> beanClass, String beanName) throws BeansException {
        return null;
    }

    /**
     * 在 Bean 实例化之后、属性注入之前调用。
     * 返回 false 则跳过后续属性注入。
     *
     * @param bean     已实例化的 Bean
     * @param beanName Bean 名称
     * @return true 表示继续属性注入；false 表示跳过
     * @throws BeansException 处理失败时抛出
     */
    default boolean postProcessAfterInstantiation(Object bean, String beanName) throws BeansException {
        return true;
    }

    /**
     * 在属性注入之前对属性值进行后处理（如 @Autowired、@Value 注解处理）。
     *
     * @param pvs      当前属性值集合
     * @param bean     已实例化的 Bean
     * @param beanName Bean 名称
     * @return 修改后的属性值集合，或原始集合
     * @throws BeansException 处理失败时抛出
     */
    default PropertyValues postProcessProperties(PropertyValues pvs, Object bean, String beanName) throws BeansException {
        return pvs;
    }
}
