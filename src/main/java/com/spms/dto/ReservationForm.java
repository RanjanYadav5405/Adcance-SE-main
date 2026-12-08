package com.spms.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

/**
 * JSON body of "POST /api/reservations". Bean Validation rejects malformed input before it
 * reaches the model (OWASP input validation). Note that there is no driverId field: the
 * controller takes the driver from the security context to prevent IDOR attacks.
 */
public record ReservationForm(@NotNull @Positive Long spotId,
                              @NotNull @Future Instant start,
                              @NotNull @Future Instant end) {

    public ReservationRequest toRequest(Long authenticatedDriverId) {
        return new ReservationRequest(authenticatedDriverId, spotId, start, end);
    }
}
