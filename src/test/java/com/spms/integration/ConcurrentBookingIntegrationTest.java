package com.spms.integration;

import com.spms.dto.ReservationRequest;
import com.spms.exception.SpotUnavailableException;
import com.spms.model.ParkingLot;
import com.spms.model.ReservationStatus;
import com.spms.repository.ParkingLotRepository;
import com.spms.repository.ParkingSpotRepository;
import com.spms.repository.ReservationRepository;
import com.spms.repository.UserRepository;
import com.spms.service.ParkingSystem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * NFR03 / TC05: several drivers race for the same spot and window at the same moment.
 * The singleton ParkingSystem does not prevent this by itself; the row lock and the overlap
 * check inside one transaction must leave exactly one winner.
 */
@SpringBootTest(properties = "spms.scheduler.enabled=false")
class ConcurrentBookingIntegrationTest {

    @Autowired private ParkingSystem parkingSystem;
    @Autowired private ParkingLotRepository lots;
    @Autowired private ParkingSpotRepository spots;
    @Autowired private ReservationRepository reservations;
    @Autowired private UserRepository users;

    @Test
    void onlyOneOfSeveralConcurrentBookingsSucceeds() throws Exception {
        ParkingLot parkAndRide = lots.findByName("Park and Ride North").orElseThrow();
        Long spotId = spots.findByLotIdOrderBySpotCodeAsc(parkAndRide.getId()).get(0).getId();
        Instant start = Instant.now().truncatedTo(ChronoUnit.DAYS).plus(Duration.ofDays(9)).plus(Duration.ofHours(8));
        Instant end = start.plus(Duration.ofHours(4));

        List<Long> driverIds = List.of(
                users.findByEmail("driver@spms.test").orElseThrow().getId(),
                users.findByEmail("badge.driver@spms.test").orElseThrow().getId(),
                users.findByEmail("ev.driver@spms.test").orElseThrow().getId());

        CountDownLatch startSignal = new CountDownLatch(1);           // releases all threads together
        ExecutorService pool = Executors.newFixedThreadPool(driverIds.size());
        try {
            List<Future<Boolean>> attempts = new ArrayList<>();
            for (Long driverId : driverIds) {
                Callable<Boolean> attempt = () -> {
                    startSignal.await();
                    try {
                        parkingSystem.reserve(new ReservationRequest(driverId, spotId, start, end));
                        return true;
                    } catch (SpotUnavailableException lostTheRace) {
                        return false;
                    }
                };
                attempts.add(pool.submit(attempt));
            }
            startSignal.countDown();

            long winners = 0;
            for (Future<Boolean> f : attempts) {
                if (f.get()) {
                    winners++;
                }
            }
            assertEquals(1, winners, "exactly one driver must win the spot");
            assertEquals(1, reservations.countBySpotIdAndStatusIn(spotId, ReservationStatus.BLOCKING),
                    "exactly one blocking reservation must exist in the database");
        } finally {
            pool.shutdownNow();
        }
    }
}
