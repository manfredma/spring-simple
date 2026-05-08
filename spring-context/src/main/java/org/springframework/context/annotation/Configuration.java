package org.springframework.context.annotation;

import java.lang.annotation.*;

/**
 * 将类标记为配置类，等同于 XML 中的 {@code <beans>} 元素。
 *
 * <p>配置类中可以声明 {@link Bean} 方法，每个方法返回一个 Bean 实例。
 * 本注解以 {@link Component} 为元注解，因此配置类本身也会被组件扫描注册。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Component
public @interface Configuration {

    /**
     * Bean 名称，默认为类短名（首字母小写）。
     */
    String value() default "";
}
