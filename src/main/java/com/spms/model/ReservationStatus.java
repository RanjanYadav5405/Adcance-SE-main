package com.spms.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Lifecycle of a booking over a time window (state machine, Figure 6 of the report).
 * Kept separate from {@link com.spms.model.spot.SpotStatus}, which describes the bay's
 * physical condition right now.
 */
public enum ReservationStatus {
    PENDING,    // created, payment outstanding (10-minute hold)
    CONFIRMED,  // payment captured
    ACTIVE,     // driver has checked in
    COMPLETED,  // driver has left or the end time has passed
    CANCELLED,  // cancelled by the driver or after a failed payment
    EXPIRED;    // unpaid hold elapsed or no-show after the grace period

    /** Statuses that still hold the spot for their window and therefore block overlapping bookings. */
    public static final Set<ReservationStatus> BLOCKING = EnumSet.of(PENDING, CONFIRMED, ACTIVE);

    /** @return true if this status still occupies the time window of its spot. */
    public boolean isBlocking() {
        return BLOCKING.contains(this);
    }
}
