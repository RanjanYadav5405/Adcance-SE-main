package com.spms.web;

import com.spms.dto.SearchCriteria;
import com.spms.dto.SpotAvailability;
import com.spms.exception.DuplicateAccountException;
import com.spms.exception.SpmsException;
import com.spms.model.spot.SpotType;
import com.spms.security.SpmsUserDetails;
import com.spms.service.LotAdministrationService;
import com.spms.service.ParkingSystem;
import com.spms.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

/**
 * MVC controller for the public pages: home and search, sign-in and registration.
 *
 * <p>Like the JSON controllers, it goes through the {@link ParkingSystem} facade (Singleton)
 * and holds no business rules: it converts form fields into domain values, calls the facade,
 * and chooses a view. The search applies the same validation and pricing as the API.</p>
 */
@Controller
public class HomeController {

    private final ParkingSystem parkingSystem;
    private final LotAdministrationService lots;
    private final UserService users;
    private final Clock clock;
    private final boolean demoDataEnabled;
    private final String demoPassword;

    public HomeController(ParkingSystem parkingSystem, LotAdministrationService lots, UserService users, Clock clock,
                          @Value("${spms.demo-data.enabled:false}") boolean demoDataEnabled,
                          @Value("${spms.demo.password:}") String demoPassword) {
        this.parkingSystem = parkingSystem;
        this.lots = lots;
        this.users = users;
        this.clock = clock;
        this.demoDataEnabled = demoDataEnabled;
        this.demoPassword = demoPassword;
    }

    /** Home page: search form (pre-filled with tomorrow 10:00-12:00) and the list of car parks. */
    @GetMapping("/")
    public String home(Model model) {
        Instant start = clock.instant().atZone(WebFormat.ZONE).toLocalDate().plusDays(1)
                .atTime(LocalTime.of(10, 0)).atZone(WebFormat.ZONE).toInstant();
        addSearchForm(model, null, null, start, start.plus(Duration.ofHours(2)));
        return "index";
    }

    /** Search results: free, priced spots for the window, with the driver's eligibility. */
    @GetMapping("/search")
    public String search(@RequestParam(required = false) Long lotId,
                         @RequestParam(required = false) SpotType spotType,
                         @RequestParam String start,
                         @RequestParam String end,
                         @AuthenticationPrincipal SpmsUserDetails user,
                         Model model) {
        Instant from = WebFormat.parseInput(start);
        Instant to = WebFormat.parseInput(end);
        addSearchForm(model, lotId, spotType, from, to);
        if (from == null || to == null) {
            model.addAttribute("error", "Enter a start and an end date and time.");
            return "index";
        }
        try {
            Long driverId = user == null ? null : user.getId();
            List<SpotAvailability> results =
                    parkingSystem.searchAvailability(new SearchCriteria(lotId, spotType, from, to), driverId);
            model.addAttribute("results", results);
            model.addAttribute("start", from);
            model.addAttribute("end", to);
            return "search";
        } catch (SpmsException rejected) {
            // e.g. end before start, longer than 24 hours or more than 14 days ahead
            model.addAttribute("error", rejected.getMessage());
            return "index";
        }
    }

    /** Sign-in page. Lists the local demo accounts only while the demo data is switched on. */
    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("demoAccounts", demoDataEnabled);
        model.addAttribute("demoPassword", demoDataEnabled ? demoPassword : null);
        return "login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new RegistrationForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegistrationForm form, BindingResult errors,
                           RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return "register";
        }
        try {
            users.registerDriver(form.toApiForm());
        } catch (DuplicateAccountException duplicate) {
            // Same neutral message as the API: does not reveal whether the e-mail is registered.
            errors.reject("duplicate", duplicate.getMessage());
            return "register";
        }
        redirect.addFlashAttribute("success", "Account created. Sign in to book a space.");
        return "redirect:/login";
    }

    private void addSearchForm(Model model, Long lotId, SpotType spotType, Instant start, Instant end) {
        model.addAttribute("lots", lots.listLots());
        model.addAttribute("spotTypes", SpotType.values());
        model.addAttribute("lotId", lotId);
        model.addAttribute("spotType", spotType);
        model.addAttribute("startValue", start);
        model.addAttribute("endValue", end);
    }
}
