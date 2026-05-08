package org.springframework.aop;

import org.aopalliance.aop.Advice;

/**
 * 前置通知（BeforeAdvice）标记接口，继承 {@link Advice}。
 * 在目标方法执行之前执行的通知类型的超接口。
 */
public interface BeforeAdvice extends Advice {
}
