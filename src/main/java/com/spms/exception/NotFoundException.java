package com.spms.exception;

/**
 * A requested resource does not exist <em>or does not belong to the caller</em>.
 * Returning "not found" for another driver's reservation avoids revealing that it exists
 * (prevents IDOR enumeration, OWASP A01 Broken Access Control).
 */
public class NotFoundException extends SpmsException {

    public NotFoundException(String resource, Object id) {
        super(resource + " " + id + " was not found");
    }
}
