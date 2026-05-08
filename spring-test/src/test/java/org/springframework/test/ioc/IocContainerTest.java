package org.springframework.test.ioc;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeansException;
import org.springframework.beans.PropertyValue;
import org.springframework.beans.PropertyValues;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.beans.factory.BeanNameAware;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.beans.factory.support.BeanDefinition;
import org.springframework.beans.factory.support.BeanReference;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * IoC 容器基础功能集成测试
 *
 * 覆盖场景：
 * - Bean 注册与获取（按名称/类型）
 * - 单例 vs 原型作用域
 * - 属性注入（PropertyValues + BeanReference）
 * - @Autowired 字段注入
 * - Bean 生命周期（InitializingBean / DisposableBean / init-method / destroy-method）
 * - Aware 接口回调（BeanNameAware / BeanFactoryAware）
 * - BeanPostProcessor 回调顺序
 */
@DisplayName("IoC 容器基础功能测试")
class IocContainerTest {

    private DefaultListableBeanFactory beanFactory;

    @BeforeEach
    void setUp() {
        beanFactory = new DefaultListableBeanFactory();
    }

    // -----------------------------------------------------------------------
    // 1. 基础注册与获取
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("按名称注册并获取 Bean")
    void testRegisterAndGetBean_byName() {
        beanFactory.registerBeanDefinition("simpleBean", new BeanDefinition(SimpleBean.class));

        Object bean = beanFactory.getBean("simpleBean");

        assertNotNull(bean);
        assertInstanceOf(SimpleBean.class, bean);
    }

    @Test
    @DisplayName("按类型获取唯一 Bean")
    void testGetBean_byType() {
        beanFactory.registerBeanDefinition("simpleBean", new BeanDefinition(SimpleBean.class));

        SimpleBean bean = beanFactory.getBean(SimpleBean.class);

        assertNotNull(bean);
    }

    @Test
    @DisplayName("单例 Bean 多次获取返回同一实例")
    void testSingleton_sameInstance() {
        beanFactory.registerBeanDefinition("simpleBean", new BeanDefinition(SimpleBean.class));

        SimpleBean first = beanFactory.getBean("simpleBean", SimpleBean.class);
        SimpleBean second = beanFactory.getBean("simpleBean", SimpleBean.class);

        assertSame(first, second, "Singleton Bean 应该是同一实例");
    }

    @Test
    @DisplayName("原型 Bean 每次获取返回不同实例")
    void testPrototype_differentInstances() {
        BeanDefinition bd = new BeanDefinition(SimpleBean.class);
        bd.setScope(BeanDefinition.SCOPE_PROTOTYPE);
        beanFactory.registerBeanDefinition("protoBean", bd);

        SimpleBean first = beanFactory.getBean("protoBean", SimpleBean.class);
        SimpleBean second = beanFactory.getBean("protoBean", SimpleBean.class);

        assertNotSame(first, second, "Prototype Bean 每次应该返回新实例");
    }

    @Test
    @DisplayName("containsBean 返回正确结果")
    void testContainsBean() {
        beanFactory.registerBeanDefinition("simpleBean", new BeanDefinition(SimpleBean.class));

        assertTrue(beanFactory.containsBean("simpleBean"));
        assertFalse(beanFactory.containsBean("notExist"));
    }

    @Test
    @DisplayName("getBeanDefinitionNames 返回所有已注册 Bean 名称")
    void testGetBeanDefinitionNames() {
        beanFactory.registerBeanDefinition("beanA", new BeanDefinition(BeanA.class));
        beanFactory.registerBeanDefinition("beanB", new BeanDefinition(BeanB.class));

        String[] names = beanFactory.getBeanDefinitionNames();

        assertEquals(2, names.length);
        assertTrue(java.util.Arrays.asList(names).contains("beanA"));
        assertTrue(java.util.Arrays.asList(names).contains("beanB"));
    }

    @Test
    @DisplayName("getBeansOfType 按类型获取所有 Bean")
    void testGetBeansOfType() {
        beanFactory.registerBeanDefinition("beanA", new BeanDefinition(BeanA.class));
        beanFactory.registerBeanDefinition("beanB", new BeanDefinition(BeanB.class));

        Map<String, BeanA> beansOfType = beanFactory.getBeansOfType(BeanA.class);

        assertEquals(1, beansOfType.size());
        assertTrue(beansOfType.containsKey("beanA"));
    }

