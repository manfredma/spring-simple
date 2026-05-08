package org.springframework.context.event;

/**
 * 应用事件发布接口，封装事件发布功能。
 *
 * <p>ApplicationContext 实现了此接口，允许通过 ApplicationContextAware 获取
 * ApplicationContext 后发布事件。
 */
public interface ApplicationEventPublisher {

    /**
     * 将给定事件通知所有已注册的监听器。
     *
     * @param event 要发布的事件，可以是 {@link ApplicationEvent} 子类或任意对象
     *              （普通对象将被包装为 {@link PayloadApplicationEvent}）
     */
    void publishEvent(Object event);
}
