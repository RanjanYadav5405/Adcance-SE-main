package com.spms.dto;

import com.spms.model.ParkingLot;
import com.spms.model.spot.SpotStatus;

/** Live occupancy of one car park for the attendant dashboard and reports (FR12, FR16). */
public record OccupancySnapshot(Long lotId,
                                String lotName,
                                int totalSpots,
                                long available,
                                long reserved,
                                long occupied,
                                long outOfService,
                                double occupancyRate,
                                boolean full) {

    public static OccupancySnapshot of(ParkingLot lot) {
        return new OccupancySnapshot(lot.getId(), lot.getName(), lot.getSpots().size(),
                lot.countByStatus(SpotStatus.AVAILABLE), lot.countByStatus(SpotStatus.RESERVED),
                lot.countByStatus(SpotStatus.OCCUPIED), lot.countByStatus(SpotStatus.OUT_OF_SERVICE),
                Math.round(lot.occupancyRate() * 1000) / 1000.0, lot.isFull());
    }
}
