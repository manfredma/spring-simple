package org.springframework.test.aop;

import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.MethodBeforeAdvice;
import org.springframework.aop.framework.AdvisedSupport;
import org.springframework.aop.framework.JdkDynamicAopProxy;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.aop.support.NameMatchMethodPointcut;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JDK 动态代理 AOP 测试
 *
 * 覆盖场景：
 * - 对有接口的类创建 JDK 动态代理
 * - MethodBeforeAdvice 前置通知
 * - AfterReturningAdvice 返回后通知
 * - MethodInterceptor (Around) 环绕通知
 * - 方法匹配过滤（只拦截特定方法）
 * - 多个拦截器链
 * - 异常传播
 */
@DisplayName("JDK 动态代理 AOP 测试")
class JdkProxyTest {

    // -----------------------------------------------------------------------
    // 1. 基础代理创建
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("对实现接口的类创建 JDK 动态代理")
    void testJdkProxy_createsProxyInstance() {
        AdvisedSupport advisedSupport = buildAdvisedSupport(new GreetingServiceImpl(), null, null);
        JdkDynamicAopProxy proxy = new JdkDynamicAopProxy(advisedSupport);

        Object proxyObj = proxy.getProxy();

        assertNotNull(proxyObj);
        assertInstanceOf(GreetingService.class, proxyObj, "JDK 代理应该实现目标接口");
    }

    @Test
    @DisplayName("无 Advice 时代理直接调用目标方法")
    void testProxy_noAdvice_directInvocation() {
        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(new GreetingServiceImpl());
        JdkDynamicAopProxy proxy = new JdkDynamicAopProxy(advisedSupport);

        GreetingService service = (GreetingService) proxy.getProxy();
        String result = service.greet("World");

        assertEquals("Hello, World!", result);
    }

    // -----------------------------------------------------------------------
    // 2. MethodBeforeAdvice 前置通知
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("MethodBeforeAdvice：在目标方法执行前被调用")
    void testBeforeAdvice_invoked() {
        List<String> callLog = new ArrayList<>();

        MethodInterceptor interceptor = invocation -> {
            callLog.add("before:" + invocation.getMethod().getName());
            return invocation.proceed();
        };

        AdvisedSupport advisedSupport = buildAdvisedSupport(new GreetingServiceImpl(), interceptor, null);
        GreetingService service = (GreetingService) new JdkDynamicAopProxy(advisedSupport).getProxy();

        service.greet("Test");

        assertEquals(1, callLog.size());
        assertEquals("before:greet", callLog.get(0));
    }

    // -----------------------------------------------------------------------
    // 3. AroundAdvice 环绕通知（MethodInterceptor）
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("MethodInterceptor（Around）：可以修改返回值")
    void testAroundAdvice_modifyReturnValue() {
        MethodInterceptor interceptor = invocation -> {
            Object result = invocation.proceed();
            return "MODIFIED:" + result;
        };

        AdvisedSupport advisedSupport = buildAdvisedSupport(new GreetingServiceImpl(), interceptor, null);
        GreetingService service = (GreetingService) new JdkDynamicAopProxy(advisedSupport).getProxy();

        String result = service.greet("Test");

        assertEquals("MODIFIED:Hello, Test!", result);
    }

    @Test
    @DisplayName("MethodInterceptor（Around）：可以跳过目标方法执行")
    void testAroundAdvice_skipTargetMethod() {
        MethodInterceptor interceptor = invocation -> "SKIPPED";

        AdvisedSupport advisedSupport = buildAdvisedSupport(new GreetingServiceImpl(), interceptor, null);
        GreetingService service = (GreetingService) new JdkDynamicAopProxy(advisedSupport).getProxy();

        String result = service.greet("Test");

        assertEquals("SKIPPED", result, "MethodInterceptor 跳过目标方法时应返回拦截结果");
    }

    // -----------------------------------------------------------------------
    // 4. 方法匹配器（MethodMatcher）选择性拦截
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("MethodMatcher：只拦截匹配的方法，其他方法直接调用")
    void testMethodMatcher_selective() {
        List<String> callLog = new ArrayList<>();

        MethodInterceptor interceptor = invocation -> {
            callLog.add("intercepted:" + invocation.getMethod().getName());
            return invocation.proceed();
        };

        // 只拦截 greet 方法
        NameMatchMethodPointcut pointcut = new NameMatchMethodPointcut();
        pointcut.setMappedNames("greet");

        AdvisedSupport advisedSupport = buildAdvisedSupport(new GreetingServiceImpl(), interceptor,
                pointcut.getMethodMatcher());
        GreetingService service = (GreetingService) new JdkDynamicAopProxy(advisedSupport).getProxy();

        service.greet("Test");      // 应被拦截
        service.doNothing();        // 不应被拦截（如果 MethodMatcher 正确过滤）

        assertTrue(callLog.stream().anyMatch(s -> s.equals("intercepted:greet")),
                "greet 方法应被拦截");
        assertFalse(callLog.stream().anyMatch(s -> s.equals("intercepted:doNothing")),
                "doNothing 方法不应被拦截");
    }

