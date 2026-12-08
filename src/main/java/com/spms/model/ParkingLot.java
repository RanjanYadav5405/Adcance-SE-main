package com.spms.model;

import com.spms.model.spot.ParkingSpot;
import com.spms.model.spot.SpotStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A car park managed by the council (brief: "Parking Lot").
 *
 * <p>The lot <em>composes</em> its spots (filled diamond in Figure 3): spots are added only
 * through {@link #addSpot(ParkingSpot)}, persisted with the lot (cascade) and never exist
 * without one. Spots are decommissioned (OUT_OF_SERVICE) rather than deleted, because
 * deleting a spot would destroy the financial history of its reservations.</p>
 */
@Entity
@Table(name = "parking_lot")
public class ParkingLot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "lot_id")
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, length = 200)
    private String address;

    @Column(precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(precision = 9, scale = 6)
    private BigDecimal longitude;

    /** Composition: the lot owns the lifecycle of its spots. */
    @OneToMany(mappedBy = "lot", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("spotCode ASC")
    private List<ParkingSpot> spots = new ArrayList<>();

    protected ParkingLot() {
        // JPA only
    }

    public ParkingLot(String name, String address, BigDecimal latitude, BigDecimal longitude) {
        this.name = Objects.requireNonNull(name, "name");
        this.address = Objects.requireNonNull(address, "address");
        this.latitude = latitude;
        this.longitude = longitude;
    }

    /**
     * Adds a spot to this lot and sets the back-reference in one operation, so the two
     * sides of the bidirectional association can never disagree.
     */
    public void addSpot(ParkingSpot spot) {
        Objects.requireNonNull(spot, "spot");
        boolean duplicateCode = spots.stream().anyMatch(s -> s.getSpotCode().equals(spot.getSpotCode()));
        if (duplicateCode) {
            throw new IllegalArgumentException("Spot code " + spot.getSpotCode() + " already exists in " + name);
        }
        spot.attachTo(this);
        spots.add(spot);
    }

    /** Number of spots currently in the given physical status (attendant dashboard, FR12). */
    public long countByStatus(SpotStatus status) {
        return spots.stream().filter(s -> s.getStatus() == status).count();
    }

    /** Occupied spots divided by in-service spots; out-of-service bays are excluded from capacity. */
    public double occupancyRate() {
        long inService = spots.size() - countByStatus(SpotStatus.OUT_OF_SERVICE);
        return inService == 0 ? 0.0 : (double) countByStatus(SpotStatus.OCCUPIED) / inService;
    }

    /** A lot is full when no in-service spot is available right now (triggers LotFullEvent). */
    public boolean isFull() {
        return countByStatus(SpotStatus.AVAILABLE) == 0;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }

    /** Read-only view: callers must use addSpot() so the invariants above are kept. */
    public List<ParkingSpot> getSpots() { return Collections.unmodifiableList(spots); }
}
