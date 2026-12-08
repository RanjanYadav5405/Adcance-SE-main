package com.spms.model;

import com.spms.exception.IllegalReservationStateException;
import com.spms.model.spot.ParkingSpot;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * A driver's booking of one spot for one time window (brief: "Reservation").
 *
 * <p><b>Encapsulation of the state machine (Figure 6).</b> There is deliberately no
 * {@code setStatus()}: the status changes only through guarded, intention-revealing methods
 * ({@link #confirm()}, {@link #checkIn(Instant)}, {@link #complete()}, {@link #cancel(Instant)},
 * {@link #expire()}). Any illegal transition throws {@link IllegalReservationStateException}.</p>
 *
 * <p>Methods that depend on time receive {@code now} as a parameter instead of reading the
 * system clock, which keeps them deterministic and testable at exact boundaries
 * (for example 59 versus 60 minutes before the start).</p>
 */
@Entity
@Table(name = "reservation", indexes = @Index(name = "ix_reservation_spot_window",
        columnList = "spot_id, start_time, end_time"))
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reservation_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "driver_id", nullable = false)
    private Driver driver;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "spot_id", nullable = false)
    private ParkingSpot spot;

    /** The tariff that produced the quoted price (price transparency). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "policy_id", nullable = false)
    private PricingPolicy policy;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatus status;

    /** Price fixed at booking time; later tariff changes cannot alter it. */
    @Column(name = "quoted_cost", nullable = false, precision = 8, scale = 2)
    private BigDecimal quotedCost;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** Set when the 15-minute end alert is sent, making the scheduler idempotent. */
    @Column(name = "expiry_alert_sent_at")
    private Instant expiryAlertSentAt;

    /** Optimistic lock: a stale update (for example a double click) fails instead of overwriting. */
    @Version
    private long version;

    protected Reservation() {
        // JPA only
    }

    private Reservation(Driver driver, ParkingSpot spot, PricingPolicy policy,
                        Instant start, Instant end, BigDecimal quotedCost, Instant now) {
        this.driver = Objects.requireNonNull(driver, "driver");
        this.spot = Objects.requireNonNull(spot, "spot");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.startTime = Objects.requireNonNull(start, "start");
        this.endTime = Objects.requireNonNull(end, "end");
        this.quotedCost = Objects.requireNonNull(quotedCost, "quotedCost");
        this.createdAt = Objects.requireNonNull(now, "now");
        this.status = ReservationStatus.PENDING;   // every booking starts unpaid
    }

    /**
     * Creates a new PENDING reservation. The caller (ReservationService) has already
     * validated the window, the eligibility and the absence of overlaps.
     */
    public static Reservation pending(Driver driver, ParkingSpot spot, PricingPolicy policy,
                                      Instant start, Instant end, BigDecimal quotedCost, Instant now) {
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("end must be after start");
        }
        return new Reservation(driver, spot, policy, start, end, quotedCost, now);
    }

    // ------------------------------------------------------------------ transitions

    /** PENDING -> CONFIRMED once the payment has been captured. */
    public void confirm() {
        requireStatus(ReservationStatus.PENDING, "confirm");
        status = ReservationStatus.CONFIRMED;
    }

    /** CONFIRMED -> ACTIVE when the driver arrives between start-15 min and start+15 min. */
    public void checkIn(Instant now) {
        requireStatus(ReservationStatus.CONFIRMED, "check in");
        Instant earliest = startTime.minus(BookingRules.CHECK_IN_GRACE);
        Instant latest = startTime.plus(BookingRules.CHECK_IN_GRACE);
        if (now.isBefore(earliest) || now.isAfter(latest)) {
            throw new IllegalReservationStateException(id, status, "check in outside the allowed window");
        }
        status = ReservationStatus.ACTIVE;
    }

    /** ACTIVE -> COMPLETED when the driver leaves or the end time is reached. */
    public void complete() {
        requireStatus(ReservationStatus.ACTIVE, "complete");
        status = ReservationStatus.COMPLETED;
    }

    /**
     * PENDING or CONFIRMED -> CANCELLED. A confirmed booking cannot be cancelled once
     * its start time has passed (the driver should check out instead).
     */
    public void cancel(Instant now) {
        if (status != ReservationStatus.PENDING && status != ReservationStatus.CONFIRMED) {
            throw new IllegalReservationStateException(id, status, "cancel");
        }
        if (status == ReservationStatus.CONFIRMED && !now.isBefore(startTime)) {
            throw new IllegalReservationStateException(id, status, "cancel after the start time");
        }
        status = ReservationStatus.CANCELLED;
    }

    /** PENDING (unpaid hold elapsed) or CONFIRMED (no-show) -> EXPIRED. Called by the scheduler. */
    public void expire() {
        if (status != ReservationStatus.PENDING && status != ReservationStatus.CONFIRMED) {
            throw new IllegalReservationStateException(id, status, "expire");
        }
        status = ReservationStatus.EXPIRED;
    }

    /** Records that the 15-minute end alert was sent so it is never sent twice. */
    public void markExpiryAlertSent(Instant now) {
        this.expiryAlertSentAt = now;
    }

    // ------------------------------------------------------------------ business rules

    /** Rule A4: cancelling at least one hour before the start is fully refundable. */
    public boolean isRefundable(Instant now) {
        return status == ReservationStatus.CONFIRMED
                && Duration.between(now, startTime).compareTo(BookingRules.REFUND_NOTICE) >= 0;
    }

    /** Rule A3: an unpaid hold lapses after 10 minutes. */
    public boolean isPaymentHoldElapsed(Instant now) {
        return status == ReservationStatus.PENDING
                && !now.isBefore(createdAt.plus(BookingRules.PAYMENT_HOLD));
    }

    /** Rule A3: a confirmed booking with no arrival 15 minutes after the start is a no-show. */
    public boolean isNoShow(Instant now) {
        return status == ReservationStatus.CONFIRMED
                && now.isAfter(startTime.plus(BookingRules.CHECK_IN_GRACE));
    }

    /** Half-open interval test [start, end): 10:00-11:00 and 11:00-12:00 do not overlap. */
    public boolean overlaps(Instant otherStart, Instant otherEnd) {
        return startTime.isBefore(otherEnd) && otherStart.isBefore(endTime);
    }

    public Duration getDuration() {
        return Duration.between(startTime, endTime);
    }

    private void requireStatus(ReservationStatus expected, String action) {
        if (status != expected) {
            throw new IllegalReservationStateException(id, status, action);
        }
    }

    public Long getId() { return id; }
    public Driver getDriver() { return driver; }
    public ParkingSpot getSpot() { return spot; }
    public PricingPolicy getPolicy() { return policy; }
    public Instant getStartTime() { return startTime; }
    public Instant getEndTime() { return endTime; }
    public ReservationStatus getStatus() { return status; }
    public BigDecimal getQuotedCost() { return quotedCost; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiryAlertSentAt() { return expiryAlertSentAt; }
}
