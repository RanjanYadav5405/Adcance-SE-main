package com.spms.exception;

/** The Factory rejected a spot specification (HTTP 400). */
public class InvalidSpotSpecificationException extends SpmsException {

    public InvalidSpotSpecificationException(String message) {
        super(message);
    }
}