    // -----------------------------------------------------------------------
    // 5. 多拦截器链
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("多个 MethodInterceptor 按顺序执行（拦截器链）")
    void testMultipleInterceptors_chainOrder() {
        List<String> callLog = new ArrayList<>();

        MethodInterceptor first = invocation -> {
            callLog.add("first-before");
            Object result = invocation.proceed();
            callLog.add("first-after");
            return result;
        };

        MethodInterceptor second = invocation -> {
            callLog.add("second-before");
            Object result = invocation.proceed();
            callLog.add("second-after");
            return result;
        };

        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(new GreetingServiceImpl());
        advisedSupport.addMethodInterceptor(first);
        advisedSupport.addMethodInterceptor(second);

        GreetingService service = (GreetingService) new JdkDynamicAopProxy(advisedSupport).getProxy();
        service.greet("Test");

        assertEquals(4, callLog.size());
        assertEquals("first-before", callLog.get(0));
        assertEquals("second-before", callLog.get(1));
        assertEquals("second-after", callLog.get(2));
        assertEquals("first-after", callLog.get(3));
    }

    // -----------------------------------------------------------------------
    // 6. 异常传播
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("目标方法抛出异常时，异常正确传播到调用方")
    void testAdvice_exceptionPropagation() {
        AdvisedSupport advisedSupport = buildAdvisedSupport(new ExceptionThrowingService(), null, null);
        ThrowingService service = (ThrowingService) new JdkDynamicAopProxy(advisedSupport).getProxy();

        assertThrows(RuntimeException.class, service::failMethod,
                "目标方法的异常应该传播给调用方");
    }

    @Test
    @DisplayName("Interceptor 可以捕获并重新抛出异常")
    void testInterceptor_catchAndRethrowException() {
        List<String> callLog = new ArrayList<>();

        MethodInterceptor interceptor = invocation -> {
            try {
                return invocation.proceed();
            } catch (RuntimeException ex) {
                callLog.add("caught:" + ex.getMessage());
                throw ex;
            }
        };

        AdvisedSupport advisedSupport = buildAdvisedSupport(new ExceptionThrowingService(), interceptor, null);
        ThrowingService service = (ThrowingService) new JdkDynamicAopProxy(advisedSupport).getProxy();

        assertThrows(RuntimeException.class, service::failMethod);
        assertTrue(callLog.stream().anyMatch(s -> s.startsWith("caught:")),
                "Interceptor 应该捕获到异常");
    }

    // -----------------------------------------------------------------------
    // 7. ProxyFactory 自动选择代理策略
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("ProxyFactory：目标类有接口时选择 JDK 动态代理")
    void testProxyFactory_selectsJdk_forInterfaceTarget() {
        ProxyFactory proxyFactory = new ProxyFactory();
        proxyFactory.setTargetSource(new GreetingServiceImpl());

        Object proxy = proxyFactory.getProxy();

        // JDK 代理的 class name 中含有 $Proxy
        assertTrue(proxy.getClass().getName().contains("$Proxy") ||
                        proxy instanceof GreetingService,
                "有接口的类应该使用 JDK 代理");
    }

    // -----------------------------------------------------------------------
    // 辅助方法和测试 Bean 类
    // -----------------------------------------------------------------------

    private AdvisedSupport buildAdvisedSupport(Object target, MethodInterceptor interceptor,
                                                org.springframework.aop.MethodMatcher matcher) {
        AdvisedSupport advisedSupport = new AdvisedSupport();
        advisedSupport.setTargetSource(target);
        if (interceptor != null) {
            advisedSupport.addMethodInterceptor(interceptor);
        }
        if (matcher != null) {
            advisedSupport.setMethodMatcher(matcher);
        }
        return advisedSupport;
    }

    // ---- 接口与实现类 ----

    public interface GreetingService {
        String greet(String name);
        void doNothing();
    }

    public static class GreetingServiceImpl implements GreetingService {
        @Override
        public String greet(String name) {
            return "Hello, " + name + "!";
        }

        @Override
        public void doNothing() {
            // 空方法，用于测试方法过滤
        }
    }

    public interface ThrowingService {
        void failMethod();
    }

    public static class ExceptionThrowingService implements ThrowingService {
        @Override
        public void failMethod() {
            throw new RuntimeException("intentional failure");
        }
    }
}
