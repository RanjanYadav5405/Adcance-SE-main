package com.spms.model;

import com.spms.exception.IllegalReservationStateException;
import com.spms.model.spot.ParkingSpot;
import com.spms.model.spot.ParkingSpotFactory;
import com.spms.model.spot.SpotSpecification;
import com.spms.model.spot.SpotType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests of the reservation state machine (Figure 6) and rules A3/A4 (TC06 - TC08). */
class ReservationTest {

    private static final Instant NOW = Instant.parse("2026-12-01T09:00:00Z");
    private static final Instant START = Instant.parse("2026-12-01T12:00:00Z");
    private static final Instant END = START.plus(Duration.ofHours(2));

    /** Builds a fresh PENDING booking 12:00-14:00 created at 09:00. */
    private Reservation newPending() {
        Driver driver = new Driver("d@test.local", "hash", "Test Driver", "AB12CDE", false, false);
        ParkingSpot spot = new ParkingSpotFactory().create(SpotSpecification.standard("S-1", null));
        PricingPolicy policy = PricingPolicy.hourly(null, SpotType.STANDARD, new BigDecimal("2.40"), new BigDecimal("15.00"));
        return Reservation.pending(driver, spot, policy, START, END, new BigDecimal("4.80"), NOW);
    }

    @Test
    void followsTheHappyPathPendingConfirmedActiveCompleted() {
        Reservation r = newPending();
        assertEquals(ReservationStatus.PENDING, r.getStatus());
        r.confirm();
        r.checkIn(START.minus(Duration.ofMinutes(5)));
        assertEquals(ReservationStatus.ACTIVE, r.getStatus());
        r.complete();
        assertEquals(ReservationStatus.COMPLETED, r.getStatus());
    }

    @Test
    void rejectsIllegalTransitions() {
        Reservation r = newPending();
        assertThrows(IllegalReservationStateException.class, r::complete);              // not ACTIVE
        assertThrows(IllegalReservationStateException.class, () -> r.checkIn(START));   // not paid yet
        r.confirm();
        assertThrows(IllegalReservationStateException.class, r::confirm);               // already confirmed
    }

    @Test
    void checkInIsAllowedOnlyFifteenMinutesEitherSideOfTheStart() {
        Reservation early = newPending();
        early.confirm();
        assertThrows(IllegalReservationStateException.class, () -> early.checkIn(START.minus(Duration.ofMinutes(16))));

        Reservation late = newPending();
        late.confirm();
        assertThrows(IllegalReservationStateException.class, () -> late.checkIn(START.plus(Duration.ofMinutes(16))));

        Reservation onTime = newPending();
        onTime.confirm();
        onTime.checkIn(START.plus(Duration.ofMinutes(15)));                             // boundary is inclusive
        assertEquals(ReservationStatus.ACTIVE, onTime.getStatus());
    }

    @Test
    void refundRuleUsesTheOneHourBoundary() {
        Reservation r = newPending();
        r.confirm();
        assertTrue(r.isRefundable(START.minus(Duration.ofMinutes(60))));               // exactly 60 min: refund
        assertFalse(r.isRefundable(START.minus(Duration.ofMinutes(59))));              // 59 min: no refund
    }

    @Test
    void aConfirmedBookingCannotBeCancelledAfterItsStart() {
        Reservation r = newPending();
        r.confirm();
        assertThrows(IllegalReservationStateException.class, () -> r.cancel(START));
        r.cancel(START.minusSeconds(1));
        assertEquals(ReservationStatus.CANCELLED, r.getStatus());
    }

    @Test
    void unpaidHoldLapsesAfterTenMinutesAndNoShowAfterFifteen() {
        Reservation r = newPending();
        assertFalse(r.isPaymentHoldElapsed(NOW.plus(Duration.ofMinutes(9))));
        assertTrue(r.isPaymentHoldElapsed(NOW.plus(Duration.ofMinutes(10))));
        r.confirm();
        assertFalse(r.isNoShow(START.plus(Duration.ofMinutes(15))));
        assertTrue(r.isNoShow(START.plus(Duration.ofMinutes(16))));
        r.expire();
        assertEquals(ReservationStatus.EXPIRED, r.getStatus());
    }

    @Test
    void overlapUsesHalfOpenIntervals() {
        Reservation r = newPending();                                                  // 12:00-14:00
        assertTrue(r.overlaps(START.plus(Duration.ofMinutes(30)), END.plus(Duration.ofHours(1))));
        assertFalse(r.overlaps(END, END.plus(Duration.ofHours(1))));                   // back-to-back is fine
        assertFalse(r.overlaps(START.minus(Duration.ofHours(1)), START));
    }
}
