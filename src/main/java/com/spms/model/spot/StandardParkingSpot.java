package com.spms.model.spot;

import com.spms.model.Driver;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/** An ordinary bay that any driver may book. */
@Entity
@DiscriminatorValue("STANDARD")
public class StandardParkingSpot extends ParkingSpot {

    protected StandardParkingSpot() {
        // JPA only
    }

    StandardParkingSpot(String spotCode, String levelLabel) {   // package-private: created by the factory
        super(spotCode, levelLabel);
    }

    @Override
    public SpotType getSpotType() {
        return SpotType.STANDARD;
    }

    /** No restriction: every driver is eligible, which keeps the base contract simple. */
    @Override
    public boolean isEligibleFor(Driver driver) {
        return true;
    }
}
