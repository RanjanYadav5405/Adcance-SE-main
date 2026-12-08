package com.spms.service;

import com.spms.dto.ReservationRequest;
import com.spms.dto.ReservationView;
import com.spms.dto.SearchCriteria;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Unit tests of the Singleton facade: pure delegation and no mutable state (TC01). */
class ParkingSystemTest {

    private final AvailabilityService availability = mock(AvailabilityService.class);
    private final ReservationService reservations = mock(ReservationService.class);
    private final PaymentService payments = mock(PaymentService.class);
    private final NotificationService notifications = mock(NotificationService.class);
    private final ParkingSystem parkingSystem = new ParkingSystem(availability, reservations, payments, notifications);

    @Test
    void reserveDelegatesToReservationService() {
        ReservationRequest request = new ReservationRequest(7L, 3L, Instant.now(), Instant.now().plusSeconds(3600));
        ReservationView expected = new ReservationView(1L, 3L, "R-001", "Riverside", request.start(), request.end(),
                null, null, null);
        when(reservations.createPending(request)).thenReturn(expected);

        assertSame(expected, parkingSystem.reserve(request));
        verify(reservations).createPending(request);
        verifyNoInteractions(payments, availability);
    }

    @Test
    void searchAndPayDelegateWithoutChangingArguments() {
        SearchCriteria criteria = new SearchCriteria(null, null, Instant.now(), Instant.now().plusSeconds(3600));
        when(availability.search(criteria, 7L)).thenReturn(List.of());

        assertTrue(parkingSystem.searchAvailability(criteria, 7L).isEmpty());
        parkingSystem.pay(11L, 7L, "tok_visa", "key-12345678");
        verify(payments).pay(11L, 7L, "tok_visa", "key-12345678");
    }

    @Test
    void isASpringServiceWithOnlyFinalFields() {
        // @Service beans are singleton-scoped by default: one instance per application context.
        assertNotNull(ParkingSystem.class.getAnnotation(Service.class));
        // Every field is final, so sharing the single instance between request threads is safe.
        for (Field field : ParkingSystem.class.getDeclaredFields()) {
            assertTrue(Modifier.isFinal(field.getModifiers()), field.getName() + " must be final");
        }
    }
}
