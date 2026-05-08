package org.springframework.context.annotation;

import java.lang.annotation.*;

/**
 * 指定 Bean 的作用域。
 *
 * <p>常用值：{@code "singleton"}（默认）、{@code "prototype"}。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Scope {

    /**
     * 作用域名称，默认为单例。
     */
    String value() default "singleton";
}
