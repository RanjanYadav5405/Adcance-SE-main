package com.spms.event.observer;

import com.spms.event.LotFullEvent;
import com.spms.event.ParkingEvent;
import com.spms.event.ParkingEventObserver;
import com.spms.model.Role;
import com.spms.service.NotificationService;
import org.springframework.stereotype.Component;

/** Concrete observer: alerts every attendant when a car park becomes full (FR11, FR12). */
@Component
public class AttendantAlertObserver implements ParkingEventObserver {

    private final NotificationService notifications;

    public AttendantAlertObserver(NotificationService notifications) {
        this.notifications = notifications;
    }

    @Override
    public boolean supports(ParkingEvent event) {
        return event instanceof LotFullEvent;
    }

    @Override
    public void onEvent(ParkingEvent event) {
        if (event instanceof LotFullEvent full) {          // pattern matching avoids an explicit cast
            notifications.notifyRole(Role.ATTENDANT, "LOT_FULL", "Car park " + full.lotName() + " is now full");
        }
    }
}
