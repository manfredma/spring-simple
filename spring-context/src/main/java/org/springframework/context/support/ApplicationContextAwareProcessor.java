package org.springframework.context.support;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

/**
 * {@link BeanPostProcessor} 实现，用于将 {@link ApplicationContext} 注入到
 * 实现了 {@link ApplicationContextAware} 的 Bean 中。
 *
 * <p>在 Bean 初始化之前（{@code postProcessBeforeInitialization} 阶段）执行，
 * 检查 Bean 是否实现了 {@link ApplicationContextAware}，若是则调用
 * {@link ApplicationContextAware#setApplicationContext}。
 */
public class ApplicationContextAwareProcessor implements BeanPostProcessor {

    private final ApplicationContext applicationContext;

    /**
     * 创建 ApplicationContextAwareProcessor。
     *
     * @param applicationContext 要注入的 ApplicationContext
     */
    public ApplicationContextAwareProcessor(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof ApplicationContextAware) {
            ((ApplicationContextAware) bean).setApplicationContext(applicationContext);
        }
        return bean;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        return bean;
    }
}
