package org.springframework.aop.support;

import org.aopalliance.aop.Advice;
import org.springframework.aop.Pointcut;
import org.springframework.aop.PointcutAdvisor;

/**
 * 默认切点通知者（DefaultPointcutAdvisor），是最通用的 {@link PointcutAdvisor} 实现。
 * 持有一个 {@link Pointcut} 和一个 {@link Advice}，将二者关联起来。
 */
public class DefaultPointcutAdvisor implements PointcutAdvisor {

    /** 切点，用于描述哪些类的哪些方法需要被通知 */
    private Pointcut pointcut;

    /** 通知，定义在切点匹配时执行的逻辑 */
    private Advice advice;

    /**
     * 无参构造，允许后续通过 setter 设置切点和通知。
     */
    public DefaultPointcutAdvisor() {
    }

    /**
     * 使用指定切点和通知构造 DefaultPointcutAdvisor。
     *
     * @param pointcut 切点（非 null）
     * @param advice   通知（非 null）
     */
    public DefaultPointcutAdvisor(Pointcut pointcut, Advice advice) {
        this.pointcut = pointcut;
        this.advice = advice;
    }

    /**
     * 使用 TRUE 切点（匹配所有方法）和指定通知构造 DefaultPointcutAdvisor。
     *
     * @param advice 通知（非 null）
     */
    public DefaultPointcutAdvisor(Advice advice) {
        this.pointcut = Pointcut.TRUE;
        this.advice = advice;
    }

    @Override
    public Pointcut getPointcut() {
        return this.pointcut;
    }

    /**
     * 设置切点。
     *
     * @param pointcut 切点
     */
    public void setPointcut(Pointcut pointcut) {
        this.pointcut = pointcut;
    }

    @Override
    public Advice getAdvice() {
        return this.advice;
    }

    /**
     * 设置通知。
     *
     * @param advice 通知
     */
    public void setAdvice(Advice advice) {
        this.advice = advice;
    }

    @Override
    public boolean isPerInstance() {
        return true;
    }

    @Override
    public String toString() {
        return "DefaultPointcutAdvisor{" +
                "pointcut=" + pointcut +
                ", advice=" + advice +
                '}';
    }
}
