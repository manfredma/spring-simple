package org.springframework.beans.factory;

/**
 * 支持父子容器层级关系的 BeanFactory 扩展接口。
 */
public interface HierarchicalBeanFactory extends BeanFactory {

    /**
     * 返回父 BeanFactory，若不存在则返回 null。
     */
    BeanFactory getParentBeanFactory();
}
