package org.springframework.aop;

/**
 * 类过滤器接口，用于判断切点是否适用于给定的目标类。
 */
public interface ClassFilter {

    /**
     * 判断通知是否应该应用于给定的接口或目标类。
     *
     * @param clazz 候选目标类
     * @return 通知是否应该应用于给定的目标类
     */
    boolean matches(Class<?> clazz);

    /**
     * 始终匹配的 ClassFilter 单例，匹配任何类。
     */
    ClassFilter TRUE = clazz -> true;
}
