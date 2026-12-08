package com.spms.pricing;

import com.spms.model.PricingPolicy;
import com.spms.model.PricingType;

import java.math.BigDecimal;

/**
 * Result of pricing a booking. Records which policy and strategy produced the amount,
 * so the driver's receipt can explain the charge (price transparency).
 */
public record Quote(PricingPolicy policy, PricingType strategyUsed, BigDecimal amount) {
}
