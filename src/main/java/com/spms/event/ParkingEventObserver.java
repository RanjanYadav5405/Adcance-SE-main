package com.spms.event;

/**
 * OBSERVER PATTERN - the observer contract.
 *
 * <p>Concrete observers "register" simply by being Spring beans: the container injects all of
 * them into ObserverDispatcher. Adding a new reaction (for example an SMS channel) therefore
 * needs a new class only; the booking code is not modified (Open/Closed).</p>
 */
public interface ParkingEventObserver {

    /** @return true if this observer wants to receive the event. */
    boolean supports(ParkingEvent event);

    /** Reacts to the event. Must not assume any ordering relative to other observers. */
    void onEvent(ParkingEvent event);
}
