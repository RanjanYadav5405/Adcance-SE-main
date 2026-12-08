package com.spms.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;

/** An in-app message created by an Observer (FR10, FR11). E-mail/SMS channels are future work. */
@Entity
@Table(name = "notification")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notification_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User recipient;

    /** Optional link to the reservation the message concerns. */
    @Column(name = "reservation_id")
    private Long reservationId;

    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;

    @Column(nullable = false, length = 300)
    private String message;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "read_at")
    private Instant readAt;

    protected Notification() {
        // JPA only
    }

    public Notification(User recipient, Long reservationId, String eventType, String message, Instant now) {
        this.recipient = Objects.requireNonNull(recipient, "recipient");
        this.reservationId = reservationId;
        this.eventType = Objects.requireNonNull(eventType, "eventType");
        this.message = Objects.requireNonNull(message, "message");
        this.createdAt = now;
    }

    public void markRead(Instant now) {
        if (readAt == null) {
            readAt = now;
        }
    }

    public Long getId() { return id; }
    public User getRecipient() { return recipient; }
    public Long getReservationId() { return reservationId; }
    public String getEventType() { return eventType; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReadAt() { return readAt; }
}
