package com.spms.controller;

import com.spms.dto.NotificationView;
import com.spms.security.SpmsUserDetails;
import com.spms.service.ParkingSystem;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** In-app notifications produced by the Observer pattern (FR10, FR11). Any logged-in user. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final ParkingSystem parkingSystem;

    public NotificationController(ParkingSystem parkingSystem) {
        this.parkingSystem = parkingSystem;
    }

    @GetMapping
    public List<NotificationView> mine(@AuthenticationPrincipal SpmsUserDetails user) {
        return parkingSystem.notificationsFor(user.getId());
    }
}
