package org.springframework.context.event;

/**
 * 应用事件广播器接口，负责管理监听器并将事件分发给匹配的监听器。
 */
public interface ApplicationEventMulticaster {

    /**
     * 注册一个监听器。
     *
     * @param listener 要注册的监听器
     */
    void addApplicationListener(ApplicationListener<?> listener);

    /**
     * 移除一个监听器。
     *
     * @param listener 要移除的监听器
     */
    void removeApplicationListener(ApplicationListener<?> listener);

    /**
     * 移除所有已注册的监听器。
     */
    void removeAllListeners();

    /**
     * 将事件广播给所有已注册的监听器。
     *
     * @param event 要广播的事件
     */
    void multicastEvent(ApplicationEvent event);
}
