package org.springframework.context.event;

/**
 * ApplicationContext 完成初始化或刷新时发布的事件。
 *
 * <p>在 {@code refresh()} 的最后阶段发布，表示容器已就绪，所有单例 Bean
 * 均已实例化完毕。
 */
public class ContextRefreshedEvent extends ApplicationEvent {

    /**
     * 创建 ContextRefreshedEvent。
     *
     * @param source 发布此事件的 ApplicationContext
     */
    public ContextRefreshedEvent(Object source) {
        super(source);
    }
}
