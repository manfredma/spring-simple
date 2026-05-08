package org.springframework.aop;

/**
 * 切点（Pointcut）接口，由 {@link ClassFilter} 和 {@link MethodMatcher} 组成，
 * 用于描述哪些类的哪些方法需要被拦截。
 */
public interface Pointcut {

    /**
     * 返回此切点的类过滤器。
     *
     * @return 类过滤器（非 null）
     */
    ClassFilter getClassFilter();

    /**
     * 返回此切点的方法匹配器。
     *
     * @return 方法匹配器（非 null）
     */
    MethodMatcher getMethodMatcher();

    /**
     * 始终匹配的 Pointcut 单例，匹配任何类和方法。
     */
    Pointcut TRUE = new Pointcut() {
        @Override
        public ClassFilter getClassFilter() {
            return ClassFilter.TRUE;
        }

        @Override
        public MethodMatcher getMethodMatcher() {
            return MethodMatcher.TRUE;
        }
    };
}
