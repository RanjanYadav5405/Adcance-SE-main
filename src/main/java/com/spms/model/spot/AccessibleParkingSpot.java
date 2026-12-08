package com.spms.model.spot;

import com.spms.model.Driver;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;

/** A wider bay reserved for Blue Badge holders. */
@Entity
@DiscriminatorValue("ACCESSIBLE")
public class AccessibleParkingSpot extends ParkingSpot {

    /** Bay width in metres; the factory enforces the (hypothetical) 3.6 m minimum. */
    @Column(name = "bay_width_m", precision = 4, scale = 2)
    private BigDecimal bayWidthMetres;

    protected AccessibleParkingSpot() {
        // JPA only
    }

    AccessibleParkingSpot(String spotCode, String levelLabel, BigDecimal bayWidthMetres) {
        super(spotCode, levelLabel);
        this.bayWidthMetres = bayWidthMetres;
    }

    @Override
    public SpotType getSpotType() {
        return SpotType.ACCESSIBLE;
    }

    /** Only Blue Badge holders may book an accessible bay. */
    @Override
    public boolean isEligibleFor(Driver driver) {
        return driver.isBlueBadgeHolder();
    }

    public BigDecimal getBayWidthMetres() { return bayWidthMetres; }
}
