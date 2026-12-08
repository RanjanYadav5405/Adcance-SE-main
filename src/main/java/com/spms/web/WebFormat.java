package com.spms.web;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formatting helpers for the Thymeleaf views, available in templates as {@code @fmt}.
 *
 * <p>The domain stores every time as a UTC {@link Instant}. People think in local time, so the
 * web layer converts between UTC and the car parks' time zone (UK) at the boundary, and only
 * here. Services and the JSON API stay in UTC.</p>
 */
@Component("fmt")
public class WebFormat {

    /** Time zone of the car parks; all form input and page output use it. */
    public static final ZoneId ZONE = ZoneId.of("Europe/London");

    private static final DateTimeFormatter DISPLAY =
            DateTimeFormatter.ofPattern("EEE d MMM yyyy, HH:mm", Locale.UK);
    private static final DateTimeFormatter TIME_ONLY = DateTimeFormatter.ofPattern("HH:mm", Locale.UK);
    /** The value format of an HTML {@code <input type="datetime-local">}. */
    private static final DateTimeFormatter INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    /** "Sat 5 Dec 2026, 10:00" in UK time. */
    public String time(Instant instant) {
        return instant == null ? "" : DISPLAY.format(instant.atZone(ZONE));
    }

    /** "Sat 5 Dec 2026, 10:00 - 12:30": the end shows the date again only if it is another day. */
    public String window(Instant start, Instant end) {
        boolean sameDay = start.atZone(ZONE).toLocalDate().equals(end.atZone(ZONE).toLocalDate());
        return time(start) + " – " + (sameDay ? TIME_ONLY.format(end.atZone(ZONE)) : time(end));
    }

    /** "£6.00". BigDecimal keeps money exact; this only rounds for display. */
    public String money(BigDecimal amount) {
        return amount == null ? "" : "£" + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /** Value for a datetime-local input field, in UK time. */
    public String inputValue(Instant instant) {
        return instant == null ? "" : INPUT.format(instant.atZone(ZONE));
    }

    /** Parses a datetime-local field (UK time) into a UTC instant; null if empty or malformed. */
    public static Instant parseInput(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value).atZone(ZONE).toInstant();
        } catch (RuntimeException malformed) {
            return null;
        }
    }

    /** "Standard", "EV charging", "Accessible" - readable labels for enum names. */
    public String label(Enum<?> value) {
        if (value == null) {
            return "";
        }
        return switch (value.name()) {
            case "EV" -> "EV charging";
            case "EV_PREMIUM" -> "EV premium";
            case "FLAT_RATE" -> "Flat rate";
            case "OUT_OF_SERVICE" -> "Out of service";
            default -> value.name().charAt(0) + value.name().substring(1).toLowerCase(Locale.UK).replace('_', ' ');
        };
    }
}
