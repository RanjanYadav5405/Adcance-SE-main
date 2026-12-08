package com.spms.controller;

import com.spms.dto.LotView;
import com.spms.dto.SearchCriteria;
import com.spms.dto.SpotAvailability;
import com.spms.model.spot.SpotType;
import com.spms.security.SpmsUserDetails;
import com.spms.service.LotAdministrationService;
import com.spms.service.ParkingSystem;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * Car-park listing and availability search (FR03, FR04).
 * Public, so anyone can see availability; a logged-in driver also sees eligibility.
 */
@RestController
@RequestMapping("/api")
public class SearchController {

    private final ParkingSystem parkingSystem;
    private final LotAdministrationService lots;

    public SearchController(ParkingSystem parkingSystem, LotAdministrationService lots) {
        this.parkingSystem = parkingSystem;
        this.lots = lots;
    }

    @GetMapping("/lots")
    public List<LotView> lots() {
        return lots.listLots();
    }

    /** Example: GET /api/search?start=2026-12-10T09:00:00Z&end=2026-12-10T11:00:00Z&spotType=EV */
    @GetMapping("/search")
    public List<SpotAvailability> search(
            @RequestParam(required = false) Long lotId,
            @RequestParam(required = false) SpotType spotType,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant end,
            @AuthenticationPrincipal SpmsUserDetails user) {
        Long driverId = user == null ? null : user.getId();   // null for anonymous visitors
        return parkingSystem.searchAvailability(new SearchCriteria(lotId, spotType, start, end), driverId);
    }
}
