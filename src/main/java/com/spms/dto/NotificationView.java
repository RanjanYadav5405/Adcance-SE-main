package com.spms.dto;

import com.spms.model.Notification;

import java.time.Instant;

public record NotificationView(Long id, String eventType, String message, Long reservationId, Instant createdAt) {

    public static NotificationView from(Notification n) {
        return new NotificationView(n.getId(), n.getEventType(), n.getMessage(), n.getReservationId(), n.getCreatedAt());
    }
}
