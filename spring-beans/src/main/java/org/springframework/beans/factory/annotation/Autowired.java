package org.springframework.beans.factory.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注在字段、构造器或方法上，表示该依赖由 IoC 容器自动注入。
 *
 * <p>默认 {@code required = true}，若找不到匹配 Bean 则抛出异常；
 * 设置 {@code required = false} 时，找不到 Bean 则跳过注入。
 */
@Target({ElementType.FIELD, ElementType.CONSTRUCTOR, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Autowired {

    /**
     * 是否必须注入。默认 true，找不到 Bean 时抛出异常。
     */
    boolean required() default true;
}
