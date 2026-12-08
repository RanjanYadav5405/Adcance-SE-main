package com.spms.event.observer;

import com.spms.event.LotFullEvent;
import com.spms.event.ParkingEvent;
import com.spms.event.ParkingEventObserver;
import com.spms.event.ReservationCancelledEvent;
import com.spms.event.ReservationConfirmedEvent;
import com.spms.event.ReservationExpiringEvent;
import com.spms.event.SpotAvailableEvent;
import com.spms.service.AuditService;
import org.springframework.stereotype.Component;

/** Concrete observer: records every parking event in the append-only audit log (NFR08). */
@Component
public class AuditTrailObserver implements ParkingEventObserver {

    private final AuditService audit;

    public AuditTrailObserver(AuditService audit) {
        this.audit = audit;
    }

    @Override
    public boolean supports(ParkingEvent event) {
        return true;   // the audit trail is interested in everything
    }

    @Override
    public void onEvent(ParkingEvent event) {
        // The sealed interface makes this switch exhaustive: a new event type will not compile
        // until the audit trail decides how to record it.
        switch (event) {
            case SpotAvailableEvent e -> audit.record(null, "SPOT_AVAILABLE", "PARKING_SPOT", e.spotId(), e.occurredAt());
            case LotFullEvent e -> audit.record(null, "LOT_FULL", "PARKING_LOT", e.lotId(), e.occurredAt());
            case ReservationConfirmedEvent e -> audit.record(e.driverId(), "RESERVATION_CONFIRMED", "RESERVATION", e.reservationId(), e.occurredAt());
            case ReservationCancelledEvent e -> audit.record(e.driverId(), "RESERVATION_" + e.reason().toUpperCase().replace(' ', '_'), "RESERVATION", e.reservationId(), e.occurredAt());
            case ReservationExpiringEvent e -> audit.record(null, "EXPIRY_ALERT_SENT", "RESERVATION", e.reservationId(), e.occurredAt());
        }
    }
}
