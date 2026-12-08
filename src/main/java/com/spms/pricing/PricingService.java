package com.spms.pricing;

import com.spms.exception.PricingPolicyMissingException;
import com.spms.model.PricingPolicy;
import com.spms.model.PricingType;
import com.spms.model.spot.ParkingSpot;
import com.spms.repository.PricingPolicyRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * STRATEGY PATTERN - the context.
 *
 * <p>Spring injects every {@link PricingStrategy} bean; they are indexed by type once at
 * start-up. {@code toUnmodifiableMap} fails fast if two strategies claim the same type, so a
 * configuration mistake stops the application instead of silently applying the wrong tariff.</p>
 */
@Service
public class PricingService {

    private final Map<PricingType, PricingStrategy> strategies;
    private final PricingPolicyRepository policies;

    public PricingService(List<PricingStrategy> allStrategies, PricingPolicyRepository policies) {
        this.strategies = allStrategies.stream()
                .collect(Collectors.toUnmodifiableMap(PricingStrategy::type, Function.identity()));
        this.policies = policies;
    }

    /**
     * Prices a booking of {@code spot} from {@code start} to {@code end}.
     *
     * @throws PricingPolicyMissingException if the lot has no active policy for the spot type
     */
    public Quote quote(ParkingSpot spot, Instant start, Instant end) {
        Long lotId = spot.getLot().getId();
        PricingPolicy policy = policies
                .findFirstByLotIdAndSpotTypeAndActiveTrueOrderByValidFromDesc(lotId, spot.getSpotType())
                .orElseThrow(() -> new PricingPolicyMissingException(lotId, spot.getSpotType()));
        return quote(policy, Duration.between(start, end));
    }

    /** Applies the strategy named by the policy (run-time selection). */
    public Quote quote(PricingPolicy policy, Duration duration) {
        PricingStrategy strategy = strategies.get(policy.getPricingType());
        if (strategy == null) {
            throw new IllegalStateException("No strategy registered for " + policy.getPricingType());
        }
        BigDecimal amount = strategy.calculate(duration, policy);
        return new Quote(policy, strategy.type(), amount);
    }
}
