package com.spms.pricing;

import com.spms.model.PricingPolicy;
import com.spms.model.PricingType;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * STRATEGY PATTERN - the common interface of every pricing algorithm.
 *
 * <p>Each implementation encapsulates one tariff. {@link PricingService} (the context)
 * selects the implementation named by the active {@link PricingPolicy} at run time, so a
 * new tariff is added by writing a new class, without editing existing ones (Open/Closed).</p>
 */
public interface PricingStrategy {

    /** @return the key under which the context registers this strategy. */
    PricingType type();

    /**
     * Calculates the charge for a booking.
     *
     * @param duration length of the booking window (positive)
     * @param policy   the rates to apply - the algorithm is code, the rates are data
     * @return the amount in pounds, scale 2
     */
    BigDecimal calculate(Duration duration, PricingPolicy policy);
}
