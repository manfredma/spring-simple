# Mini-Spring 产品需求文档（PRD）

> 版本：v1.0
> 日期：2026-05-08
> 作者：PM（产品经理）

---

## 1. 项目概述

### 1.1 项目背景

Spring Framework 是 Java 生态中最广泛使用的企业级框架，其核心思想（IoC、AOP、声明式事务）深刻影响了现代软件架构的设计。通过从零实现一个简版 Spring（mini-spring），我们可以：

- 深入理解 Spring 的设计原理与实现细节
- 掌握 IoC 容器、AOP 动态代理、事务管理的底层机制
- 学习软件框架级设计的最佳实践

### 1.2 项目目标

实现一个功能完整、代码清晰、结构与官方 Spring 高度一致的简版 Spring 框架，包含以下核心能力：

| 能力模块 | 优先级 | 说明 |
|---------|--------|------|
| IoC 容器管理 | P0 | BeanFactory、ApplicationContext |
| Bean 生命周期管理 | P0 | 实例化 → 属性注入 → 初始化 → 销毁 |
| 循环依赖解决 | P0 | 三级缓存机制 |
| AOP 动态代理 | P1 | JDK + CGLIB，支持 @Before/@After/@Around |
| 事务管理 | P1 | 声明式事务 @Transactional，基于 AOP |

### 1.3 技术约束

- **语言**：Java 8
- **构建工具**：Maven 3.6+
- **模块结构**：与 spring-framework 对齐（多 Maven 模块）
- **文档**：README.md（中文）+ README_EN.md（英文）

---

## 2. 模块架构设计

### 2.1 模块划分

```
mini-spring/
├── mini-spring-beans/       # IoC 核心：BeanFactory、BeanDefinition、生命周期
├── mini-spring-context/     # ApplicationContext、事件机制、注解驱动
├── mini-spring-aop/         # AOP 动态代理、切面模型、代理工厂
├── mini-spring-tx/          # 事务管理、@Transactional、事务同步器
├── mini-spring-core/        # 通用工具：类型转换、资源加载、IO
├── mini-spring-test/        # 测试支持模块（可选）
└── pom.xml                  # 父 POM
```

### 2.2 模块依赖关系

```
mini-spring-core
    └── mini-spring-beans
            └── mini-spring-context
                    └── mini-spring-aop
                            └── mini-spring-tx
```

---

## 3. 功能需求详细说明

---

### 3.1 mini-spring-core — 通用基础模块

#### 3.1.1 资源加载（Resource）

| 接口/类 | 职责 |
|--------|------|
| `Resource` | 资源抽象接口（getInputStream, exists, getURL） |
| `ClassPathResource` | classpath 下的资源 |
| `FileSystemResource` | 文件系统资源 |
| `UrlResource` | URL 资源 |
| `ResourceLoader` | 资源加载策略接口 |
| `DefaultResourceLoader` | 默认实现，根据路径前缀分发 |

#### 3.1.2 类型转换（TypeConverter）

| 接口/类 | 职责 |
|--------|------|
| `TypeConverter` | 类型转换顶层接口 |
| `SimpleTypeConverter` | 简单类型转换（String → int/boolean 等） |
| `ConversionService` | 通用类型转换服务接口 |

---

### 3.2 mini-spring-beans — IoC 核心模块

#### 3.2.1 BeanDefinition 模型

描述一个 Bean 的元数据信息。

```
BeanDefinition
  ├── beanClass: Class<?>             // Bean 的实际类型
  ├── scope: String                   // singleton / prototype
  ├── lazyInit: boolean               // 是否懒加载
  ├── initMethodName: String          // 初始化方法名
  ├── destroyMethodName: String       // 销毁方法名
  ├── propertyValues: PropertyValues  // 属性注入配置
  └── constructorArgumentValues: ConstructorArgumentValues
```

**关键接口：**

| 接口/类 | 职责 |
|--------|------|
| `BeanDefinition` | Bean 元数据描述接口 |
| `GenericBeanDefinition` | 通用实现 |
| `BeanDefinitionRegistry` | BeanDefinition 注册中心接口 |
| `BeanDefinitionReader` | 读取并解析 BeanDefinition（XML/注解） |
| `XmlBeanDefinitionReader` | 解析 XML 配置文件 |
| `AnnotatedBeanDefinitionReader` | 解析注解配置（@Component 等） |

#### 3.2.2 BeanFactory 体系

