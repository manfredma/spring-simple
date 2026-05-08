package org.springframework.util;

import java.util.HashMap;
import java.util.Map;

/**
 * 类工具类
 */
public abstract class ClassUtils {

    /** 原始类型到包装类型的映射 */
    private static final Map<Class<?>, Class<?>> PRIMITIVE_WRAPPER_TYPE_MAP = new HashMap<>(8);

    static {
        PRIMITIVE_WRAPPER_TYPE_MAP.put(boolean.class, Boolean.class);
        PRIMITIVE_WRAPPER_TYPE_MAP.put(byte.class, Byte.class);
        PRIMITIVE_WRAPPER_TYPE_MAP.put(char.class, Character.class);
        PRIMITIVE_WRAPPER_TYPE_MAP.put(double.class, Double.class);
        PRIMITIVE_WRAPPER_TYPE_MAP.put(float.class, Float.class);
        PRIMITIVE_WRAPPER_TYPE_MAP.put(int.class, Integer.class);
        PRIMITIVE_WRAPPER_TYPE_MAP.put(long.class, Long.class);
        PRIMITIVE_WRAPPER_TYPE_MAP.put(short.class, Short.class);
    }

    /**
     * 获取默认 ClassLoader
     */
    public static ClassLoader getDefaultClassLoader() {
        ClassLoader cl = null;
        try {
            cl = Thread.currentThread().getContextClassLoader();
        } catch (Throwable ex) {
            // ignore
        }
        if (cl == null) {
            cl = ClassUtils.class.getClassLoader();
        }
        return cl;
    }

    /**
     * 判断类是否存在
     */
    public static boolean isPresent(String className, ClassLoader classLoader) {
        try {
            forName(className, classLoader);
            return true;
        } catch (Throwable ex) {
            return false;
        }
    }

    /**
     * 加载指定类
     */
    public static Class<?> forName(String name, ClassLoader classLoader) throws ClassNotFoundException {
        Assert.notNull(name, "Name must not be null");
        ClassLoader clToUse = classLoader != null ? classLoader : getDefaultClassLoader();
        return clToUse.loadClass(name);
    }

    /**
     * 获取类的短名称（不含包名）
     */
    public static String getShortName(Class<?> clazz) {
        return getShortName(clazz.getName());
    }

    public static String getShortName(String className) {
        int lastDotIndex = className.lastIndexOf('.');
        int nameEndIndex = className.indexOf("$$");
        if (nameEndIndex == -1) {
            nameEndIndex = className.length();
        }
        String shortName = className.substring(lastDotIndex + 1, nameEndIndex);
        return shortName.replace('$', '.');
    }

    /**
     * 判断是否为原始类型或包装类型
     */
    public static boolean isPrimitiveOrWrapper(Class<?> clazz) {
        return clazz.isPrimitive() || PRIMITIVE_WRAPPER_TYPE_MAP.containsValue(clazz);
    }

    /**
     * 获取包装类型
     */
    public static Class<?> resolvePrimitiveIfNecessary(Class<?> clazz) {
        return clazz.isPrimitive() && clazz != void.class
                ? PRIMITIVE_WRAPPER_TYPE_MAP.get(clazz) : clazz;
    }

    /**
     * 判断 lhsType 是否可以被 rhsType 赋值
     */
    public static boolean isAssignable(Class<?> lhsType, Class<?> rhsType) {
        Assert.notNull(lhsType, "Left-hand side type must not be null");
        Assert.notNull(rhsType, "Right-hand side type must not be null");
        if (lhsType.isAssignableFrom(rhsType)) {
            return true;
        }
        if (lhsType.isPrimitive()) {
            Class<?> resolvedPrimitive = PRIMITIVE_WRAPPER_TYPE_MAP.get(rhsType);
            return lhsType == resolvedPrimitive;
        } else {
            Class<?> resolvedWrapper = PRIMITIVE_WRAPPER_TYPE_MAP.get(rhsType);
            return resolvedWrapper != null && lhsType.isAssignableFrom(resolvedWrapper);
        }
    }

    /**
     * 获取用户实际类（非 CGLIB 增强类）
     */
    public static Class<?> getUserClass(Object instance) {
        return getUserClass(instance.getClass());
    }

    public static Class<?> getUserClass(Class<?> clazz) {
        if (clazz.getName().contains("$$")) {
            Class<?> superclass = clazz.getSuperclass();
            if (superclass != null && superclass != Object.class) {
                return superclass;
            }
        }
        return clazz;
    }
}
