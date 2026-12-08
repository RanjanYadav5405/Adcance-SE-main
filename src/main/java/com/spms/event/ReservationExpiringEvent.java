package com.spms.event;

import java.time.Instant;

/** A booking ends within 15 minutes - published by ReservationExpiryScheduler (FR10). */
public record ReservationExpiringEvent(Long reservationId, Long driverId, Instant endTime, Instant occurredAt)
        implements ParkingEvent {
}
