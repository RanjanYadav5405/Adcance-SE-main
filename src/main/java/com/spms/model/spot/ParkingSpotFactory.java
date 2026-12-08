package com.spms.model.spot;

import com.spms.exception.InvalidSpotSpecificationException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * FACTORY PATTERN - the single place where concrete ParkingSpot classes are instantiated.
 *
 * <p>This is a simple (parameterised) factory: the class to create depends on data (the
 * requested {@link SpotType}), not on a creator subclass, so the GoF Factory Method is not
 * needed. The factory sits in the same package as the spot classes so that their
 * constructors can stay package-private, making this the only legitimate creation path.</p>
 *
 * <p>It is a stateless Spring bean (singleton scope) injected into LotAdministrationService
 * and the demo data seeder.</p>
 */
@Component
public class ParkingSpotFactory {

    /** Hypothetical council standard for accessible bay width. */
    static final BigDecimal MIN_ACCESSIBLE_WIDTH_M = new BigDecimal("3.6");

    /**
     * Validates the specification and creates the matching subclass.
     *
     * @throws InvalidSpotSpecificationException if a mandatory attribute is missing or invalid
     */
    public ParkingSpot create(SpotSpecification spec) {
        if (spec == null || spec.type() == null) {
            throw new InvalidSpotSpecificationException("A spot type is required");
        }
        String code = requireText(spec.code(), "code");

        // Exhaustive switch over the enum (Java 21): adding a new SpotType without handling it
        // here is a compile-time error rather than a runtime defect.
        return switch (spec.type()) {
            case STANDARD -> new StandardParkingSpot(code, spec.levelLabel());
            case EV -> new EVChargingSpot(code, spec.levelLabel(),
                    requirePresent(spec.connectorType(), "connectorType"),
                    requirePositive(spec.chargerKw(), "chargerKw"));
            case ACCESSIBLE -> new AccessibleParkingSpot(code, spec.levelLabel(),
                    requireAtLeast(spec.bayWidthMetres(), MIN_ACCESSIBLE_WIDTH_M, "bayWidthMetres"));
        };
    }

    // ---- validation helpers: one exception type gives administrators consistent feedback ----

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidSpotSpecificationException(field + " is required");
        }
        return value;
    }

    private static <T> T requirePresent(T value, String field) {
        if (value == null) {
            throw new InvalidSpotSpecificationException(field + " is required for an EV spot");
        }
        return value;
    }

    private static int requirePositive(Integer value, String field) {
        if (value == null || value <= 0) {
            throw new InvalidSpotSpecificationException(field + " must be a positive number");
        }
        return value;
    }

    private static BigDecimal requireAtLeast(BigDecimal value, BigDecimal minimum, String field) {
        if (value == null || value.compareTo(minimum) < 0) {
            throw new InvalidSpotSpecificationException(field + " must be at least " + minimum + " m");
        }
        return value;
    }
}
