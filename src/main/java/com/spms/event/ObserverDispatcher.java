package com.spms.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

/**
 * OBSERVER PATTERN - delivers each committed event to every interested observer.
 *
 * <p><b>AFTER_COMMIT:</b> observers run only if the publishing transaction committed, so no
 * driver is told about a booking that was later rolled back. {@code fallbackExecution = true}
 * also delivers events published outside a transaction.</p>
 *
 * <p><b>Failure isolation:</b> each observer runs in its own try/catch, so one faulty
 * observer (for example an unavailable notification channel) cannot block the others.</p>
 *
 * <p><b>Known limitation:</b> an event can be lost if the server stops between commit and
 * dispatch. A production system would use a transactional outbox (report, Section 8.3).</p>
 */
@Component
public class ObserverDispatcher {

    private static final Logger log = LoggerFactory.getLogger(ObserverDispatcher.class);

    private final List<ParkingEventObserver> observers;

    /** Registration happens here: Spring injects every ParkingEventObserver bean. */
    public ObserverDispatcher(List<ParkingEventObserver> observers) {
        this.observers = List.copyOf(observers);
        log.info("Observer dispatcher registered {} observers", this.observers.size());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onCommittedEvent(ParkingEvent event) {
        log.debug("Dispatching {}", event);
        for (ParkingEventObserver observer : observers) {
            if (!observer.supports(event)) {
                continue;                                   // observer not interested in this event type
            }
            try {
                observer.onEvent(event);
            } catch (RuntimeException ex) {                 // isolate failures between observers
                log.warn("Observer {} failed for {}", observer.getClass().getSimpleName(), event, ex);
            }
        }
    }

    /** Number of registered observers (used by tests and the start-up log). */
    public int observerCount() {
        return observers.size();
    }
}
