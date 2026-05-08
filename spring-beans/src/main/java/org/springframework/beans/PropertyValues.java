package org.springframework.beans;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 属性值集合，持有若干 {@link PropertyValue} 对象。
 */
public class PropertyValues {

    private final List<PropertyValue> propertyValueList = new ArrayList<>();

    /**
     * 添加一个属性值。若同名属性已存在则覆盖。
     */
    public void addPropertyValue(PropertyValue pv) {
        // 覆盖同名属性
        for (int i = 0; i < propertyValueList.size(); i++) {
            if (propertyValueList.get(i).getName().equals(pv.getName())) {
                propertyValueList.set(i, pv);
                return;
            }
        }
        propertyValueList.add(pv);
    }

    /**
     * 根据属性名查找 {@link PropertyValue}，找不到返回 null。
     */
    public PropertyValue getPropertyValue(String propertyName) {
        for (PropertyValue pv : propertyValueList) {
            if (pv.getName().equals(propertyName)) {
                return pv;
            }
        }
        return null;
    }

    /**
     * 返回所有属性值的不可变列表。
     */
    public List<PropertyValue> getPropertyValues() {
        return Collections.unmodifiableList(propertyValueList);
    }

    /**
     * 是否为空（没有任何属性值）。
     */
    public boolean isEmpty() {
        return propertyValueList.isEmpty();
    }
}
