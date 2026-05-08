package org.springframework.context.support;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.support.BeanDefinition;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.annotation.ComponentScan;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 基于注解配置的 {@link org.springframework.context.ApplicationContext} 实现。
 *
 * <p>接受带有 {@link ComponentScan} 注解的配置类，或直接指定要扫描的包路径。
 * 构造器会自动调用 {@link #refresh()} 完成容器初始化。
 *
 * <p>典型用法：
 * <pre>{@code
 * @Configuration
 * @ComponentScan("com.example")
 * public class AppConfig {}
 *
 * ApplicationContext ctx = new AnnotationConfigApplicationContext(AppConfig.class);
 * MyService service = ctx.getBean(MyService.class);
 * }</pre>
 */
public class AnnotationConfigApplicationContext extends AbstractApplicationContext {

    /** 带有 @Configuration 或 @Component 的注解类 */
    private final Class<?>[] annotatedClasses;

    /** 直接指定的扫描包路径 */
    private final String[] basePackages;

    /**
     * 以注解配置类为参数创建上下文，并立即刷新。
     *
     * @param annotatedClasses 一个或多个配置类（通常标注了 {@link org.springframework.context.annotation.Configuration}）
     */
    public AnnotationConfigApplicationContext(Class<?>... annotatedClasses) {
        this.annotatedClasses = annotatedClasses;
        this.basePackages = new String[0];
        refresh();
    }

    /**
     * 以包路径为参数创建上下文，并立即刷新。
     *
     * @param basePackages 要扫描的基础包路径数组
     */
    public AnnotationConfigApplicationContext(String... basePackages) {
        this.annotatedClasses = new Class<?>[0];
        this.basePackages = basePackages;
        refresh();
    }

    /**
     * 加载 BeanDefinition：
     * <ol>
     *   <li>扫描 {@link #annotatedClasses} 上的 {@link ComponentScan} 注解，获取包路径并扫描；</li>
     *   <li>若 {@link #annotatedClasses} 本身带有 {@link org.springframework.context.annotation.Component}
     *       或 {@link org.springframework.context.annotation.Configuration}，则直接注册；</li>
     *   <li>扫描直接指定的 {@link #basePackages}。</li>
     * </ol>
     */
    @Override
    protected void loadBeanDefinitions(DefaultListableBeanFactory beanFactory) throws BeansException {
        ClassPathBeanDefinitionScanner scanner = new ClassPathBeanDefinitionScanner(beanFactory);

        // 收集所有需要扫描的包路径
        Set<String> packagesToScan = new LinkedHashSet<>(Arrays.asList(basePackages));

        // 处理注解配置类
        for (Class<?> annotatedClass : annotatedClasses) {
            // 1. 从 @ComponentScan 注解获取扫描包路径
            ComponentScan componentScan = annotatedClass.getAnnotation(ComponentScan.class);
            if (componentScan != null) {
                // 优先取 basePackages，其次取 value
                String[] scanPackages = componentScan.basePackages();
                if (scanPackages.length == 0) {
                    scanPackages = componentScan.value();
                }
                if (scanPackages.length > 0) {
                    packagesToScan.addAll(Arrays.asList(scanPackages));
                } else {
                    // 未指定包路径时，扫描配置类所在包
                    String pkg = annotatedClass.getPackage() != null
                            ? annotatedClass.getPackage().getName()
                            : "";
                    if (!pkg.isEmpty()) {
                        packagesToScan.add(pkg);
                    }
                }
            }

            // 2. 将配置类本身注册为 Bean（若有 @Component/@Configuration）
            if (isComponentClass(annotatedClass)) {
                String beanName = scanner.resolveBeanName(annotatedClass);
                if (!beanFactory.containsBeanDefinition(beanName)) {
                    BeanDefinition bd = new BeanDefinition(annotatedClass);
                    beanFactory.registerBeanDefinition(beanName, bd);
                }
            }
        }

        // 执行包扫描
        if (!packagesToScan.isEmpty()) {
            scanner.scan(packagesToScan.toArray(new String[0]));
        }
    }

    /**
     * 判断类是否是组件类（带有 @Component 或其元注解）。
     */
    private boolean isComponentClass(Class<?> clazz) {
        return new ClassPathScanningCandidateComponentProvider().isCandidateComponent(clazz)
                // 配置类通常是具体类，但也可能是抽象的（此处放宽限制仅检查注解）
                || hasComponentAnnotationDirect(clazz);
    }

    /**
     * 直接检查类上是否有 @Component 相关注解（不排除抽象类）。
     */
    private boolean hasComponentAnnotationDirect(Class<?> clazz) {
        for (java.lang.annotation.Annotation annotation : clazz.getAnnotations()) {
            if (annotation.annotationType().isAnnotationPresent(
                    org.springframework.context.annotation.Component.class)) {
                return true;
            }
            if (annotation.annotationType().equals(
                    org.springframework.context.annotation.Component.class)) {
                return true;
            }
        }
        return clazz.isAnnotationPresent(org.springframework.context.annotation.Component.class);
    }
}
