package com.spms.model.spot;

import com.spms.model.Driver;
import com.spms.model.ParkingLot;
import jakarta.persistence.*;

import java.util.Objects;

/**
 * Abstract base class of every parking spot (brief: "Parking Spot").
 *
 * <p><b>Abstraction:</b> there is no such thing as a spot without a type, so the class is
 * abstract and forces each subclass to declare {@link #getSpotType()} and its eligibility
 * rule {@link #isEligibleFor(Driver)}.</p>
 *
 * <p><b>Encapsulation:</b> {@code status} has no public setter; it changes only through
 * the guarded operations below, so an out-of-service bay can never be marked occupied.</p>
 *
 * <p><b>Persistence:</b> SINGLE_TABLE inheritance stores all subtypes in PARKING_SPOT with a
 * {@code spot_type} discriminator, so polymorphic availability searches need no joins.</p>
 */
@Entity
@Table(name = "parking_spot",
       uniqueConstraints = @UniqueConstraint(name = "uk_spot_code_per_lot", columnNames = {"lot_id", "spot_code"}))
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "spot_type", length = 20)
public abstract class ParkingSpot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "spot_id")
    private Long id;

    /** Human-readable code such as "L2-014", unique within its lot. */
    @Column(name = "spot_code", nullable = false, length = 20)
    private String spotCode;

    @Column(name = "level_label", length = 20)
    private String levelLabel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SpotStatus status = SpotStatus.AVAILABLE;

    /** Optimistic lock: detects two attendants overwriting each other's status updates. */
    @Version
    private long version;

    /** Owning lot; set once by ParkingLot.addSpot() (composition). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lot_id", nullable = false)
    private ParkingLot lot;

    /** Required by JPA; hidden from application code. */
    protected ParkingSpot() {
    }

    /** Package-private: only ParkingSpotFactory (same package) can create spots. */
    ParkingSpot(String spotCode, String levelLabel) {
        this.spotCode = Objects.requireNonNull(spotCode, "spotCode").trim().toUpperCase();
        this.levelLabel = levelLabel;
    }

    /**
     * Sets the owning lot. Public only because ParkingLot lives in another package;
     * it may be called once, which keeps the composition invariant.
     */
    public void attachTo(ParkingLot owner) {
        if (this.lot != null && this.lot != owner) {
            throw new IllegalStateException("Spot " + spotCode + " already belongs to another lot");
        }
        this.lot = Objects.requireNonNull(owner, "owner");
    }

    /** Holds an available bay for a confirmed booking that starts within 15 minutes. */
    public void markReserved() {
        if (status != SpotStatus.AVAILABLE) {
            throw new IllegalStateException("Spot " + spotCode + " cannot be reserved while " + status);
        }
        status = SpotStatus.RESERVED;
    }

    /** Records a physical arrival; an out-of-service bay can never become occupied. */
    public void markOccupied() {
        if (status == SpotStatus.OUT_OF_SERVICE) {
            throw new IllegalStateException("Spot " + spotCode + " is out of service");
        }
        status = SpotStatus.OCCUPIED;
    }

    /** Returns the bay to use after departure, cancellation or expiry (never revives a closed bay). */
    public void release() {
        if (status != SpotStatus.OUT_OF_SERVICE) {
            status = SpotStatus.AVAILABLE;
        }
    }

    /** Attendant closes a faulty bay (FR13). */
    public void markOutOfService() {
        status = SpotStatus.OUT_OF_SERVICE;
    }

    /** Attendant reopens a repaired bay. */
    public void returnToService() {
        if (status == SpotStatus.OUT_OF_SERVICE) {
            status = SpotStatus.AVAILABLE;
        }
    }

    public boolean isInService() {
        return status != SpotStatus.OUT_OF_SERVICE;
    }

    // ---- Abstract operations: every subtype must state its type and who may use it ----

    /** @return the spot type, used by pricing policies and searches. */
    public abstract SpotType getSpotType();

    /**
     * Eligibility is part of the base-class contract (Liskov Substitution, Section 7.2):
     * every caller asks this before booking, so all subtypes are safely substitutable.
     */
    public abstract boolean isEligibleFor(Driver driver);

    public Long getId() { return id; }
    public String getSpotCode() { return spotCode; }
    public String getLevelLabel() { return levelLabel; }
    public SpotStatus getStatus() { return status; }
    public ParkingLot getLot() { return lot; }
    public long getVersion() { return version; }
}
