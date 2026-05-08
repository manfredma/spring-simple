package org.springframework.beans.factory.support;

import org.springframework.beans.BeansException;
import org.springframework.beans.PropertyValue;
import org.springframework.beans.PropertyValues;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.beans.factory.BeanNameAware;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.beans.factory.config.InstantiationAwareBeanPostProcessor;
import org.springframework.beans.factory.config.SmartInstantiationAwareBeanPostProcessor;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 具备自动装配能力的 BeanFactory 抽象实现。
 *
 * <p>实现了完整的 Bean 创建流程：
 * <ol>
 *   <li>{@link #resolveBeforeInstantiation} — InstantiationAwareBPP 短路；</li>
 *   <li>{@link #instantiateBean} — 反射实例化；</li>
 *   <li>{@link #addSingletonFactory} — 放入三级缓存（支持循环依赖 + AOP）；</li>
 *   <li>{@link #populateBean} — @Autowired 字段注入 + PropertyValues 注入；</li>
 *   <li>{@link #initializeBean} — Aware 回调 → BPP.before → init → BPP.after；</li>
 *   <li>{@link #registerDisposableBeanIfNecessary} — 注册销毁回调。</li>
 * </ol>
 */
public abstract class AbstractAutowireCapableBeanFactory extends AbstractBeanFactory {

    /**
     * AOP + 循环依赖专用缓存：记录已通过 {@code getEarlyBeanReference} 创建过代理的 Bean，
     * 防止在 {@code postProcessAfterInitialization} 阶段重复创建代理。
     */
    private final Map<String, Object> earlyProxyReferences = new ConcurrentHashMap<>(16);

    // ------------------------------------------------------------------ createBean 入口

    @Override
    protected Object createBean(String beanName, BeanDefinition mbd) throws BeansException {
        // 3.1 尝试通过 InstantiationAwareBPP 短路（返回代理对象）
        Object bean = resolveBeforeInstantiation(beanName, mbd);
        if (bean != null) {
            return bean;
        }
        return doCreateBean(beanName, mbd);
    }

    /**
     * 实际创建 Bean 的核心逻辑。
     */
    protected Object doCreateBean(String beanName, BeanDefinition mbd) {
        // 3.2 实例化
        Object bean = instantiateBean(beanName, mbd);

        // 3.3 单例 Bean 放入三级缓存（支持循环依赖）
        if (mbd.isSingleton()) {
            final Object finalBean = bean;
            addSingletonFactory(beanName, () -> getEarlyBeanReference(beanName, mbd, finalBean));
        }

        // 3.4 属性注入
        boolean continueWithPropertyPopulation = true;
        // 调用 InstantiationAwareBPP.postProcessAfterInstantiation
        for (BeanPostProcessor bp : getBeanPostProcessors()) {
            if (bp instanceof InstantiationAwareBeanPostProcessor) {
                if (!((InstantiationAwareBeanPostProcessor) bp).postProcessAfterInstantiation(bean, beanName)) {
                    continueWithPropertyPopulation = false;
                    break;
                }
            }
        }

        if (continueWithPropertyPopulation) {
            populateBean(beanName, mbd, bean);
        }

        // 3.5 初始化（Aware → BPP.before → init → BPP.after）
        bean = initializeBean(beanName, bean, mbd);

        // 3.6 注册销毁回调
        registerDisposableBeanIfNecessary(beanName, bean, mbd);

        return bean;
    }

    // ------------------------------------------------------------------ 实例化

    /**
     * 通过反射实例化 Bean（无参构造器）。
     */
    protected Object instantiateBean(String beanName, BeanDefinition mbd) {
        Class<?> beanClass = mbd.getBeanClass();
        try {
            Constructor<?> constructor = beanClass.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (Exception e) {
            throw new BeansException("Failed to instantiate bean '" + beanName +
                    "' with class [" + beanClass.getName() + "]", e);
        }
    }

    // ------------------------------------------------------------------ 三级缓存早期引用

    /**
     * 获取早期引用。若存在 {@link SmartInstantiationAwareBeanPostProcessor}，
     * 则委托其生成代理（AOP 场景）；否则直接返回原始 bean。
     */
    protected Object getEarlyBeanReference(String beanName, BeanDefinition mbd, Object bean) {
        Object exposedObject = bean;
        for (BeanPostProcessor bp : getBeanPostProcessors()) {
            if (bp instanceof SmartInstantiationAwareBeanPostProcessor) {
                exposedObject = ((SmartInstantiationAwareBeanPostProcessor) bp)
                        .getEarlyBeanReference(exposedObject, beanName);
            }
        }
        // 记录已生成过早期代理引用，避免 postProcessAfterInitialization 重复代理
        if (exposedObject != bean) {
            earlyProxyReferences.put(beanName, exposedObject);
        }
        return exposedObject;
    }

    // ------------------------------------------------------------------ 属性注入

    /**
     * 属性注入：
     * <ol>
     *   <li>调用 InstantiationAwareBPP.postProcessProperties（@Autowired / @Value 处理器在此注入）；</li>
     *   <li>处理 PropertyValues（显式配置的属性值，支持 BeanReference）。</li>
     * </ol>
     */
    protected void populateBean(String beanName, BeanDefinition mbd, Object bean) {
        // 1. 调用 InstantiationAwareBPP.postProcessProperties（@Autowired 注解处理）
        PropertyValues pvs = mbd.getPropertyValues();
        for (BeanPostProcessor bp : getBeanPostProcessors()) {
            if (bp instanceof InstantiationAwareBeanPostProcessor) {
                PropertyValues processed = ((InstantiationAwareBeanPostProcessor) bp)
                        .postProcessProperties(pvs, bean, beanName);
                if (processed != null) {
                    pvs = processed;
                }
            }
        }

        // 2. 直接处理 @Autowired 字段注入（内置支持，无需额外 BPP 注册时的兜底）
        doAutowireFields(beanName, bean);

        // 3. 应用 PropertyValues（显式配置的属性，支持 BeanReference 和普通值）
        applyPropertyValues(beanName, bean, mbd);
    }

    /**
     * 内置的 @Autowired 字段注入实现。
     * 遍历 Bean 所有字段（含父类），对标注了 @Autowired 的字段进行注入：
     * <ul>
     *   <li>若同时标注了 @Qualifier，按名称注入；</li>
     *   <li>否则按类型注入（委托给 {@link #getBean(Class)}）。</li>
     * </ul>
     */
    protected void doAutowireFields(String beanName, Object bean) {
        Class<?> clazz = bean.getClass();
        // 遍历当前类及所有父类的字段
        while (clazz != null && clazz != Object.class) {
            Field[] fields = clazz.getDeclaredFields();
            for (Field field : fields) {
                if (!field.isAnnotationPresent(Autowired.class)) {
                    continue;
                }
                Autowired autowired = field.getAnnotation(Autowired.class);
                boolean required = autowired.required();

                Object value = null;
                try {
                    if (field.isAnnotationPresent(Qualifier.class)) {
                        // 按名称注入
                        String qualifierName = field.getAnnotation(Qualifier.class).value();
                        value = getBean(qualifierName);
                    } else if (field.isAnnotationPresent(Value.class)) {
                        // @Value 简单字符串注入（不做 EL 解析，直接赋值）
                        String valueExpr = field.getAnnotation(Value.class).value();
                        value = resolveValueExpression(valueExpr, field.getType());
                    } else {
                        // 按类型注入
                        value = getBean(field.getType());
                    }
                } catch (BeansException e) {
                    if (required) {
                        throw new BeansException("Could not autowire field '" + field.getName() +
                                "' in bean '" + beanName + "'", e);
                    }
                    // required=false 时忽略注入失败
                }

                if (value != null) {
                    field.setAccessible(true);
                    try {
                        field.set(bean, value);
                    } catch (IllegalAccessException e) {
                        throw new BeansException("Failed to inject field '" + field.getName() +
                                "' in bean '" + beanName + "'", e);
                    }
                }
            }
            clazz = clazz.getSuperclass();
        }
    }

    /**
     * 简单的 @Value 表达式解析（仅支持字符串直接赋值，不做 ${} 占位符替换）。
     * 子类或 BeanFactoryPostProcessor 可扩展此方法以支持完整的占位符解析。
     */
    protected Object resolveValueExpression(String value, Class<?> targetType) {
        // 基本类型转换
        if (targetType == String.class) {
            return value;
        }
        if (targetType == int.class || targetType == Integer.class) {
            return Integer.parseInt(value);
        }
        if (targetType == long.class || targetType == Long.class) {
            return Long.parseLong(value);
        }
        if (targetType == boolean.class || targetType == Boolean.class) {
            return Boolean.parseBoolean(value);
        }
        if (targetType == double.class || targetType == Double.class) {
            return Double.parseDouble(value);
        }
        return value;
    }

    /**
     * 将 BeanDefinition 中配置的 PropertyValues 应用到 Bean 上。
     * 支持 {@link BeanReference}（按名称获取依赖 Bean）和普通值。
     */
    protected void applyPropertyValues(String beanName, Object bean, BeanDefinition mbd) {
        PropertyValues propertyValues = mbd.getPropertyValues();
        if (propertyValues == null || propertyValues.isEmpty()) {
            return;
        }
        for (PropertyValue pv : propertyValues.getPropertyValues()) {
            String fieldName = pv.getName();
            Object value = pv.getValue();

            // 若值是 BeanReference，则通过 getBean 解析
            if (value instanceof BeanReference) {
                BeanReference ref = (BeanReference) value;
                value = getBean(ref.getBeanName());
            }

            // 通过反射设置字段值（支持 setter 或直接字段赋值）
            setFieldValue(beanName, bean, fieldName, value);
        }
    }

    /**
     * 通过反射将值设置到 Bean 的指定字段（先尝试 setter，再直接赋值字段）。
     */
    private void setFieldValue(String beanName, Object bean, String fieldName, Object value) {
        Class<?> clazz = bean.getClass();

        // 优先尝试 setter 方法
        String setterName = "set" + Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
        Method setter = findSetter(clazz, setterName, value);
        if (setter != null) {
            try {
                setter.setAccessible(true);
                setter.invoke(bean, value);
                return;
            } catch (Exception e) {
                throw new BeansException("Failed to invoke setter '" + setterName +
                        "' on bean '" + beanName + "'", e);
            }
        }

        // 找不到 setter，直接设置字段
        Field field = findField(clazz, fieldName);
        if (field != null) {
            try {
                field.setAccessible(true);
                field.set(bean, value);
            } catch (IllegalAccessException e) {
                throw new BeansException("Failed to set field '" + fieldName +
                        "' on bean '" + beanName + "'", e);
            }
        } else {
            throw new BeansException("No field or setter found for property '" + fieldName +
                    "' on class [" + clazz.getName() + "]");
        }
    }

    private Method findSetter(Class<?> clazz, String setterName, Object value) {
        while (clazz != null && clazz != Object.class) {
            for (Method method : clazz.getDeclaredMethods()) {
                if (method.getName().equals(setterName) && method.getParameterCount() == 1) {
                    if (value == null || method.getParameterTypes()[0].isAssignableFrom(value.getClass())) {
                        return method;
                    }
                }
            }
            clazz = clazz.getSuperclass();
        }
        return null;
    }

    private Field findField(Class<?> clazz, String fieldName) {
        while (clazz != null && clazz != Object.class) {
            try {
                return clazz.getDeclaredField(fieldName);
            } catch (NoSuchFieldException e) {
                clazz = clazz.getSuperclass();
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ 初始化

    /**
     * 初始化 Bean：
     * <ol>
     *   <li>Aware 回调；</li>
     *   <li>BeanPostProcessor.postProcessBeforeInitialization；</li>
     *   <li>afterPropertiesSet / init-method；</li>
     *   <li>BeanPostProcessor.postProcessAfterInitialization（AOP 代理在此创建）。</li>
     * </ol>
     */
    protected Object initializeBean(String beanName, Object bean, BeanDefinition mbd) {
        // 1. Aware 回调
        invokeAwareMethods(beanName, bean);

        // 2. BPP.before
        Object wrappedBean = applyBeanPostProcessorsBeforeInitialization(bean, beanName);

        // 3. init 方法
        try {
            invokeInitMethods(beanName, wrappedBean, mbd);
        } catch (Exception e) {
            throw new BeansException("Invocation of init method failed for bean '" + beanName + "'", e);
        }

        // 4. BPP.after（AOP 代理在此处创建；若已在二级缓存中暴露过代理则跳过）
        wrappedBean = applyBeanPostProcessorsAfterInitialization(wrappedBean, beanName);

        return wrappedBean;
    }

    /**
     * 调用 Aware 接口回调。
     */
    private void invokeAwareMethods(String beanName, Object bean) {
        if (bean instanceof BeanNameAware) {
            ((BeanNameAware) bean).setBeanName(beanName);
        }
        if (bean instanceof BeanFactoryAware) {
            ((BeanFactoryAware) bean).setBeanFactory(this);
        }
    }

    /**
     * 调用所有 BPP 的 postProcessBeforeInitialization。
     */
    protected Object applyBeanPostProcessorsBeforeInitialization(Object existingBean, String beanName) {
        Object result = existingBean;
        for (BeanPostProcessor processor : getBeanPostProcessors()) {
            Object current = processor.postProcessBeforeInitialization(result, beanName);
            if (current == null) {
                return result;
            }
            result = current;
        }
        return result;
    }

    /**
     * 调用所有 BPP 的 postProcessAfterInitialization。
     * 若 Bean 已通过三级缓存暴露了早期代理引用，则跳过代理创建（避免重复代理）。
     */
    protected Object applyBeanPostProcessorsAfterInitialization(Object existingBean, String beanName) {
        Object result = existingBean;
        for (BeanPostProcessor processor : getBeanPostProcessors()) {
            // 若已通过 getEarlyBeanReference 创建了代理，跳过 SmartInstantiationAwareBPP 的 after 阶段
            if (processor instanceof SmartInstantiationAwareBeanPostProcessor
                    && earlyProxyReferences.containsKey(beanName)) {
                continue;
            }
            Object current = processor.postProcessAfterInitialization(result, beanName);
            if (current == null) {
                return result;
            }
            result = current;
        }
        return result;
    }

    /**
     * 调用 InitializingBean.afterPropertiesSet 和自定义 init-method。
     */
    protected void invokeInitMethods(String beanName, Object bean, BeanDefinition mbd) throws Exception {
        // InitializingBean 回调
        if (bean instanceof InitializingBean) {
            ((InitializingBean) bean).afterPropertiesSet();
        }
        // 自定义 init-method（不与 afterPropertiesSet 重复调用）
        String initMethodName = mbd.getInitMethodName();
        if (initMethodName != null && !initMethodName.isEmpty()) {
            if (bean instanceof InitializingBean && "afterPropertiesSet".equals(initMethodName)) {
                // 已通过 InitializingBean 调用，跳过
                return;
            }
            Method initMethod = bean.getClass().getMethod(initMethodName);
            initMethod.invoke(bean);
        }
    }

    // ------------------------------------------------------------------ 销毁注册

    /**
     * 若 Bean 实现了 DisposableBean 或配置了 destroy-method，则注册到销毁列表。
     */
    protected void registerDisposableBeanIfNecessary(String beanName, Object bean, BeanDefinition mbd) {
        // Prototype 不注册（容器不管理其生命周期）
        if (!mbd.isSingleton()) {
            return;
        }
        if (bean instanceof DisposableBean || hasDestroyMethod(bean, mbd)) {
            registerDisposableBean(beanName, new DisposableBeanAdapter(bean, beanName, mbd));
        }
    }

    private boolean hasDestroyMethod(Object bean, BeanDefinition mbd) {
        String destroyMethodName = mbd.getDestroyMethodName();
        return destroyMethodName != null && !destroyMethodName.isEmpty();
    }

    // ------------------------------------------------------------------ 实例化前短路

    /**
     * 在实例化之前，调用 InstantiationAwareBPP.postProcessBeforeInstantiation。
     * 若返回非 null，则跳过后续实例化，直接执行 BPP.after。
     */
    protected Object resolveBeforeInstantiation(String beanName, BeanDefinition mbd) {
        Object bean = null;
        for (BeanPostProcessor bp : getBeanPostProcessors()) {
            if (bp instanceof InstantiationAwareBeanPostProcessor) {
                bean = ((InstantiationAwareBeanPostProcessor) bp)
                        .postProcessBeforeInstantiation(mbd.getBeanClass(), beanName);
                if (bean != null) {
                    // 短路：执行 BPP.after 后返回
                    bean = applyBeanPostProcessorsAfterInitialization(bean, beanName);
                    break;
                }
            }
        }
        return bean;
    }

    // ------------------------------------------------------------------ earlyProxyReferences

    public Map<String, Object> getEarlyProxyReferences() {
        return earlyProxyReferences;
    }
}
