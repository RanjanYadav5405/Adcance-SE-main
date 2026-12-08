package com.spms.web;

import com.spms.dto.CancellationView;
import com.spms.dto.PaymentView;
import com.spms.dto.ReservationRequest;
import com.spms.dto.ReservationView;
import com.spms.exception.SpmsException;
import com.spms.model.BookingRules;
import com.spms.model.PaymentStatus;
import com.spms.model.ReservationStatus;
import com.spms.security.SpmsUserDetails;
import com.spms.service.ParkingSystem;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.UUID;

/**
 * MVC controller for a signed-in driver: book, pay, view, cancel, check in and check out.
 *
 * <p>Every action follows Post/Redirect/Get: the POST calls the facade and redirects, so a
 * browser refresh never repeats a booking or a payment. The driver ID always comes from the
 * authenticated session, never from a form field, so one driver cannot act on another's
 * booking (IDOR); the services also check ownership inside their queries.</p>
 */
@Controller
public class DriverController {

    /** Card tokens the sandbox gateway understands; the page offers them as test cards. */
    private static final Set<String> TEST_TOKENS = Set.of("tok_visa", "tok_declined");

    private final ParkingSystem parkingSystem;

    public DriverController(ParkingSystem parkingSystem) {
        this.parkingSystem = parkingSystem;
    }

    /** Creates a PENDING booking and sends the driver straight to payment. */
    @PostMapping("/bookings")
    public String book(@RequestParam Long spotId, @RequestParam String start, @RequestParam String end,
                       @AuthenticationPrincipal SpmsUserDetails driver, RedirectAttributes redirect) {
        try {
            ReservationView created = parkingSystem.reserve(
                    new ReservationRequest(driver.getId(), spotId, Instant.parse(start), Instant.parse(end)));
            return "redirect:/bookings/" + created.reservationId() + "/pay";
        } catch (SpmsException | DateTimeParseException rejected) {
            // 409 spot taken, 422 not eligible, 400 bad window: shown as a message on the bookings page
            redirect.addFlashAttribute("error", rejected instanceof SpmsException
                    ? rejected.getMessage() : "The booking times were not valid.");
            return "redirect:/bookings";
        }
    }

    @GetMapping("/bookings")
    public String bookings(@AuthenticationPrincipal SpmsUserDetails driver, Model model) {
        model.addAttribute("bookings", parkingSystem.myReservations(driver.getId()));
        return "bookings";
    }

    /**
     * Payment page. A fresh idempotency key is issued with each page load and sent back in a
     * hidden field, so a double-click or resubmission is charged only once.
     */
    @GetMapping("/bookings/{id}/pay")
    public String payForm(@PathVariable Long id, @AuthenticationPrincipal SpmsUserDetails driver, Model model,
                          RedirectAttributes redirect) {
        ReservationView booking = parkingSystem.myReservation(id, driver.getId());   // 404 if not the owner's
        if (booking.status() != ReservationStatus.PENDING) {
            redirect.addFlashAttribute("info", "Booking " + id + " does not need payment.");
            return "redirect:/bookings";
        }
        model.addAttribute("booking", booking);
        model.addAttribute("idempotencyKey", "web-" + UUID.randomUUID());
        model.addAttribute("holdMinutes", BookingRules.PAYMENT_HOLD.toMinutes());
        return "pay";
    }

    @PostMapping("/bookings/{id}/pay")
    public String pay(@PathVariable Long id, @RequestParam String paymentToken, @RequestParam String idempotencyKey,
                      @AuthenticationPrincipal SpmsUserDetails driver, RedirectAttributes redirect) {
        if (!TEST_TOKENS.contains(paymentToken)) {
            redirect.addFlashAttribute("error", "Choose one of the test cards.");
            return "redirect:/bookings/" + id + "/pay";
        }
        try {
            PaymentView result = parkingSystem.pay(id, driver.getId(), paymentToken, idempotencyKey);
            if (result.status() == PaymentStatus.FAILED) {
                // The booking stays PENDING for the rest of the hold, so the driver can try again.
                redirect.addFlashAttribute("error", "The card was declined. Your booking is held while you try another card.");
                return "redirect:/bookings/" + id + "/pay";
            }
            redirect.addFlashAttribute("success", "Payment of " + new WebFormat().money(result.amount())
                    + " received. Booking " + id + " is confirmed.");
        } catch (SpmsException rejected) {
            redirect.addFlashAttribute("error", rejected.getMessage());
        }
        return "redirect:/bookings";
    }

    @PostMapping("/bookings/{id}/cancel")
    public String cancel(@PathVariable Long id, @AuthenticationPrincipal SpmsUserDetails driver,
                         RedirectAttributes redirect) {
        try {
            CancellationView result = parkingSystem.cancel(id, driver.getId());
            redirect.addFlashAttribute("success", "Booking " + id + " cancelled."
                    + (result.refunded() ? " A full refund has been issued." : " No refund is due."));
        } catch (SpmsException rejected) {
            redirect.addFlashAttribute("error", rejected.getMessage());
        }
        return "redirect:/bookings";
    }

    @PostMapping("/bookings/{id}/check-in")
    public String checkIn(@PathVariable Long id, @AuthenticationPrincipal SpmsUserDetails driver,
                          RedirectAttributes redirect) {
        try {
            parkingSystem.checkIn(id, driver.getId());
            redirect.addFlashAttribute("success", "Checked in to booking " + id + ".");
        } catch (SpmsException rejected) {
            redirect.addFlashAttribute("error", rejected.getMessage());
        }
        return "redirect:/bookings";
    }

    @PostMapping("/bookings/{id}/check-out")
    public String checkOut(@PathVariable Long id, @AuthenticationPrincipal SpmsUserDetails driver,
                           RedirectAttributes redirect) {
        try {
            parkingSystem.checkOut(id, driver.getId());
            redirect.addFlashAttribute("success", "Checked out of booking " + id + ". Thank you.");
        } catch (SpmsException rejected) {
            redirect.addFlashAttribute("error", rejected.getMessage());
        }
        return "redirect:/bookings";
    }

    /** Messages produced by the Observer pattern (DriverNotificationObserver, AttendantAlertObserver). */
    @GetMapping("/notifications")
    public String notifications(@AuthenticationPrincipal SpmsUserDetails user, Model model) {
        model.addAttribute("notifications", parkingSystem.notificationsFor(user.getId()));
        return "notifications";
    }
}
