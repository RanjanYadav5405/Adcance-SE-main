package com.spms.service;

import com.spms.dto.NotificationView;
import com.spms.model.Notification;
import com.spms.model.Role;
import com.spms.model.User;
import com.spms.repository.NotificationRepository;
import com.spms.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

/**
 * Stores in-app notifications created by the observers (FR10, FR11). Sending e-mail or SMS
 * would be added here (or as another observer) without changing the booking code.
 */
@Service
public class NotificationService {

    private final NotificationRepository notifications;
    private final UserRepository users;
    private final Clock clock;

    public NotificationService(NotificationRepository notifications, UserRepository users, Clock clock) {
        this.notifications = notifications;
        this.users = users;
        this.clock = clock;
    }

    /** REQUIRES_NEW because observers run after the original transaction has committed. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyUser(Long userId, Long reservationId, String eventType, String message) {
        User recipient = users.getReferenceById(userId);   // proxy: no extra SELECT needed
        notifications.save(new Notification(recipient, reservationId, eventType, message, clock.instant()));
    }

    /** Sends the same message to every user with a role (for example all attendants). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyRole(Role role, String eventType, String message) {
        for (User user : users.findByRole(role)) {
            notifications.save(new Notification(user, null, eventType, message, clock.instant()));
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationView> listFor(Long userId) {
        return notifications.findByRecipientIdOrderByCreatedAtDesc(userId).stream()
                .map(NotificationView::from).toList();
    }
}