```
BeanFactory（顶层接口）
  ├── getBean(String name)
  ├── getBean(Class<T> requiredType)
  ├── containsBean(String name)
  └── isSingleton / isPrototype

HierarchicalBeanFactory extends BeanFactory
  └── getParentBeanFactory()

ListableBeanFactory extends BeanFactory
  ├── getBeanDefinitionNames()
  └── getBeansOfType(Class<T> type)

ConfigurableBeanFactory extends HierarchicalBeanFactory
  ├── setBeanClassLoader()
  ├── addBeanPostProcessor()
  └── destroySingletons()

AbstractBeanFactory（抽象基类，模板方法）
  └── doGetBean() — 核心获取逻辑

AbstractAutowireCapableBeanFactory extends AbstractBeanFactory
  ├── createBean()        — 创建 Bean 实例
  ├── populateBean()      — 属性注入
  └── initializeBean()    — 初始化回调

DefaultListableBeanFactory（默认完整实现）
  ├── 实现 BeanDefinitionRegistry
  └── 实现 ListableBeanFactory
```

**关键方法签名：**

```java
public interface BeanFactory {
    Object getBean(String name) throws BeansException;
    <T> T getBean(String name, Class<T> requiredType) throws BeansException;
    <T> T getBean(Class<T> requiredType) throws BeansException;
    boolean containsBean(String name);
    boolean isSingleton(String name);
    boolean isPrototype(String name);
}
```

#### 3.2.3 Bean 生命周期管理

完整生命周期流程：

```
1. BeanDefinition 解析 & 注册
2. 实例化（通过构造器或工厂方法）
3. 属性注入（populateBean）
   ├── 值注入（PropertyValues）
   └── 依赖注入（@Autowired / byType / byName）
4. Aware 接口回调
   ├── BeanNameAware.setBeanName()
   ├── BeanFactoryAware.setBeanFactory()
   └── ApplicationContextAware.setApplicationContext()
5. BeanPostProcessor.postProcessBeforeInitialization()
6. 初始化回调
   ├── InitializingBean.afterPropertiesSet()
   └── 自定义 init-method
7. BeanPostProcessor.postProcessAfterInitialization()
   └── AOP 代理在此阶段生成
8. Bean 就绪，放入 singletonObjects
9. 销毁阶段（容器关闭）
   ├── DisposableBean.destroy()
   └── 自定义 destroy-method
```

**相关接口：**

| 接口 | 方法 | 调用时机 |
|-----|------|---------|
| `InitializingBean` | `afterPropertiesSet()` | 属性注入完成后 |
| `DisposableBean` | `destroy()` | 容器关闭时 |
| `BeanNameAware` | `setBeanName(String)` | Aware 阶段 |
| `BeanFactoryAware` | `setBeanFactory(BeanFactory)` | Aware 阶段 |
| `BeanPostProcessor` | `postProcessBefore/AfterInitialization` | 初始化前后 |
| `InstantiationAwareBeanPostProcessor` | `postProcessBeforeInstantiation` | 实例化前 |

#### 3.2.4 循环依赖解决（三级缓存）

**问题场景：**
- BeanA 依赖 BeanB，BeanB 依赖 BeanA，形成循环依赖

**三级缓存结构：**

```java
// 一级缓存：完全初始化的 Bean
Map<String, Object> singletonObjects = new ConcurrentHashMap<>();

// 二级缓存：提前暴露的 Bean（已实例化但未完成属性注入）
Map<String, Object> earlySingletonObjects = new HashMap<>();

// 三级缓存：Bean 的工厂对象（用于生成代理对象）
Map<String, ObjectFactory<?>> singletonFactories = new HashMap<>();
```

**解决流程：**

```
1. 创建 BeanA：实例化 → 放入三级缓存（singletonFactories）
2. 填充 BeanA 的属性时，发现依赖 BeanB
3. 创建 BeanB：实例化 → 放入三级缓存
4. 填充 BeanB 的属性时，发现依赖 BeanA
5. 从三级缓存获取 BeanA 的 ObjectFactory，调用 getObject() 得到提前引用
6. 将 BeanA 的提前引用放入二级缓存，从三级缓存移除
7. BeanB 完成初始化 → 放入一级缓存
8. BeanA 完成初始化 → 从二级缓存移除，放入一级缓存
```

**注意事项：**
- 只支持 Setter 注入和字段注入的循环依赖（构造器注入无法解决）
- 三级缓存（singletonFactories）的存在是为了支持 AOP 代理场景

