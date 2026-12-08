package com.spms.event;

import java.time.Instant;

/** A booking was cancelled by the driver or expired by the system (FR08, FR17). */
public record ReservationCancelledEvent(Long reservationId, Long driverId, String reason,
                                        boolean refunded, Instant occurredAt) implements ParkingEvent {
}
