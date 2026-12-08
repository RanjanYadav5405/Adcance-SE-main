package com.spms.service;

import com.spms.dto.CancellationView;
import com.spms.dto.NotificationView;
import com.spms.dto.OccupancySnapshot;
import com.spms.dto.PaymentView;
import com.spms.dto.ReservationRequest;
import com.spms.dto.ReservationView;
import com.spms.dto.SearchCriteria;
import com.spms.dto.SpotAvailability;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * SINGLETON PATTERN - the centralised Parking System required by the brief.
 *
 * <p><b>How it is a singleton:</b> {@code @Service} beans have Spring's default singleton
 * scope, so the container creates exactly one ParkingSystem per ApplicationContext and
 * injects that same instance into every controller. This keeps the intent of the GoF
 * Singleton (one shared coordinator) without a static {@code getInstance()}, which would hide
 * dependencies and make the class hard to replace with a mock in tests.</p>
 *
 * <p><b>Facade:</b> controllers depend only on this class, never on repositories. It holds no
 * business rules; every operation is delegated to the service that owns the rule.</p>
 *
 * <p><b>Thread safety:</b> all request threads share this instance, so it is stateless - its
 * only fields are final references to other stateless singletons. Consistency under
 * concurrency is guaranteed by database transactions and locks, not by the singleton
 * (two servers would mean two instances).</p>
 *
 * <p>Administration (lots, spots, tariffs, reports) uses LotAdministrationService and
 * ReportService directly, which keeps this facade small and avoids a "god class".</p>
 */
@Service
public class ParkingSystem {

    private final AvailabilityService availability;
    private final ReservationService reservations;
    private final PaymentService payments;
    private final NotificationService notifications;

    /** Constructor injection: dependencies are explicit, immutable and replaceable in tests. */
    public ParkingSystem(AvailabilityService availability, ReservationService reservations,
                         PaymentService payments, NotificationService notifications) {
        this.availability = availability;
        this.reservations = reservations;
        this.payments = payments;
        this.notifications = notifications;
    }

    // ---- driver use cases ----

    public List<SpotAvailability> searchAvailability(SearchCriteria criteria, Long driverId) {
        return availability.search(criteria, driverId);
    }

    public ReservationView reserve(ReservationRequest request) {
        return reservations.createPending(request);
    }

    public PaymentView pay(Long reservationId, Long driverId, String paymentToken, String idempotencyKey) {
        return payments.pay(reservationId, driverId, paymentToken, idempotencyKey);
    }

    public CancellationView cancel(Long reservationId, Long driverId) {
        return reservations.cancel(reservationId, driverId);
    }

    public List<ReservationView> myReservations(Long driverId) {
        return reservations.reservationsOf(driverId);
    }

    public ReservationView myReservation(Long reservationId, Long driverId) {
        return reservations.ownedReservation(reservationId, driverId);
    }

    public ReservationView checkIn(Long reservationId, Long driverId) {
        return reservations.checkIn(reservationId, driverId);
    }

    public ReservationView checkOut(Long reservationId, Long driverId) {
        return reservations.checkOut(reservationId, driverId);
    }

    public List<NotificationView> notificationsFor(Long userId) {
        return notifications.listFor(userId);
    }

    // ---- attendant use cases ----

    public OccupancySnapshot lotOccupancy(Long lotId) {
        return availability.lotOccupancy(lotId);
    }

    public List<OccupancySnapshot> allOccupancy() {
        return availability.allOccupancy();
    }

    /** An attendant records an arrival for a driver (driverId null = no ownership check). */
    public ReservationView recordArrival(Long reservationId) {
        return reservations.checkIn(reservationId, null);
    }
}
