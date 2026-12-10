package com.framework.data;

/**
 * Client input error (vs DatabaseException: programmer/config error).
 */
public class BindException extends RuntimeException {

    public BindException(String message, Throwable cause) {
        super(message, cause);
    }
}
