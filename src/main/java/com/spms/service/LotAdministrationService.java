package com.spms.service;

import com.spms.dto.LotForm;
import com.spms.dto.LotView;
import com.spms.dto.PricingPolicyForm;
import com.spms.dto.SpotStatusUpdate;
import com.spms.dto.SpotView;
import com.spms.event.LotFullEvent;
import com.spms.event.ParkingEventPublisher;
import com.spms.event.SpotAvailableEvent;
import com.spms.exception.NotFoundException;
import com.spms.model.ParkingLot;
import com.spms.model.PricingPolicy;
import com.spms.model.spot.ParkingSpot;
import com.spms.model.spot.ParkingSpotFactory;
import com.spms.model.spot.SpotSpecification;
import com.spms.repository.ParkingLotRepository;
import com.spms.repository.ParkingSpotRepository;
import com.spms.repository.PricingPolicyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Administration of lots, spots and tariffs (FR14, FR15) and attendant status updates (FR13).
 * Spots are always created through the {@link ParkingSpotFactory}.
 */
@Service
public class LotAdministrationService {

    private final ParkingLotRepository lots;
    private final ParkingSpotRepository spots;
    private final PricingPolicyRepository policies;
    private final ParkingSpotFactory spotFactory;
    private final ParkingEventPublisher events;
    private final Clock clock;

    public LotAdministrationService(ParkingLotRepository lots, ParkingSpotRepository spots,
                                    PricingPolicyRepository policies, ParkingSpotFactory spotFactory,
                                    ParkingEventPublisher events, Clock clock) {
        this.lots = lots;
        this.spots = spots;
        this.policies = policies;
        this.spotFactory = spotFactory;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<LotView> listLots() {
        return lots.findAll().stream().map(LotView::from).toList();
    }

    @Transactional
    public LotView createLot(LotForm form) {
        ParkingLot lot = lots.save(new ParkingLot(form.name(), form.address(), form.latitude(), form.longitude()));
        return LotView.from(lot);
    }

    /** FACTORY in use: each specification is validated and turned into the right subclass. */
    @Transactional
    public List<SpotView> addSpots(Long lotId, List<SpotSpecification> specifications) {
        ParkingLot lot = findLot(lotId);
        List<ParkingSpot> created = specifications.stream().map(spotFactory::create).toList();
        created.forEach(lot::addSpot);           // composition: the lot sets the back-reference
        lots.saveAndFlush(lot);                  // cascade persists the new spots
        return created.stream().map(SpotView::from).toList();
    }

    @Transactional(readOnly = true)
    public List<SpotView> spotsOf(Long lotId) {
        return spots.findByLotIdOrderBySpotCodeAsc(lotId).stream().map(SpotView::from).toList();
    }

    /**
     * Creates a new tariff and retires the previous one for the same lot and spot type.
     * The combination of amounts is validated by the PricingPolicy factory methods, so a
     * misconfigured policy is rejected rather than silently applied.
     */
    @Transactional
    public Long createPolicy(Long lotId, PricingPolicyForm form) {
        ParkingLot lot = findLot(lotId);
        PricingPolicy policy = switch (form.pricingType()) {
            case HOURLY -> PricingPolicy.hourly(lot, form.spotType(), form.hourlyRate(), form.dailyCap());
            case FLAT_RATE -> PricingPolicy.flatRate(lot, form.spotType(), form.flatRate(),
                    form.flatMaxHours() == null ? 0 : form.flatMaxHours());
            case EV_PREMIUM -> PricingPolicy.evPremium(lot, form.hourlyRate(), form.evPremiumPerHour());
        };
        policies.findByLotId(lotId).stream()
                .filter(p -> p.isActive() && p.getSpotType() == policy.getSpotType())
                .forEach(PricingPolicy::deactivate);
        return policies.save(policy).getId();
    }

    /** Attendant changes a bay's physical status; observers are told about the consequences. */
    @Transactional
    public SpotView updateSpotStatus(Long spotId, SpotStatusUpdate.Action action) {
        Instant now = clock.instant();
        ParkingSpot spot = spots.findByIdForUpdate(spotId).orElseThrow(() -> new NotFoundException("Parking spot", spotId));
        switch (action) {
            case OCCUPIED -> spot.markOccupied();
            case OUT_OF_SERVICE -> spot.markOutOfService();
            case AVAILABLE -> {
                spot.returnToService();
                spot.release();
            }
        }
        ParkingLot lot = spot.getLot();
        if (action == SpotStatusUpdate.Action.AVAILABLE) {
            events.publish(new SpotAvailableEvent(spot.getId(), lot.getId(), spot.getSpotCode(), now));
        } else if (lot.isFull()) {
            events.publish(new LotFullEvent(lot.getId(), lot.getName(), now));
        }
        return SpotView.from(spot);
    }

    private ParkingLot findLot(Long lotId) {
        return lots.findById(lotId).orElseThrow(() -> new NotFoundException("Parking lot", lotId));
    }
}
