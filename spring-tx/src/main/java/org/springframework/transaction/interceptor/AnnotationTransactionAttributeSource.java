package org.springframework.transaction.interceptor;

import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;

/**
 * 基于 {@link Transactional} 注解的 {@link TransactionAttributeSource} 实现。
 * <p>
 * 解析优先级：方法级别注解 &gt; 类级别注解。
 */
public class AnnotationTransactionAttributeSource implements TransactionAttributeSource {

    /**
     * 获取给定方法的事务属性。
     * <p>
     * 先查找方法上的 {@link Transactional} 注解，再查找目标类上的注解。
     *
     * @param method      目标方法
     * @param targetClass 目标类
     * @return 解析到的事务属性，若无 {@link Transactional} 注解则返回 null
     */
    @Override
    public TransactionAttribute getTransactionAttribute(Method method, Class<?> targetClass) {
        // 1. 优先查找方法级别注解（接口方法上的注解）
        Transactional methodAnnotation = method.getAnnotation(Transactional.class);
        if (methodAnnotation != null) {
            return parseTransactionAnnotation(methodAnnotation);
        }

        // 2. 查找目标类中对应方法的注解
        // 关键场景：JDK 代理时 method 是接口方法，@Transactional 在实现类方法上
        if (targetClass != null && !targetClass.isInterface()) {
            try {
                Method specificMethod = targetClass.getMethod(method.getName(), method.getParameterTypes());
                Transactional specificMethodAnnotation = specificMethod.getAnnotation(Transactional.class);
                if (specificMethodAnnotation != null) {
                    return parseTransactionAnnotation(specificMethodAnnotation);
                }
            } catch (NoSuchMethodException e) {
                // 目标类没有对应方法，忽略
            }
        }

        // 3. 查找目标类上的注解
        if (targetClass != null) {
            // 过滤掉 CGLIB 生成的代理类，找到真实用户类
            Class<?> userClass = getUserClass(targetClass);
            Transactional classAnnotation = userClass.getAnnotation(Transactional.class);
            if (classAnnotation != null) {
                return parseTransactionAnnotation(classAnnotation);
            }
        }

        // 4. 查找方法声明类上的注解（targetClass 为 null 时的回退）
        Transactional declaringClassAnnotation = method.getDeclaringClass().getAnnotation(Transactional.class);
        if (declaringClassAnnotation != null) {
            return parseTransactionAnnotation(declaringClassAnnotation);
        }

        return null;
    }

    /**
     * 获取用户实际类（排除 CGLIB 代理子类）。
     */
    private Class<?> getUserClass(Class<?> clazz) {
        if (clazz != null && clazz.getName().contains("$$")) {
            Class<?> superclass = clazz.getSuperclass();
            if (superclass != null && superclass != Object.class) {
                return superclass;
            }
        }
        return clazz;
    }

    /**
     * 将 {@link Transactional} 注解属性转换为 {@link RuleBasedTransactionAttribute}。
     *
     * @param ann 注解实例
     * @return 对应的事务属性
     */
    private RuleBasedTransactionAttribute parseTransactionAnnotation(Transactional ann) {
        RuleBasedTransactionAttribute attr = new RuleBasedTransactionAttribute();
        attr.setPropagationBehavior(ann.propagation());
        attr.setIsolationLevel(ann.isolation());
        attr.setTimeout(ann.timeout());
        attr.setReadOnly(ann.readOnly());
        attr.setRollbackFor(ann.rollbackFor());
        attr.setNoRollbackFor(ann.noRollbackFor());
        return attr;
    }
}
