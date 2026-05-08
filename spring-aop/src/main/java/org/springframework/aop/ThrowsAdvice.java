package org.springframework.aop;

/**
 * 异常通知（ThrowsAdvice）标记接口，继承 {@link AfterAdvice}。
 * 在目标方法抛出异常时执行通知逻辑。
 * <p>
 * 实现此接口的类需要定义如下形式的方法（非接口方法，通过反射调用）：
 * <pre>
 *     void afterThrowing(Exception ex)
 *     void afterThrowing(RemoteException ex)
 *     void afterThrowing(Method method, Object[] args, Object target, Exception ex)
 *     void afterThrowing(Method method, Object[] args, Object target, ServletException ex)
 * </pre>
 * 前三个参数是可选的，只有在需要方法、参数或目标对象信息时才添加。
 * 最后一个参数是异常类型，必须是 {@link Throwable} 的子类。
 */
public interface ThrowsAdvice extends AfterAdvice {
}
