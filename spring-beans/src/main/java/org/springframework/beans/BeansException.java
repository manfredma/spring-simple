package org.springframework.beans;

/**
 * 所有 beans 包异常的超类。
 * RuntimeException，调用方无需强制捕获。
 */
public class BeansException extends RuntimeException {

    public BeansException(String message) {
        super(message);
    }

    public BeansException(String message, Throwable cause) {
        super(message, cause);
    }
}
