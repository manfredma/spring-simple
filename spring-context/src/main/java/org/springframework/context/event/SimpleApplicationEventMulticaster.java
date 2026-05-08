package org.springframework.context.event;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * {@link ApplicationEventMulticaster} 的简单实现。
 *
 * <p>将事件多播给所有已注册的监听器，通过泛型类型参数判断监听器是否匹配事件类型。
 * 同步调用所有匹配的监听器。
 */
public class SimpleApplicationEventMulticaster implements ApplicationEventMulticaster {

    /** 已注册的监听器集合（有序，去重） */
    private final Set<ApplicationListener<?>> applicationListeners = new LinkedHashSet<>();

    @Override
    public void addApplicationListener(ApplicationListener<?> listener) {
        applicationListeners.add(listener);
    }

    @Override
    public void removeApplicationListener(ApplicationListener<?> listener) {
        applicationListeners.remove(listener);
    }

    @Override
    public void removeAllListeners() {
        applicationListeners.clear();
    }

    /**
     * 将事件广播给所有匹配的监听器。
     *
     * <p>通过反射解析监听器的泛型参数，判断其是否能处理给定的事件类型。
     *
     * @param event 要广播的事件
     */
    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void multicastEvent(ApplicationEvent event) {
        for (ApplicationListener listener : getApplicationListeners(event)) {
            listener.onApplicationEvent(event);
        }
    }

    /**
     * 获取所有能处理给定事件的监听器列表。
     */
    protected Collection<ApplicationListener<?>> getApplicationListeners(ApplicationEvent event) {
        List<ApplicationListener<?>> allListeners = new ArrayList<>();
        for (ApplicationListener<?> listener : applicationListeners) {
            if (supportsEvent(listener, event)) {
                allListeners.add(listener);
            }
        }
        return allListeners;
    }

    /**
     * 判断监听器是否支持处理给定事件。
     *
     * <p>通过解析监听器实现的 {@link ApplicationListener} 接口的泛型参数来判断。
     * 若无法解析泛型（例如 lambda 或原始类型），则默认支持所有事件。
     *
     * @param listener 待检查的监听器
     * @param event    要处理的事件
     * @return 若监听器可以处理该事件则返回 {@code true}
     */
    protected boolean supportsEvent(ApplicationListener<?> listener, ApplicationEvent event) {
        Class<?> eventType = resolveListenerEventType(listener);
        if (eventType == null) {
            // 无法解析泛型类型时，默认接受所有事件
            return true;
        }
        return eventType.isAssignableFrom(event.getClass());
    }

    /**
     * 解析监听器声明的事件类型（即 ApplicationListener&lt;E&gt; 中的 E）。
     *
     * <p>依次检查：
     * <ol>
     *   <li>监听器类直接实现的接口（含泛型参数）；</li>
     *   <li>父类实现的接口（向上遍历类层次）；</li>
     * </ol>
     *
     * @param listener 监听器实例
     * @return 事件类型，若无法解析则返回 {@code null}
     */
    private Class<?> resolveListenerEventType(ApplicationListener<?> listener) {
        Class<?> listenerClass = listener.getClass();

        // 遍历类层次，查找 ApplicationListener<E> 的泛型参数
        Class<?> clazz = listenerClass;
        while (clazz != null && clazz != Object.class) {
            // 检查当前类直接实现的所有接口
            for (Type genericInterface : clazz.getGenericInterfaces()) {
                Class<?> resolved = extractEventType(genericInterface);
                if (resolved != null) {
                    return resolved;
                }
            }
            clazz = clazz.getSuperclass();
        }
        return null;
    }

    /**
     * 从泛型类型中提取 ApplicationListener&lt;E&gt; 的事件类型 E。
     */
    private Class<?> extractEventType(Type genericType) {
        if (!(genericType instanceof ParameterizedType)) {
            return null;
        }
        ParameterizedType paramType = (ParameterizedType) genericType;
        Type rawType = paramType.getRawType();

        if (!(rawType instanceof Class)) {
            return null;
        }

        // 检查是否是 ApplicationListener 接口
        if (!ApplicationListener.class.isAssignableFrom((Class<?>) rawType)) {
            return null;
        }

        // 如果是直接实现 ApplicationListener<E>，取第一个类型参数
        if (ApplicationListener.class.equals(rawType)) {
            Type[] typeArguments = paramType.getActualTypeArguments();
            if (typeArguments.length == 1) {
                Type typeArg = typeArguments[0];
                if (typeArg instanceof Class) {
                    return (Class<?>) typeArg;
                }
                if (typeArg instanceof ParameterizedType) {
                    Type innerRaw = ((ParameterizedType) typeArg).getRawType();
                    if (innerRaw instanceof Class) {
                        return (Class<?>) innerRaw;
                    }
                }
            }
        }

        return null;
    }

    /**
     * 返回当前注册的所有监听器（快照）。
     */
    public Set<ApplicationListener<?>> getApplicationListeners() {
        return new LinkedHashSet<>(applicationListeners);
    }
}
