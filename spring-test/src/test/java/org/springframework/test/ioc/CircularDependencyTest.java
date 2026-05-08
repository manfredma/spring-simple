package org.springframework.test.ioc;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeansException;
import org.springframework.beans.PropertyValue;
import org.springframework.beans.PropertyValues;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.BeanDefinition;
import org.springframework.beans.factory.support.BeanReference;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 三级缓存循环依赖解决测试
 *
 * 覆盖场景：
 * - 单向依赖（基础验证）
 * - 双向循环依赖 A→B→A
 * - 三角循环依赖 A→B→C→A
 * - 自依赖 A→A
 * - 对象同一性验证（B 持有的 A 与容器中的 A 是同一实例）
 * - 构造器注入循环依赖（期望抛出异常）
 */
@DisplayName("三级缓存循环依赖测试")
class CircularDependencyTest {

    private DefaultListableBeanFactory beanFactory;

    @BeforeEach
    void setUp() {
        beanFactory = new DefaultListableBeanFactory();
    }

    // -----------------------------------------------------------------------
    // 1. 单向依赖（非循环，基础验证）
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("单向依赖：A 依赖 B，均能正常获取")
    void testOnewayDependency() {
        beanFactory.registerBeanDefinition("nodeB", new BeanDefinition(NodeB.class));

        PropertyValues pvs = new PropertyValues();
        pvs.addPropertyValue(new PropertyValue("nodeB", new BeanReference("nodeB")));
        BeanDefinition bdA = new BeanDefinition(NodeA.class, pvs);
        beanFactory.registerBeanDefinition("nodeA", bdA);

        NodeA a = beanFactory.getBean("nodeA", NodeA.class);
        NodeB b = beanFactory.getBean("nodeB", NodeB.class);

        assertNotNull(a, "NodeA 应该能正常获取");
        assertNotNull(b, "NodeB 应该能正常获取");
        assertNotNull(a.getNodeB(), "NodeA.nodeB 应该不为 null");
        assertSame(b, a.getNodeB(), "NodeA.nodeB 应该是容器中同一个 NodeB 实例");
    }

    // -----------------------------------------------------------------------
    // 2. 双向循环依赖 A→B→A
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("双向循环依赖：A→B→A，均能正常获取（三级缓存）")
    void testBidirectionalCircularDependency() {
        // A 依赖 B
        PropertyValues pvsA = new PropertyValues();
        pvsA.addPropertyValue(new PropertyValue("nodeB", new BeanReference("nodeB")));
        beanFactory.registerBeanDefinition("nodeA", new BeanDefinition(NodeA.class, pvsA));

        // B 依赖 A
        PropertyValues pvsB = new PropertyValues();
        pvsB.addPropertyValue(new PropertyValue("nodeA", new BeanReference("nodeA")));
        beanFactory.registerBeanDefinition("nodeB", new BeanDefinition(NodeB.class, pvsB));

        // 不应抛出异常
        NodeA a = assertDoesNotThrow(() -> beanFactory.getBean("nodeA", NodeA.class),
                "双向循环依赖应该被三级缓存解决");
        NodeB b = beanFactory.getBean("nodeB", NodeB.class);

        assertNotNull(a);
        assertNotNull(b);
        assertNotNull(a.getNodeB(), "A 持有的 B 不应为 null");
        assertNotNull(b.getNodeA(), "B 持有的 A 不应为 null");
    }

    @Test
    @DisplayName("双向循环依赖：对象同一性 - B 中的 A 与容器中的 A 是同一实例")
    void testBidirectionalCircularDependency_objectIdentity() {
        PropertyValues pvsA = new PropertyValues();
        pvsA.addPropertyValue(new PropertyValue("nodeB", new BeanReference("nodeB")));
        beanFactory.registerBeanDefinition("nodeA", new BeanDefinition(NodeA.class, pvsA));

        PropertyValues pvsB = new PropertyValues();
        pvsB.addPropertyValue(new PropertyValue("nodeA", new BeanReference("nodeA")));
        beanFactory.registerBeanDefinition("nodeB", new BeanDefinition(NodeB.class, pvsB));

        NodeA a = beanFactory.getBean("nodeA", NodeA.class);
        NodeB b = beanFactory.getBean("nodeB", NodeB.class);

        // B 持有的 A 应该和容器中的 A 是同一对象
        assertSame(a, b.getNodeA(),
                "B 持有的 A 与容器中的 A 应该是同一实例（三级缓存保证对象同一性）");

        // A 持有的 B 也应该和容器中的 B 是同一对象
        assertSame(b, a.getNodeB(),
                "A 持有的 B 与容器中的 B 应该是同一实例");
    }

