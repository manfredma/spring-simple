# Mini-Spring 系统架构设计文档

> 版本：1.0.0  
> 日期：2026-05-08  
> 作者：架构师（Architect Agent）

---

## 目录

1. [整体架构概览](#1-整体架构概览)
2. [模块依赖关系](#2-模块依赖关系)
3. [spring-core — 核心工具层](#3-spring-core--核心工具层)
4. [spring-beans — IoC 容器层](#4-spring-beans--ioc-容器层)
5. [spring-context — 应用上下文层](#5-spring-context--应用上下文层)
6. [spring-aop — 动态代理层](#6-spring-aop--动态代理层)
7. [spring-tx — 事务管理层](#7-spring-tx--事务管理层)
8. [三级缓存机制详解](#8-三级缓存机制详解)
9. [AOP 代理创建流程](#9-aop-代理创建流程)
10. [事务传播机制设计](#10-事务传播机制设计)
11. [关键接口 Java 签名](#11-关键接口-java-签名)
12. [完整类图](#12-完整类图)

---

## 1. 整体架构概览

```
┌─────────────────────────────────────────────────────────────────┐
│                        spring-test                              │
│              (集成测试 / 示例 Demo)                               │
└─────────────────────┬───────────────────────────────────────────┘
                       │ depends on all
┌─────────────────────▼───────────────────────────────────────────┐
│                      spring-context                             │
│  ApplicationContext / AnnotationConfigApplicationContext        │
│  ClassPathScanningCandidateComponentProvider / @ComponentScan   │
│  ApplicationEvent / ApplicationListener / ApplicationEventPublisher│
└─────────┬────────────────────────────────────────────┬──────────┘
          │ depends on                                 │ depends on
┌─────────▼──────────┐                    ┌────────────▼──────────┐
│   spring-beans     │                    │     spring-aop        │
│  BeanFactory       │                    │  AopProxy             │
│  BeanDefinition    │◄───────────────────│  AdvisedSupport       │
│  DefaultListable-  │   Bean creation    │  JdkDynamicAopProxy   │
│  BeanFactory       │   + post-process   │  CglibAopProxy        │
│  AbstractBeanFact- │                    └────────────┬──────────┘
│  ory (三级缓存)    │                                  │ depends on
└─────────┬──────────┘                    ┌────────────▼──────────┐
          │ depends on                    │     spring-tx         │
┌─────────▼──────────┐                   │  TransactionManager   │
│   spring-core      │                   │  TransactionDefinition │
│  ClassUtils        │                   │  @Transactional AOP   │
│  ReflectionUtils   │                   │  Advisor              │
│  StringUtils       │                   └───────────────────────┘
│  Assert            │
│  Resource / IO     │
└────────────────────┘
```

---

## 2. 模块依赖关系

| 模块 | 依赖 | 说明 |
|------|------|------|
| spring-core | 无 | 最底层，纯工具类 |
| spring-beans | spring-core | BeanFactory + 依赖注入 |
| spring-aop | spring-beans, spring-core | 代理机制 |
| spring-tx | spring-aop, spring-beans | 事务通过 AOP 实现 |
| spring-context | spring-beans, spring-aop, spring-tx | 完整应用上下文 |
| spring-test | 所有模块 | 测试示例 |

Maven 多模块根 pom 依赖链：
```
spring-core ← spring-beans ← spring-aop ← spring-tx ← spring-context ← spring-test
```

---

## 3. spring-core — 核心工具层

### 3.1 包结构

```
org.springframework.core
├── annotation/
│   ├── AliasFor.java               # 注解别名
│   └── AnnotationUtils.java        # 注解工具
├── io/
│   ├── Resource.java               # 资源抽象接口
│   ├── ClassPathResource.java      # classpath 资源
│   └── FileSystemResource.java     # 文件系统资源
└── util/
    ├── Assert.java                 # 断言工具
    ├── ClassUtils.java             # 类工具（isAssignable、forName 等）
    ├── ReflectionUtils.java        # 反射工具（field/method 遍历）
    └── StringUtils.java            # 字符串工具
```

### 3.2 核心设计点

- **Resource 抽象**：统一文件/classpath/URL 资源的读取方式，后续 XML/注解配置解析依赖此接口。
- **ReflectionUtils**：封装字段注入、方法调用的反射操作，Bean 属性注入的底层支撑。

---

## 4. spring-beans — IoC 容器层

### 4.1 包结构

```
org.springframework.beans
├── factory/
│   ├── BeanFactory.java                     # 顶层 IoC 接口
│   ├── HierarchicalBeanFactory.java         # 支持父容器
│   ├── ListableBeanFactory.java             # 枚举 Bean 列表
│   ├── ConfigurableBeanFactory.java         # 可配置 BeanFactory
│   ├── ConfigurableListableBeanFactory.java # 完整可配置接口
│   ├── ObjectFactory.java                   # 三级缓存中的 ObjectFactory
│   ├── support/
│   │   ├── BeanDefinition.java              # Bean 元数据
│   │   ├── BeanDefinitionRegistry.java      # 注册表接口
│   │   ├── RootBeanDefinition.java          # 运行时 BeanDefinition
│   │   ├── AbstractBeanFactory.java         # 三级缓存 + 模板方法
│   │   ├── AbstractAutowireCapableBeanFactory.java  # 实例化 + 属性注入
│   │   └── DefaultListableBeanFactory.java  # 完整实现
│   └── config/
│       ├── BeanFactoryPostProcessor.java    # 容器后处理器
│       └── BeanPostProcessor.java           # Bean 后处理器
├── PropertyValues.java                      # 属性值集合
├── PropertyValue.java                       # 单个属性值
├── BeanWrapper.java                         # Bean 包装器（属性访问）
└── BeanInstantiationException.java          # 实例化异常
```

### 4.2 Bean 生命周期流程

```
getBean(beanName)
    │
    ├── 1. getSingleton(beanName) → 从一/二/三级缓存查找
    │          └── 命中 → 返回
    │
    ├── 2. BeanDefinition 查找（含父容器委托）
    │
    ├── 3. createBean(beanName, mbd)
    │       │
    │       ├── 3.1 resolveBeforeInstantiation → InstantiationAwareBeanPostProcessor
    │       │         └── 若返回非 null → 直接返回代理（短路）
    │       │
    │       ├── 3.2 instantiateBean → 构造函数实例化（CGLIB 或反射）
    │       │
    │       ├── 3.3 addSingletonFactory(beanName, () -> getEarlyBeanReference)
    │       │         └── 将 ObjectFactory 放入三级缓存（解决循环依赖）
    │       │
    │       ├── 3.4 populateBean → 属性注入
    │       │       ├── @Autowired 字段/方法注入
    │       │       └── PropertyValues 注入
    │       │
    │       ├── 3.5 initializeBean
    │       │       ├── Aware 回调（BeanNameAware、BeanFactoryAware 等）
    │       │       ├── BeanPostProcessor.postProcessBeforeInitialization
    │       │       ├── InitializingBean.afterPropertiesSet / @PostConstruct / init-method
    │       │       └── BeanPostProcessor.postProcessAfterInitialization（AOP 代理在此创建）
    │       │
    │       └── 3.6 registerDisposableBean（@PreDestroy / DisposableBean）
    │
    └── 4. addSingleton → 放入一级缓存，清除二/三级缓存
```

### 4.3 BeanDefinition 核心字段

| 字段 | 类型 | 说明 |
|------|------|------|
| beanClassName | String | Bean 类的全限定名 |
| scope | String | singleton / prototype |
| lazyInit | boolean | 是否懒加载 |
| dependsOn | String[] | 强依赖顺序 |
| constructorArgumentValues | ConstructorArgumentValues | 构造参数 |
| propertyValues | MutablePropertyValues | 属性值 |
| initMethodName | String | init 方法名 |
| destroyMethodName | String | destroy 方法名 |
| primary | boolean | 是否主候选 |
| factoryBeanName | String | FactoryBean 名称 |

---

## 5. spring-context — 应用上下文层

### 5.1 包结构

```
org.springframework.context
├── ApplicationContext.java                  # 应用上下文顶层接口
├── ConfigurableApplicationContext.java      # 可配置上下文
├── ApplicationEvent.java                    # 事件基类
├── ApplicationListener.java                 # 监听器接口
├── ApplicationEventPublisher.java           # 事件发布接口
├── annotation/
│   ├── AnnotationConfigApplicationContext.java  # 注解驱动上下文（主入口）
│   ├── ClassPathScanningCandidateComponentProvider.java  # 类路径扫描
│   ├── ComponentScan.java                   # @ComponentScan
│   ├── Configuration.java                   # @Configuration
│   ├── Bean.java                            # @Bean
│   ├── Component.java                       # @Component
│   ├── Service.java                         # @Service
│   ├── Repository.java                      # @Repository
│   └── Controller.java                      # @Controller
├── support/
│   ├── AbstractApplicationContext.java      # 模板：refresh() 流程
│   ├── GenericApplicationContext.java       # 通用上下文
│   └── ApplicationContextAwareProcessor.java  # ApplicationContextAware 注入
└── event/
    ├── ContextRefreshedEvent.java
    ├── ContextClosedEvent.java
    └── SimpleApplicationEventMulticaster.java
```

### 5.2 refresh() 核心流程

```
AbstractApplicationContext.refresh()
    │
    ├── 1. prepareRefresh()            → 设置 active 标志、初始化属性源
    ├── 2. obtainFreshBeanFactory()    → 创建/刷新 BeanFactory，加载 BeanDefinition
    ├── 3. prepareBeanFactory()        → 注册内置 BeanPostProcessor（ApplicationContextAwareProcessor）
    ├── 4. postProcessBeanFactory()    → 子类扩展点
    ├── 5. invokeBeanFactoryPostProcessors() → 执行 BeanFactoryPostProcessor（如 ConfigurationClassPostProcessor）
    ├── 6. registerBeanPostProcessors() → 注册 BeanPostProcessor
    ├── 7. initMessageSource()         → 国际化（简化版可跳过）
    ├── 8. initApplicationEventMulticaster() → 事件广播器
    ├── 9. onRefresh()                 → 子类扩展（WebApplicationContext 在此启动 Servlet）
    ├── 10. registerListeners()        → 注册 ApplicationListener
    ├── 11. finishBeanFactoryInitialization() → 实例化所有非懒加载单例
    └── 12. finishRefresh()            → 发布 ContextRefreshedEvent
```

---

## 6. spring-aop — 动态代理层

### 6.1 包结构

```
org.springframework.aop
├── Pointcut.java                    # 切点接口（ClassFilter + MethodMatcher）
├── ClassFilter.java                 # 类过滤器
├── MethodMatcher.java               # 方法匹配器
├── Advisor.java                     # 通知者（Pointcut + Advice 封装）
├── PointcutAdvisor.java             # 带切点的 Advisor
├── BeforeAdvice.java                # 前置通知标记接口
├── AfterAdvice.java                 # 后置通知标记接口
├── MethodBeforeAdvice.java          # 方法前置通知
├── AfterReturningAdvice.java        # 返回后通知
├── ThrowsAdvice.java                # 异常通知
├── framework/
│   ├── AopProxy.java                # 代理工厂接口
│   ├── AopProxyFactory.java         # 代理工厂
│   ├── DefaultAopProxyFactory.java  # 决策：JDK vs CGLIB
│   ├── JdkDynamicAopProxy.java      # JDK 动态代理实现
│   ├── CglibAopProxy.java           # CGLIB 代理实现
│   ├── AdvisedSupport.java          # 代理配置中心（目标对象 + Advisor 列表）
│   ├── ProxyFactory.java            # 编程式代理创建入口
│   └── ReflectiveMethodInvocation.java  # 拦截器链执行
├── support/
│   ├── AbstractBeanFactoryPointcutAdvisor.java
│   ├── DefaultPointcutAdvisor.java
│   ├── NameMatchMethodPointcut.java # 方法名匹配切点
│   └── AspectJExpressionPointcut.java  # AspectJ 表达式切点
└── autoproxy/
    ├── BeanNameAutoProxyCreator.java    # 按 Bean 名称自动代理
    └── AbstractAutoProxyCreator.java    # BeanPostProcessor，自动创建代理
```

### 6.2 JDK vs CGLIB 选择策略

```
DefaultAopProxyFactory.createAopProxy(AdvisedSupport config)
    │
    ├── 条件A：config.isOptimize() || config.isProxyTargetClass() || 无接口
    │         └── 目标类是接口 || 目标类是 Proxy 类 → JdkDynamicAopProxy
    │         └── 否则 → CglibAopProxy
    │
    └── 条件B：目标类实现了至少一个接口
              └── JdkDynamicAopProxy（默认）
              └── 无接口 → CglibAopProxy
```

| 维度 | JDK 动态代理 | CGLIB |
|------|-------------|-------|
| 要求 | 目标类必须实现接口 | 目标类不能是 final |
| 原理 | java.lang.reflect.Proxy + InvocationHandler | ASM 字节码，生成子类 |
| 性能 | 反射调用，略慢 | 字节码直接调用，略快 |
| Spring 默认 | 有接口时用 | proxyTargetClass=true 时用 |

---

## 7. spring-tx — 事务管理层

### 7.1 包结构

```
org.springframework.transaction
├── PlatformTransactionManager.java      # 事务管理器顶层接口
├── TransactionDefinition.java           # 事务定义（传播、隔离级别、超时）
├── TransactionStatus.java               # 事务运行状态
├── TransactionException.java            # 事务异常基类
├── annotation/
│   ├── Transactional.java               # @Transactional 注解
│   ├── EnableTransactionManagement.java # 开启声明式事务
│   └── TransactionManagementConfigurer.java
├── support/
│   ├── AbstractPlatformTransactionManager.java  # 模板方法：getTransaction/commit/rollback
│   ├── DataSourceTransactionManager.java        # JDBC 事务管理器
│   ├── TransactionSynchronizationManager.java   # ThreadLocal 绑定连接/资源
│   └── DefaultTransactionStatus.java
└── interceptor/
    ├── TransactionInterceptor.java      # AOP 拦截器，核心事务逻辑
    ├── TransactionAttributeSource.java  # 读取事务属性（注解/XML）
    ├── AnnotationTransactionAttributeSource.java
    └── BeanFactoryTransactionAttributeSourceAdvisor.java  # 事务 Advisor
```

---

## 8. 三级缓存机制详解

### 8.1 三级缓存数据结构

```java
// 位于 DefaultSingletonBeanRegistry（AbstractBeanFactory 父类）

/** 一级缓存：完整单例 Bean（完全初始化） */
private final Map<String, Object> singletonObjects = new ConcurrentHashMap<>(256);

/** 二级缓存：早期暴露对象（已实例化但未属性注入，可能是代理） */
private final Map<String, Object> earlySingletonObjects = new ConcurrentHashMap<>(16);

/** 三级缓存：ObjectFactory，用于生成早期引用（支持 AOP 代理） */
private final Map<String, ObjectFactory<?>> singletonFactories = new HashMap<>(16);
```

### 8.2 循环依赖解决流程

场景：A 依赖 B，B 依赖 A（均为 singleton，非构造注入）

```
createBean("A")
    │
    ├── 实例化 A（new A()，此时 A 未完成属性注入）
    ├── addSingletonFactory("A", () -> getEarlyBeanReference(A))  ← 放入三级缓存
    │
    ├── populateBean(A) → 发现依赖 B → getBean("B")
    │       │
    │       ├── createBean("B")
    │       │       │
    │       │       ├── 实例化 B
    │       │       ├── addSingletonFactory("B", () -> getEarlyBeanReference(B))
    │       │       │
    │       │       ├── populateBean(B) → 发现依赖 A → getBean("A")
    │       │       │       │
    │       │       │       └── getSingleton("A"):
    │       │       │               一级缓存：无
    │       │       │               二级缓存：无
    │       │       │               三级缓存：有 ObjectFactory
    │       │       │                   → 调用 ObjectFactory.getObject()
    │       │       │                   → 若有 AOP，此处生成 A 的代理对象
    │       │       │                   → 放入二级缓存，删除三级缓存
    │       │       │                   → 返回 A 的早期引用（可能是代理）
    │       │       │
    │       │       ├── B 属性注入完成（持有 A 的早期引用）
    │       │       ├── initializeBean(B)
    │       │       └── addSingleton("B") → 放入一级缓存
    │       │
    │       └── B 创建完成，返回给 A
    │
    ├── A 属性注入完成（持有 B 的引用）
    ├── initializeBean(A) → BeanPostProcessor.postProcessAfterInitialization
    │       └── 注意：若 A 已在二级缓存中作为代理暴露，此处不再重复创建代理
    │           （AbstractAutoProxyCreator 会检查 earlyProxyReferences）
    │
    └── addSingleton("A") → 放入一级缓存（使用二级缓存中的代理对象）
```

### 8.3 为什么需要三级缓存而不是两级？

- **二级缓存无法解决 AOP + 循环依赖的组合场景**。
- 三级缓存的 `ObjectFactory` 是一个 Lambda，**延迟决策**是否需要创建代理。
  - 无 AOP：`ObjectFactory.getObject()` 直接返回原始对象。
  - 有 AOP：调用 `AbstractAutoProxyCreator.getEarlyBeanReference()` 创建代理。
- 这样避免了在 Bean 未完成属性注入时就强制创建代理的时序问题。

### 8.4 不支持的循环依赖场景

| 场景 | 是否支持 | 原因 |
|------|----------|------|
| 构造注入循环依赖 | ❌ 不支持 | 无法先实例化后注入 |
| prototype 循环依赖 | ❌ 不支持 | prototype 不缓存 |
| singleton 字段/setter 循环依赖 | ✅ 支持 | 三级缓存机制 |

---

## 9. AOP 代理创建流程

### 9.1 自动代理创建（AbstractAutoProxyCreator）

```
AbstractAutoProxyCreator extends BeanPostProcessor
    │
    └── postProcessAfterInitialization(bean, beanName)
            │
            ├── 1. 检查 earlyProxyReferences（避免循环依赖重复代理）
            │
            ├── 2. wrapIfNecessary(bean, beanName)
            │       │
            │       ├── 查找匹配的 Advisor（遍历容器中所有 Advisor Bean）
            │       │       └── PointcutAdvisor.getPointcut().matches(targetClass)
            │       │
            │       ├── 无匹配 Advisor → 返回原始 bean
            │       │
            │       └── 有匹配 Advisor → createProxy(...)
            │               │
            │               ├── 构造 AdvisedSupport（目标对象 + Advisors）
            │               ├── ProxyFactory.getProxy()
            │               │       └── DefaultAopProxyFactory.createAopProxy()
            │               │               ├── 有接口 → JdkDynamicAopProxy
            │               │               └── 无接口 → CglibAopProxy
            │               └── 返回代理对象
            │
            └── getEarlyBeanReference(bean, beanName)  ← 三级缓存调用路径
                    └── 同上（提前创建代理，存入 earlyProxyReferences）
```

### 9.2 JdkDynamicAopProxy 拦截链执行

```
代理对象.method(args)
    │
    └── JdkDynamicAopProxy.invoke(proxy, method, args)
            │
            ├── 获取匹配当前方法的拦截器链（AdvisedSupport.getInterceptorsAndDynamicInterceptionAdvice）
            │
            ├── 链为空 → 直接反射调用目标方法
            │
            └── 链非空 → new ReflectiveMethodInvocation(proxy, target, method, args, chain).proceed()
                    │
                    └── 递归执行拦截器链
                            ├── MethodBeforeAdvice → 前置逻辑
                            ├── 调用 target.method()（proceed 到链末尾）
                            ├── AfterReturningAdvice → 返回后逻辑
                            └── ThrowsAdvice → 异常逻辑
```

### 9.3 AspectJ 切点匹配

```
AspectJExpressionPointcut
    │
    ├── ClassFilter.matches(Class<?> clazz)
    │       └── AspectJ PointcutExpression.couldMatchJoinPointsInType(clazz)
    │
    └── MethodMatcher.matches(Method method, Class<?> targetClass)
            └── AspectJ PointcutExpression.matchesMethodExecution(method)
```

---

## 10. 事务传播机制设计

### 10.1 传播级别定义

| 常量 | 值 | 行为 |
|------|-----|------|
| PROPAGATION_REQUIRED | 0 | 有事务则加入，无则新建（默认） |
| PROPAGATION_SUPPORTS | 1 | 有事务则加入，无则非事务执行 |
| PROPAGATION_MANDATORY | 2 | 必须在事务中，否则抛异常 |
| PROPAGATION_REQUIRES_NEW | 3 | 挂起当前事务，新建事务 |
| PROPAGATION_NOT_SUPPORTED | 4 | 挂起当前事务，非事务执行 |
| PROPAGATION_NEVER | 5 | 必须非事务，否则抛异常 |
| PROPAGATION_NESTED | 6 | 嵌套事务（Savepoint） |

### 10.2 事务执行流程（REQUIRED 为例）

```
TransactionInterceptor.invoke(MethodInvocation invocation)
    │
    ├── 1. 获取事务属性：TransactionAttributeSource.getTransactionAttribute(method, targetClass)
    │
    ├── 2. AbstractPlatformTransactionManager.getTransaction(definition)
    │       │
    │       ├── 检查当前线程是否有活跃事务（TransactionSynchronizationManager）
    │       │
    │       ├── REQUIRED：
    │       │       ├── 有事务 → 加入（返回已有 TransactionStatus，savepoint=null）
    │       │       └── 无事务 → 开启新事务
    │       │               ├── DataSource.getConnection()
    │       │               ├── connection.setAutoCommit(false)
    │       │               └── TransactionSynchronizationManager.bindResource(ds, connectionHolder)
    │       │
    │       └── REQUIRES_NEW：
    │               ├── 有事务 → 挂起（suspend：解绑当前 ConnectionHolder）
    │               └── 开启新事务（同上）
    │
    ├── 3. 执行目标方法 invocation.proceed()
    │
    ├── 4. 成功 → commitTransactionAfterReturning(txInfo)
    │       └── transactionManager.commit(status)
    │               └── connection.commit() → 归还连接池
    │
    └── 5. 异常 → completeTransactionAfterThrowing(txInfo, ex)
            ├── 异常匹配 rollbackFor → connection.rollback()
            └── 不匹配 → connection.commit()（注意：异常仍会继续抛出）
```

### 10.3 ThreadLocal 资源绑定

```
TransactionSynchronizationManager（全部 ThreadLocal）
    │
    ├── resources: Map<Object, Object>     // DataSource → ConnectionHolder
    ├── synchronizations: Set<TransactionSynchronization>  // 事务回调
    ├── currentTransactionName: String
    ├── currentTransactionReadOnly: boolean
    ├── currentTransactionIsolationLevel: Integer
    └── actualTransactionActive: boolean
```

---

## 11. 关键接口 Java 签名

### 11.1 spring-core

```java
package org.springframework.core.io;

public interface Resource {
    boolean exists();
    InputStream getInputStream() throws IOException;
    URL getURL() throws IOException;
    String getFilename();
    String getDescription();
}

package org.springframework.core.util;

public abstract class ReflectionUtils {
    public static void doWithFields(Class<?> clazz, FieldCallback fc, FieldFilter ff);
    public static void doWithMethods(Class<?> clazz, MethodCallback mc, MethodFilter mf);
    public static void makeAccessible(Field field);
    public static void makeAccessible(Method method);
    public static Object invokeMethod(Method method, Object target, Object... args);
    public static Field findField(Class<?> clazz, String name, Class<?> type);
    public static Method findMethod(Class<?> clazz, String name, Class<?>... paramTypes);
}
```

### 11.2 spring-beans

```java
package org.springframework.beans.factory;

public interface BeanFactory {
    Object getBean(String name) throws BeansException;
    <T> T getBean(String name, Class<T> requiredType) throws BeansException;
    <T> T getBean(Class<T> requiredType) throws BeansException;
    boolean containsBean(String name);
    boolean isSingleton(String name) throws NoSuchBeanDefinitionException;
    boolean isPrototype(String name) throws NoSuchBeanDefinitionException;
    Class<?> getType(String name) throws NoSuchBeanDefinitionException;
}

public interface ListableBeanFactory extends BeanFactory {
    boolean containsBeanDefinition(String beanName);
    int getBeanDefinitionCount();
    String[] getBeanDefinitionNames();
    String[] getBeanNamesForType(Class<?> type);
    <T> Map<String, T> getBeansOfType(Class<T> type) throws BeansException;
    String[] getBeanNamesForAnnotation(Class<? extends Annotation> annotationType);
    Map<String, Object> getBeansWithAnnotation(Class<? extends Annotation> annotationType);
}

public interface ConfigurableBeanFactory extends HierarchicalBeanFactory {
    void setBeanClassLoader(ClassLoader beanClassLoader);
    void addBeanPostProcessor(BeanPostProcessor beanPostProcessor);
    void registerSingleton(String beanName, Object singletonObject);
    void destroySingletons();
}

package org.springframework.beans.factory.support;

public interface BeanDefinitionRegistry {
    void registerBeanDefinition(String beanName, BeanDefinition beanDefinition);
    void removeBeanDefinition(String beanName) throws NoSuchBeanDefinitionException;
    BeanDefinition getBeanDefinition(String beanName) throws NoSuchBeanDefinitionException;
    boolean containsBeanDefinition(String beanName);
    String[] getBeanDefinitionNames();
}

public interface BeanDefinition extends AttributeAccessor {
    String SCOPE_SINGLETON = "singleton";
    String SCOPE_PROTOTYPE = "prototype";

    void setBeanClassName(String beanClassName);
    String getBeanClassName();
    void setScope(String scope);
    String getScope();
    boolean isSingleton();
    boolean isPrototype();
    void setLazyInit(boolean lazyInit);
    boolean isLazyInit();
    void setDependsOn(String... dependsOn);
    String[] getDependsOn();
    ConstructorArgumentValues getConstructorArgumentValues();
    MutablePropertyValues getPropertyValues();
    void setInitMethodName(String initMethodName);
    String getInitMethodName();
    void setDestroyMethodName(String destroyMethodName);
    String getDestroyMethodName();
}

package org.springframework.beans.factory.config;

public interface BeanPostProcessor {
    default Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        return bean;
    }
    default Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        return bean;
    }
}

public interface BeanFactoryPostProcessor {
    void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException;
}

public interface InstantiationAwareBeanPostProcessor extends BeanPostProcessor {
    default Object postProcessBeforeInstantiation(Class<?> beanClass, String beanName) throws BeansException {
        return null;
    }
    default boolean postProcessAfterInstantiation(Object bean, String beanName) throws BeansException {
        return true;
    }
    default PropertyValues postProcessProperties(PropertyValues pvs, Object bean, String beanName) throws BeansException {
        return pvs;
    }
}

public interface SmartInstantiationAwareBeanPostProcessor extends InstantiationAwareBeanPostProcessor {
    default Object getEarlyBeanReference(Object bean, String beanName) throws BeansException {
        return bean;
    }
}
```

### 11.3 spring-context

```java
package org.springframework.context;

public interface ApplicationContext extends ListableBeanFactory,
        HierarchicalBeanFactory, ApplicationEventPublisher {
    String getId();
    String getApplicationName();
    String getDisplayName();
    long getStartupDate();
    ApplicationContext getParent();
}

public interface ConfigurableApplicationContext extends ApplicationContext, Lifecycle {
    void setParent(ApplicationContext parent);
    void addBeanFactoryPostProcessor(BeanFactoryPostProcessor postProcessor);
    void addApplicationListener(ApplicationListener<?> listener);
    void refresh() throws BeansException, IllegalStateException;
    void close();
    boolean isActive();
    ConfigurableListableBeanFactory getBeanFactory() throws IllegalStateException;
}

public interface ApplicationEventPublisher {
    void publishEvent(ApplicationEvent event);
    void publishEvent(Object event);
}

@FunctionalInterface
public interface ApplicationListener<E extends ApplicationEvent> extends EventListener {
    void onApplicationEvent(E event);
}
```

### 11.4 spring-aop

```java
package org.springframework.aop;

public interface Pointcut {
    ClassFilter getClassFilter();
    MethodMatcher getMethodMatcher();
    Pointcut TRUE = TruePointcut.INSTANCE;
}

public interface ClassFilter {
    boolean matches(Class<?> clazz);
    ClassFilter TRUE = TrueClassFilter.INSTANCE;
}

public interface MethodMatcher {
    boolean matches(Method method, Class<?> targetClass);
    boolean isRuntime();
    boolean matches(Method method, Class<?> targetClass, Object... args);
    MethodMatcher TRUE = TrueMethodMatcher.INSTANCE;
}

public interface Advisor {
    Advice getAdvice();
    boolean isPerInstance();
}

public interface PointcutAdvisor extends Advisor {
    Pointcut getPointcut();
}

public interface MethodBeforeAdvice extends BeforeAdvice {
    void before(Method method, Object[] args, Object target) throws Throwable;
}

public interface AfterReturningAdvice extends AfterAdvice {
    void afterReturning(Object returnValue, Method method, Object[] args, Object target) throws Throwable;
}

package org.springframework.aop.framework;

public interface AopProxy {
    Object getProxy();
    Object getProxy(ClassLoader classLoader);
}

public interface AopProxyFactory {
    AopProxy createAopProxy(AdvisedSupport config) throws AopConfigException;
}

public interface Advised {
    boolean isFrozen();
    boolean isProxyTargetClass();
    Class<?>[] getProxiedInterfaces();
    boolean isInterfaceProxied(Class<?> intf);
    void setTargetSource(TargetSource targetSource);
    TargetSource getTargetSource();
    void addAdvice(Advice advice) throws AopConfigException;
    void addAdvisor(Advisor advisor) throws AopConfigException;
    Advisor[] getAdvisors();
}

public interface MethodInvocation extends Joinpoint {
    Method getMethod();
    Object[] getArguments();
    Object proceed() throws Throwable;
    Object getThis();
}
```

### 11.5 spring-tx

```java
package org.springframework.transaction;

public interface PlatformTransactionManager extends TransactionManager {
    TransactionStatus getTransaction(TransactionDefinition definition) throws TransactionException;
    void commit(TransactionStatus status) throws TransactionException;
    void rollback(TransactionStatus status) throws TransactionException;
}

public interface TransactionDefinition {
    int PROPAGATION_REQUIRED = 0;
    int PROPAGATION_SUPPORTS = 1;
    int PROPAGATION_MANDATORY = 2;
    int PROPAGATION_REQUIRES_NEW = 3;
    int PROPAGATION_NOT_SUPPORTED = 4;
    int PROPAGATION_NEVER = 5;
    int PROPAGATION_NESTED = 6;

    int ISOLATION_DEFAULT = -1;
    int ISOLATION_READ_UNCOMMITTED = 1;
    int ISOLATION_READ_COMMITTED = 2;
    int ISOLATION_REPEATABLE_READ = 4;
    int ISOLATION_SERIALIZABLE = 8;

    int TIMEOUT_DEFAULT = -1;

    default int getPropagationBehavior() { return PROPAGATION_REQUIRED; }
    default int getIsolationLevel() { return ISOLATION_DEFAULT; }
    default int getTimeout() { return TIMEOUT_DEFAULT; }
    default boolean isReadOnly() { return false; }
    default String getName() { return null; }
}

public interface TransactionStatus extends TransactionExecution, SavepointManager {
    boolean isNewTransaction();
    boolean hasSavepoint();
    void setRollbackOnly();
    boolean isRollbackOnly();
    void flush();
    boolean isCompleted();
}

package org.springframework.transaction.annotation;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Documented
public @interface Transactional {
    String value() default "";
    String transactionManager() default "";
    Propagation propagation() default Propagation.REQUIRED;
    Isolation isolation() default Isolation.DEFAULT;
    int timeout() default TransactionDefinition.TIMEOUT_DEFAULT;
    boolean readOnly() default false;
    Class<? extends Throwable>[] rollbackFor() default {};
    String[] rollbackForClassName() default {};
    Class<? extends Throwable>[] noRollbackFor() default {};
    String[] noRollbackForClassName() default {};
}

package org.springframework.transaction.interceptor;

public interface TransactionInterceptor extends MethodInterceptor, TransactionAspectSupport {
    Object invoke(MethodInvocation invocation) throws Throwable;
}

public interface TransactionAttributeSource {
    boolean isCandidateClass(Class<?> targetClass);
    TransactionAttribute getTransactionAttribute(Method method, Class<?> targetClass);
}
```

---

## 12. 完整类图

### 12.1 BeanFactory 继承体系

```
BeanFactory
├── HierarchicalBeanFactory
├── ListableBeanFactory
│   └── ConfigurableListableBeanFactory
│       └── [DefaultListableBeanFactory 实现]
└── ConfigurableBeanFactory
    └── AbstractBeanFactory（实现模板方法）
        └── AbstractAutowireCapableBeanFactory（实例化 + 注入）
            └── DefaultListableBeanFactory（完整实现）
```

### 12.2 ApplicationContext 继承体系

```
ApplicationContext
└── ConfigurableApplicationContext
    └── AbstractApplicationContext（refresh() 模板）
        └── GenericApplicationContext
            └── AnnotationConfigApplicationContext（注解驱动入口）
```

### 12.3 AOP 代理体系

```
AopProxy
├── JdkDynamicAopProxy（implements InvocationHandler）
└── CglibAopProxy（uses MethodInterceptor）

AdvisedSupport（代理配置）
└── ProxyFactory（继承 AdvisedSupport）

AbstractAutoProxyCreator（implements SmartInstantiationAwareBeanPostProcessor）
├── BeanNameAutoProxyCreator
└── AbstractAdvisorAutoProxyCreator
    └── AnnotationAwareAspectJAutoProxyCreator
```

### 12.4 事务体系

```
PlatformTransactionManager
└── AbstractPlatformTransactionManager（模板方法）
    └── DataSourceTransactionManager

TransactionInterceptor（implements MethodInterceptor）
    └── 调用 AbstractPlatformTransactionManager

BeanFactoryTransactionAttributeSourceAdvisor（implements PointcutAdvisor）
    ├── TransactionAttributeSourcePointcut（Pointcut）
    └── TransactionInterceptor（Advice）
```

---

## 附录：项目初始化建议

### A. Maven 多模块 pom.xml 结构

```xml
<!-- 根 pom -->
<modules>
    <module>spring-core</module>
    <module>spring-beans</module>
    <module>spring-aop</module>
    <module>spring-tx</module>
    <module>spring-context</module>
    <module>spring-test</module>
</modules>

<!-- spring-beans/pom.xml -->
<dependency>
    <groupId>org.springframework.mini</groupId>
    <artifactId>spring-core</artifactId>
</dependency>

<!-- spring-aop/pom.xml -->
<dependency>
    <groupId>org.springframework.mini</groupId>
    <artifactId>spring-beans</artifactId>
</dependency>
<dependency>
    <groupId>cglib</groupId>
    <artifactId>cglib</artifactId>
    <version>3.3.0</version>
</dependency>
<dependency>
    <groupId>org.aspectj</groupId>
    <artifactId>aspectjweaver</artifactId>
    <version>1.9.7</version>
</dependency>
```

### B. 关键第三方依赖

| 依赖 | 用途 |
|------|------|
| cglib:cglib:3.3.0 | CGLIB 动态代理 |
| org.aspectj:aspectjweaver:1.9.7 | AspectJ 切点表达式解析 |
| org.objenesis:objenesis:3.2 | 无构造函数实例化（CGLIB 需要） |
| junit:junit:4.13.2 | 单元测试 |

### C. 实现优先级建议

**P0（核心骨架）**：
1. spring-core 工具类
2. BeanDefinition + BeanDefinitionRegistry
3. AbstractBeanFactory（不含三级缓存）
4. AbstractAutowireCapableBeanFactory（字段注入）
5. DefaultListableBeanFactory
6. AnnotationConfigApplicationContext（基础版）

**P1（完整 IoC）**：
7. 三级缓存（循环依赖）
8. @Component / @Autowired 扫描注入
9. BeanPostProcessor / BeanFactoryPostProcessor
10. ApplicationEvent 事件机制

**P2（AOP）**：
11. JdkDynamicAopProxy + CglibAopProxy
12. AspectJExpressionPointcut
13. AbstractAutoProxyCreator

**P3（事务）**：
14. DataSourceTransactionManager
15. TransactionInterceptor
16. @Transactional 注解解析
```
