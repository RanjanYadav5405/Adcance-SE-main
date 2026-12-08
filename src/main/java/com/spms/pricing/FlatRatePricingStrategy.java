package com.spms.pricing;

import com.spms.model.PricingPolicy;
import com.spms.model.PricingType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * Concrete strategy: one flat price per booking up to the policy's maximum duration
 * (GBP 8.00 for up to 12 hours at the Park and Ride, assumption A2). A longer booking is
 * charged one flat price per started maximum-duration period.
 */
@Component
public class FlatRatePricingStrategy implements PricingStrategy {

    @Override
    public PricingType type() {
        return PricingType.FLAT_RATE;
    }

    @Override
    public BigDecimal calculate(Duration duration, PricingPolicy policy) {
        Duration period = Duration.ofHours(policy.getFlatMaxHours());
        long periods = PricingMath.startedPeriods(duration, period);   // 1 for any booking up to 12 h
        return PricingMath.money(policy.getFlatRate().multiply(BigDecimal.valueOf(periods)));
    }
}