---

### 3.3 mini-spring-context — 应用上下文模块

#### 3.3.1 ApplicationContext 体系

```
ApplicationContext extends ListableBeanFactory, ResourceLoader, ApplicationEventPublisher
  ├── refresh()                  — 容器刷新（核心启动方法）
  ├── getApplicationName()
  └── publishEvent(ApplicationEvent)

ConfigurableApplicationContext extends ApplicationContext
  ├── refresh()
  └── close()

AbstractApplicationContext（模板方法实现）
  └── refresh() 步骤：
      1. prepareRefresh()
      2. obtainFreshBeanFactory()
      3. prepareBeanFactory()
      4. postProcessBeanFactory()
      5. invokeBeanFactoryPostProcessors()
      6. registerBeanPostProcessors()
      7. initMessageSource()
      8. initApplicationEventMulticaster()
      9. onRefresh()
     10. registerListeners()
     11. finishBeanFactoryInitialization()  // 实例化所有非懒加载单例
     12. finishRefresh()

ClassPathXmlApplicationContext extends AbstractApplicationContext
FileSystemXmlApplicationContext extends AbstractApplicationContext
AnnotationConfigApplicationContext extends AbstractApplicationContext
```

#### 3.3.2 注解驱动支持

| 注解 | 模块 | 功能 |
|-----|------|------|
| `@Component` | context | 声明组件 |
| `@Service` | context | 声明服务层组件 |
| `@Repository` | context | 声明数据层组件 |
| `@Controller` | context | 声明控制器（可选） |
| `@Autowired` | beans | 依赖注入 |
| `@Qualifier` | beans | 指定 Bean 名称 |
| `@Value` | beans | 值注入（含占位符） |
| `@Scope` | beans | 指定 Bean 作用域 |
| `@Lazy` | beans | 懒加载 |
| `@Configuration` | context | 声明配置类 |
| `@Bean` | context | 工厂方法声明 Bean |
| `@ComponentScan` | context | 包扫描 |
| `@Import` | context | 导入配置类 |
| `@PropertySource` | context | 加载 properties 文件 |

#### 3.3.3 事件机制

```
ApplicationEvent（事件基类）
  ├── ContextRefreshedEvent
  ├── ContextClosedEvent
  └── 自定义 Event

ApplicationEventPublisher
  └── publishEvent(ApplicationEvent)

ApplicationListener<E extends ApplicationEvent>
  └── onApplicationEvent(E event)

ApplicationEventMulticaster（事件广播器）
  ├── addApplicationListener()
  ├── removeApplicationListener()
  └── multicastEvent(ApplicationEvent)

SimpleApplicationEventMulticaster（默认同步广播实现）
```

#### 3.3.4 BeanFactoryPostProcessor

允许在 BeanDefinition 加载完成后、Bean 实例化之前对 BeanDefinition 进行修改。

```java
public interface BeanFactoryPostProcessor {
    void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException;
}
```

内置实现：
- `PropertyPlaceholderConfigurer`：解析 `${xxx}` 占位符，替换 BeanDefinition 中的属性值

---

### 3.4 mini-spring-aop — AOP 动态代理模块

#### 3.4.1 核心概念模型

| 概念 | 接口/类 | 说明 |
|-----|--------|------|
| Joinpoint | `Joinpoint` | 连接点（方法执行处） |
| Pointcut | `Pointcut` | 切点（匹配哪些连接点） |
| Advice | `Advice` | 通知（在连接点处执行的动作） |
| Advisor | `Advisor` | 将 Pointcut 和 Advice 组合 |
| AopProxy | `AopProxy` | 代理对象创建接口 |
| ProxyFactory | `ProxyFactory` | 代理工厂 |

#### 3.4.2 Pointcut 设计

```java
public interface Pointcut {
    ClassFilter getClassFilter();
    MethodMatcher getMethodMatcher();
}

public interface ClassFilter {
    boolean matches(Class<?> clazz);
}

public interface MethodMatcher {
    boolean matches(Method method, Class<?> targetClass);
}
```

实现：
- `NameMatchMethodPointcut`：方法名匹配
- `AspectJExpressionPointcut`：AspectJ 表达式匹配（如 `execution(* com.example..*(..))`）

#### 3.4.3 Advice 体系

