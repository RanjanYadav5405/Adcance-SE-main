package com.spms.exception;

import java.time.Instant;

/** The spot is already held for an overlapping window, or is out of service (HTTP 409). */
public class SpotUnavailableException extends SpmsException {

    public SpotUnavailableException(Long spotId, Instant start, Instant end) {
        super("Spot " + spotId + " is not available from " + start + " to " + end);
    }
}
