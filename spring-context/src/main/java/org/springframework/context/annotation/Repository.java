package org.springframework.context.annotation;

import java.lang.annotation.*;

/**
 * 将类标记为数据访问层组件，语义上等同于 {@link Component}。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Component
public @interface Repository {

    /**
     * Bean 名称，默认为类短名（首字母小写）。
     */
    String value() default "";
}
