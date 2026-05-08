package org.springframework.beans.factory;

/**
 * Bean 销毁回调接口。
 * 实现此接口的 Bean 在容器关闭时会调用 {@link #destroy()} 方法。
 */
public interface DisposableBean {

    /**
     * 销毁回调，在 Bean 被容器移除时调用。
     *
     * @throws Exception 销毁过程中的异常
     */
    void destroy() throws Exception;
}
