package org.springframework.beans;

/**
 * 单个属性值，不可变对象。
 * 持有属性名和对应的值（可以是原始值，也可以是 BeanReference 等引用）。
 */
public class PropertyValue {

    private final String name;

    private final Object value;

    public PropertyValue(String name, Object value) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("Property name must not be null or empty");
        }
        this.name = name;
        this.value = value;
    }

    public String getName() {
        return name;
    }

    public Object getValue() {
        return value;
    }

    @Override
    public String toString() {
        return "PropertyValue{name='" + name + "', value=" + value + '}';
    }
}
