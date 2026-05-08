package org.springframework.beans.factory.support;

/**
 * 在 PropertyValues 中表示对另一个 Bean 的引用。
 * 容器在注入属性时会将其解析为实际的 Bean 实例。
 */
public class BeanReference {

    private final String beanName;

    public BeanReference(String beanName) {
        this.beanName = beanName;
    }

    public String getBeanName() {
        return beanName;
    }

    @Override
    public String toString() {
        return "BeanReference{beanName='" + beanName + "'}";
    }
}
