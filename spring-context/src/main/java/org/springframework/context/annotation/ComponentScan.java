package org.springframework.context.annotation;

import java.lang.annotation.*;

/**
 * 配置组件扫描的基础包路径。
 *
 * <p>标注在 {@link Configuration} 类上，Spring 将递归扫描指定包下所有带有
 * {@link Component}（及其元注解）的类并注册为 Bean。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ComponentScan {

    /**
     * 要扫描的基础包路径数组，默认为空（扫描当前注解所在包）。
     */
    String[] basePackages() default {};

    /**
     * 与 {@link #basePackages()} 等价的别名。
     */
    String[] value() default {};
}
