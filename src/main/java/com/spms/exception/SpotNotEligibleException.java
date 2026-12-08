package com.spms.exception;

/** The driver may not use this spot type, e.g. a petrol car on an EV charger (HTTP 422). */
public class SpotNotEligibleException extends SpmsException {

    public SpotNotEligibleException(Long spotId, String reason) {
        super("You are not eligible to book spot " + spotId + ": " + reason);
    }
}
