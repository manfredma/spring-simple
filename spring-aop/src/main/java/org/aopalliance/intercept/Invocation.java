package org.aopalliance.intercept;

/**
 * 调用（Invocation）接口，扩展 Joinpoint，代表一次方法或构造函数的调用。
 * 这是 AOP Alliance 标准接口。
 */
public interface Invocation extends Joinpoint {

    /**
     * 以数组形式返回调用时传入的参数。
     *
     * @return 调用参数数组，无参数时返回空数组
     */
    Object[] getArguments();
}
