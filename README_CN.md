# spring-simple

基于 Java 8 + Maven 实现的简版 Spring 框架，用于深入理解 Spring 核心原理。

## 项目简介

`spring-simple` 从零实现了 Spring Framework 的核心内容，包括 IoC 容器、Bean 生命周期、循环依赖三级缓存、AOP 动态代理和声明式事务管理。模块结构与官方 Spring 项目保持高度一致。

**55 个测试，全部通过。**

## 模块结构

```
spring-simple/
├── spring-core/        # 基础工具：资源加载、ReflectionUtils、ClassUtils、StringUtils、Assert
├── spring-beans/       # IoC 核心：BeanFactory 体系、BeanDefinition、三级缓存、Bean 生命周期
├── spring-context/     # ApplicationContext、@ComponentScan、注解驱动、事件机制
├── spring-aop/         # JDK 动态代理、CGLIB 代理、AspectJ 切点表达式、拦截器链
├── spring-tx/          # @Transactional、DataSourceTransactionManager、事务传播
└── spring-test/        # 集成测试
```

### 模块依赖关系

```
spring-core
    └── spring-beans
            └── spring-context
            └── spring-aop
                    └── spring-tx
```

## 核心功能说明

### 1. IoC 容器

完整的 `BeanFactory` 接口体系 —— `DefaultListableBeanFactory`、`AbstractAutowireCapableBeanFactory`、`AbstractBeanFactory`，通过 `AnnotationConfigApplicationContext` 支持注解驱动配置。

```java
@Configuration
@ComponentScan("com.example")
public class AppConfig {}

ApplicationContext ctx = new AnnotationConfigApplicationContext(AppConfig.class);
UserService svc = ctx.getBean(UserService.class);
```

支持注解：`@Component`、`@Service`、`@Repository`、`@Controller`、`@Configuration`、`@Bean`、`@Autowired`、`@Qualifier`、`@Value`、`@Scope`、`@Lazy`。

### 2. Bean 生命周期管理

完整的生命周期流程：

```
实例化（构造器/工厂方法）
    → populateBean（@Autowired 注入 / PropertyValues 注入）
    → Aware 接口回调（BeanNameAware、BeanFactoryAware、ApplicationContextAware）
    → BeanPostProcessor#postProcessBeforeInitialization
    → InitializingBean#afterPropertiesSet / 自定义 init-method
    → BeanPostProcessor#postProcessAfterInitialization  ← AOP 代理在此创建
    → [Bean 就绪，存入 singletonObjects]
    → DisposableBean#destroy / 自定义 destroy-method  ← 容器关闭时触发
```

### 3. 循环依赖——三级缓存

Setter 注入和字段注入的循环依赖可自动解决，无需任何额外配置。

| 缓存层级 | 类型 | 作用 |
|---------|------|------|
| `singletonObjects`（一级） | `Map<String, Object>` | 完全初始化的单例对象 |
| `earlySingletonObjects`（二级） | `Map<String, Object>` | 提前暴露的早期引用（可能是 AOP 代理） |
| `singletonFactories`（三级） | `Map<String, ObjectFactory<?>>` | ObjectFactory，延迟决定是否创建代理 |

**为什么需要三级缓存？**

二级缓存能解决普通循环依赖，但在 AOP 场景下 Bean 最终需要被代理。三级缓存的 `ObjectFactory.getObject()` 在首次被提前引用时触发代理逻辑，确保循环依赖中所有引用都指向同一个代理对象，而不是原始对象。

```java
// A 依赖 B，B 依赖 A —— 开箱即用，无需任何额外配置
@Service
public class ServiceA {
    @Autowired private ServiceB serviceB;
}

@Service
public class ServiceB {
    @Autowired private ServiceA serviceA;
}
```

### 4. AOP 动态代理

`ProxyFactory` 根据目标类自动选择代理策略：

| 条件 | 代理策略 |
|------|---------|
| 目标类实现了接口 | JDK 动态代理（`java.lang.reflect.Proxy`） |
| 目标类未实现接口 / `proxyTargetClass=true` | CGLIB 字节码代理 |

支持的通知类型：`@Before`（前置）、`@After`（后置）、`@AfterReturning`（返回后）、`@AfterThrowing`（异常后）、`@Around`（环绕）。

