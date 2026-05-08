package org.springframework.context.support;

import org.springframework.beans.factory.support.BeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.context.annotation.Component;
import org.springframework.context.annotation.Controller;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Repository;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.Service;

import java.lang.annotation.Annotation;
import java.util.Set;

/**
 * 扫描 classpath 并将候选组件注册到 {@link BeanDefinitionRegistry} 的扫描器。
 *
 * <p>继承自 {@link ClassPathScanningCandidateComponentProvider}，在扫描到候选类后：
 * <ol>
 *   <li>解析 Bean 名称（优先取注解 value，默认类短名首字母小写）；</li>
 *   <li>处理 {@link Scope} 注解，设置作用域；</li>
 *   <li>处理 {@link Lazy} 注解，设置懒加载；</li>
 *   <li>将 BeanDefinition 注册到 Registry。</li>
 * </ol>
 */
public class ClassPathBeanDefinitionScanner extends ClassPathScanningCandidateComponentProvider {

    private final BeanDefinitionRegistry registry;

    /**
     * 创建扫描器。
     *
     * @param registry BeanDefinition 注册中心
     */
    public ClassPathBeanDefinitionScanner(BeanDefinitionRegistry registry) {
        this.registry = registry;
    }

    /**
     * 扫描指定包路径并注册所有候选组件。
     *
     * @param basePackages 要扫描的基础包路径数组
     */
    public void scan(String... basePackages) {
        for (String basePackage : basePackages) {
            doScan(basePackage);
        }
    }

    /**
     * 扫描单个包路径，注册所有候选组件。
     *
     * @param basePackage 要扫描的基础包路径
     */
    protected void doScan(String basePackage) {
        Set<BeanDefinition> candidates = findCandidateComponents(basePackage);

        for (BeanDefinition candidate : candidates) {
            // 处理 @Scope 注解
            applyScopeMetadata(candidate);

            // 处理 @Lazy 注解
            applyLazyMetadata(candidate);

            // 解析 Bean 名称
            String beanName = resolveBeanName(candidate.getBeanClass());

            // 注册到容器
            if (!registry.containsBeanDefinition(beanName)) {
                registry.registerBeanDefinition(beanName, candidate);
            }
        }
    }

    /**
     * 处理 {@link Scope} 注解，将作用域信息写入 BeanDefinition。
     */
    private void applyScopeMetadata(BeanDefinition bd) {
        Class<?> beanClass = bd.getBeanClass();
        Scope scopeAnnotation = beanClass.getAnnotation(Scope.class);
        if (scopeAnnotation != null) {
            bd.setScope(scopeAnnotation.value());
        }
        // 未标注 @Scope 时保持默认值 "singleton"
    }

    /**
     * 处理 {@link Lazy} 注解，将懒加载标志写入 BeanDefinition。
     */
    private void applyLazyMetadata(BeanDefinition bd) {
        Class<?> beanClass = bd.getBeanClass();
        Lazy lazyAnnotation = beanClass.getAnnotation(Lazy.class);
        if (lazyAnnotation != null) {
            bd.setLazyInit(lazyAnnotation.value());
        }
    }

    /**
     * 解析 Bean 名称。
     *
     * <p>优先级：
     * <ol>
     *   <li>{@link Component#value()}（若非空）；</li>
     *   <li>{@link Service#value()}（若非空）；</li>
     *   <li>{@link Repository#value()}（若非空）；</li>
     *   <li>{@link Controller#value()}（若非空）；</li>
     *   <li>默认：类短名首字母小写（如 {@code UserService} → {@code userService}）。</li>
     * </ol>
     *
     * @param beanClass 候选类
     * @return Bean 名称
     */
    protected String resolveBeanName(Class<?> beanClass) {
        // 检查 @Component value
        Component component = beanClass.getAnnotation(Component.class);
        if (component != null && !component.value().isEmpty()) {
            return component.value();
        }

        // 检查 @Service value
        Service service = beanClass.getAnnotation(Service.class);
        if (service != null && !service.value().isEmpty()) {
            return service.value();
        }

        // 检查 @Repository value
        Repository repository = beanClass.getAnnotation(Repository.class);
        if (repository != null && !repository.value().isEmpty()) {
            return repository.value();
        }

        // 检查 @Controller value
        Controller controller = beanClass.getAnnotation(Controller.class);
        if (controller != null && !controller.value().isEmpty()) {
            return controller.value();
        }

        // 默认：类短名首字母小写
        return buildDefaultBeanName(beanClass);
    }

    /**
     * 将类短名（simple name）首字母小写作为默认 Bean 名称。
     *
     * <p>例如：{@code UserService} → {@code userService}，
     * {@code URL} → {@code URL}（若前两个字母均大写则不转换）。
     */
    protected String buildDefaultBeanName(Class<?> beanClass) {
        String shortName = beanClass.getSimpleName();
        if (shortName.isEmpty()) {
            return shortName;
        }
        // 若前两个字母均为大写（如 URLParser），保持原样
        if (shortName.length() > 1
                && Character.isUpperCase(shortName.charAt(0))
                && Character.isUpperCase(shortName.charAt(1))) {
            return shortName;
        }
        return Character.toLowerCase(shortName.charAt(0)) + shortName.substring(1);
    }
}
