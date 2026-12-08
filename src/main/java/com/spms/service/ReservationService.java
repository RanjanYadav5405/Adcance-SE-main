package com.spms.service;

import com.spms.dto.CancellationView;
import com.spms.dto.ReservationRequest;
import com.spms.dto.ReservationView;
import com.spms.event.LotFullEvent;
import com.spms.event.ParkingEventPublisher;
import com.spms.event.ReservationCancelledEvent;
import com.spms.event.ReservationExpiringEvent;
import com.spms.event.SpotAvailableEvent;
import com.spms.exception.NotFoundException;
import com.spms.exception.SpotNotEligibleException;
import com.spms.exception.SpotUnavailableException;
import com.spms.model.BookingRules;
import com.spms.model.Driver;
import com.spms.model.Reservation;
import com.spms.model.ReservationStatus;
import com.spms.model.spot.ParkingSpot;
import com.spms.model.spot.SpotStatus;
import com.spms.pricing.PricingService;
import com.spms.pricing.Quote;
import com.spms.repository.DriverRepository;
import com.spms.repository.ParkingSpotRepository;
import com.spms.repository.ReservationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * Booking use cases and the reservation lifecycle (FR05, FR08, FR09, FR17).
 *
 * <p>Every public method is one transaction: the lock, the checks and the insert succeed or
 * fail together. Events are published inside the transaction but delivered to observers
 * only after commit (ObserverDispatcher).</p>
 */
@Service
public class ReservationService {

    private final ReservationRepository reservations;
    private final ParkingSpotRepository spots;
    private final DriverRepository drivers;
    private final PricingService pricing;
    private final PaymentService payments;
    private final ParkingEventPublisher events;
    private final BookingWindowValidator windowValidator;
    private final Clock clock;

    public ReservationService(ReservationRepository reservations, ParkingSpotRepository spots,
                              DriverRepository drivers, PricingService pricing, PaymentService payments,
                              ParkingEventPublisher events, BookingWindowValidator windowValidator, Clock clock) {
        this.reservations = reservations;
        this.spots = spots;
        this.drivers = drivers;
        this.pricing = pricing;
        this.payments = payments;
        this.events = events;
        this.windowValidator = windowValidator;
        this.clock = clock;
    }

    // ================================================================== booking

    /**
     * Creates a PENDING reservation with three layers of protection against double booking:
     * <ol>
     *   <li>a pessimistic row lock on the spot serialises competing bookings for that spot;</li>
     *   <li>an overlap query gives a clear error in the common case;</li>
     *   <li>on PostgreSQL, an exclusion constraint rejects any overlap that slips through
     *       (see db/postgres/constraints.sql); the violation is translated below.</li>
     * </ol>
     */
    @Transactional
    public ReservationView createPending(ReservationRequest req) {
        Instant now = clock.instant();
        windowValidator.validate(req.start(), req.end(), now);

        Driver driver = drivers.findById(req.driverId())
                .orElseThrow(() -> new NotFoundException("Driver", req.driverId()));

        // Layer 1: SELECT ... FOR UPDATE on the spot row.
        ParkingSpot spot = spots.findByIdForUpdate(req.spotId())
                .orElseThrow(() -> new NotFoundException("Parking spot", req.spotId()));

        if (!spot.isInService()) {
            throw new SpotUnavailableException(spot.getId(), req.start(), req.end());
        }
        // Eligibility is part of the ParkingSpot contract (Liskov Substitution).
        if (!spot.isEligibleFor(driver)) {
            throw new SpotNotEligibleException(spot.getId(), spot.getSpotType() + " bays have restricted use");
        }
        // Layer 2: application-level overlap check.
        if (reservations.existsOverlapping(spot.getId(), req.start(), req.end(), ReservationStatus.BLOCKING)) {
            throw new SpotUnavailableException(spot.getId(), req.start(), req.end());
        }

        // The Strategy selected for this lot and spot type produces the price.
        Quote quote = pricing.quote(spot, req.start(), req.end());
        Reservation reservation = Reservation.pending(driver, spot, quote.policy(),
                req.start(), req.end(), quote.amount(), now);
        try {
            // Flush now so a database constraint violation (layer 3) is raised here, not at commit.
            return ReservationView.from(reservations.saveAndFlush(reservation));
        } catch (DataIntegrityViolationException e) {
            throw new SpotUnavailableException(spot.getId(), req.start(), req.end());
        }
    }

    // ================================================================== driver queries

    @Transactional(readOnly = true)
    public List<ReservationView> reservationsOf(Long driverId) {
        return reservations.findByDriverIdOrderByStartTimeDesc(driverId).stream().map(ReservationView::from).toList();
    }

    /** Ownership is part of the query, so another driver's booking is reported as not found. */
    @Transactional(readOnly = true)
    public ReservationView ownedReservation(Long reservationId, Long driverId) {
        return reservations.findByIdAndDriverId(reservationId, driverId).map(ReservationView::from)
                .orElseThrow(() -> new NotFoundException("Reservation", reservationId));
    }

    // ================================================================== lifecycle

    /**
     * Cancels the driver's booking (FR08). Rule A4: a CONFIRMED booking cancelled at least one
     * hour before its start is refunded through the payment gateway.
     */
    @Transactional
    public CancellationView cancel(Long reservationId, Long driverId) {
        Instant now = clock.instant();
        Reservation r = reservations.findOwnedForUpdate(reservationId, driverId)
                .orElseThrow(() -> new NotFoundException("Reservation", reservationId));

        boolean refundDue = r.isRefundable(now);   // evaluate before the status changes
        r.cancel(now);                              // guarded transition (throws if illegal)
        boolean refunded = refundDue && payments.refundCaptured(r);

        releaseSpotIfHeld(r.getSpot(), now);
        events.publish(new ReservationCancelledEvent(r.getId(), driverId, "cancelled by driver", refunded, now));
        return new CancellationView(r.getId(), r.getStatus(), refunded);
    }

