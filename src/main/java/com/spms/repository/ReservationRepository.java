package com.spms.repository;

import com.spms.model.Reservation;
import com.spms.model.ReservationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Spring Data repository for reservations. Derived query names are translated to JPQL by Spring. */
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /**
     * Concurrency layer 2: is there a blocking reservation whose half-open window
     * [startTime, endTime) overlaps [start, end)?
     */
    @Query("""
            select count(r) > 0 from Reservation r
            where r.spot.id = :spotId
              and r.status in :statuses
              and r.startTime < :end
              and r.endTime > :start
            """)
    boolean existsOverlapping(@Param("spotId") Long spotId,
                              @Param("start") Instant start,
                              @Param("end") Instant end,
                              @Param("statuses") Collection<ReservationStatus> statuses);

    /** Spot IDs that are already held for any part of the window (used by the availability search). */
    @Query("""
            select distinct r.spot.id from Reservation r
            where r.status in :statuses
              and r.startTime < :end
              and r.endTime > :start
            """)
    Set<Long> findBlockedSpotIds(@Param("start") Instant start,
                                 @Param("end") Instant end,
                                 @Param("statuses") Collection<ReservationStatus> statuses);

    /** A driver's own bookings, newest first (FR09). */
    List<Reservation> findByDriverIdOrderByStartTimeDesc(Long driverId);

    /** Ownership check in one query: another driver's booking is simply "not found". */
    Optional<Reservation> findByIdAndDriverId(Long id, Long driverId);

    /**
     * Locks the driver's own reservation while it is being paid for or cancelled, so two
     * concurrent payment requests for the same booking cannot both reach the gateway.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reservation r where r.id = :id and r.driver.id = :driverId")
    Optional<Reservation> findOwnedForUpdate(@Param("id") Long id, @Param("driverId") Long driverId);

    /** Locks any reservation by ID (attendant and scheduler operations). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reservation r where r.id = :id")
    Optional<Reservation> findByIdForUpdate(@Param("id") Long id);

    /** Unpaid holds created before the cut-off (FR17). */
    List<Reservation> findByStatusAndCreatedAtBefore(ReservationStatus status, Instant cutOff);

    /** Bookings in a status whose start time is before the given instant (no-shows). */
    List<Reservation> findByStatusAndStartTimeBefore(ReservationStatus status, Instant instant);

    /** Confirmed bookings starting inside a window (spots become RESERVED 15 minutes before start). */
    List<Reservation> findByStatusAndStartTimeBetween(ReservationStatus status, Instant from, Instant to);

    /** Bookings ending soon that have not yet been alerted (FR10). */
    List<Reservation> findByStatusInAndEndTimeBetweenAndExpiryAlertSentAtIsNull(
            Collection<ReservationStatus> statuses, Instant from, Instant to);

    /** Active bookings whose end time has passed (auto-complete). */
    List<Reservation> findByStatusAndEndTimeBefore(ReservationStatus status, Instant instant);

    /** Number of blocking bookings on a spot (used by the concurrency test). */
    long countBySpotIdAndStatusIn(Long spotId, Collection<ReservationStatus> statuses);
}
