package org.springframework.util;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 字符串工具类
 */
public abstract class StringUtils {

    public static boolean hasLength(String str) {
        return str != null && !str.isEmpty();
    }

    public static boolean hasText(String str) {
        return str != null && !str.trim().isEmpty();
    }

    public static boolean isEmpty(String str) {
        return str == null || str.isEmpty();
    }

    /**
     * 将逗号分隔的字符串转为 Set
     */
    public static Set<String> commaDelimitedListToSet(String str) {
        Set<String> set = new LinkedHashSet<>();
        if (hasText(str)) {
            String[] tokens = str.split(",");
            for (String token : tokens) {
                String trimmed = token.trim();
                if (hasText(trimmed)) {
                    set.add(trimmed);
                }
            }
        }
        return set;
    }

    /**
     * 将字符串数组转为逗号分隔字符串
     */
    public static String arrayToCommaDelimitedString(Object[] arr) {
        if (arr == null || arr.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(arr[i]);
        }
        return sb.toString();
    }

    /**
     * 去掉字符串首尾的引号
     */
    public static String stripLeadingAndTrailingQuotes(String str) {
        if (str == null) {
            return null;
        }
        if (str.startsWith("\"") && str.endsWith("\"") && str.length() >= 2) {
            return str.substring(1, str.length() - 1);
        }
        return str;
    }

    /**
     * 将 Collection 转为数组
     */
    public static String[] toStringArray(Collection<String> collection) {
        if (collection == null) {
            return new String[0];
        }
        return collection.toArray(new String[0]);
    }

    /**
     * 首字母小写
     */
    public static String uncapitalize(String str) {
        if (!hasLength(str)) {
            return str;
        }
        return Character.toLowerCase(str.charAt(0)) + str.substring(1);
    }

    /**
     * 首字母大写
     */
    public static String capitalize(String str) {
        if (!hasLength(str)) {
            return str;
        }
        return Character.toUpperCase(str.charAt(0)) + str.substring(1);
    }
}
