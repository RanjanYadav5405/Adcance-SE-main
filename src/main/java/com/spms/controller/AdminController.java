package com.spms.controller;

import com.spms.dto.AuditView;
import com.spms.dto.LotForm;
import com.spms.dto.LotView;
import com.spms.dto.PricingPolicyForm;
import com.spms.dto.RevenueReport;
import com.spms.dto.SpotView;
import com.spms.model.spot.SpotSpecification;
import com.spms.service.AuditService;
import com.spms.service.LotAdministrationService;
import com.spms.service.ReportService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Administration of car parks, spots, tariffs and reports (FR14, FR15, FR16). ADMIN role only. */
@RestController
@RequestMapping("/api/admin")
@Validated
public class AdminController {

    private final LotAdministrationService lotAdministration;
    private final ReportService reports;
    private final AuditService audit;

    public AdminController(LotAdministrationService lotAdministration, ReportService reports, AuditService audit) {
        this.lotAdministration = lotAdministration;
        this.reports = reports;
        this.audit = audit;
    }

    @PostMapping("/lots")
    @ResponseStatus(HttpStatus.CREATED)
    public LotView createLot(@Valid @RequestBody LotForm form) {
        return lotAdministration.createLot(form);
    }

    /** Body: a list of specifications; each is created through the ParkingSpotFactory. */
    @PostMapping("/lots/{lotId}/spots")
    @ResponseStatus(HttpStatus.CREATED)
    public List<SpotView> addSpots(@PathVariable Long lotId, @RequestBody @NotEmpty List<SpotSpecification> specs) {
        return lotAdministration.addSpots(lotId, specs);
    }

    @PostMapping("/lots/{lotId}/policies")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> createPolicy(@PathVariable Long lotId, @Valid @RequestBody PricingPolicyForm form) {
        return Map.of("policyId", lotAdministration.createPolicy(lotId, form));
    }

    @GetMapping("/reports/revenue")
    public RevenueReport revenue(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return reports.revenue(from, to);
    }

    @GetMapping("/audit")
    public List<AuditView> auditLog() {
        return audit.latest();
    }
}
