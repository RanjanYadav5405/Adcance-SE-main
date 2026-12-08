package com.spms.exception;

/**
 * Base class of all domain exceptions. They are unchecked so that a transaction rolls back
 * automatically, and they carry no HTTP knowledge: GlobalExceptionHandler maps them to
 * status codes, keeping the model independent of the web layer (MVC separation).
 */
public abstract class SpmsException extends RuntimeException {

    protected SpmsException(String message) {
        super(message);
    }
}
