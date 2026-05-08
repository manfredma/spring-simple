package org.aopalliance.intercept;

import java.lang.reflect.AccessibleObject;

/**
 * 连接点（Joinpoint）接口，代表程序执行过程中的一个可拦截的点。
 * 这是 AOP Alliance 标准接口。
 */
public interface Joinpoint {

    /**
     * 执行拦截器链中的下一个拦截器，或最终调用目标方法。
     *
     * @return 目标方法的返回值
     * @throws Throwable 目标方法抛出的任何异常
     */
    Object proceed() throws Throwable;

    /**
     * 返回持有当前连接点的对象（即目标对象）。
     *
     * @return 目标对象，静态方法时为 null
     */
    Object getThis();

    /**
     * 返回此连接点对应的静态部分（如 Method 或 Constructor）。
     *
     * @return 连接点的静态部分
     */
    AccessibleObject getStaticPart();
}
