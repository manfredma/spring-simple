# Spring-Simple 测试计划文档

> 版本：v1.0
> 日期：2026-05-08
> 作者：Tester（测试工程师）

---

## 1. 测试目标

本测试计划覆盖 spring-simple 框架的五大核心模块，确保：

- IoC 容器的 Bean 注册、获取、注入逻辑正确
- Bean 生命周期各阶段回调按序触发
- 三级缓存正确解决循环依赖
- AOP 代理（JDK 动态代理 + CGLIB）方法拦截正确
- 声明式事务（@Transactional）的提交与回滚行为符合预期

**测试框架**：JUnit 5 + Mockito
**覆盖率目标**：≥ 80%
**实际测试结果**：55 个测试用例，全部通过（2026-05-08）

---

## 2. 测试文件结构

```
spring-test/src/test/java/org/springframework/test/
├── ioc/
│   ├── IocContainerTest.java          # 基础IoC测试（18个用例）
│   ├── CircularDependencyTest.java    # 循环依赖测试（5个用例）
│   └── ApplicationContextTest.java   # ApplicationContext测试（6个用例）
├── aop/
│   ├── JdkProxyTest.java             # JDK动态代理测试（10个用例）
│   └── CglibProxyTest.java           # CGLIB代理测试（8个用例）
└── tx/
    └── TransactionTest.java          # 事务测试（8个用例）
```

---

## 3. 各测试类详细测试场景

---

### 3.1 IocContainerTest.java

**测试路径**：`org.springframework.test.ioc.IocContainerTest`
**被测对象**：`DefaultListableBeanFactory`、`AbstractBeanFactory`、`BeanDefinitionRegistry`

#### 3.1.1 正向测试

| 测试方法 | 测试场景 | 期望结果 |
|---------|---------|---------|
| `testRegisterAndGetBean_byName` | 注册一个 BeanDefinition，通过 name 获取 Bean | 返回正确类型的 Bean 实例 |
| `testGetBean_byType` | 注册一个 BeanDefinition，通过 Class 类型获取 Bean | 返回正确类型的 Bean 实例 |
| `testSingleton_sameInstance` | 多次通过 getBean 获取同一单例 Bean | 两次返回的是同一对象（== 比较） |
| `testPrototype_differentInstances` | 多次获取 Prototype scope 的 Bean | 每次返回不同对象（!= 比较） |
| `testContainsBean` | 注册 Bean 后调用 containsBean | 返回 true；未注册的返回 false |
| `testGetBeanDefinitionNames` | 注册多个 Bean 后调用 getBeanDefinitionNames | 返回所有已注册 Bean 名称 |
| `testGetBeansOfType` | 注册多个 Bean 后调用 getBeansOfType | 返回指定类型的 Bean Map |
| `testPropertyValueInjection` | Bean 通过 PropertyValues 配置属性 | 获取 Bean 后属性已被注入 |
| `testBeanReferenceInjection` | Bean 通过 BeanReference 注入另一个 Bean | 依赖正确注入 |
| `testInitializingBean_afterPropertiesSet` | Bean 实现 InitializingBean | afterPropertiesSet() 在属性注入后被调用 |
| `testCustomInitMethod` | BeanDefinition 配置 init-method | 指定的初始化方法被调用 |
| `testDisposableBean_destroy` | Bean 实现 DisposableBean，调用 destroySingletons | destroy() 被调用 |
| `testLifecycleOrder` | Bean 实现所有生命周期接口 + init-method + destroy-method | 按标准顺序触发 |
| `testBeanNameAware` | Bean 实现 BeanNameAware | setBeanName() 被回调，值为 Bean 名称 |
| `testBeanFactoryAware` | Bean 实现 BeanFactoryAware | setBeanFactory() 被回调，工厂实例正确 |
| `testBeanPostProcessor_invoked` | 注册自定义 BeanPostProcessor | before/after 方法按序调用 |
| `testBeanPostProcessor_replacesBean` | BeanPostProcessor 返回新实例 | getBean 返回替换后的实例 |

#### 3.1.2 异常测试

| 测试方法 | 测试场景 | 期望异常 |
|---------|---------|---------|
| `testGetBean_notFound_throwsException` | 获取未注册的 Bean | `BeansException` |

---

### 3.2 CircularDependencyTest.java

