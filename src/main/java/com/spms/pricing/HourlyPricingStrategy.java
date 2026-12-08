package com.spms.pricing;

import com.spms.model.PricingPolicy;
import com.spms.model.PricingType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * Concrete strategy: hourly tariff charged per started 15-minute block, capped per started
 * 24 hours. With GBP 2.40/h and a GBP 15.00 cap: 15 min = 0.60, 16 min = 1.20,
 * 150 min = 6.00, 480 min = 15.00 (cap reached) - see test case TC09.
 */
@Component
public class HourlyPricingStrategy implements PricingStrategy {

    @Override
    public PricingType type() {
        return PricingType.HOURLY;
    }

    @Override
    public BigDecimal calculate(Duration duration, PricingPolicy policy) {
        long blocks = PricingMath.startedBlocks(duration);                        // part blocks charged in full
        BigDecimal gross = PricingMath.blockPrice(policy.getHourlyRate())
                .multiply(BigDecimal.valueOf(blocks));
        long startedDays = PricingMath.startedPeriods(duration, Duration.ofHours(24));
        BigDecimal cap = policy.getDailyCap().multiply(BigDecimal.valueOf(startedDays));
        return PricingMath.money(gross.min(cap));                                 // never more than the cap
    }
}
