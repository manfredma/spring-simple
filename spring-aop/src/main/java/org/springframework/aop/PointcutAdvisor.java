package org.springframework.aop;

/**
 * 带切点的通知者（PointcutAdvisor）接口，将 {@link Pointcut} 和 {@link Advisor} 组合在一起。
 * 这是 Spring AOP 中最常用的 Advisor 类型。
 */
public interface PointcutAdvisor extends Advisor {

    /**
     * 返回驱动此 Advisor 的切点。
     *
     * @return 切点（非 null）
     */
    Pointcut getPointcut();
}
