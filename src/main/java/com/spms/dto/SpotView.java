package com.spms.dto;

import com.spms.model.spot.ParkingSpot;
import com.spms.model.spot.SpotStatus;
import com.spms.model.spot.SpotType;

/** Summary of one bay for the attendant and administrator screens. */
public record SpotView(Long spotId, String spotCode, String levelLabel, SpotType spotType, SpotStatus status) {

    public static SpotView from(ParkingSpot s) {
        return new SpotView(s.getId(), s.getSpotCode(), s.getLevelLabel(), s.getSpotType(), s.getStatus());
    }
}
