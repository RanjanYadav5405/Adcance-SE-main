package com.spms.model;

import java.time.Duration;

/**
 * Hypothetical business rules from Table 1 of the report (assumptions A3 and A4).
 * Centralised as constants so that the domain model, the scheduler and the tests
 * all use exactly the same boundaries.
 */
public final class BookingRules {

    /** Shortest bookable window (A3). */
    public static final Duration MIN_DURATION = Duration.ofMinutes(15);
    /** Longest bookable window (A3). */
    public static final Duration MAX_DURATION = Duration.ofHours(24);
    /** How far ahead a driver may book (A3). */
    public static final Duration MAX_ADVANCE = Duration.ofDays(14);
    /** How long an unpaid PENDING booking holds the spot (A3). */
    public static final Duration PAYMENT_HOLD = Duration.ofMinutes(10);
    /** Check-in is allowed from 15 minutes before to 15 minutes after the start time (A3). */
    public static final Duration CHECK_IN_GRACE = Duration.ofMinutes(15);
    /** Cancellation at least this long before the start is fully refunded (A4). */
    public static final Duration REFUND_NOTICE = Duration.ofHours(1);
    /** Drivers are alerted this long before their booking ends (FR10). */
    public static final Duration EXPIRY_ALERT_LEAD = Duration.ofMinutes(15);

    private BookingRules() {
        // constants only - no instances
    }
}
