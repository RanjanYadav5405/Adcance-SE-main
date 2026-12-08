package com.spms.dto;

import com.spms.model.PricingType;
import com.spms.model.spot.SpotType;

import java.math.BigDecimal;

/**
 * One free spot in a search result (FR04), with the price the driver would pay for the
 * requested window and whether this driver is allowed to book it.
 */
public record SpotAvailability(Long spotId,
                               String spotCode,
                               Long lotId,
                               String lotName,
                               SpotType spotType,
                               String levelLabel,
                               BigDecimal price,
                               PricingType pricingType,
                               boolean eligible) {
}
