package com.spms.web;

import com.spms.dto.SpotStatusUpdate;
import com.spms.exception.SpmsException;
import com.spms.security.SpmsUserDetails;
import com.spms.service.AuditService;
import com.spms.service.LotAdministrationService;
import com.spms.service.ParkingSystem;
import com.spms.service.ReportService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * MVC controller for staff pages. URL rules in SecurityConfig restrict /attendant/** to
 * attendants and administrators, and /admin/** to administrators (least privilege).
 */
@Controller
public class StaffController {

    private final ParkingSystem parkingSystem;
    private final LotAdministrationService lots;
    private final ReportService reports;
    private final AuditService audit;
    private final Clock clock;

    public StaffController(ParkingSystem parkingSystem, LotAdministrationService lots, ReportService reports,
                           AuditService audit, Clock clock) {
        this.parkingSystem = parkingSystem;
        this.lots = lots;
        this.reports = reports;
        this.audit = audit;
        this.clock = clock;
    }

    /** Attendant dashboard: live occupancy of every car park. */
    @GetMapping("/attendant")
    public String dashboard(@AuthenticationPrincipal SpmsUserDetails staff, Model model) {
        model.addAttribute("occupancy", parkingSystem.allOccupancy());
        // "Car park full" alerts sent to this attendant by AttendantAlertObserver.
        model.addAttribute("notifications", parkingSystem.notificationsFor(staff.getId()));
        return "attendant";
    }

    /** One car park: every spot with its status and buttons to change it. */
    @GetMapping("/attendant/lots/{lotId}")
    public String lot(@PathVariable Long lotId, Model model) {
        model.addAttribute("lot", parkingSystem.lotOccupancy(lotId));   // 404 page if the lot does not exist
        model.addAttribute("spots", lots.spotsOf(lotId));
        model.addAttribute("actions", SpotStatusUpdate.Action.values());
        return "attendant-lot";
    }

    @PostMapping("/attendant/spots/{spotId}/status")
    public String updateStatus(@PathVariable Long spotId, @RequestParam SpotStatusUpdate.Action action,
                               @RequestParam Long lotId, RedirectAttributes redirect) {
        try {
            lots.updateSpotStatus(spotId, action);
            redirect.addFlashAttribute("success", "Spot status updated.");
        } catch (SpmsException rejected) {
            redirect.addFlashAttribute("error", rejected.getMessage());
        }
        return "redirect:/attendant/lots/" + lotId;
    }

    /** An attendant records a driver's arrival (check-in on the driver's behalf). */
    @PostMapping("/attendant/arrival")
    public String recordArrival(@RequestParam Long reservationId, RedirectAttributes redirect) {
        try {
            parkingSystem.recordArrival(reservationId);
            redirect.addFlashAttribute("success", "Arrival recorded for booking " + reservationId + ".");
        } catch (SpmsException rejected) {
            redirect.addFlashAttribute("error", rejected.getMessage());
        }
        return "redirect:/attendant";
    }

    /** Administrator: revenue for a date range (default: this month), occupancy and audit trail. */
    @GetMapping("/admin")
    public String admin(@RequestParam(required = false) String from, @RequestParam(required = false) String to,
                        Model model) {
        LocalDate today = clock.instant().atZone(WebFormat.ZONE).toLocalDate();
        LocalDate fromDate = parseDate(from, today.withDayOfMonth(1));
        LocalDate toDate = parseDate(to, today.withDayOfMonth(today.lengthOfMonth()));
        if (toDate.isBefore(fromDate)) {
            LocalDate swap = fromDate;
            fromDate = toDate;
            toDate = swap;
        }
        Instant fromInstant = fromDate.atStartOfDay(WebFormat.ZONE).toInstant();
        Instant toInstant = toDate.plusDays(1).atStartOfDay(WebFormat.ZONE).toInstant();   // inclusive end date
        model.addAttribute("from", fromDate);
        model.addAttribute("to", toDate);
        model.addAttribute("report", reports.revenue(fromInstant, toInstant));
        model.addAttribute("audit", audit.latest());
        return "admin";
    }

    private static LocalDate parseDate(String value, LocalDate fallback) {
        try {
            return value == null || value.isBlank() ? fallback : LocalDate.parse(value);
        } catch (DateTimeParseException malformed) {
            return fallback;
        }
    }
}