    /**
     * Records arrival (CONFIRMED -> ACTIVE) and marks the bay OCCUPIED.
     *
     * @param driverId the driver checking in, or null when an attendant records the arrival
     */
    @Transactional
    public ReservationView checkIn(Long reservationId, Long driverId) {
        Instant now = clock.instant();
        Reservation r = lockReservation(reservationId, driverId);
        r.checkIn(now);
        ParkingSpot spot = r.getSpot();
        spot.markOccupied();
        if (spot.getLot().isFull()) {
            events.publish(new LotFullEvent(spot.getLot().getId(), spot.getLot().getName(), now));
        }
        return ReservationView.from(r);
    }

    /** Records departure (ACTIVE -> COMPLETED) and frees the bay. */
    @Transactional
    public ReservationView checkOut(Long reservationId, Long driverId) {
        Instant now = clock.instant();
        Reservation r = lockReservation(reservationId, driverId);
        r.complete();
        r.getSpot().release();
        publishSpotAvailable(r.getSpot(), now);
        return ReservationView.from(r);
    }

    // ================================================================== scheduled housekeeping (FR10, FR17)

    /** Expires PENDING bookings whose 10-minute payment hold has elapsed. */
    @Transactional
    public int expireUnpaidHolds() {
        Instant now = clock.instant();
        List<Reservation> lapsed = reservations.findByStatusAndCreatedAtBefore(
                ReservationStatus.PENDING, now.minus(BookingRules.PAYMENT_HOLD));
        for (Reservation r : lapsed) {
            r.expire();
            events.publish(new ReservationCancelledEvent(r.getId(), r.getDriver().getId(), "payment hold expired", false, now));
        }
        return lapsed.size();
    }

    /** Expires CONFIRMED bookings with no arrival 15 minutes after the start (no-shows). */
    @Transactional
    public int expireNoShows() {
        Instant now = clock.instant();
        List<Reservation> noShows = reservations.findByStatusAndStartTimeBefore(
                ReservationStatus.CONFIRMED, now.minus(BookingRules.CHECK_IN_GRACE));
        for (Reservation r : noShows) {
            r.expire();
            releaseSpotIfHeld(r.getSpot(), now);
            events.publish(new ReservationCancelledEvent(r.getId(), r.getDriver().getId(), "no show", false, now));
        }
        return noShows.size();
    }

    /** Marks a bay RESERVED when its confirmed booking starts within 15 minutes (Table 4). */
    @Transactional
    public int holdSpotsForUpcomingBookings() {
        Instant now = clock.instant();
        int held = 0;
        for (Reservation r : reservations.findByStatusAndStartTimeBetween(
                ReservationStatus.CONFIRMED, now.minus(BookingRules.CHECK_IN_GRACE), now.plus(BookingRules.CHECK_IN_GRACE))) {
            if (r.getSpot().getStatus() == SpotStatus.AVAILABLE) {   // never override OCCUPIED or OUT_OF_SERVICE
                r.getSpot().markReserved();
                held++;
            }
        }
        return held;
    }

    /** Sends the 15-minute end-of-booking alert once per booking (idempotent via expiryAlertSentAt). */
    @Transactional
    public int sendExpiryAlerts() {
        Instant now = clock.instant();
        List<Reservation> endingSoon = reservations.findByStatusInAndEndTimeBetweenAndExpiryAlertSentAtIsNull(
                Set.of(ReservationStatus.CONFIRMED, ReservationStatus.ACTIVE), now, now.plus(BookingRules.EXPIRY_ALERT_LEAD));
        for (Reservation r : endingSoon) {
            r.markExpiryAlertSent(now);
            events.publish(new ReservationExpiringEvent(r.getId(), r.getDriver().getId(), r.getEndTime(), now));
        }
        return endingSoon.size();
    }

    /** Completes ACTIVE bookings whose end time has passed and frees their bays. */
    @Transactional
    public int completeFinishedBookings() {
        Instant now = clock.instant();
        List<Reservation> finished = reservations.findByStatusAndEndTimeBefore(ReservationStatus.ACTIVE, now);
        for (Reservation r : finished) {
            r.complete();
            r.getSpot().release();
            publishSpotAvailable(r.getSpot(), now);
        }
        return finished.size();
    }

    // ================================================================== helpers

    private Reservation lockReservation(Long reservationId, Long driverId) {
        return (driverId == null
                ? reservations.findByIdForUpdate(reservationId)
                : reservations.findOwnedForUpdate(reservationId, driverId))
                .orElseThrow(() -> new NotFoundException("Reservation", reservationId));
    }

    /** A bay held (RESERVED) for this booking returns to AVAILABLE and observers are told. */
    private void releaseSpotIfHeld(ParkingSpot spot, Instant now) {
        if (spot.getStatus() == SpotStatus.RESERVED) {
            spot.release();
            publishSpotAvailable(spot, now);
        }
    }

    private void publishSpotAvailable(ParkingSpot spot, Instant now) {
        events.publish(new SpotAvailableEvent(spot.getId(), spot.getLot().getId(), spot.getSpotCode(), now));
    }
}
