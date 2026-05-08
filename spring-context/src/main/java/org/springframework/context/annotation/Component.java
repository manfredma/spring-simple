package org.springframework.context.annotation;

import java.lang.annotation.*;

/**
 * 将类标记为 Spring 组件，由组件扫描自动检测并注册为 Bean。
 *
 * <p>这是所有构造型注解（@Service、@Repository、@Controller）的元注解。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Component {

    /**
     * Bean 名称，默认为类短名（首字母小写）。
     */
    String value() default "";
}
