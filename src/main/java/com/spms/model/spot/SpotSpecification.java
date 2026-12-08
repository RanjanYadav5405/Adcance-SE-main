package com.spms.model.spot;

import java.math.BigDecimal;

/**
 * Immutable description of a spot to be created (input to the Factory).
 * Type-specific fields are nullable; the factory decides which ones are mandatory.
 *
 * @param type           which subclass to create
 * @param code           spot code, e.g. "L1-001"
 * @param levelLabel     optional level, e.g. "Level 1"
 * @param connectorType  EV only
 * @param chargerKw      EV only, must be positive
 * @param bayWidthMetres ACCESSIBLE only, at least 3.6 m
 */
public record SpotSpecification(SpotType type,
                                String code,
                                String levelLabel,
                                ConnectorType connectorType,
                                Integer chargerKw,
                                BigDecimal bayWidthMetres) {

    /** Convenience factory for the most common case. */
    public static SpotSpecification standard(String code, String levelLabel) {
        return new SpotSpecification(SpotType.STANDARD, code, levelLabel, null, null, null);
    }

    public static SpotSpecification ev(String code, String levelLabel, ConnectorType connector, int kw) {
        return new SpotSpecification(SpotType.EV, code, levelLabel, connector, kw, null);
    }

    public static SpotSpecification accessible(String code, String levelLabel, BigDecimal widthMetres) {
        return new SpotSpecification(SpotType.ACCESSIBLE, code, levelLabel, null, null, widthMetres);
    }
}
