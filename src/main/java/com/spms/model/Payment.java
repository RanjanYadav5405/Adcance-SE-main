package com.spms.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * One payment attempt for a reservation (composed by Reservation; Figure 3 shows 0..*).
 *
 * <p>No card data is stored: the browser sends a single-use token to the payment gateway
 * and the SPMS keeps only the gateway reference (PCI DSS scope reduction, Section 10).
 * The unique {@code idempotencyKey} stops a double click from charging twice.</p>
 */
@Entity
@Table(name = "payment")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = "GBP";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    /** Reference returned by the gateway; null when the attempt failed. */
    @Column(name = "gateway_reference", unique = true, length = 64)
    private String gatewayReference;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 64)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Payment() {
        // JPA only
    }

    private Payment(Reservation reservation, BigDecimal amount, PaymentStatus status,
                    String gatewayReference, String idempotencyKey, Instant now) {
        this.reservation = Objects.requireNonNull(reservation, "reservation");
        this.amount = Objects.requireNonNull(amount, "amount");
        this.status = status;
        this.gatewayReference = gatewayReference;
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.createdAt = now;
    }

    /** A successful capture. */
    public static Payment captured(Reservation r, BigDecimal amount, String reference, String key, Instant now) {
        return new Payment(r, amount, PaymentStatus.CAPTURED, Objects.requireNonNull(reference), key, now);
    }

    /** A declined attempt; kept for audit and so the driver can retry with a new key. */
    public static Payment failed(Reservation r, BigDecimal amount, String key, Instant now) {
        return new Payment(r, amount, PaymentStatus.FAILED, null, key, now);
    }

    /** CAPTURED -> REFUNDED (rule A4). */
    public void markRefunded() {
        if (status != PaymentStatus.CAPTURED) {
            throw new IllegalStateException("Only a captured payment can be refunded");
        }
        status = PaymentStatus.REFUNDED;
    }

    public Long getId() { return id; }
    public Reservation getReservation() { return reservation; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public PaymentStatus getStatus() { return status; }
    public String getGatewayReference() { return gatewayReference; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getCreatedAt() { return createdAt; }
}
