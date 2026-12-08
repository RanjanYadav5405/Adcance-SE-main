package com.spms.repository;

import com.spms.model.spot.ParkingSpot;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Spring Data repository for the ParkingSpot hierarchy (single table). */
public interface ParkingSpotRepository extends JpaRepository<ParkingSpot, Long> {

    /**
     * Concurrency layer 1: loads the spot with a pessimistic row lock (SELECT ... FOR UPDATE).
     * A second booking transaction for the same spot waits here until the first commits,
     * so its overlap check (layer 2) sees the first booking. Bookings for different spots
     * are not blocked, because the lock is per row.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ParkingSpot s where s.id = :id")
    Optional<ParkingSpot> findByIdForUpdate(@Param("id") Long id);

    /** All spots of one lot, ordered by code (availability search and attendant dashboard). */
    List<ParkingSpot> findByLotIdOrderBySpotCodeAsc(Long lotId);
}
