package org.springframework.context.annotation;

import java.lang.annotation.*;

/**
 * 在 {@link Configuration} 类的方法上声明，表示该方法返回一个由 Spring 容器管理的 Bean。
 *
 * <p>方法名即为默认 Bean 名称；可通过 {@link #value()} 覆盖。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Bean {

    /**
     * Bean 名称，默认为方法名。
     */
    String value() default "";

    /**
     * 初始化方法名。
     */
    String initMethod() default "";

    /**
     * 销毁方法名。
     */
    String destroyMethod() default "";
}