```
Advice
  ├── BeforeAdvice
  │     └── MethodBeforeAdvice（方法执行前）
  ├── AfterAdvice
  │     ├── AfterReturningAdvice（方法正常返回后）
  │     └── ThrowsAdvice（方法抛异常后）
  └── MethodInterceptor（环绕通知，实现 proceed() 控制方法调用）
```

#### 3.4.4 注解支持（@AspectJ 风格）

| 注解 | 对应 Advice | 说明 |
|-----|------------|------|
| `@Aspect` | - | 声明切面类 |
| `@Pointcut` | - | 声明切点表达式 |
| `@Before` | MethodBeforeAdvice | 前置通知 |
| `@After` | AfterAdvice | 后置通知（finally） |
| `@AfterReturning` | AfterReturningAdvice | 返回后通知 |
| `@AfterThrowing` | ThrowsAdvice | 异常通知 |
| `@Around` | MethodInterceptor | 环绕通知 |

#### 3.4.5 代理机制

```
ProxyFactory
  ├── 判断策略：
  │     ├── 目标类实现了接口 → JDK 动态代理（java.lang.reflect.Proxy）
  │     └── 目标类未实现接口 → CGLIB（字节码生成代理）
  ├── JdkDynamicAopProxy implements AopProxy, InvocationHandler
  └── CglibAopProxy implements AopProxy

AdvisedSupport（代理配置持有者）
  ├── targetSource: TargetSource
  ├── methodInterceptors: List<MethodInterceptor>
  └── methodMatcher: MethodMatcher
```

#### 3.4.6 与 Spring 容器集成

```
AbstractAutoProxyCreator extends InstantiationAwareBeanPostProcessor
  └── postProcessAfterInitialization()
        ├── 判断 Bean 是否需要代理
        ├── 查找匹配的 Advisor
        └── 创建代理对象替换原始 Bean（在 BeanPostProcessor 阶段）

AnnotationAwareAspectJAutoProxyCreator extends AbstractAutoProxyCreator
  └── 解析 @Aspect 注解，注册 Advisor
```

---

### 3.5 mini-spring-tx — 事务管理模块

#### 3.5.1 事务抽象模型

```
PlatformTransactionManager（事务管理器顶层接口）
  ├── TransactionStatus getTransaction(TransactionDefinition definition)
  ├── void commit(TransactionStatus status)
  └── void rollback(TransactionStatus status)

DataSourceTransactionManager implements PlatformTransactionManager
  └── 基于 JDBC DataSource 的实现

TransactionDefinition（事务定义）
  ├── 传播行为（Propagation）：REQUIRED / REQUIRES_NEW / NESTED / SUPPORTS / ...
  ├── 隔离级别（Isolation）：DEFAULT / READ_COMMITTED / REPEATABLE_READ / SERIALIZABLE
  ├── 超时时间（timeout）
  └── 只读标志（readOnly）

TransactionStatus（事务执行状态）
  ├── isNewTransaction()
  ├── hasSavepoint()
  ├── setRollbackOnly()
  └── isCompleted()
```

#### 3.5.2 @Transactional 注解

```java
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface Transactional {
    Propagation propagation() default Propagation.REQUIRED;
    Isolation isolation() default Isolation.DEFAULT;
    int timeout() default TransactionDefinition.TIMEOUT_DEFAULT;
    boolean readOnly() default false;
    Class<? extends Throwable>[] rollbackFor() default {};
    Class<? extends Throwable>[] noRollbackFor() default {};
}
```

#### 3.5.3 基于 AOP 的声明式事务实现

```
TransactionInterceptor implements MethodInterceptor
  ├── invoke(MethodInvocation invocation)：
  │     1. 获取 @Transactional 配置
  │     2. getTransaction() 开启事务
  │     3. 执行目标方法
  │     4. 成功 → commit()
  │     5. 异常 → rollback()（根据 rollbackFor 判断）
  └── 与 TransactionAttributeSource 协作解析注解

TransactionAttributeSource
  └── getTransactionAttribute(Method, Class<?>) → TransactionAttribute

TransactionSynchronizationManager（事务资源绑定）
  └── 使用 ThreadLocal 存储当前线程的连接（Connection）和事务状态
```

#### 3.5.4 事务传播行为（核心实现）

