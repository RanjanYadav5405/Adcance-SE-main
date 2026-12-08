package com.spms.event;

import java.time.Instant;

/** Payment was captured and the booking is confirmed (FR07). */
public record ReservationConfirmedEvent(Long reservationId, Long driverId, String spotCode, Instant occurredAt)
        implements ParkingEvent {
}
