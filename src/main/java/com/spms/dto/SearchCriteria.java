package com.spms.dto;

import com.spms.model.spot.SpotType;

import java.time.Instant;

/**
 * Availability search parameters (FR03). {@code lotId} and {@code spotType} are optional
 * filters; the time window is mandatory.
 */
public record SearchCriteria(Long lotId, SpotType spotType, Instant start, Instant end) {
}
