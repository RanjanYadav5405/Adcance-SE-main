package com.spms.event;

import java.time.Instant;

/**
 * OBSERVER PATTERN - the event (message) passed from subject to observers.
 *
 * <p>A sealed interface lists every event type in one place, and records make each event
 * immutable, so observers on different threads can never change what another observer sees.</p>
 */
public sealed interface ParkingEvent
        permits SpotAvailableEvent, LotFullEvent, ReservationConfirmedEvent,
                ReservationCancelledEvent, ReservationExpiringEvent {

    /** When the change happened (taken from the injected Clock, not the system clock). */
    Instant occurredAt();
}
