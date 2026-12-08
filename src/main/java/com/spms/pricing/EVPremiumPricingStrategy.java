package com.spms.pricing;

import com.spms.model.PricingPolicy;
import com.spms.model.PricingType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * Concrete strategy: hourly rate plus an EV charging premium, per started 15-minute block,
 * with no daily cap so that drivers are discouraged from occupying a charger after charging.
 * GBP 2.40 + GBP 1.60 = GBP 4.00/h = GBP 1.00 per block; 90 minutes = GBP 6.00.
 */
@Component
public class EVPremiumPricingStrategy implements PricingStrategy {

    @Override
    public PricingType type() {
        return PricingType.EV_PREMIUM;
    }

    @Override
    public BigDecimal calculate(Duration duration, PricingPolicy policy) {
        BigDecimal combinedHourly = policy.getHourlyRate().add(policy.getEvPremiumPerHour());
        long blocks = PricingMath.startedBlocks(duration);
        return PricingMath.money(PricingMath.blockPrice(combinedHourly).multiply(BigDecimal.valueOf(blocks)));
    }
}
