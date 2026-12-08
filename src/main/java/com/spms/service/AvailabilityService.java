package com.spms.service;

import com.spms.dto.OccupancySnapshot;
import com.spms.dto.SearchCriteria;
import com.spms.dto.SpotAvailability;
import com.spms.exception.NotFoundException;
import com.spms.exception.PricingPolicyMissingException;
import com.spms.model.Driver;
import com.spms.model.ParkingLot;
import com.spms.model.ReservationStatus;
import com.spms.model.spot.ParkingSpot;
import com.spms.pricing.Quote;
import com.spms.pricing.PricingService;
import com.spms.repository.DriverRepository;
import com.spms.repository.ParkingLotRepository;
import com.spms.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Read-only queries: availability search (FR03, FR04) and live occupancy (FR12).
 * Future availability is computed from reservation windows, not from the current spot status.
 */
@Service
@Transactional(readOnly = true)
public class AvailabilityService {

    private final ParkingLotRepository lots;
    private final ReservationRepository reservations;
    private final DriverRepository drivers;
    private final PricingService pricing;
    private final BookingWindowValidator windowValidator;
    private final Clock clock;

    public AvailabilityService(ParkingLotRepository lots, ReservationRepository reservations,
                               DriverRepository drivers, PricingService pricing,
                               BookingWindowValidator windowValidator, Clock clock) {
        this.lots = lots;
        this.reservations = reservations;
        this.drivers = drivers;
        this.pricing = pricing;
        this.windowValidator = windowValidator;
        this.clock = clock;
    }

    /**
     * Returns every in-service spot that is free for the whole window, priced for that window.
     *
     * @param driverId the logged-in driver, or null for an anonymous search (eligibility then shown as true)
     */
    public List<SpotAvailability> search(SearchCriteria criteria, Long driverId) {
        windowValidator.validate(criteria.start(), criteria.end(), clock.instant());
        Driver driver = driverId == null ? null : drivers.findById(driverId).orElse(null);

        // One query finds every spot already held for any part of the window.
        Set<Long> blocked = reservations.findBlockedSpotIds(criteria.start(), criteria.end(), ReservationStatus.BLOCKING);

        List<ParkingLot> candidateLots = criteria.lotId() == null
                ? lots.findAll()
                : List.of(lots.findById(criteria.lotId()).orElseThrow(() -> new NotFoundException("Parking lot", criteria.lotId())));

        List<SpotAvailability> result = new ArrayList<>();
        for (ParkingLot lot : candidateLots) {
            for (ParkingSpot spot : lot.getSpots()) {
                boolean typeMatches = criteria.spotType() == null || spot.getSpotType() == criteria.spotType();
                if (!typeMatches || !spot.isInService() || blocked.contains(spot.getId())) {
                    continue;
                }
                try {
                    Quote quote = pricing.quote(spot, criteria.start(), criteria.end());
                    // Subtype polymorphism: each spot answers eligibility itself - no instanceof checks.
                    boolean eligible = driver == null || spot.isEligibleFor(driver);
                    result.add(new SpotAvailability(spot.getId(), spot.getSpotCode(), lot.getId(), lot.getName(),
                            spot.getSpotType(), spot.getLevelLabel(), quote.amount(), quote.strategyUsed(), eligible));
                } catch (PricingPolicyMissingException noTariff) {
                    // A spot without an active tariff cannot be sold, so it is not offered.
                }
            }
        }
        return result;
    }

    /** Live occupancy of one lot. */
    public OccupancySnapshot lotOccupancy(Long lotId) {
        return lots.findById(lotId).map(OccupancySnapshot::of)
                .orElseThrow(() -> new NotFoundException("Parking lot", lotId));
    }

    /** Live occupancy of every lot (attendant dashboard). */
    public List<OccupancySnapshot> allOccupancy() {
        return lots.findAll().stream().map(OccupancySnapshot::of).toList();
    }
}
