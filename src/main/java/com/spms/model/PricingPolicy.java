package com.spms.model;

import com.spms.model.spot.SpotType;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Tariff data for one lot and spot type (PRICING_POLICY table).
 *
 * <p>The Strategy pattern separates the <em>algorithm</em> (a PricingStrategy class, code)
 * from the <em>rates</em> (this entity, data). Administrators therefore change prices
 * without redeploying, and developers add algorithms without touching existing ones.
 * Only the fields relevant to {@link #pricingType} are used by the selected strategy.</p>
 */
@Entity
@Table(name = "pricing_policy")
public class PricingPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "policy_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lot_id", nullable = false)
    private ParkingLot lot;

    @Enumerated(EnumType.STRING)
    @Column(name = "spot_type", nullable = false, length = 20)
    private SpotType spotType;

    /** Selects the strategy at run time. */
    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_type", nullable = false, length = 20)
    private PricingType pricingType;

    @Column(name = "hourly_rate", precision = 8, scale = 2)
    private BigDecimal hourlyRate;

    @Column(name = "flat_rate", precision = 8, scale = 2)
    private BigDecimal flatRate;

    /** Maximum hours covered by one flat-rate charge. */
    @Column(name = "flat_max_hours")
    private Integer flatMaxHours;

    @Column(name = "daily_cap", precision = 8, scale = 2)
    private BigDecimal dailyCap;

    @Column(name = "ev_premium_per_hour", precision = 8, scale = 2)
    private BigDecimal evPremiumPerHour;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(nullable = false)
    private boolean active = true;

    protected PricingPolicy() {
        // JPA only
    }

    private PricingPolicy(ParkingLot lot, SpotType spotType, PricingType pricingType) {
        this.lot = lot;   // may be null only in unit tests of the strategies
        this.spotType = Objects.requireNonNull(spotType, "spotType");
        this.pricingType = Objects.requireNonNull(pricingType, "pricingType");
        this.validFrom = LocalDate.now();
    }

    /** Hourly tariff, e.g. GBP 2.40/hour in 15-minute blocks with a GBP 15.00 daily cap (A2). */
    public static PricingPolicy hourly(ParkingLot lot, SpotType spotType, BigDecimal hourlyRate, BigDecimal dailyCap) {
        PricingPolicy p = new PricingPolicy(lot, spotType, PricingType.HOURLY);
        p.hourlyRate = positive(hourlyRate, "hourlyRate");
        p.dailyCap = positive(dailyCap, "dailyCap");
        return p;
    }

    /** Flat tariff, e.g. GBP 8.00 per booking of up to 12 hours (A2). */
    public static PricingPolicy flatRate(ParkingLot lot, SpotType spotType, BigDecimal flatRate, int maxHours) {
        PricingPolicy p = new PricingPolicy(lot, spotType, PricingType.FLAT_RATE);
        p.flatRate = positive(flatRate, "flatRate");
        if (maxHours <= 0) {
            throw new IllegalArgumentException("flatMaxHours must be positive");
        }
        p.flatMaxHours = maxHours;
        return p;
    }

    /** EV tariff, e.g. GBP 2.40/hour plus a GBP 1.60/hour charging premium, no cap (A2). */
    public static PricingPolicy evPremium(ParkingLot lot, BigDecimal hourlyRate, BigDecimal premiumPerHour) {
        PricingPolicy p = new PricingPolicy(lot, SpotType.EV, PricingType.EV_PREMIUM);
        p.hourlyRate = positive(hourlyRate, "hourlyRate");
        p.evPremiumPerHour = positive(premiumPerHour, "evPremiumPerHour");
        return p;
    }

    private static BigDecimal positive(BigDecimal value, String field) {
        if (value == null || value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be a positive amount");
        }
        return value;
    }

    /** Retires a policy; the history is kept because reservations reference it. */
    public void deactivate() {
        this.active = false;
    }

    public Long getId() { return id; }
    public ParkingLot getLot() { return lot; }
    public SpotType getSpotType() { return spotType; }
    public PricingType getPricingType() { return pricingType; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public BigDecimal getFlatRate() { return flatRate; }
    public Integer getFlatMaxHours() { return flatMaxHours; }
    public BigDecimal getDailyCap() { return dailyCap; }
    public BigDecimal getEvPremiumPerHour() { return evPremiumPerHour; }
    public LocalDate getValidFrom() { return validFrom; }
    public boolean isActive() { return active; }
}