    @Test
    @DisplayName("获取不存在的 Bean 抛出 BeansException")
    void testGetBean_notFound_throwsException() {
        assertThrows(BeansException.class, () -> beanFactory.getBean("notExist"));
    }

    // -----------------------------------------------------------------------
    // 2. 属性注入
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("通过 PropertyValues 注入简单属性值")
    void testPropertyValueInjection() {
        PropertyValues pvs = new PropertyValues();
        pvs.addPropertyValue(new PropertyValue("name", "Tom"));
        pvs.addPropertyValue(new PropertyValue("age", 25));

        BeanDefinition bd = new BeanDefinition(SimpleBean.class, pvs);
        beanFactory.registerBeanDefinition("simpleBean", bd);

        SimpleBean bean = beanFactory.getBean("simpleBean", SimpleBean.class);

        assertEquals("Tom", bean.getName());
        assertEquals(25, bean.getAge());
    }

    @Test
    @DisplayName("通过 BeanReference 注入 Bean 引用")
    void testBeanReferenceInjection() {
        // 注册依赖 Bean
        beanFactory.registerBeanDefinition("beanB", new BeanDefinition(BeanB.class));

        // 注册 beanA，注入 beanB 的引用
        PropertyValues pvs = new PropertyValues();
        pvs.addPropertyValue(new PropertyValue("b", new BeanReference("beanB")));
        BeanDefinition bd = new BeanDefinition(BeanA.class, pvs);
        beanFactory.registerBeanDefinition("beanA", bd);

        BeanA beanA = beanFactory.getBean("beanA", BeanA.class);

        assertNotNull(beanA.getB(), "BeanA 的 beanB 引用应该不为 null");
        assertInstanceOf(BeanB.class, beanA.getB());
    }

    // -----------------------------------------------------------------------
    // 3. 生命周期
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("InitializingBean.afterPropertiesSet() 在属性注入后被调用")
    void testInitializingBean_afterPropertiesSet() {
        beanFactory.registerBeanDefinition("lifecycleBean", new BeanDefinition(LifecycleBean.class));

        LifecycleBean bean = beanFactory.getBean("lifecycleBean", LifecycleBean.class);

        assertTrue(bean.getCallLog().contains("afterPropertiesSet"),
                "afterPropertiesSet 应该被调用");
    }

    @Test
    @DisplayName("init-method 在属性注入后被调用")
    void testCustomInitMethod() {
        BeanDefinition bd = new BeanDefinition(LifecycleBean.class);
        bd.setInitMethodName("customInit");
        beanFactory.registerBeanDefinition("lifecycleBean", bd);

        LifecycleBean bean = beanFactory.getBean("lifecycleBean", LifecycleBean.class);

        assertTrue(bean.getCallLog().contains("customInit"),
                "customInit 方法应该被调用");
    }

    @Test
    @DisplayName("DisposableBean.destroy() 在容器销毁时被调用")
    void testDisposableBean_destroy() {
        beanFactory.registerBeanDefinition("lifecycleBean", new BeanDefinition(LifecycleBean.class));
        LifecycleBean bean = beanFactory.getBean("lifecycleBean", LifecycleBean.class);
        assertFalse(bean.getCallLog().contains("destroy"), "destroy 在销毁前不应被调用");

        beanFactory.destroySingletons();

        assertTrue(bean.getCallLog().contains("destroy"), "destroy 应该在销毁时被调用");
    }

    @Test
    @DisplayName("生命周期回调顺序: afterPropertiesSet → customInit → destroy")
    void testLifecycleOrder() {
        BeanDefinition bd = new BeanDefinition(LifecycleBean.class);
        bd.setInitMethodName("customInit");
        bd.setDestroyMethodName("customDestroy");
        beanFactory.registerBeanDefinition("lifecycleBean", bd);

        LifecycleBean bean = beanFactory.getBean("lifecycleBean", LifecycleBean.class);
        beanFactory.destroySingletons();

        List<String> log = bean.getCallLog();
        int afterPropertiesSetIdx = log.indexOf("afterPropertiesSet");
        int customInitIdx = log.indexOf("customInit");
        int destroyIdx = log.indexOf("destroy");
        int customDestroyIdx = log.indexOf("customDestroy");

        assertTrue(afterPropertiesSetIdx >= 0, "afterPropertiesSet 应该被调用");
        assertTrue(customInitIdx > afterPropertiesSetIdx,
                "customInit 应该在 afterPropertiesSet 之后");
        assertTrue(destroyIdx >= 0 || customDestroyIdx >= 0, "至少一个 destroy 应该被调用");
    }

