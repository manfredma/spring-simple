package org.springframework.context.support;

import org.springframework.beans.factory.support.BeanDefinition;
import org.springframework.context.annotation.Component;

import java.io.File;
import java.net.JarURLConnection;
import java.net.URL;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * 扫描 classpath 上指定包路径下的候选组件（带有 {@link Component} 注解或其元注解的类）。
 *
 * <p>支持两种扫描模式：
 * <ul>
 *   <li>文件系统目录扫描（开发/测试环境）；</li>
 *   <li>JAR 文件扫描（生产打包环境）。</li>
 * </ul>
 */
public class ClassPathScanningCandidateComponentProvider {

    /**
     * 扫描指定包路径，返回所有候选 {@link BeanDefinition} 集合。
     *
     * @param basePackage 要扫描的基础包名（如 {@code "com.example.service"}）
     * @return 候选组件的 BeanDefinition 集合
     */
    public Set<BeanDefinition> findCandidateComponents(String basePackage) {
        Set<BeanDefinition> candidates = new LinkedHashSet<>();
        String packagePath = basePackage.replace('.', '/');

        try {
            ClassLoader classLoader = getClassLoader();
            Enumeration<URL> resources = classLoader.getResources(packagePath);

            while (resources.hasMoreElements()) {
                URL resource = resources.nextElement();
                String protocol = resource.getProtocol();

                if ("file".equals(protocol)) {
                    // 文件系统目录扫描
                    File directory = new File(resource.getFile());
                    scanDirectory(directory, basePackage, classLoader, candidates);
                } else if ("jar".equals(protocol)) {
                    // JAR 文件扫描
                    scanJar(resource, packagePath, classLoader, candidates);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to scan package '" + basePackage + "': " + e.getMessage(), e);
        }

        return candidates;
    }

    /**
     * 递归扫描文件系统目录中的 .class 文件。
     */
    private void scanDirectory(File directory, String packageName,
                               ClassLoader classLoader, Set<BeanDefinition> candidates) {
        if (!directory.exists() || !directory.isDirectory()) {
            return;
        }

        File[] files = directory.listFiles();
        if (files == null) {
            return;
        }

        for (File file : files) {
            if (file.isDirectory()) {
                // 递归扫描子包
                String subPackage = packageName + "." + file.getName();
                scanDirectory(file, subPackage, classLoader, candidates);
            } else if (file.getName().endsWith(".class")) {
                // 去掉 .class 后缀，构造全限定类名
                String className = packageName + "." + file.getName().replace(".class", "");
                processClass(className, classLoader, candidates);
            }
        }
    }

    /**
     * 扫描 JAR 文件中的 .class 文件。
     */
    private void scanJar(URL resource, String packagePath,
                         ClassLoader classLoader, Set<BeanDefinition> candidates) throws Exception {
        JarURLConnection jarConnection = (JarURLConnection) resource.openConnection();
        try (JarFile jarFile = jarConnection.getJarFile()) {
            Enumeration<JarEntry> entries = jarFile.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String entryName = entry.getName();

                // 只处理指定包路径下的 .class 文件（非内部类）
                if (entryName.startsWith(packagePath)
                        && entryName.endsWith(".class")
                        && !entry.isDirectory()) {
                    // 将路径转换为类名：com/example/Foo.class -> com.example.Foo
                    String className = entryName.replace('/', '.').replace(".class", "");
                    processClass(className, classLoader, candidates);
                }
            }
        }
    }

    /**
     * 加载类并检查是否是候选组件，若是则创建 BeanDefinition 并加入结果集。
     */
    private void processClass(String className, ClassLoader classLoader,
                               Set<BeanDefinition> candidates) {
        try {
            Class<?> clazz = classLoader.loadClass(className);
            if (isCandidateComponent(clazz)) {
                candidates.add(new BeanDefinition(clazz));
            }
        } catch (ClassNotFoundException | LinkageError e) {
            // 忽略无法加载的类（如依赖缺失、版本不兼容）
        }
    }

    /**
     * 判断给定类是否是候选组件。
     *
     * <p>判断条件：
     * <ul>
     *   <li>类上直接标注了 {@link Component} 注解；或</li>
     *   <li>类上标注了以 {@link Component} 为元注解的注解（如 @Service、@Repository 等）。</li>
     * </ul>
     * 同时排除接口和抽象类。
     *
     * @param clazz 要检查的类
     * @return 若是候选组件则返回 {@code true}
     */
    protected boolean isCandidateComponent(Class<?> clazz) {
        // 排除接口和抽象类
        if (clazz.isInterface() || java.lang.reflect.Modifier.isAbstract(clazz.getModifiers())) {
            return false;
        }
        return hasComponentAnnotation(clazz);
    }

    /**
     * 检查类上是否有 {@link Component} 注解（含元注解）。
     *
     * @param clazz 要检查的类
     * @return 若存在 @Component 或其元注解则返回 {@code true}
     */
    protected boolean hasComponentAnnotation(Class<?> clazz) {
        // 直接检查类上的所有注解（含元注解）
        return isAnnotationPresent(clazz, Component.class);
    }

    /**
     * 递归检查注解上是否存在指定的元注解。
     *
     * <p>例如 @Service 本身标注了 @Component，因此检查 @Service 时会返回 true。
     *
     * @param clazz          要检查的类
     * @param annotationType 目标注解类型
     * @return 若存在则返回 {@code true}
     */
    private boolean isAnnotationPresent(Class<?> clazz,
                                        Class<? extends java.lang.annotation.Annotation> annotationType) {
        // 直接检查类上的注解
        if (clazz.isAnnotationPresent(annotationType)) {
            return true;
        }

        // 递归检查类上每个注解的元注解
        for (java.lang.annotation.Annotation annotation : clazz.getAnnotations()) {
            Class<? extends java.lang.annotation.Annotation> annType = annotation.annotationType();
            // 跳过 java.lang.annotation 包中的基础注解，防止无限递归
            if (annType.getName().startsWith("java.lang.annotation")) {
                continue;
            }
            if (isAnnotationPresentOnAnnotation(annType, annotationType,
                    new LinkedHashSet<>())) {
                return true;
            }
        }

        return false;
    }

    /**
     * 递归检查注解类型上是否标注了目标注解（防止循环引用）。
     */
    private boolean isAnnotationPresentOnAnnotation(
            Class<? extends java.lang.annotation.Annotation> annotationType,
            Class<? extends java.lang.annotation.Annotation> targetType,
            Set<Class<? extends java.lang.annotation.Annotation>> visited) {

        if (visited.contains(annotationType)) {
            return false;
        }
        visited.add(annotationType);

        if (annotationType.isAnnotationPresent(targetType)) {
            return true;
        }

        for (java.lang.annotation.Annotation meta : annotationType.getAnnotations()) {
            Class<? extends java.lang.annotation.Annotation> metaType = meta.annotationType();
            if (metaType.getName().startsWith("java.lang.annotation")) {
                continue;
            }
            if (isAnnotationPresentOnAnnotation(metaType, targetType, visited)) {
                return true;
            }
        }

        return false;
    }

    /**
     * 获取用于加载类的 ClassLoader。
     *
     * <p>优先使用当前线程的上下文 ClassLoader，回退到本类的 ClassLoader。
     */
    protected ClassLoader getClassLoader() {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = ClassPathScanningCandidateComponentProvider.class.getClassLoader();
        }
        return cl;
    }
}
