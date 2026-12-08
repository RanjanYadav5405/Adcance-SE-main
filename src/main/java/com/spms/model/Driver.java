package com.spms.model;

import jakarta.persistence.*;

import java.util.Objects;

/**
 * A member of the public who searches, reserves and pays for parking (brief: "Driver").
 * Holds the attributes that decide which spot types the driver may use.
 */
@Entity
@Table(name = "driver")
@PrimaryKeyJoinColumn(name = "user_id")   // DRIVER.user_id is both PK and FK to APP_USER
public class Driver extends User {

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "vehicle_registration", nullable = false, length = 10)
    private String vehicleRegistration;

    /** Blue Badge holders may book accessible bays. */
    @Column(name = "blue_badge_holder", nullable = false)
    private boolean blueBadgeHolder;

    /** Only electric vehicles may book EV charging bays. */
    @Column(name = "electric_vehicle", nullable = false)
    private boolean electricVehicle;

    protected Driver() {
        // JPA only
    }

    public Driver(String email, String passwordHash, String fullName, String vehicleRegistration,
                  boolean blueBadgeHolder, boolean electricVehicle) {
        super(email, passwordHash, Role.DRIVER);
        this.fullName = Objects.requireNonNull(fullName, "fullName");
        // Registrations are normalised (upper case, no spaces) so searches and comparisons are reliable.
        this.vehicleRegistration = Objects.requireNonNull(vehicleRegistration, "vehicleRegistration")
                .replace(" ", "").toUpperCase();
        this.blueBadgeHolder = blueBadgeHolder;
        this.electricVehicle = electricVehicle;
    }

    public String getFullName() { return fullName; }
    public String getVehicleRegistration() { return vehicleRegistration; }
    public boolean isBlueBadgeHolder() { return blueBadgeHolder; }
    public boolean hasElectricVehicle() { return electricVehicle; }
}
