package org.springframework.context.event;

/**
 * ApplicationContext 关闭时发布的事件。
 *
 * <p>在 {@code close()} 开始阶段发布，此时所有单例 Bean 尚未销毁，
 * 监听器可以在 Bean 销毁前执行清理逻辑。
 */
public class ContextClosedEvent extends ApplicationEvent {

    /**
     * 创建 ContextClosedEvent。
     *
     * @param source 发布此事件的 ApplicationContext
     */
    public ContextClosedEvent(Object source) {
        super(source);
    }
}
