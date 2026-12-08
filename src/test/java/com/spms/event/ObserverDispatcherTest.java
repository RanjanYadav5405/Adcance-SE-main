package com.spms.event;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests of the Observer dispatcher: filtering by supports() and failure isolation (TC15). */
class ObserverDispatcherTest {

    /** A hand-written test double that records the events it receives. */
    private static final class RecordingObserver implements ParkingEventObserver {
        private final Class<? extends ParkingEvent> interest;
        private final boolean fail;
        final List<ParkingEvent> received = new ArrayList<>();

        RecordingObserver(Class<? extends ParkingEvent> interest, boolean fail) {
            this.interest = interest;
            this.fail = fail;
        }

        @Override
        public boolean supports(ParkingEvent event) {
            return interest.isInstance(event);
        }

        @Override
        public void onEvent(ParkingEvent event) {
            received.add(event);
            if (fail) {
                throw new IllegalStateException("simulated notification channel failure");
            }
        }
    }

    @Test
    void deliversOnlyToInterestedObserversAndIsolatesFailures() {
        RecordingObserver failing = new RecordingObserver(LotFullEvent.class, true);
        RecordingObserver attendants = new RecordingObserver(LotFullEvent.class, false);
        RecordingObserver drivers = new RecordingObserver(ReservationConfirmedEvent.class, false);
        ObserverDispatcher dispatcher = new ObserverDispatcher(List.of(failing, attendants, drivers));

        LotFullEvent event = new LotFullEvent(1L, "Central Multi-Storey", Instant.now());
        dispatcher.onCommittedEvent(event);

        assertEquals(List.of(event), failing.received);
        assertEquals(List.of(event), attendants.received);   // still notified although an earlier observer failed
        assertTrue(drivers.received.isEmpty());               // not interested in LotFullEvent
        assertEquals(3, dispatcher.observerCount());
    }
}
