package com.spms.dto;

import java.time.Instant;

/**
 * Internal command passed from the controller to the ParkingSystem facade.
 * {@code driverId} always comes from the authenticated principal, never from the request body.
 */
public record ReservationRequest(Long driverId, Long spotId, Instant start, Instant end) {
}
