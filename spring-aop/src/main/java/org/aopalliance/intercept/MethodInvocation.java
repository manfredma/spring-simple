package org.aopalliance.intercept;

import java.lang.reflect.Method;

/**
 * 方法调用（MethodInvocation）接口，描述对接口方法的调用。
 * 这是 AOP Alliance 标准接口。
 */
public interface MethodInvocation extends Invocation {

    /**
     * 返回被调用的方法。
     * 此方法是 {@link #getStaticPart()} 的友好替代，返回类型为 {@link Method}。
     *
     * @return 被调用的方法对象（非 null）
     */
    Method getMethod();
}