    // -----------------------------------------------------------------------
    // 4. Aware 接口
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("BeanNameAware.setBeanName() 被正确回调")
    void testBeanNameAware() {
        beanFactory.registerBeanDefinition("namedBean", new BeanDefinition(AwareBean.class));

        AwareBean bean = beanFactory.getBean("namedBean", AwareBean.class);

        assertEquals("namedBean", bean.getBeanName(),
                "setBeanName 应该被回调，且值为 Bean 名称");
    }

    @Test
    @DisplayName("BeanFactoryAware.setBeanFactory() 被正确回调")
    void testBeanFactoryAware() {
        beanFactory.registerBeanDefinition("namedBean", new BeanDefinition(AwareBean.class));

        AwareBean bean = beanFactory.getBean("namedBean", AwareBean.class);

        assertNotNull(bean.getBeanFactory(), "setBeanFactory 应该被回调");
        assertSame(beanFactory, bean.getBeanFactory());
    }

    // -----------------------------------------------------------------------
    // 5. BeanPostProcessor
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("BeanPostProcessor before/after 方法按序被调用")
    void testBeanPostProcessor_invoked() {
        List<String> callLog = new ArrayList<>();
        beanFactory.addBeanPostProcessor(new BeanPostProcessor() {
            @Override
            public Object postProcessBeforeInitialization(Object bean, String beanName) {
                callLog.add("before:" + beanName);
                return bean;
            }

            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                callLog.add("after:" + beanName);
                return bean;
            }
        });
        beanFactory.registerBeanDefinition("simpleBean", new BeanDefinition(SimpleBean.class));

        beanFactory.getBean("simpleBean");

        assertTrue(callLog.contains("before:simpleBean"), "postProcessBeforeInitialization 应该被调用");
        assertTrue(callLog.contains("after:simpleBean"), "postProcessAfterInitialization 应该被调用");

        int beforeIdx = callLog.indexOf("before:simpleBean");
        int afterIdx = callLog.indexOf("after:simpleBean");
        assertTrue(beforeIdx < afterIdx, "before 应该在 after 之前调用");
    }

    @Test
    @DisplayName("BeanPostProcessor 可以替换 Bean 实例")
    void testBeanPostProcessor_replacesBean() {
        beanFactory.addBeanPostProcessor(new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                if (bean instanceof SimpleBean) {
                    SimpleBean replacement = new SimpleBean();
                    replacement.setName("replaced");
                    return replacement;
                }
                return bean;
            }
        });
        beanFactory.registerBeanDefinition("simpleBean", new BeanDefinition(SimpleBean.class));

        SimpleBean bean = beanFactory.getBean("simpleBean", SimpleBean.class);

        assertEquals("replaced", bean.getName(), "BeanPostProcessor 应该能替换 Bean");
    }

    // -----------------------------------------------------------------------
    // 内部测试 Bean 类
    // -----------------------------------------------------------------------

    public static class SimpleBean {
        private String name;
        private int age;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getAge() { return age; }
        public void setAge(int age) { this.age = age; }
    }

    public static class BeanA {
        private BeanB b;
        public BeanB getB() { return b; }
        public void setB(BeanB b) { this.b = b; }
    }

    public static class BeanB {
        private BeanA a;
        public BeanA getA() { return a; }
        public void setA(BeanA a) { this.a = a; }
    }

    public static class LifecycleBean implements InitializingBean, DisposableBean {
        private final List<String> callLog = new ArrayList<>();

        @Override
        public void afterPropertiesSet() {
            callLog.add("afterPropertiesSet");
        }

        public void customInit() {
            callLog.add("customInit");
        }

        @Override
        public void destroy() {
            callLog.add("destroy");
        }

        public void customDestroy() {
            callLog.add("customDestroy");
        }

        public List<String> getCallLog() { return callLog; }
    }

    public static class AwareBean implements BeanNameAware, BeanFactoryAware {
        private String beanName;
        private org.springframework.beans.factory.BeanFactory beanFactory;

        @Override
        public void setBeanName(String name) { this.beanName = name; }

        @Override
        public void setBeanFactory(org.springframework.beans.factory.BeanFactory beanFactory) {
            this.beanFactory = beanFactory;
        }

        public String getBeanName() { return beanName; }
        public org.springframework.beans.factory.BeanFactory getBeanFactory() { return beanFactory; }
    }
}
