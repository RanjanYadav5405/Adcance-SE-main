package com.spms.dto;

import com.spms.model.ReservationStatus;

/** Result of a cancellation, stating whether rule A4 led to a refund. */
public record CancellationView(Long reservationId, ReservationStatus status, boolean refunded) {
}
