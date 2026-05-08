package org.springframework.context.event;

import java.util.EventListener;

/**
 * 应用事件监听器接口。
 *
 * <p>实现此接口以接收特定类型的 {@link ApplicationEvent}。
 * 泛型参数 {@code E} 指定要监听的事件类型。
 *
 * @param <E> 监听的事件类型
 */
@FunctionalInterface
public interface ApplicationListener<E extends ApplicationEvent> extends EventListener {

    /**
     * 处理应用事件。
     *
     * @param event 要响应的事件
     */
    void onApplicationEvent(E event);
}
