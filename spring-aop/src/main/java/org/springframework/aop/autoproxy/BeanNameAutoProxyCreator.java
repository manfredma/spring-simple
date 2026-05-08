package org.springframework.aop.autoproxy;

import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.beans.BeansException;

import java.util.ArrayList;
import java.util.List;

/**
 * 按 Bean 名称匹配的自动代理创建器（BeanNameAutoProxyCreator），继承 {@link AbstractAutoProxyCreator}。
 * <p>
 * 通过配置 {@link #beanNames}（需要被代理的 Bean 名称列表）和
 * {@link #interceptorNames}（拦截器 Bean 名称列表）来声明式地创建代理。
 * <p>
 * 示例配置：
 * <pre>
 *     BeanNameAutoProxyCreator creator = new BeanNameAutoProxyCreator();
 *     creator.setBeanNames(Arrays.asList("userService", "orderService"));
 *     creator.setInterceptorNames(Arrays.asList("loggingInterceptor", "securityInterceptor"));
 * </pre>
 */
public class BeanNameAutoProxyCreator extends AbstractAutoProxyCreator {

    /** 需要被代理的 Bean 名称列表（精确匹配） */
    private List<String> beanNames = new ArrayList<>();

    /** 拦截器的 Bean 名称列表，这些 Bean 必须实现 {@link MethodInterceptor} */
    private List<String> interceptorNames = new ArrayList<>();

    /**
     * 获取需要被代理的 Bean 名称列表。
     *
     * @return Bean 名称列表
     */
    public List<String> getBeanNames() {
        return beanNames;
    }

    /**
     * 设置需要被代理的 Bean 名称列表。
     *
     * @param beanNames Bean 名称列表（精确匹配）
     */
    public void setBeanNames(List<String> beanNames) {
        this.beanNames = beanNames != null ? new ArrayList<>(beanNames) : new ArrayList<>();
    }

    /**
     * 获取拦截器 Bean 名称列表。
     *
     * @return 拦截器 Bean 名称列表
     */
    public List<String> getInterceptorNames() {
        return interceptorNames;
    }

    /**
     * 设置拦截器 Bean 名称列表。
     * 这些 Bean 必须实现 {@link MethodInterceptor}，将从 BeanFactory 中按名称查找。
     *
     * @param interceptorNames 拦截器 Bean 名称列表
     */
    public void setInterceptorNames(List<String> interceptorNames) {
        this.interceptorNames = interceptorNames != null ? new ArrayList<>(interceptorNames) : new ArrayList<>();
    }

    /**
     * 判断给定 Bean 是否需要被代理，并返回匹配的拦截器数组。
     * <p>
     * 判断逻辑：若 beanName 在 {@link #beanNames} 列表中，则从 BeanFactory 中
     * 查找 {@link #interceptorNames} 对应的拦截器 Bean 并返回；否则返回 null。
     *
     * @param beanClass Bean 的类型
     * @param beanName  Bean 名称
     * @return 适用的 MethodInterceptor 数组，若无需代理则返回 null
     */
    @Override
    protected Object[] getAdvicesAndAdvisorsForBean(Class<?> beanClass, String beanName) {
        if (!isMatch(beanName)) {
            return null;
        }

        if (interceptorNames.isEmpty() || beanFactory == null) {
            return new Object[0];
        }

        List<Object> interceptors = new ArrayList<>();
        for (String interceptorName : interceptorNames) {
            try {
                Object interceptor = beanFactory.getBean(interceptorName);
                interceptors.add(interceptor);
            } catch (BeansException e) {
                throw new IllegalArgumentException(
                        "Cannot find interceptor bean '" + interceptorName + "' in BeanFactory", e);
            }
        }
        return interceptors.toArray();
    }

    /**
     * 判断给定 Bean 名称是否匹配 {@link #beanNames} 列表。
     *
     * @param beanName Bean 名称
     * @return 若匹配则返回 true
     */
    private boolean isMatch(String beanName) {
        if (beanName == null) {
            return false;
        }
        return beanNames.contains(beanName);
    }
}
