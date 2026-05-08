package org.springframework.transaction;

/**
 * 事务异常基类。所有事务相关的异常都应继承此类。
 */
public class TransactionException extends RuntimeException {

    public TransactionException(String message) {
        super(message);
    }

    public TransactionException(String message, Throwable cause) {
        super(message, cause);
    }
}
