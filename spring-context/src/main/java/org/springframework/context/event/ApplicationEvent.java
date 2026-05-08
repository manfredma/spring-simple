package org.springframework.context.event;

import java.util.EventObject;

/**
 * 所有 Spring 应用事件的基类。
 *
 * <p>继承自 {@link java.util.EventObject}，事件源（source）通常是发布事件的
 * ApplicationContext 实例。
 */
public abstract class ApplicationEvent extends EventObject {

    /** 事件发生的时间戳（毫秒） */
    private final long timestamp;

    /**
     * 创建一个新的应用事件。
     *
     * @param source 事件源对象，不能为 null
     */
    public ApplicationEvent(Object source) {
        super(source);
        this.timestamp = System.currentTimeMillis();
    }

    /**
     * 返回事件发生的时间戳（毫秒）。
     */
    public long getTimestamp() {
        return timestamp;
    }
}
