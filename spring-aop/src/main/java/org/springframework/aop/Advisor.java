package org.springframework.aop;

import org.aopalliance.aop.Advice;

/**
 * 通知者（Advisor）接口，持有一个 {@link Advice} 实例。
 * Advisor 是 Spring AOP 的基础构建块，将通知（Advice）和切点（Pointcut）关联起来。
 */
public interface Advisor {

    /**
     * 返回此 Advisor 持有的通知。
     *
     * @return 通知实例（非 null）
     */
    Advice getAdvice();

    /**
     * 是否为每个被通知对象创建独立的通知实例。
     * 若返回 true，则每个目标对象使用独立的通知实例；
     * 若返回 false，则共享单例通知实例。
     *
     * @return 是否为每个实例创建独立通知
     */
    boolean isPerInstance();
}
