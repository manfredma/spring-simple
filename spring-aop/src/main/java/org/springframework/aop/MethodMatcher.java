package org.springframework.aop;

import java.lang.reflect.Method;

/**
 * 方法匹配器接口，用于判断切点是否匹配给定的方法。
 * <p>
 * 方法匹配分为静态匹配和动态匹配两种：
 * <ul>
 *   <li>静态匹配（isRuntime() 返回 false）：只根据方法签名和目标类进行匹配，不考虑运行时参数。</li>
 *   <li>动态匹配（isRuntime() 返回 true）：在静态匹配通过后，还会根据运行时参数再次匹配。</li>
 * </ul>
 */
public interface MethodMatcher {

    /**
     * 静态匹配：判断给定方法是否匹配此切点（不考虑运行时参数）。
     *
     * @param method      候选方法
     * @param targetClass 目标类（可能为 null，此时应使用方法的声明类）
     * @return 方法是否匹配
     */
    boolean matches(Method method, Class<?> targetClass);

    /**
     * 是否需要在运行时动态匹配（即考虑实际调用参数）。
     * 若返回 false，则只进行静态匹配；若返回 true，则在静态匹配通过后还需调用三参数的 matches 方法。
     *
     * @return 是否需要运行时匹配
     */
    boolean isRuntime();

    /**
     * 动态匹配：在静态匹配通过且 isRuntime() 返回 true 时，根据运行时参数进行匹配。
     *
     * @param method      被调用的方法
     * @param targetClass 目标类
     * @param args        方法调用时的实际参数
     * @return 方法是否在此次调用中匹配
     */
    boolean matches(Method method, Class<?> targetClass, Object... args);

    /**
     * 始终匹配的 MethodMatcher 单例，匹配任何方法。
     */
    MethodMatcher TRUE = new MethodMatcher() {
        @Override
        public boolean matches(Method method, Class<?> targetClass) {
            return true;
        }

        @Override
        public boolean isRuntime() {
            return false;
        }

        @Override
        public boolean matches(Method method, Class<?> targetClass, Object... args) {
            return true;
        }
    };
}
