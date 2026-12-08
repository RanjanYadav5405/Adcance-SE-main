package com.spms.integration;

import com.spms.dto.CancellationView;
import com.spms.dto.ReservationRequest;
import com.spms.dto.ReservationView;
import com.spms.dto.SpotStatusUpdate;
import com.spms.model.ParkingLot;
import com.spms.model.PaymentStatus;
import com.spms.model.ReservationStatus;
import com.spms.model.spot.ParkingSpot;
import com.spms.repository.NotificationRepository;
import com.spms.repository.ParkingLotRepository;
import com.spms.repository.ParkingSpotRepository;
import com.spms.repository.PaymentRepository;
import com.spms.repository.UserRepository;
import com.spms.service.LotAdministrationService;
import com.spms.service.ParkingSystem;
import com.spms.service.ReservationService;
import com.spms.support.MutableClock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Time-based rules and the Observer pattern end to end (TC06, TC07, TC08, TC15).
 * A movable test clock replaces the system clock, and this class uses its own in-memory
 * database so that moving time does not affect the other integration tests.
 */
@SpringBootTest(properties = {
        "spms.scheduler.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:lifecycle;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000"})
class ReservationLifecycleIntegrationTest {

    /** Replaces the production Clock bean with one the tests can move forward. */
    @TestConfiguration
    static class ClockOverride {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(Instant.now().truncatedTo(ChronoUnit.MINUTES));
        }
    }

    @Autowired private MutableClock clock;
    @Autowired private ParkingSystem parkingSystem;
    @Autowired private ReservationService reservationService;
    @Autowired private LotAdministrationService lotAdministration;
    @Autowired private ParkingLotRepository lots;
    @Autowired private ParkingSpotRepository spots;
    @Autowired private UserRepository users;
    @Autowired private PaymentRepository payments;
    @Autowired private NotificationRepository notifications;

    private Long driverId() {
        return users.findByEmail("driver@spms.test").orElseThrow().getId();
    }

    private Long spotId(String lotName, String code) {
        ParkingLot lot = lots.findByName(lotName).orElseThrow();
        return spots.findByLotIdOrderBySpotCodeAsc(lot.getId()).stream()
                .filter(s -> s.getSpotCode().equals(code)).map(ParkingSpot::getId).findFirst().orElseThrow();
    }

    private long countNotifications(Long userId, String eventType) {
        return notifications.findByRecipientIdOrderByCreatedAtDesc(userId).stream()
                .filter(n -> n.getEventType().equals(eventType)).count();
    }

    @Test
    void unpaidHoldsAndNoShowsExpire() {                                   // TC06
        Instant now = clock.instant();
        ReservationView unpaid = parkingSystem.reserve(new ReservationRequest(driverId(),
                spotId("Central Multi-Storey", "L1-003"), now.plus(Duration.ofDays(1)), now.plus(Duration.ofDays(1)).plus(Duration.ofHours(1))));
        ReservationView noShow = parkingSystem.reserve(new ReservationRequest(driverId(),
                spotId("Central Multi-Storey", "L1-004"), now.plus(Duration.ofMinutes(30)), now.plus(Duration.ofMinutes(90))));
        parkingSystem.pay(noShow.reservationId(), driverId(), "tok_visa", "lifecycle-noshow-1");

        clock.advance(Duration.ofMinutes(11));                             // hold of 10 minutes has elapsed
        assertTrue(reservationService.expireUnpaidHolds() >= 1);
        assertEquals(ReservationStatus.EXPIRED, parkingSystem.myReservation(unpaid.reservationId(), driverId()).status());

        clock.advance(Duration.ofMinutes(35));                             // start + 16 minutes, no check-in
        assertTrue(reservationService.expireNoShows() >= 1);
        assertEquals(ReservationStatus.EXPIRED, parkingSystem.myReservation(noShow.reservationId(), driverId()).status());
    }

    @Test
    void expiryAlertIsSentExactlyOnce() {                                  // TC07
        Instant now = clock.instant();
        ReservationView r = parkingSystem.reserve(new ReservationRequest(driverId(),
                spotId("Riverside", "R-001"), now.plus(Duration.ofMinutes(1)), now.plus(Duration.ofMinutes(20))));
        parkingSystem.pay(r.reservationId(), driverId(), "tok_visa", "lifecycle-alert-1");
        long before = countNotifications(driverId(), "RESERVATION_EXPIRING");

        clock.advance(Duration.ofMinutes(6));                              // booking now ends in 14 minutes
        reservationService.sendExpiryAlerts();
        reservationService.sendExpiryAlerts();                             // a second run must not alert again

        assertEquals(before + 1, countNotifications(driverId(), "RESERVATION_EXPIRING"));
    }

    @Test
    void cancellationRefundsOnlyWithAtLeastOneHourNotice() {               // TC08
        Instant now = clock.instant();
        ReservationView early = parkingSystem.reserve(new ReservationRequest(driverId(),
                spotId("Park and Ride North", "PR-001"), now.plus(Duration.ofHours(3)), now.plus(Duration.ofHours(5))));
        parkingSystem.pay(early.reservationId(), driverId(), "tok_visa", "lifecycle-refund-1");
        CancellationView refunded = parkingSystem.cancel(early.reservationId(), driverId());
        assertTrue(refunded.refunded());
        assertEquals(ReservationStatus.CANCELLED, refunded.status());
        assertTrue(payments.findFirstByReservationIdAndStatus(early.reservationId(), PaymentStatus.REFUNDED).isPresent());

        ReservationView late = parkingSystem.reserve(new ReservationRequest(driverId(),
                spotId("Park and Ride North", "PR-002"), now.plus(Duration.ofMinutes(45)), now.plus(Duration.ofHours(2))));
        parkingSystem.pay(late.reservationId(), driverId(), "tok_visa", "lifecycle-refund-2");
        assertFalse(parkingSystem.cancel(late.reservationId(), driverId()).refunded());
    }

    @Test
    void attendantsAreAlertedWhenALotBecomesFull() {                       // TC15 (commit case)
        Long attendantId = users.findByEmail("attendant@spms.test").orElseThrow().getId();
        long before = countNotifications(attendantId, "LOT_FULL");
        ParkingLot riverside = lots.findByName("Riverside").orElseThrow();
        List<ParkingSpot> bays = spots.findByLotIdOrderBySpotCodeAsc(riverside.getId());

        for (ParkingSpot bay : bays) {
            lotAdministration.updateSpotStatus(bay.getId(), SpotStatusUpdate.Action.OCCUPIED);
        }

        assertEquals(before + 1, countNotifications(attendantId, "LOT_FULL"));
        bays.forEach(b -> lotAdministration.updateSpotStatus(b.getId(), SpotStatusUpdate.Action.AVAILABLE));
    }
}
