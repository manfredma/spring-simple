package org.springframework.context;

import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.context.event.ApplicationEventPublisher;

/**
 * Spring 应用上下文的核心接口，为应用程序提供配置。
 *
 * <p>ApplicationContext 在基本的 BeanFactory 功能之上，还提供了：
 * <ul>
 *   <li>事件发布（继承自 {@link ApplicationEventPublisher}）；</li>
 *   <li>Bean 枚举（继承自 {@link ListableBeanFactory}）；</li>
 *   <li>应用名称和启动时间。</li>
 * </ul>
 */
public interface ApplicationContext extends ListableBeanFactory, ApplicationEventPublisher {

    /**
     * 返回应用名称，通常是部署名或应用标识。
     */
    String getApplicationName();

    /**
     * 返回此上下文首次加载时的时间戳（毫秒）。
     */
    long getStartupDate();
}