```java
@Aspect
@Component
public class LogAspect {

    @Pointcut("execution(* com.example.service.*.*(..))")
    public void serviceLayer() {}

    @Before("serviceLayer()")
    public void before(JoinPoint jp) {
        System.out.println("方法调用前: " + jp.getSignature());
    }

    @Around("serviceLayer()")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.currentTimeMillis();
        Object result = pjp.proceed();
        System.out.println("耗时: " + (System.currentTimeMillis() - start) + "ms");
        return result;
    }
}
```

### 5. 声明式事务管理

`@Transactional` 基于 AOP 实现 —— `TransactionInterceptor` 拦截带注解的方法，自动管理开启事务、提交和回滚。`TransactionSynchronizationManager` 通过 `ThreadLocal` 将 JDBC `Connection` 绑定到当前线程。

```java
@Service
public class OrderService {

    @Transactional
    public void placeOrder(Order order) {
        orderDao.insert(order);
        inventoryDao.deduct(order.getSkuId(), order.getQty());
        // 任何 RuntimeException 自动触发回滚
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void auditLog(String msg) {
        // 无论调用方是否有事务，都在独立事务中执行
        auditDao.insert(msg);
    }
}
```

支持的事务传播行为：`REQUIRED`（默认）、`REQUIRES_NEW`、`SUPPORTS`、`NOT_SUPPORTED`、`MANDATORY`、`NEVER`、`NESTED`。

## 构建与测试

**环境要求：** JDK 8+、Maven 3.6+

```bash
# 构建所有模块（跳过测试）
mvn clean package -DskipTests -Dsort.skip=true

# 运行所有测试
mvn clean test -Dsort.skip=true

# 运行指定模块的测试
mvn clean test -pl spring-test -Dsort.skip=true

# 运行指定测试类
mvn clean test -pl spring-test -Dtest=CircularDependencyTest -Dsort.skip=true
```

## 测试覆盖

| 测试类 | 所在模块 | 覆盖场景 |
|--------|---------|---------|
| `IocContainerTest` | spring-test | Bean 注册、`@Autowired`、`@Value`、prototype 作用域 |
| `ApplicationContextTest` | spring-test | `AnnotationConfigApplicationContext`、生命周期回调、事件机制 |
| `CircularDependencyTest` | spring-test | A→B→A 循环依赖，含 AOP 代理场景 |
| `JdkProxyTest` | spring-test | JDK 动态代理、`@Before` / `@After` / `@Around` 通知 |
| `CglibProxyTest` | spring-test | 无接口类的 CGLIB 代理 |
| `TransactionTest` | spring-test | 事务提交、回滚、`REQUIRED`、`REQUIRES_NEW` 传播 |

## 关键源文件说明

```
spring-beans/
  └── factory/support/
        ├── DefaultSingletonBeanRegistry.java        # 三级缓存核心实现
        ├── AbstractAutowireCapableBeanFactory.java  # createBean / populateBean / initializeBean
        └── DefaultListableBeanFactory.java          # 完整 BeanFactory 实现

spring-context/
  └── support/
        ├── AbstractApplicationContext.java          # refresh() 12步启动流程
        ├── AnnotationConfigApplicationContext.java  # 注解驱动容器
        └── ClassPathBeanDefinitionScanner.java      # @ComponentScan 类路径扫描

spring-aop/
  └── framework/
        ├── ProxyFactory.java                        # JDK vs CGLIB 自动选择
        ├── JdkDynamicAopProxy.java                  # JDK 代理实现
        ├── CglibAopProxy.java                       # CGLIB 代理实现
        └── ReflectiveMethodInvocation.java          # 拦截器链递归执行

spring-tx/
  └── interceptor/
        └── TransactionInterceptor.java              # @Transactional AOP 拦截器
  └── datasource/
        └── DataSourceTransactionManager.java        # JDBC 事务管理器
  └── support/
        └── TransactionSynchronizationManager.java   # ThreadLocal 连接绑定
```

## 开发文档

- [产品需求文档（PRD）](docs/PRD.md)
- [系统架构设计](docs/ARCHITECTURE.md)

## License

MIT
