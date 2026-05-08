package org.springframework.transaction.interceptor;

import org.aopalliance.aop.Advice;
import org.springframework.aop.ClassFilter;
import org.springframework.aop.MethodMatcher;
import org.springframework.aop.Pointcut;
import org.springframework.aop.PointcutAdvisor;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;

/**
 * {@link PointcutAdvisor} 实现，将 {@link TransactionInterceptor} 与基于
 * {@link Transactional} 注解的切点绑定在一起。
 * <p>
 * 切点匹配规则：
 * <ul>
 *   <li>ClassFilter：类本身或其方法上存在 {@link Transactional} 注解</li>
 *   <li>MethodMatcher：方法本身或其所在类上存在 {@link Transactional} 注解</li>
 * </ul>
 */
public class BeanFactoryTransactionAttributeSourceAdvisor implements PointcutAdvisor {

    private final AnnotationTransactionAttributeSource transactionAttributeSource;
    private final TransactionInterceptor transactionInterceptor;

    /** 内部切点实现，基于 @Transactional 注解匹配类和方法。 */
    private final Pointcut pointcut = new TransactionAttributeSourcePointcut();

    /**
     * 构造 Advisor，持有注解属性来源和事务拦截器。
     *
     * @param transactionAttributeSource 注解事务属性来源
     * @param transactionInterceptor     事务方法拦截器
     */
    public BeanFactoryTransactionAttributeSourceAdvisor(
            AnnotationTransactionAttributeSource transactionAttributeSource,
            TransactionInterceptor transactionInterceptor) {
        this.transactionAttributeSource = transactionAttributeSource;
        this.transactionInterceptor = transactionInterceptor;
    }

    @Override
    public Pointcut getPointcut() {
        return pointcut;
    }

    @Override
    public Advice getAdvice() {
        return transactionInterceptor;
    }

    @Override
    public boolean isPerInstance() {
        return true;
    }

    public AnnotationTransactionAttributeSource getTransactionAttributeSource() {
        return transactionAttributeSource;
    }

    // -------------------------------------------------------------------------
    // 内部切点实现
    // -------------------------------------------------------------------------

    /**
     * 基于 {@link Transactional} 注解的切点，同时实现 {@link ClassFilter} 和 {@link MethodMatcher}。
     */
    private class TransactionAttributeSourcePointcut implements Pointcut, ClassFilter, MethodMatcher {

        @Override
        public ClassFilter getClassFilter() {
            return this;
        }

        @Override
        public MethodMatcher getMethodMatcher() {
            return this;
        }

        // ---- ClassFilter ----

        /**
         * 若类本身或其任意方法上有 {@link Transactional} 注解，则匹配该类。
         */
        @Override
        public boolean matches(Class<?> clazz) {
            // 类级别注解
            if (clazz.isAnnotationPresent(Transactional.class)) {
                return true;
            }
            // 方法级别注解
            for (Method method : clazz.getMethods()) {
                if (method.isAnnotationPresent(Transactional.class)) {
                    return true;
                }
            }
            return false;
        }

        // ---- MethodMatcher ----

        /**
         * 若方法或其所在类上有 {@link Transactional} 注解，则匹配该方法。
         */
        @Override
        public boolean matches(Method method, Class<?> targetClass) {
            // 方法级别注解
            if (method.isAnnotationPresent(Transactional.class)) {
                return true;
            }
            // 目标类级别注解
            if (targetClass != null && targetClass.isAnnotationPresent(Transactional.class)) {
                return true;
            }
            // 方法声明类级别注解（接口实现场景）
            return method.getDeclaringClass().isAnnotationPresent(Transactional.class);
        }

        @Override
        public boolean isRuntime() {
            return false;
        }

        @Override
        public boolean matches(Method method, Class<?> targetClass, Object... args) {
            return false;
        }
    }
}
