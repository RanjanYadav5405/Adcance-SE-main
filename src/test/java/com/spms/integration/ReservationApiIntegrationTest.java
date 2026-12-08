package com.spms.integration;

import com.spms.model.ParkingLot;
import com.spms.model.spot.ParkingSpot;
import com.spms.repository.ParkingLotRepository;
import com.spms.repository.ParkingSpotRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end tests of the backend through HTTP: controller -> ParkingSystem facade -> services
 * -> H2 database, with Spring Security switched on. Uses the hypothetical demo data.
 * Each test books a different spot or time window so the tests do not interfere.
 */
@SpringBootTest(properties = "spms.scheduler.enabled=false")
@AutoConfigureMockMvc
class ReservationApiIntegrationTest {

    private static final String PASSWORD = "spms-demo-password-2026";   // local demo account only

    @Autowired private MockMvc mvc;
    @Autowired private ParkingLotRepository lots;
    @Autowired private ParkingSpotRepository spots;

    // ------------------------------------------------------------------ helpers

    private static RequestPostProcessor as(String email) {
        return httpBasic(email, PASSWORD);
    }

    /** ID of a seeded spot, looked up by lot name and spot code. */
    private Long spotId(String lotName, String code) {
        ParkingLot lot = lots.findByName(lotName).orElseThrow();
        return spots.findByLotIdOrderBySpotCodeAsc(lot.getId()).stream()
                .filter(s -> s.getSpotCode().equals(code)).map(ParkingSpot::getId).findFirst().orElseThrow();
    }

    /** A future window on day {@code dayOffset} starting at 10:00 UTC. */
    private static Instant start(int dayOffset) {
        return Instant.now().truncatedTo(ChronoUnit.DAYS).plus(Duration.ofDays(dayOffset)).plus(Duration.ofHours(10));
    }

    private static String reservationJson(Long spotId, Instant start, Instant end) {
        return "{\"spotId\":" + spotId + ",\"start\":\"" + start + "\",\"end\":\"" + end + "\"}";
    }

    private static String paymentJson(String token, String key) {
        return "{\"paymentToken\":\"" + token + "\",\"idempotencyKey\":\"" + key + "\"}";
    }

    /** Creates a PENDING reservation and returns its ID. */
    private long reserve(String email, Long spotId, Instant start, Instant end) throws Exception {
        MvcResult result = mvc.perform(post("/api/reservations").with(as(email))
                        .contentType(MediaType.APPLICATION_JSON).content(reservationJson(spotId, start, end)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        String body = result.getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"reservationId\":(\\d+).*", "$1"));
    }

    // ------------------------------------------------------------------ tests

