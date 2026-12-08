package com.spms.dto;

import com.spms.model.ParkingLot;

/** Public summary of a car park. */
public record LotView(Long lotId, String name, String address, int spotCount) {

    public static LotView from(ParkingLot lot) {
        return new LotView(lot.getId(), lot.getName(), lot.getAddress(), lot.getSpots().size());
    }
}
