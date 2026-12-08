package com.spms.event;

import java.time.Instant;

/** A bay has become available again (check-out, cancellation or expiry) - FR11. */
public record SpotAvailableEvent(Long spotId, Long lotId, String spotCode, Instant occurredAt)
        implements ParkingEvent {
}
