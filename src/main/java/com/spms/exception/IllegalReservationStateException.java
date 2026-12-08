package com.spms.exception;

import com.spms.model.ReservationStatus;

/** An operation was attempted that the reservation state machine does not allow (HTTP 409). */
public class IllegalReservationStateException extends SpmsException {

    public IllegalReservationStateException(Long reservationId, ReservationStatus status, String action) {
        super("Cannot " + action + " reservation " + reservationId + " in status " + status);
    }
}
