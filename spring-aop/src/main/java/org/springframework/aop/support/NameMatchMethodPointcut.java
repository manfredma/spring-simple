package org.springframework.aop.support;

import org.springframework.aop.ClassFilter;
import org.springframework.aop.MethodMatcher;
import org.springframework.aop.Pointcut;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 方法名匹配切点（NameMatchMethodPointcut），通过方法名列表进行精确匹配。
 * 同时实现了 {@link Pointcut}、{@link MethodMatcher} 和 {@link ClassFilter}，
 * 以便作为单一对象使用。
 * <p>
 * 匹配规则：方法名与 mappedNames 列表中的任意一个完全相同则匹配。
 * 不支持通配符匹配，若需要模式匹配请使用 {@link AspectJExpressionPointcut}。
 */
public class NameMatchMethodPointcut implements Pointcut, MethodMatcher, ClassFilter {

    /** 需要匹配的方法名列表 */
    private List<String> mappedNames = new ArrayList<>();

    /**
     * 设置需要匹配的方法名列表（替换现有列表）。
     *
     * @param mappedNames 方法名列表
     */
    public void setMappedNames(List<String> mappedNames) {
        this.mappedNames = mappedNames != null ? new ArrayList<>(mappedNames) : new ArrayList<>();
    }

    /**
     * 设置需要匹配的方法名（可变参数形式，替换现有列表）。
     *
     * @param mappedNames 方法名数组
     */
    public void setMappedNames(String... mappedNames) {
        this.mappedNames = new ArrayList<>(Arrays.asList(mappedNames));
    }

    /**
     * 添加单个方法名到匹配列表。
     *
     * @param name 方法名
     * @return 当前对象（支持链式调用）
     */
    public NameMatchMethodPointcut addMethodName(String name) {
        this.mappedNames.add(name);
        return this;
    }

    /**
     * 获取当前匹配的方法名列表（只读副本）。
     *
     * @return 方法名列表
     */
    public List<String> getMappedNames() {
        return new ArrayList<>(mappedNames);
    }

    // ---- Pointcut 实现 ----

    @Override
    public ClassFilter getClassFilter() {
        return this;
    }

    @Override
    public MethodMatcher getMethodMatcher() {
        return this;
    }

    // ---- ClassFilter 实现 ----

    /**
     * 始终匹配所有类（方法名匹配不限制类）。
     *
     * @param clazz 候选目标类
     * @return 始终返回 true
     */
    @Override
    public boolean matches(Class<?> clazz) {
        return true;
    }

    // ---- MethodMatcher 实现 ----

    /**
     * 静态匹配：若方法名在 mappedNames 列表中则匹配。
     *
     * @param method      候选方法
     * @param targetClass 目标类
     * @return 方法名是否在匹配列表中
     */
    @Override
    public boolean matches(Method method, Class<?> targetClass) {
        return mappedNames.contains(method.getName());
    }

    /**
     * 不需要运行时动态匹配，始终返回 false。
     *
     * @return false
     */
    @Override
    public boolean isRuntime() {
        return false;
    }

    /**
     * 运行时匹配（isRuntime() 返回 false，此方法不会被调用）。
     *
     * @param method      被调用的方法
     * @param targetClass 目标类
     * @param args        方法参数
     * @return 始终返回 false（此方法不应被调用）
     */
    @Override
    public boolean matches(Method method, Class<?> targetClass, Object... args) {
        return false;
    }

    @Override
    public String toString() {
        return "NameMatchMethodPointcut{mappedNames=" + mappedNames + '}';
    }
}
