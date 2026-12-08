package com.spms.web;

import com.spms.model.ParkingLot;
import com.spms.model.spot.ParkingSpot;
import com.spms.repository.ParkingLotRepository;
import com.spms.repository.ParkingSpotRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end tests of the browser front end (Thymeleaf views): page controller -> ParkingSystem
 * facade -> services -> H2, with the web security chain (form login, session, CSRF) switched on.
 * Uses the demo accounts and books spots and days that the API tests do not use.
 */
@SpringBootTest(properties = "spms.scheduler.enabled=false")
@AutoConfigureMockMvc
class WebPagesIntegrationTest {

    private static final String PASSWORD = "spms-demo-password-2026";   // local demo account only

    @Autowired private MockMvc mvc;
    @Autowired private ParkingLotRepository lots;
    @Autowired private ParkingSpotRepository spots;

    private Long spotId(String lotName, String code) {
        ParkingLot lot = lots.findByName(lotName).orElseThrow();
        return spots.findByLotIdOrderBySpotCodeAsc(lot.getId()).stream()
                .filter(s -> s.getSpotCode().equals(code)).map(ParkingSpot::getId).findFirst().orElseThrow();
    }

    private static Instant start(int dayOffset, int hour) {
        return Instant.now().truncatedTo(ChronoUnit.DAYS).plus(Duration.ofDays(dayOffset)).plus(Duration.ofHours(hour));
    }

    /** Signs in through the real login form and returns the authenticated session. */
    private org.springframework.mock.web.MockHttpSession signIn(String email) throws Exception {
        MvcResult result = mvc.perform(formLogin("/login").user(email).password(PASSWORD))
                .andExpect(authenticated()).andReturn();
        return (org.springframework.mock.web.MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void homePageShowsSearchFormAndCarParksToVisitors() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Find and book a parking space")))
                .andExpect(content().string(containsString("Central Multi-Storey")))
                .andExpect(header().string("Content-Security-Policy", "default-src 'self'"));
    }

    @Test
    void visitorCanSearchButIsAskedToSignInToBook() throws Exception {
        mvc.perform(get("/search").param("start", "2030-01-01T10:00").param("end", "2030-01-01T12:00"))
                .andExpect(status().isOk());   // rejected window is shown as a message, not an error page
        mvc.perform(get("/search").param("spotType", "STANDARD")
                        .param("start", new WebFormat().inputValue(start(3, 9)))
                        .param("end", new WebFormat().inputValue(start(3, 11))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Available spaces")))
                .andExpect(content().string(containsString("Sign in to book")));
    }

    @Test
    void searchOutsideTheBookingWindowShowsAMessage() throws Exception {
        mvc.perform(get("/search").param("start", "2030-01-01T10:00").param("end", "2030-01-01T12:00"))
                .andExpect(view().name("index"))
                .andExpect(model().attributeExists("error"));
    }

    @Test
    void bookingPagesRequireSignIn() throws Exception {
        mvc.perform(get("/bookings")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void driverBooksAndPaysFromTheBrowser() throws Exception {
        var session = signIn("driver@spms.test");
        Long spot = spotId("Park and Ride North", "PR-001");
        Instant s = start(13, 9);

        MvcResult booked = mvc.perform(post("/bookings").session(session).with(csrf())
                        .param("spotId", spot.toString())
                        .param("start", s.toString()).param("end", s.plus(Duration.ofHours(2)).toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/bookings/*/pay"))
                .andReturn();
        String payUrl = booked.getResponse().getRedirectedUrl();

        // A declined card keeps the booking held for another try.
        mvc.perform(get(payUrl).session(session)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Confirm and pay")));
        mvc.perform(post(payUrl).session(session).with(csrf())
                        .param("paymentToken", "tok_declined").param("idempotencyKey", "web-test-declined-1"))
                .andExpect(redirectedUrl(payUrl))
                .andExpect(flash().attributeExists("error"));

        mvc.perform(post(payUrl).session(session).with(csrf())
                        .param("paymentToken", "tok_visa").param("idempotencyKey", "web-test-paid-0001"))
                .andExpect(redirectedUrl("/bookings"))
                .andExpect(flash().attributeExists("success"));

        mvc.perform(get("/bookings").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("PR-001")))
                .andExpect(content().string(containsString("Confirmed")));
        mvc.perform(get("/notifications").session(session))
                .andExpect(content().string(containsString("is confirmed")));
    }

    @Test
    void formsWithoutCsrfTokenAreRejected() throws Exception {
        var session = signIn("driver@spms.test");
        mvc.perform(post("/bookings").session(session)
                        .param("spotId", "1").param("start", start(10, 9).toString())
                        .param("end", start(10, 10).toString()))
                .andExpect(status().isForbidden());
    }

    @Test
    void driverCannotOpenAnotherDriversPaymentPage() throws Exception {
        var owner = signIn("badge.driver@spms.test");
        MvcResult booked = mvc.perform(post("/bookings").session(owner).with(csrf())
                        .param("spotId", spotId("Park and Ride North", "PR-002").toString())
                        .param("start", start(11, 9).toString()).param("end", start(11, 10).toString()))
                .andExpect(redirectedUrlPattern("/bookings/*/pay")).andReturn();

        var other = signIn("ev.driver@spms.test");
        mvc.perform(get(booked.getResponse().getRedirectedUrl()).session(other))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"));
    }

    @Test
    void ineligibleBookingShowsAMessageInsteadOfAnError() throws Exception {
        var session = signIn("driver@spms.test");   // petrol car: may not use EV bays
        Long evSpot = spots.findAll().stream().filter(sp -> sp.getSpotType().name().equals("EV"))
                .map(ParkingSpot::getId).findFirst().orElseThrow();
        mvc.perform(post("/bookings").session(session).with(csrf())
                        .param("spotId", evSpot.toString())
                        .param("start", start(12, 9).toString()).param("end", start(12, 10).toString()))
                .andExpect(redirectedUrl("/bookings"))
                .andExpect(flash().attribute("error", containsString("not eligible")));
    }

    @Test
    void staffPagesFollowRoles() throws Exception {
        mvc.perform(get("/admin").with(user("driver@spms.test").roles("DRIVER"))).andExpect(status().isForbidden());
        mvc.perform(get("/attendant").session(signIn("attendant@spms.test")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Occupancy")));
        mvc.perform(get("/admin").session(signIn("admin@spms.test")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Audit trail")));
    }

    @Test
    void registrationValidatesAndCreatesAnAccount() throws Exception {
        mvc.perform(post("/register").with(csrf())
                        .param("fullName", "Test Driver").param("email", "web.new@spms.test")
                        .param("password", "short").param("vehicleRegistration", "AB12 CDE"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("form", "password"));

        mvc.perform(post("/register").with(csrf())
                        .param("fullName", "Test Driver").param("email", "web.new@spms.test")
                        .param("password", "a-long-enough-pass-phrase").param("vehicleRegistration", "AB12 CDE"))
                .andExpect(redirectedUrl("/login"));
        // The new driver can sign in with the password they chose.
        mvc.perform(formLogin("/login").user("web.new@spms.test").password("a-long-enough-pass-phrase"))
                .andExpect(authenticated());
    }

    @Test
    void apiErrorsStayJsonAfterAddingPages() throws Exception {
        mvc.perform(get("/api/search").param("spotType", "NOPE")
                        .param("start", "2030-01-01T10:00:00Z").param("end", "2030-01-01T12:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(content().string(not(containsString("<html"))));
    }
}
