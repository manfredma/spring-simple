package org.springframework.aop.support;

import org.aspectj.weaver.tools.PointcutExpression;
import org.aspectj.weaver.tools.PointcutParser;
import org.aspectj.weaver.tools.PointcutPrimitive;
import org.springframework.aop.ClassFilter;
import org.springframework.aop.MethodMatcher;
import org.springframework.aop.Pointcut;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/**
 * AspectJ 表达式切点（AspectJExpressionPointcut），使用 AspectJ 的切点表达式语言进行匹配。
 * 同时实现了 {@link Pointcut}、{@link ClassFilter} 和 {@link MethodMatcher}。
 * <p>
 * 支持标准的 AspectJ 切点表达式，例如：
 * <pre>
 *     execution(* org.springframework..*Service.*(..))
 *     execution(public * com.example.service.UserService.*(..))
 * </pre>
 * <p>
 * {@link PointcutExpression} 采用延迟初始化策略，首次调用 matches 方法时才解析表达式。
 */
public class AspectJExpressionPointcut implements Pointcut, ClassFilter, MethodMatcher {

    /** AspectJ 切点解析器支持的切点原语集合 */
    private static final Set<PointcutPrimitive> SUPPORTED_PRIMITIVES = new HashSet<>();

    static {
        SUPPORTED_PRIMITIVES.add(PointcutPrimitive.EXECUTION);
        SUPPORTED_PRIMITIVES.add(PointcutPrimitive.ARGS);
        SUPPORTED_PRIMITIVES.add(PointcutPrimitive.REFERENCE);
        SUPPORTED_PRIMITIVES.add(PointcutPrimitive.THIS);
        SUPPORTED_PRIMITIVES.add(PointcutPrimitive.TARGET);
        SUPPORTED_PRIMITIVES.add(PointcutPrimitive.WITHIN);
        SUPPORTED_PRIMITIVES.add(PointcutPrimitive.AT_ANNOTATION);
        SUPPORTED_PRIMITIVES.add(PointcutPrimitive.AT_WITHIN);
        SUPPORTED_PRIMITIVES.add(PointcutPrimitive.AT_ARGS);
        SUPPORTED_PRIMITIVES.add(PointcutPrimitive.AT_TARGET);
    }

    /** AspectJ 切点表达式字符串 */
    private String expression;

    /** 延迟初始化的 AspectJ PointcutExpression 对象 */
    private PointcutExpression pointcutExpression;

    /**
     * 无参构造，允许后续通过 {@link #setExpression(String)} 设置表达式。
     */
    public AspectJExpressionPointcut() {
    }

    /**
     * 使用指定的 AspectJ 表达式构造切点。
     *
     * @param expression AspectJ 切点表达式（非 null，非空）
     */
    public AspectJExpressionPointcut(String expression) {
        this.expression = expression;
    }

    /**
     * 获取 AspectJ 切点表达式字符串。
     *
     * @return 切点表达式
     */
    public String getExpression() {
        return expression;
    }

    /**
     * 设置 AspectJ 切点表达式字符串，同时清除已缓存的 PointcutExpression。
     *
     * @param expression AspectJ 切点表达式
     */
    public void setExpression(String expression) {
        this.expression = expression;
        this.pointcutExpression = null;
    }

    /**
     * 延迟初始化并返回 {@link PointcutExpression} 对象。
     * 首次调用时解析 expression 字符串，后续调用直接返回缓存的对象。
     *
     * @return AspectJ PointcutExpression（非 null）
     * @throws IllegalStateException 若 expression 未设置
     */
    private PointcutExpression obtainPointcutExpression() {
        if (this.expression == null) {
            throw new IllegalStateException("Must set property 'expression' before attempting to match");
        }
        if (this.pointcutExpression == null) {
            ClassLoader classLoader = AspectJExpressionPointcut.class.getClassLoader();
            PointcutParser parser = PointcutParser
                    .getPointcutParserSupportingSpecifiedPrimitivesAndUsingSpecifiedClassLoaderForResolution(
                            SUPPORTED_PRIMITIVES, classLoader);
            this.pointcutExpression = parser.parsePointcutExpression(expression);
        }
        return this.pointcutExpression;
    }

    // ---- Pointcut 实现 ----

    @Override
    public ClassFilter getClassFilter() {
        return this;
    }

    @Override
    public MethodMatcher getMethodMatcher() {
        return this;
    }

    // ---- ClassFilter 实现 ----

    /**
     * 使用 AspectJ 表达式判断是否可能匹配给定类中的连接点。
     *
     * @param clazz 候选目标类
     * @return 若该类中可能存在匹配的连接点则返回 true
     */
    @Override
    public boolean matches(Class<?> clazz) {
        return obtainPointcutExpression().couldMatchJoinPointsInType(clazz);
    }

    // ---- MethodMatcher 实现 ----

    /**
     * 静态匹配：使用 AspectJ 表达式判断给定方法是否匹配。
     *
     * @param method      候选方法
     * @param targetClass 目标类
     * @return 方法是否匹配切点表达式
     */
    @Override
    public boolean matches(Method method, Class<?> targetClass) {
        return obtainPointcutExpression().matchesMethodExecution(method).alwaysMatches();
    }

    /**
     * 不需要运行时动态匹配，始终返回 false。
     *
     * @return false
     */
    @Override
    public boolean isRuntime() {
        return false;
    }

    /**
     * 运行时匹配（isRuntime() 返回 false，此方法不会被调用）。
     *
     * @param method      被调用的方法
     * @param targetClass 目标类
     * @param args        方法参数
     * @return 始终返回 false（此方法不应被调用）
     */
    @Override
    public boolean matches(Method method, Class<?> targetClass, Object... args) {
        return false;
    }

    @Override
    public String toString() {
        return "AspectJExpressionPointcut{expression='" + expression + "'}";
    }
}
