package com.spms.exception;

/** The requested time window breaks rule A3 (length, advance limit or start in the past) (HTTP 400). */
public class InvalidBookingWindowException extends SpmsException {

    public InvalidBookingWindowException(String message) {
        super(message);
    }
}
