package com.spms.model.spot;

import com.spms.model.Driver;
import jakarta.persistence.*;

/** A bay with a charging point, reserved for electric vehicles (hypothetical council rule). */
@Entity
@DiscriminatorValue("EV")
public class EVChargingSpot extends ParkingSpot {

    /** Nullable column in the single table; mandatory for EV spots (validated by the factory). */
    @Enumerated(EnumType.STRING)
    @Column(name = "connector_type", length = 20)
    private ConnectorType connectorType;

    /** Charger output in kilowatts. */
    @Column(name = "charger_kw")
    private Integer chargerKw;

    protected EVChargingSpot() {
        // JPA only
    }

    EVChargingSpot(String spotCode, String levelLabel, ConnectorType connectorType, int chargerKw) {
        super(spotCode, levelLabel);
        this.connectorType = connectorType;
        this.chargerKw = chargerKw;
    }

    @Override
    public SpotType getSpotType() {
        return SpotType.EV;
    }

    /** Only drivers who registered an electric vehicle may occupy a charger. */
    @Override
    public boolean isEligibleFor(Driver driver) {
        return driver.hasElectricVehicle();
    }

    public ConnectorType getConnectorType() { return connectorType; }
    public Integer getChargerKw() { return chargerKw; }
}
