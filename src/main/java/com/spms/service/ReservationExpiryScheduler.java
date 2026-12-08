package com.spms.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Represents the "Scheduler (time)" actor of the use case diagram.
 *
 * <p>Runs once a minute (configurable) and asks ReservationService to apply the time-based
 * rules. Each step is its own transaction, so a failure in one does not undo the others,
 * and each step is idempotent, so a restart or a missed run cannot cause duplicate effects.
 * Disabled in automated tests with {@code spms.scheduler.enabled=false}.</p>
 */
@Component
@ConditionalOnProperty(name = "spms.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class ReservationExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReservationExpiryScheduler.class);

    private final ReservationService reservations;

    public ReservationExpiryScheduler(ReservationService reservations) {
        this.reservations = reservations;
    }

    @Scheduled(fixedDelayString = "${spms.scheduler.delay-ms:60000}")
    public void run() {
        int unpaid = reservations.expireUnpaidHolds();          // FR17
        int noShows = reservations.expireNoShows();             // FR17
        int held = reservations.holdSpotsForUpcomingBookings(); // Table 4: CONFIRMED -> spot RESERVED
        int alerts = reservations.sendExpiryAlerts();           // FR10
        int completed = reservations.completeFinishedBookings();
        if (unpaid + noShows + held + alerts + completed > 0) {
            log.info("Housekeeping: {} unpaid expired, {} no-shows, {} bays held, {} alerts, {} completed",
                    unpaid, noShows, held, alerts, completed);
        }
    }
}
