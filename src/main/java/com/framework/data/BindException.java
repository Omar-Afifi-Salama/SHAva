package com.framework.data;

/**
 * Thrown when HTTP input cannot be bound onto a model field (unparseable
 * numbers, wrong shapes). Semantically a CLIENT error, unlike
 * DatabaseException (programmer/config error).
 */
public class BindException extends RuntimeException {

    public BindException(String message, Throwable cause) {
        super(message, cause);
    }
}