| 传播行为 | 说明 | 实现要点 |
|---------|------|---------|
| REQUIRED | 有事务加入，没有则新建 | 检查 ThreadLocal，存在则复用 |
| REQUIRES_NEW | 挂起当前事务，新建独立事务 | 保存并暂停当前事务 |
| SUPPORTS | 有事务加入，没有则非事务执行 | 按现有状态运行 |
| NOT_SUPPORTED | 挂起当前事务，非事务执行 | 挂起当前 |
| MANDATORY | 必须在事务中执行，否则抛异常 | 无事务时抛 IllegalTransactionStateException |
| NEVER | 不能在事务中执行，否则抛异常 | 有事务时抛异常 |
| NESTED | 嵌套事务（Savepoint） | JDBC Savepoint 支持 |

---

## 4. 非功能需求

### 4.1 测试要求

- **单元测试覆盖率** ≥ 80%
- 每个模块提供独立的测试用例
- 集成测试：覆盖完整的 ApplicationContext 启动流程
- 测试框架：JUnit 5 + Mockito

### 4.2 代码质量

- 遵循 Spring 官方源码的包名结构（`org.springframework.*` 替换为 `org.minispring.*`）
- 代码注释需要用中文说明核心逻辑
- 所有公共 API 需要 Javadoc
- 遵循面向接口编程原则

### 4.3 文档要求

| 文档 | 语言 | 内容 |
|-----|------|------|
| `README.md` | 中文 | 项目介绍、快速开始、模块说明、核心流程图 |
| `README_EN.md` | 英文 | 同上英文版 |
| `docs/PRD.md` | 中文 | 本文档 |
| `docs/ARCHITECTURE.md` | 中文 | 详细架构设计文档 |

---

## 5. 项目结构详情

```
mini-spring/
├── pom.xml                              # 父 POM（管理子模块和公共依赖）
├── README.md                            # 中文说明文档
├── README_EN.md                         # 英文说明文档
├── docs/
│   ├── PRD.md                           # 本文档
│   └── ARCHITECTURE.md                  # 架构设计文档
│
├── mini-spring-core/                    # 通用基础模块
│   ├── pom.xml
│   └── src/main/java/org/minispring/core/
│       ├── io/                          # 资源加载
│       │   ├── Resource.java
│       │   ├── ClassPathResource.java
│       │   ├── FileSystemResource.java
│       │   └── ResourceLoader.java
│       └── convert/                     # 类型转换
│           └── ConversionService.java
│
├── mini-spring-beans/                   # IoC 核心模块
│   ├── pom.xml
│   └── src/main/java/org/minispring/beans/
│       ├── factory/
│       │   ├── BeanFactory.java
│       │   ├── ListableBeanFactory.java
│       │   ├── ConfigurableBeanFactory.java
│       │   ├── support/
│       │   │   ├── AbstractBeanFactory.java
│       │   │   ├── AbstractAutowireCapableBeanFactory.java
│       │   │   ├── DefaultListableBeanFactory.java
│       │   │   ├── DefaultSingletonBeanRegistry.java  # 三级缓存在这里
│       │   │   └── BeanDefinitionRegistry.java
│       │   ├── config/
│       │   │   ├── BeanDefinition.java
│       │   │   ├── BeanPostProcessor.java
│       │   │   └── InstantiationAwareBeanPostProcessor.java
│       │   └── xml/
│       │       └── XmlBeanDefinitionReader.java
│       ├── PropertyValue.java
│       ├── PropertyValues.java
│       └── BeansException.java
│
├── mini-spring-context/                 # 应用上下文模块
│   ├── pom.xml
│   └── src/main/java/org/minispring/context/
│       ├── ApplicationContext.java
│       ├── ConfigurableApplicationContext.java
│       ├── support/
│       │   ├── AbstractApplicationContext.java
│       │   ├── ClassPathXmlApplicationContext.java
│       │   └── AnnotationConfigApplicationContext.java
│       ├── annotation/
│       │   ├── ClassPathScanningCandidateComponentProvider.java
│       │   └── ClassPathBeanDefinitionScanner.java
│       └── event/
│           ├── ApplicationEvent.java
│           ├── ApplicationListener.java
│           └── SimpleApplicationEventMulticaster.java
│
├── mini-spring-aop/                     # AOP 模块
│   ├── pom.xml
│   └── src/main/java/org/minispring/aop/
│       ├── Pointcut.java
│       ├── Advisor.java
│       ├── framework/
│       │   ├── AopProxy.java
│       │   ├── JdkDynamicAopProxy.java
│       │   ├── CglibAopProxy.java
│       │   ├── ProxyFactory.java
│       │   └── AdvisedSupport.java
│       ├── aspectj/
│       │   ├── AspectJExpressionPointcut.java
│       │   └── AspectJExpressionPointcutAdvisor.java
│       └── autoproxy/
│           ├── AbstractAutoProxyCreator.java
│           └── AnnotationAwareAspectJAutoProxyCreator.java
│
└── mini-spring-tx/                      # 事务管理模块
    ├── pom.xml
    └── src/main/java/org/minispring/transaction/
        ├── PlatformTransactionManager.java
        ├── TransactionDefinition.java
        ├── TransactionStatus.java
        ├── annotation/
        │   ├── Transactional.java
        │   └── AnnotationTransactionAttributeSource.java
        ├── datasource/
        │   ├── DataSourceTransactionManager.java
        │   └── DataSourceUtils.java
        ├── interceptor/
        │   └── TransactionInterceptor.java
        └── support/
            └── TransactionSynchronizationManager.java
```

