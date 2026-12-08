package com.spms.event;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * OBSERVER PATTERN - the subject side.
 *
 * <p>Services publish domain events without knowing which observers exist. This thin wrapper
 * gives services a domain-specific dependency (only ParkingEvent can be published) instead of
 * Spring's general-purpose ApplicationEventPublisher, and is easy to mock in unit tests.</p>
 */
@Component
public class ParkingEventPublisher {

    private final ApplicationEventPublisher delegate;

    public ParkingEventPublisher(ApplicationEventPublisher delegate) {
        this.delegate = delegate;
    }

    /**
     * Publishes the event. When called inside a transaction, ObserverDispatcher receives it
     * only after that transaction commits (see {@link ObserverDispatcher}).
     */
    public void publish(ParkingEvent event) {
        delegate.publishEvent(event);
    }
}
