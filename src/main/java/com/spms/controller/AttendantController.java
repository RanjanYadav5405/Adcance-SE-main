package com.spms.controller;

import com.spms.dto.OccupancySnapshot;
import com.spms.dto.ReservationView;
import com.spms.dto.SpotStatusUpdate;
import com.spms.dto.SpotView;
import com.spms.service.LotAdministrationService;
import com.spms.service.ParkingSystem;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Attendant dashboard: occupancy monitoring and spot status updates (FR12, FR13). */
@RestController
@RequestMapping("/api/attendant")
public class AttendantController {

    private final ParkingSystem parkingSystem;
    private final LotAdministrationService lotAdministration;

    public AttendantController(ParkingSystem parkingSystem, LotAdministrationService lotAdministration) {
        this.parkingSystem = parkingSystem;
        this.lotAdministration = lotAdministration;
    }

    @GetMapping("/occupancy")
    public List<OccupancySnapshot> occupancy() {
        return parkingSystem.allOccupancy();
    }

    @GetMapping("/lots/{lotId}/occupancy")
    public OccupancySnapshot lotOccupancy(@PathVariable Long lotId) {
        return parkingSystem.lotOccupancy(lotId);
    }

    @GetMapping("/lots/{lotId}/spots")
    public List<SpotView> spots(@PathVariable Long lotId) {
        return lotAdministration.spotsOf(lotId);
    }

    /** Body example: {"action":"OUT_OF_SERVICE"} */
    @PatchMapping("/spots/{spotId}/status")
    public SpotView updateStatus(@PathVariable Long spotId, @Valid @RequestBody SpotStatusUpdate update) {
        return lotAdministration.updateSpotStatus(spotId, update.action());
    }

    /** The attendant records that the driver of a confirmed booking has arrived. */
    @PostMapping("/reservations/{reservationId}/arrival")
    public ReservationView recordArrival(@PathVariable Long reservationId) {
        return parkingSystem.recordArrival(reservationId);
    }
}