---

## 6. 关键技术决策

### 6.1 为什么需要三级缓存（而非二级）？

- **一级缓存**：存储完全初始化的单例对象，是正式对象
- **二级缓存**：存储提前暴露的半成品对象（解决普通循环依赖）
- **三级缓存**：存储 ObjectFactory，**专门用于 AOP 场景**

在 AOP 场景下，Bean 最终需要被包裹成代理对象。如果直接将半成品 Bean 放入二级缓存，其他 Bean 拿到的是原始对象而非代理对象。通过三级缓存中的 `ObjectFactory.getObject()`，可以在提前暴露时就触发代理逻辑，确保循环依赖中所有引用都指向同一个代理对象。

### 6.2 JDK 动态代理 vs CGLIB

| 特性 | JDK 动态代理 | CGLIB |
|-----|------------|-------|
| 要求 | 目标类必须实现接口 | 无要求 |
| 原理 | java.lang.reflect.Proxy | ASM 字节码增强 |
| 性能 | 调用时稍慢（反射） | 生成速度慢，调用快 |
| 限制 | 只能代理接口方法 | 不能代理 final 类/方法 |
| 选择策略 | 默认：有接口用 JDK | 无接口或强制使用 CGLIB |

### 6.3 声明式事务与 AOP 的集成点

`@Transactional` 的实现依赖于 AOP：
1. `AnnotationAwareAspectJAutoProxyCreator` 扫描 `@Transactional` 注解
2. 为标注了 `@Transactional` 的 Bean 创建代理
3. 代理方法调用时，`TransactionInterceptor.invoke()` 拦截并管理事务

---

## 7. 开发计划（迭代顺序）

| 阶段 | 内容 | 里程碑 |
|-----|------|--------|
| Phase 1 | mini-spring-core：Resource、TypeConverter | 资源加载完成 |
| Phase 2 | mini-spring-beans：BeanDefinition、BeanFactory、生命周期 | IoC 容器可用 |
| Phase 3 | mini-spring-beans：循环依赖三级缓存 | 循环依赖解决 |
| Phase 4 | mini-spring-context：ApplicationContext、注解驱动、事件 | 注解配置可用 |
| Phase 5 | mini-spring-aop：Pointcut、Advice、ProxyFactory、@AspectJ | AOP 可用 |
| Phase 6 | mini-spring-tx：@Transactional、事务传播、DataSourceTransactionManager | 声明式事务可用 |
| Phase 7 | 补充测试、文档完善、README | 交付完成 |

---

## 8. 验收标准

### 8.1 功能验收

- [ ] 能通过 `ClassPathXmlApplicationContext` 加载 XML 配置并获取 Bean
- [ ] 能通过 `AnnotationConfigApplicationContext` 加载注解配置
- [ ] Bean 生命周期回调（InitializingBean、DisposableBean、init-method、destroy-method）全部触发
- [ ] A → B → A 的循环依赖能正常解决
- [ ] AOP 代理能对 @Before/@After/@Around 注解的方法正确拦截
- [ ] @Transactional 注解能正确开启/提交/回滚事务
- [ ] 事务传播行为 REQUIRED / REQUIRES_NEW 能正确工作

### 8.2 质量验收

- [ ] 单元测试覆盖率 ≥ 80%
- [ ] 所有模块均能独立构建（`mvn clean package -DskipTests`）
- [ ] README 中文版 + 英文版均有完整内容
- [ ] 代码无 Checkstyle 严重告警

---

*文档结束*
