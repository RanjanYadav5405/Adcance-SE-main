package com.spms.service;

import com.spms.exception.InvalidBookingWindowException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/** Boundary tests of rule A3: 15 minutes to 24 hours, up to 14 days ahead, not in the past. */
class BookingWindowValidatorTest {

    private static final Instant NOW = Instant.parse("2026-12-01T09:00:00Z");
    private final BookingWindowValidator validator = new BookingWindowValidator();

    @Test
    void acceptsTheShortestAndLongestAllowedWindows() {
        assertDoesNotThrow(() -> validator.validate(NOW, NOW.plus(Duration.ofMinutes(15)), NOW));
        assertDoesNotThrow(() -> validator.validate(NOW, NOW.plus(Duration.ofHours(24)), NOW));
        Instant lastStart = NOW.plus(Duration.ofDays(14));
        assertDoesNotThrow(() -> validator.validate(lastStart, lastStart.plus(Duration.ofHours(1)), NOW));
    }

    @Test
    void rejectsWindowsOutsideTheRules() {
        assertThrows(InvalidBookingWindowException.class,
                () -> validator.validate(NOW, NOW.plus(Duration.ofMinutes(14)), NOW));               // too short
        assertThrows(InvalidBookingWindowException.class,
                () -> validator.validate(NOW, NOW.plus(Duration.ofHours(24)).plusSeconds(1), NOW));  // too long
        assertThrows(InvalidBookingWindowException.class,
                () -> validator.validate(NOW.minusSeconds(1), NOW.plus(Duration.ofHours(1)), NOW));  // in the past
        Instant tooFar = NOW.plus(Duration.ofDays(15));
        assertThrows(InvalidBookingWindowException.class,
                () -> validator.validate(tooFar, tooFar.plus(Duration.ofHours(1)), NOW));            // > 14 days ahead
        assertThrows(InvalidBookingWindowException.class,
                () -> validator.validate(NOW.plus(Duration.ofHours(2)), NOW.plus(Duration.ofHours(1)), NOW)); // end before start
    }
}
