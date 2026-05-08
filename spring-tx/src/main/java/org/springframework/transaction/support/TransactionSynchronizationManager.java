package org.springframework.transaction.support;

import java.util.HashMap;
import java.util.Map;

/**
 * 事务同步管理器，通过 ThreadLocal 管理当前线程绑定的事务资源（如 ConnectionHolder）。
 * 这是 Spring 事务基础设施的核心工具类，供事务管理器和数据访问工具类使用。
 */
public abstract class TransactionSynchronizationManager {

    /**
     * 当前线程绑定的资源映射，key 通常是 DataSource，value 是 ConnectionHolder。
     */
    private static final ThreadLocal<Map<Object, Object>> resources =
            new NamedThreadLocal<>("Transactional resources");

    /**
     * 当前线程是否存在活跃事务。
     */
    private static final ThreadLocal<Boolean> actualTransactionActive =
            new NamedThreadLocal<>("Actual transaction active");

    /**
     * 当前事务名称。
     */
    private static final ThreadLocal<String> currentTransactionName =
            new NamedThreadLocal<>("Current transaction name");

    /**
     * 当前事务是否为只读。
     */
    private static final ThreadLocal<Boolean> currentTransactionReadOnly =
            new NamedThreadLocal<>("Current transaction read-only status");

    // ---- 资源管理 ----

    /**
     * 获取当前线程绑定的指定 key 对应的资源。
     *
     * @param key 资源 key（通常是 DataSource）
     * @return 绑定的资源，若不存在则返回 null
     */
    public static Object getResource(Object key) {
        Map<Object, Object> map = resources.get();
        if (map == null) {
            return null;
        }
        return map.get(key);
    }

    /**
     * 将资源绑定到当前线程。
     *
     * @param key   资源 key（通常是 DataSource）
     * @param value 资源值（通常是 ConnectionHolder）
     * @throws IllegalStateException 如果该 key 已绑定了资源
     */
    public static void bindResource(Object key, Object value) {
        Map<Object, Object> map = resources.get();
        if (map == null) {
            map = new HashMap<>();
            resources.set(map);
        }
        if (map.containsKey(key)) {
            throw new IllegalStateException(
                    "Already value [" + map.get(key) + "] for key [" + key + "] bound to thread");
        }
        map.put(key, value);
    }

    /**
     * 从当前线程解绑指定 key 的资源。
     *
     * @param key 资源 key
     * @return 被解绑的资源，若不存在则返回 null
     */
    public static Object unbindResource(Object key) {
        Map<Object, Object> map = resources.get();
        if (map == null) {
            return null;
        }
        Object value = map.remove(key);
        if (map.isEmpty()) {
            resources.remove();
        }
        return value;
    }

    /**
     * 从当前线程解绑指定 key 的资源，若不存在则抛出异常。
     *
     * @param key 资源 key
     * @return 被解绑的资源（非 null）
     * @throws IllegalStateException 如果该 key 没有绑定资源
     */
    public static Object unbindResourceIfPossible(Object key) {
        Map<Object, Object> map = resources.get();
        if (map == null) {
            return null;
        }
        return map.remove(key);
    }

    // ---- 事务活跃状态 ----

    /**
     * 返回当前线程是否存在活跃事务。
     */
    public static boolean isActualTransactionActive() {
        Boolean active = actualTransactionActive.get();
        return Boolean.TRUE.equals(active);
    }

    /**
     * 设置当前线程的事务活跃状态。
     *
     * @param active 是否活跃
     */
    public static void setActualTransactionActive(boolean active) {
        if (active) {
            actualTransactionActive.set(Boolean.TRUE);
        } else {
            actualTransactionActive.remove();
        }
    }

    // ---- 事务名称 ----

    /**
     * 返回当前事务名称。
     */
    public static String getCurrentTransactionName() {
        return currentTransactionName.get();
    }

    /**
     * 设置当前事务名称。
     *
     * @param name 事务名称，null 表示清除
     */
    public static void setCurrentTransactionName(String name) {
        if (name != null) {
            currentTransactionName.set(name);
        } else {
            currentTransactionName.remove();
        }
    }

    // ---- 只读状态 ----

    /**
     * 返回当前事务是否为只读。
     */
    public static boolean isCurrentTransactionReadOnly() {
        return Boolean.TRUE.equals(currentTransactionReadOnly.get());
    }

    /**
     * 设置当前事务的只读状态。
     *
     * @param readOnly 是否只读
     */
    public static void setCurrentTransactionReadOnly(boolean readOnly) {
        if (readOnly) {
            currentTransactionReadOnly.set(Boolean.TRUE);
        } else {
            currentTransactionReadOnly.remove();
        }
    }

    // ---- 清理 ----

    /**
     * 清除当前线程的所有事务相关 ThreadLocal 状态。
     * 在事务完成后调用，防止 ThreadLocal 泄漏。
     */
    public static void clear() {
        resources.remove();
        actualTransactionActive.remove();
        currentTransactionName.remove();
        currentTransactionReadOnly.remove();
    }

    /**
     * 带名称的 ThreadLocal，便于调试时识别。
     */
    private static class NamedThreadLocal<T> extends ThreadLocal<T> {

        private final String name;

        NamedThreadLocal(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return this.name;
        }
    }
}
