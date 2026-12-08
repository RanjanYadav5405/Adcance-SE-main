package com.spms.event;

import java.time.Instant;

/** No in-service bay in the lot is available any more - attendants are alerted (FR11, FR12). */
public record LotFullEvent(Long lotId, String lotName, Instant occurredAt) implements ParkingEvent {
}
