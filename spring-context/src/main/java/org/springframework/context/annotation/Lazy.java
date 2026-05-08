package org.springframework.context.annotation;

import java.lang.annotation.*;

/**
 * 指定 Bean 是否延迟初始化。
 *
 * <p>标注了此注解的单例 Bean 不会在容器刷新时提前实例化，
 * 而是在第一次被请求时才创建。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Lazy {

    /**
     * 是否延迟初始化，默认为 {@code true}。
     */
    boolean value() default true;
}