    @Test
    void anonymousVisitorCanSearchButNotBook() throws Exception {
        Instant s = start(2);
        mvc.perform(get("/api/search").param("start", s.toString()).param("end", s.plus(Duration.ofHours(2)).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThan(0)));

        mvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON)
                        .content(reservationJson(spotId("Riverside", "R-001"), s, s.plus(Duration.ofHours(1)))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void driverReservesPaysAndIsNotifiedAfterCommit() throws Exception {
        Instant s = start(3);
        long id = reserve("driver@spms.test", spotId("Riverside", "R-001"), s, s.plus(Duration.ofMinutes(150)));

        mvc.perform(post("/api/reservations/" + id + "/payments").with(as("driver@spms.test"))
                        .contentType(MediaType.APPLICATION_JSON).content(paymentJson("tok_visa", "payment-key-" + id)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CAPTURED"))
                .andExpect(jsonPath("$.amount").value(6.00))                 // 150 min hourly = GBP 6.00
                .andExpect(jsonPath("$.reservationStatus").value("CONFIRMED"));

        // Observer: DriverNotificationObserver ran after the payment transaction committed.
        mvc.perform(get("/api/notifications").with(as("driver@spms.test")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.reservationId == " + id + ")].eventType").value("RESERVATION_CONFIRMED"));
    }

    @Test
    void repeatingAPaymentWithTheSameKeyDoesNotChargeTwice() throws Exception {
        Instant s = start(4);
        long id = reserve("driver@spms.test", spotId("Riverside", "R-002"), s, s.plus(Duration.ofHours(1)));
        String body = paymentJson("tok_visa", "idempotent-key-" + id);

        String first = mvc.perform(post("/api/reservations/" + id + "/payments").with(as("driver@spms.test"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String second = mvc.perform(post("/api/reservations/" + id + "/payments").with(as("driver@spms.test"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

        org.junit.jupiter.api.Assertions.assertEquals(first, second);   // same payment returned, no second charge
    }

    @Test
    void declinedCardReturns402AndTheBookingStaysPending() throws Exception {
        Instant s = start(5);
        long id = reserve("driver@spms.test", spotId("Riverside", "R-003"), s, s.plus(Duration.ofHours(1)));

        mvc.perform(post("/api/reservations/" + id + "/payments").with(as("driver@spms.test"))
                        .contentType(MediaType.APPLICATION_JSON).content(paymentJson("tok_declined", "declined-key-" + id)))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.reservationStatus").value("PENDING"));
    }

    @Test
    void secondBookingForAnOverlappingWindowIsRejectedWith409() throws Exception {
        Instant s = start(6);
        Long spot = spotId("Central Multi-Storey", "L1-001");
        reserve("driver@spms.test", spot, s, s.plus(Duration.ofHours(2)));

        mvc.perform(post("/api/reservations").with(as("badge.driver@spms.test"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationJson(spot, s.plus(Duration.ofHours(1)), s.plus(Duration.ofHours(3)))))
                .andExpect(status().isConflict());

        // Back-to-back booking starting exactly at the end time is allowed (half-open interval).
        reserve("badge.driver@spms.test", spot, s.plus(Duration.ofHours(2)), s.plus(Duration.ofHours(3)));
    }

    @Test
    void petrolDriverCannotBookAnEvChargingBay() throws Exception {
        Instant s = start(7);
        mvc.perform(post("/api/reservations").with(as("driver@spms.test"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationJson(spotId("Central Multi-Storey", "L1-EV1"), s, s.plus(Duration.ofHours(1)))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void aDriverCannotSeeAnotherDriversReservation() throws Exception {
        Instant s = start(8);
        long id = reserve("driver@spms.test", spotId("Central Multi-Storey", "L1-002"), s, s.plus(Duration.ofHours(1)));

        mvc.perform(get("/api/reservations/" + id).with(as("badge.driver@spms.test")))
                .andExpect(status().isNotFound());                          // not 403: existence is not revealed
        mvc.perform(post("/api/reservations/" + id + "/cancel").with(as("badge.driver@spms.test")))
                .andExpect(status().isNotFound());                          // cannot cancel it either (TC17)
        mvc.perform(get("/api/reservations/" + id).with(as("driver@spms.test")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));         // unchanged
    }

    @Test
    void injectionTextInASearchParameterIsRejectedAsInvalidInput() throws Exception {
        Instant s = start(2);
        mvc.perform(get("/api/search").param("lotId", "' OR '1'='1")
                        .param("start", s.toString()).param("end", s.plus(Duration.ofHours(1)).toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid value for parameter lotId"));   // no SQL error details (TC13)
    }

    @Test
    void sessionBasedWebFormsRequireACsrfToken() throws Exception {
        // Web chain (Thymeleaf views): a logged-in user's POST without a CSRF token is refused (TC16).
        mvc.perform(post("/reservations").with(org.springframework.security.test.web.servlet.request
                        .SecurityMockMvcRequestPostProcessors.user("driver@spms.test").roles("DRIVER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void roleBasedAccessControlProtectsAdminAndAttendantEndpoints() throws Exception {
        mvc.perform(get("/api/admin/audit").with(as("driver@spms.test"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/audit").with(as("attendant@spms.test"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/audit").with(as("admin@spms.test"))).andExpect(status().isOk());
        mvc.perform(get("/api/attendant/occupancy").with(as("driver@spms.test"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/attendant/occupancy").with(as("attendant@spms.test"))).andExpect(status().isOk());
        mvc.perform(get("/api/admin/audit").with(httpBasic("admin@spms.test", "wrong-password-123")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registrationRejectsAPasswordShorterThanFifteenCharacters() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"new.driver@spms.test","password":"short-pass","fullName":"New Driver",
                         "vehicleRegistration":"NB99ZZZ","blueBadgeHolder":false,"electricVehicle":false}"""))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"new.driver@spms.test","password":"a-long-enough-passphrase","fullName":"New Driver",
                         "vehicleRegistration":"NB99ZZZ","blueBadgeHolder":false,"electricVehicle":false}"""))
                .andExpect(status().isCreated());
    }
}
