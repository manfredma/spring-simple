package org.springframework.beans.factory.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注在字段、方法参数或构造器参数上，用于注入配置值或表达式结果。
 *
 * <p>支持格式：
 * <ul>
 *   <li>字面量：{@code @Value("hello")}</li>
 *   <li>属性占位符：{@code @Value("${app.name}")}</li>
 *   <li>SpEL 表达式（需扩展支持）：{@code @Value("#{bean.property}")}</li>
 * </ul>
 */
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER,
        ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Value {

    /**
     * 实际的值表达式，如 {@code "${app.name}"} 或 {@code "defaultValue"}。
     */
    String value();
}
