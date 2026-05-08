package org.springframework.beans.factory.support;

import org.springframework.beans.PropertyValues;

/**
 * Bean 元数据描述，持有实例化和初始化一个 Bean 所需的全部信息。
 */
public class BeanDefinition {

    /** 单例作用域常量 */
    public static final String SCOPE_SINGLETON = "singleton";

    /** 原型作用域常量 */
    public static final String SCOPE_PROTOTYPE = "prototype";

    /** Bean 的 Class 对象 */
    private Class<?> beanClass;

    /** 作用域，默认单例 */
    private String scope = SCOPE_SINGLETON;

    /** 是否懒加载，默认 false */
    private boolean lazyInit = false;

    /** 初始化方法名 */
    private String initMethodName;

    /** 销毁方法名 */
    private String destroyMethodName;

    /** 属性值集合 */
    private PropertyValues propertyValues;

    /** 是否为主候选 Bean */
    private boolean primary = false;

    public BeanDefinition(Class<?> beanClass) {
        this.beanClass = beanClass;
        this.propertyValues = new PropertyValues();
    }

    public BeanDefinition(Class<?> beanClass, PropertyValues propertyValues) {
        this.beanClass = beanClass;
        this.propertyValues = (propertyValues != null) ? propertyValues : new PropertyValues();
    }

    public Class<?> getBeanClass() {
        return beanClass;
    }

    public void setBeanClass(Class<?> beanClass) {
        this.beanClass = beanClass;
    }

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }

    public boolean isLazyInit() {
        return lazyInit;
    }

    public void setLazyInit(boolean lazyInit) {
        this.lazyInit = lazyInit;
    }

    public String getInitMethodName() {
        return initMethodName;
    }

    public void setInitMethodName(String initMethodName) {
        this.initMethodName = initMethodName;
    }

    public String getDestroyMethodName() {
        return destroyMethodName;
    }

    public void setDestroyMethodName(String destroyMethodName) {
        this.destroyMethodName = destroyMethodName;
    }

    public PropertyValues getPropertyValues() {
        return propertyValues;
    }

    public void setPropertyValues(PropertyValues propertyValues) {
        this.propertyValues = propertyValues;
    }

    public boolean isPrimary() {
        return primary;
    }

    public void setPrimary(boolean primary) {
        this.primary = primary;
    }

    /**
     * 是否为单例作用域。
     */
    public boolean isSingleton() {
        return SCOPE_SINGLETON.equals(scope);
    }

    /**
     * 是否为原型作用域。
     */
    public boolean isPrototype() {
        return SCOPE_PROTOTYPE.equals(scope);
    }
}
