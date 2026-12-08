package com.spms.exception;

/** Registration with an e-mail address that already has an account (HTTP 409). */
public class DuplicateAccountException extends SpmsException {

    public DuplicateAccountException() {
        // Generic wording so the response does not confirm which e-mail addresses are registered.
        super("An account could not be created with these details");
    }
}
