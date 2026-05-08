package org.springframework.test.aop;

import org.aopalliance.intercept.MethodInterceptor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.AdvisedSupport;
import org.springframework.aop.framework.CglibAopProxy;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.aop.support.NameMatchMethodPointcut;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CGLIB 代理 AOP 测试
 *
 * 覆盖场景：
 * - 对无接口类创建 CGLIB 代理
 * - 代理实例是目标类的子类
 * - BeforeAdvice、AroundAdvice 通知
 * - 方法名匹配过滤
 * - 异常传播
 * - ProxyFactory 自动选择 CGLIB
 */
@DisplayName("CGLIB 代理 AOP 测试")
class CglibProxyTest {

    // -----------------------------------------------------------------------
    // 1. 基础代理创建
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("对无接口的类创建 CGLIB 代理")
    void testCglibProxy_noInterface() {
        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(new PlainService());

        CglibAopProxy proxy = new CglibAopProxy(advisedSupport);
        Object proxyObj = proxy.getProxy();

        assertNotNull(proxyObj);
        assertInstanceOf(PlainService.class, proxyObj,
                "CGLIB 代理是目标类的子类，应 instanceof 目标类");
    }

    @Test
    @DisplayName("CGLIB 代理对象 instanceof 目标类（子类继承关系）")
    void testCglibProxy_instanceofTargetClass() {
        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(new PlainService());

        Object proxy = new CglibAopProxy(advisedSupport).getProxy();

        assertInstanceOf(PlainService.class, proxy);
    }

    // -----------------------------------------------------------------------
    // 2. Around 通知
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("CGLIB AroundAdvice：在目标方法前后执行逻辑")
    void testCglibProxy_aroundAdvice() {
        List<String> callLog = new ArrayList<>();

        MethodInterceptor interceptor = invocation -> {
            callLog.add("before");
            Object result = invocation.proceed();
            callLog.add("after");
            return result;
        };

        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(new PlainService());
        advisedSupport.addMethodInterceptor(interceptor);

        PlainService service = (PlainService) new CglibAopProxy(advisedSupport).getProxy();
        service.doWork();

        assertEquals(2, callLog.size());
        assertEquals("before", callLog.get(0));
        assertEquals("after", callLog.get(1));
    }

    @Test
    @DisplayName("CGLIB AroundAdvice：可以修改返回值")
    void testCglibProxy_modifyReturnValue() {
        MethodInterceptor interceptor = invocation -> {
            Object result = invocation.proceed();
            return "MODIFIED:" + result;
        };

        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(new PlainService());
        advisedSupport.addMethodInterceptor(interceptor);

        PlainService service = (PlainService) new CglibAopProxy(advisedSupport).getProxy();
        String result = service.getMessage();

        assertEquals("MODIFIED:original-message", result);
    }

    // -----------------------------------------------------------------------
    // 3. 方法匹配过滤
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("CGLIB MethodMatcher：只拦截匹配的方法")
    void testCglibProxy_methodMatcher_selective() {
        List<String> callLog = new ArrayList<>();

        MethodInterceptor interceptor = invocation -> {
            callLog.add("intercepted:" + invocation.getMethod().getName());
            return invocation.proceed();
        };

        NameMatchMethodPointcut pointcut = new NameMatchMethodPointcut();
        pointcut.setMappedNames("getMessage");

        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(new PlainService());
        advisedSupport.addMethodInterceptor(interceptor);
        advisedSupport.setMethodMatcher(pointcut.getMethodMatcher());

        PlainService service = (PlainService) new CglibAopProxy(advisedSupport).getProxy();
        service.getMessage();   // 应被拦截
        service.doWork();       // 不应被拦截

        assertTrue(callLog.stream().anyMatch(s -> s.equals("intercepted:getMessage")),
                "getMessage 应该被拦截");
        assertFalse(callLog.stream().anyMatch(s -> s.equals("intercepted:doWork")),
                "doWork 不应该被拦截");
    }

    // -----------------------------------------------------------------------
    // 4. 对实现接口的类强制使用 CGLIB
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("对实现了接口的类强制 CGLIB 代理（proxyTargetClass=true）")
    void testCglibProxy_withInterface_proxyTargetClass() {
        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(new ServiceWithInterface());
        advisedSupport.setProxyTargetClass(true); // 强制 CGLIB

        Object proxy = new CglibAopProxy(advisedSupport).getProxy();

        assertNotNull(proxy);
        assertInstanceOf(ServiceWithInterface.class, proxy,
                "强制 CGLIB 时，代理应该是目标类的子类");
    }

    // -----------------------------------------------------------------------
    // 5. 异常传播
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("CGLIB：目标方法抛出异常时正确传播")
    void testCglibProxy_exceptionPropagation() {
        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(new FailingService());

        FailingService service = (FailingService) new CglibAopProxy(advisedSupport).getProxy();

        assertThrows(RuntimeException.class, service::fail,
                "目标方法异常应传播给调用方");
    }

    // -----------------------------------------------------------------------
    // 6. ProxyFactory 自动选择 CGLIB
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("ProxyFactory：目标类无接口时自动选择 CGLIB")
    void testProxyFactory_selectsCglib_forNoInterfaceTarget() {
        ProxyFactory proxyFactory = new ProxyFactory();
        proxyFactory.setTargetSource(new PlainService());

        Object proxy = proxyFactory.getProxy();

        // CGLIB 生成的类名含 $$EnhancerByCGLIB 或 $$EnhancerBySpringCGLIB
        assertNotNull(proxy);
        assertInstanceOf(PlainService.class, proxy, "无接口类应使用 CGLIB 代理");
    }

    // -----------------------------------------------------------------------
    // 测试 Bean 类
    // -----------------------------------------------------------------------

    /** 无接口的普通类（CGLIB 代理场景） */
    public static class PlainService {
        public String getMessage() {
            return "original-message";
        }

        public void doWork() {
            // 空方法
        }
    }

    /** 实现了接口的类（强制 CGLIB 测试） */
    public interface SomeInterface {
        String doSomething();
    }

    public static class ServiceWithInterface implements SomeInterface {
        @Override
        public String doSomething() {
            return "done";
        }
    }

    /** 抛出异常的 Service */
    public static class FailingService {
        public void fail() {
            throw new RuntimeException("CGLIB proxy exception test");
        }
    }
}
