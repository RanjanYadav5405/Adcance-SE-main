package com.spms.dto;

import com.spms.model.PricingType;
import com.spms.model.Reservation;
import com.spms.model.ReservationStatus;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Read model returned to clients. Built inside the service transaction so lazy
 * associations are loaded, and so that entities are never exposed directly to the view
 * (prevents over-posting and accidental data leakage).
 */
public record ReservationView(Long reservationId,
                              Long spotId,
                              String spotCode,
                              String lotName,
                              Instant start,
                              Instant end,
                              ReservationStatus status,
                              BigDecimal quotedCost,
                              PricingType pricingType) {

    public static ReservationView from(Reservation r) {
        return new ReservationView(r.getId(), r.getSpot().getId(), r.getSpot().getSpotCode(),
                r.getSpot().getLot().getName(), r.getStartTime(), r.getEndTime(), r.getStatus(),
                r.getQuotedCost(), r.getPolicy().getPricingType());
    }
}
