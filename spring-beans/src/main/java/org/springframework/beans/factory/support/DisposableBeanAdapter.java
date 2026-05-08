package org.springframework.beans.factory.support;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.DisposableBean;

import java.lang.reflect.Method;

/**
 * 对单个 Bean 销毁逻辑的适配器，统一处理：
 * <ul>
 *   <li>实现了 {@link DisposableBean} 的 Bean；</li>
 *   <li>配置了 destroy-method 的 Bean。</li>
 * </ul>
 */
public class DisposableBeanAdapter implements DisposableBean {

    private final Object bean;
    private final String beanName;
    private final String destroyMethodName;

    public DisposableBeanAdapter(Object bean, String beanName, BeanDefinition beanDefinition) {
        this.bean = bean;
        this.beanName = beanName;
        this.destroyMethodName = beanDefinition.getDestroyMethodName();
    }

    @Override
    public void destroy() throws Exception {
        // 1. DisposableBean 回调
        if (bean instanceof DisposableBean) {
            ((DisposableBean) bean).destroy();
        }

        // 2. 自定义 destroy-method（不与 DisposableBean.destroy 重复调用）
        if (destroyMethodName != null && !destroyMethodName.isEmpty()) {
            if (bean instanceof DisposableBean && "destroy".equals(destroyMethodName)) {
                // 已通过 DisposableBean 调用，跳过
                return;
            }
            try {
                Method destroyMethod = bean.getClass().getMethod(destroyMethodName);
                destroyMethod.invoke(bean);
            } catch (NoSuchMethodException e) {
                throw new BeansException("Could not find destroy method '" + destroyMethodName +
                        "' on bean with name '" + beanName + "'", e);
            }
        }
    }
}