**测试路径**：`org.springframework.test.ioc.CircularDependencyTest`
**被测对象**：`DefaultSingletonBeanRegistry`（三级缓存）、`AbstractAutowireCapableBeanFactory`

#### 3.2.1 循环依赖场景覆盖

```
单向依赖：A → B（非循环，基础验证）
双向依赖：A → B → A（经典循环，PropertyValues 注入）
双向循环对象同一性：B.a 与容器中的 A 是同一实例
三角依赖：A → B → C → A
@Autowired 字段注入的双向循环依赖
```

#### 3.2.2 正向测试

| 测试方法 | 测试场景 | 期望结果 |
|---------|---------|---------|
| `testOnewayDependency` | A 依赖 B，单向依赖 | A、B 均能正常获取，A.nodeB == 容器中的 B |
| `testBidirectionalCircularDependency` | A→B→A（PropertyValues 注入） | 均能获取，不抛异常 |
| `testBidirectionalCircularDependency_objectIdentity` | 双向循环对象同一性 | `b.getNodeA() == a`（三级缓存保证） |
| `testTriangularCircularDependency` | A→B→C→A | 三者均能获取，C.nodeA == a |
| `testAutowiredCircularDependency` | @Autowired 字段注入双向循环 | 均能获取，对象同一性保持 |

---

### 3.3 ApplicationContextTest.java

**测试路径**：`org.springframework.test.ioc.ApplicationContextTest`
**被测对象**：`AnnotationConfigApplicationContext`

#### 3.3.1 正向测试

| 测试方法 | 测试场景 | 期望结果 |
|---------|---------|---------|
| `testAnnotationDriven_componentScan` | @ComponentScan 扫描注册 Bean | 能从容器获取，方法调用正确 |
| `testRefresh_beansPreInstantiated` | refresh() 后单例被预实例化 | 两次 getBean 返回同一实例 |
| `testCustomApplicationEvent` | 发布自定义 ApplicationEvent | 注册的 Listener 收到事件 |
| `testContextRefreshedEvent` | 手动发布 ContextRefreshedEvent | 不抛异常 |
| `testClose_containerBecomesInactive` | close() 后 isActive() | 返回 false |

#### 3.3.2 异常测试

| 测试方法 | 测试场景 | 期望结果 |
|---------|---------|---------|
| `testGetBean_notFound` | 获取不存在的 Bean | 抛出 `BeansException` |

---

### 3.4 JdkProxyTest.java

**测试路径**：`org.springframework.test.aop.JdkProxyTest`
**被测对象**：`JdkDynamicAopProxy`、`ProxyFactory`、`AdvisedSupport`

**前提**：目标对象必须实现接口（JDK 动态代理限制）

#### 3.4.1 正向测试

| 测试方法 | 测试场景 | 期望结果 |
|---------|---------|---------|
| `testJdkProxy_createsProxyInstance` | 对实现接口的类创建代理 | 返回 instanceof 目标接口 |
| `testProxy_noAdvice_directInvocation` | 无 Advice 时直接调用 | 返回目标方法结果 |
| `testBeforeAdvice_invoked` | MethodInterceptor 前置拦截 | 拦截日志在目标方法前记录 |
| `testAroundAdvice_modifyReturnValue` | MethodInterceptor 修改返回值 | 返回 "MODIFIED:..." |
| `testAroundAdvice_skipTargetMethod` | MethodInterceptor 不调用 proceed() | 目标方法不被执行 |
| `testMethodMatcher_selective` | NameMatchMethodPointcut 只拦截指定方法 | greet 被拦截，doNothing 不被拦截 |
| `testMultipleInterceptors_chainOrder` | 两个 MethodInterceptor 形成链 | first-before → second-before → second-after → first-after |
| `testAdvice_exceptionPropagation` | 目标方法抛出 RuntimeException | 异常传播到调用方 |
| `testInterceptor_catchAndRethrowException` | Interceptor 捕获并重新抛出异常 | Interceptor 的捕获日志存在 |
| `testProxyFactory_selectsJdk_forInterfaceTarget` | ProxyFactory 对有接口类 | 选择 JDK 代理 |

---

### 3.5 CglibProxyTest.java

**测试路径**：`org.springframework.test.aop.CglibProxyTest`
**被测对象**：`CglibAopProxy`、`ProxyFactory`

**前提**：目标类不需要实现接口（CGLIB 通过字节码子类化代理）

#### 3.5.1 正向测试

