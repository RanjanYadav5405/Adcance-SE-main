package com.spms.event.observer;

import com.spms.event.ParkingEvent;
import com.spms.event.ParkingEventObserver;
import com.spms.event.ReservationCancelledEvent;
import com.spms.event.ReservationConfirmedEvent;
import com.spms.event.ReservationExpiringEvent;
import com.spms.service.NotificationService;
import org.springframework.stereotype.Component;

/** Concrete observer: tells the driver about changes to their own bookings (FR07, FR08, FR10). */
@Component
public class DriverNotificationObserver implements ParkingEventObserver {

    private final NotificationService notifications;

    public DriverNotificationObserver(NotificationService notifications) {
        this.notifications = notifications;
    }

    @Override
    public boolean supports(ParkingEvent event) {
        return event instanceof ReservationConfirmedEvent
                || event instanceof ReservationCancelledEvent
                || event instanceof ReservationExpiringEvent;
    }

    @Override
    public void onEvent(ParkingEvent event) {
        // Pattern matching for switch (Java 21) chooses the message for each event type.
        switch (event) {
            case ReservationConfirmedEvent e -> notifications.notifyUser(e.driverId(), e.reservationId(),
                    "RESERVATION_CONFIRMED", "Your booking of spot " + e.spotCode() + " is confirmed.");
            case ReservationCancelledEvent e -> notifications.notifyUser(e.driverId(), e.reservationId(),
                    "RESERVATION_CANCELLED", "Your booking was cancelled (" + e.reason() + ")"
                            + (e.refunded() ? " and has been refunded." : "."));
            case ReservationExpiringEvent e -> notifications.notifyUser(e.driverId(), e.reservationId(),
                    "RESERVATION_EXPIRING", "Your booking ends at " + e.endTime() + ". Please return to your vehicle.");
            default -> { /* not supported - filtered out by supports() */ }
        }
    }
}
