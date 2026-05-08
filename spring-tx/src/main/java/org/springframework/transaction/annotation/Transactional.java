package org.springframework.transaction.annotation;

import org.springframework.transaction.TransactionDefinition;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 声明式事务注解。可标注在类或方法上，由 AOP 代理拦截并自动管理事务。
 * <p>
 * 标注在类上时，该类的所有公共方法都将应用事务；
 * 标注在方法上时，方法级别的配置优先于类级别。
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
public @interface Transactional {

    /**
     * 事务传播行为，默认为 {@link TransactionDefinition#PROPAGATION_REQUIRED}。
     */
    int propagation() default TransactionDefinition.PROPAGATION_REQUIRED;

    /**
     * 事务隔离级别，默认为 {@link TransactionDefinition#ISOLATION_DEFAULT}。
     */
    int isolation() default TransactionDefinition.ISOLATION_DEFAULT;

    /**
     * 事务超时时间（秒），默认为 {@link TransactionDefinition#TIMEOUT_DEFAULT}。
     */
    int timeout() default TransactionDefinition.TIMEOUT_DEFAULT;

    /**
     * 是否为只读事务，默认为 false。
     */
    boolean readOnly() default false;

    /**
     * 指定哪些异常类型触发回滚，默认为空（遵循 rollbackOn 默认规则：RuntimeException 和 Error）。
     */
    Class<? extends Throwable>[] rollbackFor() default {};

    /**
     * 指定哪些异常类型不触发回滚，默认为空。
     */
    Class<? extends Throwable>[] noRollbackFor() default {};
}
