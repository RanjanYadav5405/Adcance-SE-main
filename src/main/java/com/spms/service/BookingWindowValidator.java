package com.spms.service;

import com.spms.exception.InvalidBookingWindowException;
import com.spms.model.BookingRules;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/** Applies rule A3 to a requested window. Shared by the search and the booking use cases. */
@Component
public class BookingWindowValidator {

    public void validate(Instant start, Instant end, Instant now) {
        if (start == null || end == null) {
            throw new InvalidBookingWindowException("Start and end times are required");
        }
        if (!end.isAfter(start)) {
            throw new InvalidBookingWindowException("The end time must be after the start time");
        }
        if (start.isBefore(now)) {
            throw new InvalidBookingWindowException("The start time is in the past");
        }
        Duration length = Duration.between(start, end);
        if (length.compareTo(BookingRules.MIN_DURATION) < 0 || length.compareTo(BookingRules.MAX_DURATION) > 0) {
            throw new InvalidBookingWindowException("Bookings must last between 15 minutes and 24 hours");
        }
        if (start.isAfter(now.plus(BookingRules.MAX_ADVANCE))) {
            throw new InvalidBookingWindowException("Bookings can be made at most 14 days ahead");
        }
    }
}
