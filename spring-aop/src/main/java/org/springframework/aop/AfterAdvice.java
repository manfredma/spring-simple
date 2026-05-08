package org.springframework.aop;

import org.aopalliance.aop.Advice;

/**
 * 后置通知（AfterAdvice）标记接口，继承 {@link Advice}。
 * 在目标方法执行之后执行的通知类型的超接口。
 */
public interface AfterAdvice extends Advice {
}