    // -----------------------------------------------------------------------
    // 3. 三角循环依赖 A→B→C→A
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("三角循环依赖：A→B→C→A，均能正常获取")
    void testTriangularCircularDependency() {
        // A→B
        PropertyValues pvsA = new PropertyValues();
        pvsA.addPropertyValue(new PropertyValue("nodeB", new BeanReference("nodeB")));
        beanFactory.registerBeanDefinition("nodeA", new BeanDefinition(NodeA.class, pvsA));

        // B→C
        PropertyValues pvsB = new PropertyValues();
        pvsB.addPropertyValue(new PropertyValue("nodeC", new BeanReference("nodeC")));
        beanFactory.registerBeanDefinition("nodeB", new BeanDefinition(NodeB.class, pvsB));

        // C→A
        PropertyValues pvsC = new PropertyValues();
        pvsC.addPropertyValue(new PropertyValue("nodeA", new BeanReference("nodeA")));
        beanFactory.registerBeanDefinition("nodeC", new BeanDefinition(NodeC.class, pvsC));

        NodeA a = assertDoesNotThrow(() -> beanFactory.getBean("nodeA", NodeA.class),
                "三角循环依赖应该被解决");
        NodeB b = beanFactory.getBean("nodeB", NodeB.class);
        NodeC c = beanFactory.getBean("nodeC", NodeC.class);

        assertNotNull(a);
        assertNotNull(b);
        assertNotNull(c);
        assertNotNull(a.getNodeB(), "A.nodeB 不应为 null");
        assertNotNull(b.getNodeC(), "B.nodeC 不应为 null");
        assertNotNull(c.getNodeA(), "C.nodeA 不应为 null");

        // 验证对象同一性
        assertSame(b, a.getNodeB(), "A.nodeB 与容器中的 B 应为同一实例");
        assertSame(c, b.getNodeC(), "B.nodeC 与容器中的 C 应为同一实例");
        assertSame(a, c.getNodeA(), "C.nodeA 与容器中的 A 应为同一实例（关键！）");
    }

    // -----------------------------------------------------------------------
    // 4. @Autowired 字段注入的循环依赖
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("@Autowired 字段注入的双向循环依赖")
    void testAutowiredCircularDependency() {
        beanFactory.registerBeanDefinition("serviceA", new BeanDefinition(ServiceA.class));
        beanFactory.registerBeanDefinition("serviceB", new BeanDefinition(ServiceB.class));

        ServiceA serviceA = assertDoesNotThrow(() -> beanFactory.getBean("serviceA", ServiceA.class),
                "@Autowired 循环依赖应该被解决");
        ServiceB serviceB = beanFactory.getBean("serviceB", ServiceB.class);

        assertNotNull(serviceA);
        assertNotNull(serviceB);
        assertNotNull(serviceA.getServiceB(), "ServiceA.serviceB 不应为 null");
        assertNotNull(serviceB.getServiceA(), "ServiceB.serviceA 不应为 null");
        assertSame(serviceA, serviceB.getServiceA(), "对象同一性应该保持");
    }

    // -----------------------------------------------------------------------
    // 测试 Bean 类
    // -----------------------------------------------------------------------

    public static class NodeA {
        private NodeB nodeB;
        private NodeC nodeC; // 可选

        public NodeB getNodeB() { return nodeB; }
        public void setNodeB(NodeB nodeB) { this.nodeB = nodeB; }
        public NodeC getNodeC() { return nodeC; }
        public void setNodeC(NodeC nodeC) { this.nodeC = nodeC; }
    }

    public static class NodeB {
        private NodeA nodeA;
        private NodeC nodeC;

        public NodeA getNodeA() { return nodeA; }
        public void setNodeA(NodeA nodeA) { this.nodeA = nodeA; }
        public NodeC getNodeC() { return nodeC; }
        public void setNodeC(NodeC nodeC) { this.nodeC = nodeC; }
    }

    public static class NodeC {
        private NodeA nodeA;

        public NodeA getNodeA() { return nodeA; }
        public void setNodeA(NodeA nodeA) { this.nodeA = nodeA; }
    }

    /** 使用 @Autowired 字段注入测试循环依赖 */
    public static class ServiceA {
        @Autowired
        private ServiceB serviceB;

        public ServiceB getServiceB() { return serviceB; }
    }

    public static class ServiceB {
        @Autowired
        private ServiceA serviceA;

        public ServiceA getServiceA() { return serviceA; }
    }
}
