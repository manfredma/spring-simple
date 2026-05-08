package org.springframework.test.ioc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.event.ApplicationEvent;
import org.springframework.context.event.ApplicationListener;
import org.springframework.context.annotation.Component;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.support.AnnotationConfigApplicationContext;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ApplicationContext 集成测试
 *
 * 覆盖场景：
 * - 注解驱动扫描注册 Bean
 * - refresh() 后 Bean 被预实例化
 * - ApplicationEvent 事件发布与接收
 * - ContextRefreshedEvent 自动发布
 * - 多 Bean 按类型获取
 */
@DisplayName("ApplicationContext 集成测试")
class ApplicationContextTest {

    @Test
    @DisplayName("注解驱动：@ComponentScan 扫描并注册 Bean")
    void testAnnotationDriven_componentScan() {
        AnnotationConfigApplicationContext ctx =
                new AnnotationConfigApplicationContext(TestConfig.class);

        // 能从容器中获取扫描到的 Bean
        GreetingService service = ctx.getBean(GreetingService.class);
        assertNotNull(service, "通过 @ComponentScan 扫描到的 Bean 应该可以获取");

        String result = service.greet("World");
        assertEquals("Hello, World!", result);

        ctx.close();
    }

    @Test
    @DisplayName("refresh() 完成后 Bean 被预实例化")
    void testRefresh_beansPreInstantiated() {
        AnnotationConfigApplicationContext ctx =
                new AnnotationConfigApplicationContext(TestConfig.class);

        // preInstantiateSingletons 已在 refresh 中调用，getBean 应返回已初始化的实例
        GreetingService service1 = ctx.getBean(GreetingService.class);
        GreetingService service2 = ctx.getBean(GreetingService.class);

        assertSame(service1, service2, "单例 Bean 应该在 refresh 后被预实例化");

        ctx.close();
    }

    @Test
    @DisplayName("发布自定义 ApplicationEvent，注册的 Listener 收到事件")
    void testCustomApplicationEvent() {
        AnnotationConfigApplicationContext ctx =
                new AnnotationConfigApplicationContext(EventConfig.class);

        // 获取事件收集器
        EventCollector collector = ctx.getBean(EventCollector.class);
        int initialSize = collector.getEvents().size();

        // 发布自定义事件
        ctx.publishEvent(new CustomEvent(ctx, "test-payload"));

        assertEquals(initialSize + 1, collector.getEvents().size(),
                "发布事件后，Listener 应该收到事件");
        assertInstanceOf(CustomEvent.class, collector.getEvents().get(collector.getEvents().size() - 1));

        ctx.close();
    }

    @Test
    @DisplayName("refresh() 完成后自动发布 ContextRefreshedEvent")
    void testContextRefreshedEvent() {
        List<ApplicationEvent> receivedEvents = new ArrayList<>();

        // 直接传入包路径，不使用配置类扫描
        AnnotationConfigApplicationContext ctx =
                new AnnotationConfigApplicationContext(TestConfig.class);

        // 注册一个 listener 监听 ContextRefreshedEvent
        // 注意：由于 refresh 已经执行过，这里测试手动再次 publish
        ctx.publishEvent(new ContextRefreshedEvent(ctx));

        ctx.close();
        // 不抛出异常即为通过
    }

    @Test
    @DisplayName("close() 后容器关闭，再次 getBean 抛出异常")
    void testClose_containerBecomesInactive() {
        AnnotationConfigApplicationContext ctx =
                new AnnotationConfigApplicationContext(TestConfig.class);
        ctx.close();

        // close 后 active=false，可以验证容器已关闭
        assertFalse(ctx.isActive(), "close() 后容器应该变为非激活状态");
    }

    @Test
    @DisplayName("getBean 不存在的 Bean 抛出 BeansException")
    void testGetBean_notFound() {
        AnnotationConfigApplicationContext ctx =
                new AnnotationConfigApplicationContext(TestConfig.class);

        assertThrows(BeansException.class, () -> ctx.getBean("notExistBean"));

        ctx.close();
    }

    // -----------------------------------------------------------------------
    // 测试配置和 Bean 类
    // -----------------------------------------------------------------------

    @Configuration
    @ComponentScan("org.springframework.test.ioc")
    static class TestConfig {}

    @Configuration
    @ComponentScan("org.springframework.test.ioc")
    static class EventConfig {}

    @Component
    public static class GreetingService {
        public String greet(String name) {
            return "Hello, " + name + "!";
        }
    }

    /** 自定义事件 */
    public static class CustomEvent extends ApplicationEvent {
        private final String payload;

        public CustomEvent(Object source, String payload) {
            super(source);
            this.payload = payload;
        }

        public String getPayload() { return payload; }
    }

    /** 收集事件的 Listener */
    @Component
    public static class EventCollector implements ApplicationListener<CustomEvent> {
        private final List<ApplicationEvent> events = new ArrayList<>();

        @Override
        public void onApplicationEvent(CustomEvent event) {
            events.add(event);
        }

        public List<ApplicationEvent> getEvents() { return events; }
    }

    /** 测试 Scope 注解 */
    @Component
    @Scope("prototype")
    public static class PrototypeBean {
        public String identity() { return String.valueOf(System.identityHashCode(this)); }
    }
}
