package com.spms.controller;

import com.spms.dto.CancellationView;
import com.spms.dto.ReservationForm;
import com.spms.dto.ReservationView;
import com.spms.security.SpmsUserDetails;
import com.spms.service.ParkingSystem;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * SYSTEM CONTROLLER for the driver's booking use cases (FR05, FR08, FR09).
 *
 * <p>Thin by design: it validates input, takes the driver's identity from the security
 * context, delegates to the {@code ParkingSystem} facade and turns the result into an HTTP
 * response. It contains no business rules and never touches a repository.</p>
 */
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ParkingSystem parkingSystem;   // depends on the facade only

    public ReservationController(ParkingSystem parkingSystem) {
        this.parkingSystem = parkingSystem;
    }

    /**
     * Creates a PENDING reservation. Returns 201 with a Location header; the client then pays
     * at /api/reservations/{id}/payments. A spot taken a moment earlier gives 409 Conflict.
     */
    @PostMapping
    public ResponseEntity<ReservationView> reserve(@Valid @RequestBody ReservationForm form,
                                                   @AuthenticationPrincipal SpmsUserDetails driver) {
        // The driver ID comes from the authenticated principal, never from the body (prevents IDOR).
        ReservationView created = parkingSystem.reserve(form.toRequest(driver.getId()));
        return ResponseEntity.created(URI.create("/api/reservations/" + created.reservationId())).body(created);
    }

    @GetMapping
    public List<ReservationView> mine(@AuthenticationPrincipal SpmsUserDetails driver) {
        return parkingSystem.myReservations(driver.getId());
    }

    @GetMapping("/{id}")
    public ReservationView one(@PathVariable Long id, @AuthenticationPrincipal SpmsUserDetails driver) {
        return parkingSystem.myReservation(id, driver.getId());
    }

    @PostMapping("/{id}/cancel")
    public CancellationView cancel(@PathVariable Long id, @AuthenticationPrincipal SpmsUserDetails driver) {
        return parkingSystem.cancel(id, driver.getId());
    }

    @PostMapping("/{id}/check-in")
    public ReservationView checkIn(@PathVariable Long id, @AuthenticationPrincipal SpmsUserDetails driver) {
        return parkingSystem.checkIn(id, driver.getId());
    }

    @PostMapping("/{id}/check-out")
    public ReservationView checkOut(@PathVariable Long id, @AuthenticationPrincipal SpmsUserDetails driver) {
        return parkingSystem.checkOut(id, driver.getId());
    }
}
