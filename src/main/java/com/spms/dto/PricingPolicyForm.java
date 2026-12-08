package com.spms.dto;

import com.spms.model.PricingType;
import com.spms.model.spot.SpotType;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Administrator request to set the tariff for a lot and spot type (FR15).
 * Which amounts are required depends on {@code pricingType}; LotAdministrationService
 * validates the combination so that a misconfigured policy cannot silently apply.
 */
public record PricingPolicyForm(@NotNull SpotType spotType,
                                @NotNull PricingType pricingType,
                                BigDecimal hourlyRate,
                                BigDecimal dailyCap,
                                BigDecimal flatRate,
                                Integer flatMaxHours,
                                BigDecimal evPremiumPerHour) {
}
