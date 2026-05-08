package org.springframework.context.event;

/**
 * 将任意对象包装为 ApplicationEvent 的通用事件类型。
 *
 * <p>当调用 {@code publishEvent(Object)} 传入非 {@link ApplicationEvent} 对象时，
 * 容器会将其包装为 PayloadApplicationEvent。
 *
 * @param <T> 载荷（payload）的类型
 */
public class PayloadApplicationEvent<T> extends ApplicationEvent {

    private final T payload;

    /**
     * 创建 PayloadApplicationEvent。
     *
     * @param source  事件源
     * @param payload 实际载荷对象
     */
    public PayloadApplicationEvent(Object source, T payload) {
        super(source);
        this.payload = payload;
    }

    /**
     * 返回事件载荷。
     */
    public T getPayload() {
        return payload;
    }
}