| 测试方法 | 测试场景 | 期望结果 |
|---------|---------|---------|
| `testCglibProxy_noInterface` | 对没有接口的类创建 CGLIB 代理 | 返回 instanceof 目标类 |
| `testCglibProxy_instanceofTargetClass` | 代理对象的类型关系 | assertTrue instanceof PlainService |
| `testCglibProxy_aroundAdvice` | Around 通知在前后执行 | before → after 各记录一次 |
| `testCglibProxy_modifyReturnValue` | 修改返回值 | 返回 "MODIFIED:original-message" |
| `testCglibProxy_methodMatcher_selective` | 只拦截 getMessage 方法 | getMessage 被拦截，doWork 不被拦截 |
| `testCglibProxy_withInterface_proxyTargetClass` | 强制 CGLIB（proxyTargetClass=true） | 代理 instanceof 目标类 |
| `testCglibProxy_exceptionPropagation` | 目标方法抛出异常 | 异常传播到调用方 |
| `testProxyFactory_selectsCglib_forNoInterfaceTarget` | ProxyFactory 对无接口类 | 自动选择 CGLIB |

---

### 3.6 TransactionTest.java

**测试路径**：`org.springframework.test.tx.TransactionTest`
**被测对象**：`DataSourceTransactionManager`、`TransactionInterceptor`、`TransactionSynchronizationManager`

**依赖**：H2 内存数据库（`jdbc:h2:mem:txtest`）

#### 3.6.1 正向测试

| 测试方法 | 测试场景 | 期望结果 |
|---------|---------|---------|
| `testProgrammatic_commit` | 编程式事务 commit | 数据持久化（count=1） |
| `testProgrammatic_rollback` | 编程式事务 rollback | 数据回退（count=0） |
| `testDeclarative_commit` | @Transactional 方法正常执行 | 数据持久化 |
| `testDeclarative_rollback_onRuntimeException` | @Transactional 方法抛 RuntimeException | 数据回滚（count=0） |
| `testTransactionSynchronization_sameConnection` | 同一事务内获取 Connection | 两次返回同一 Connection 实例 |
| `testPropagation_REQUIRED_noOuterTransaction_createsNew` | REQUIRED 无外层事务 | isNewTransaction() == true |
| `testPropagation_REQUIRED_withOuterTransaction_joinsExisting` | REQUIRED 有外层事务 | isNewTransaction() == false |
| `testPropagation_REQUIRES_NEW_suspends_outerTransaction` | REQUIRES_NEW 挂起外层 | 内层回滚不影响外层数据 |

---

## 4. 三级缓存测试重点说明

### 4.1 验证三级缓存状态（对象同一性验证）

通过 `testBidirectionalCircularDependency_objectIdentity` 和 `testTriangularCircularDependency` 测试：

```
验证点：
- B.getNodeA() == beanFactory.getBean("nodeA")   // B 持有的 A 与容器中的 A 同一实例
- A.getNodeB() == beanFactory.getBean("nodeB")   // A 持有的 B 与容器中的 B 同一实例
- C.getNodeA() == beanFactory.getBean("nodeA")   // 三角依赖中 C 持有的 A 与容器中的 A 同一实例
```

---

## 5. 测试执行

### 5.1 运行命令

```bash
# 运行所有测试（需先在根目录 install）
mvn clean install -DskipTests -Dsort.skip=true
mvn clean test -pl spring-test -Dsort.skip=true

# 运行指定测试类
mvn clean test -pl spring-test -Dtest=CircularDependencyTest -Dsort.skip=true

# 运行指定方法
mvn clean test -pl spring-test -Dtest=CircularDependencyTest#testBidirectionalCircularDependency -Dsort.skip=true
```

### 5.2 实际执行结果（2026-05-08）

```
Tests run: 55, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

---

## 6. 验收标准

| 指标 | 目标 | 实际 |
|-----|------|------|
| 测试通过率 | 100% | 100%（55/55）|
| 三级缓存场景覆盖 | 单向/双向/三角 | ✅ 全覆盖 |
| AOP 类型覆盖 | JDK + CGLIB | ✅ 全覆盖 |
| 事务传播覆盖 | REQUIRED + REQUIRES_NEW | ✅ 已覆盖 |
| 对象同一性验证 | 循环依赖中实例唯一 | ✅ 已验证 |

---

*文档结束*
