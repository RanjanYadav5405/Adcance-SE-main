package com.spms.pricing;

import com.spms.model.PricingPolicy;
import com.spms.model.PricingType;
import com.spms.model.spot.SpotType;
import com.spms.repository.PricingPolicyRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/** Unit tests of the Strategy context: run-time selection and fail-fast registration. */
class PricingServiceTest {

    private final PricingPolicyRepository repository = mock(PricingPolicyRepository.class);

    @Test
    void selectsTheStrategyNamedByThePolicy() {
        PricingService service = new PricingService(
                List.of(new HourlyPricingStrategy(), new FlatRatePricingStrategy(), new EVPremiumPricingStrategy()),
                repository);
        PricingPolicy flat = PricingPolicy.flatRate(null, SpotType.STANDARD, new BigDecimal("8.00"), 12);

        Quote quote = service.quote(flat, Duration.ofHours(5));

        assertEquals(PricingType.FLAT_RATE, quote.strategyUsed());
        assertEquals(new BigDecimal("8.00"), quote.amount());
        assertSame(flat, quote.policy());   // the receipt can name the tariff that was applied
    }

    @Test
    void failsFastWhenTwoStrategiesClaimTheSameType() {
        assertThrows(IllegalStateException.class, () -> new PricingService(
                List.of(new HourlyPricingStrategy(), new HourlyPricingStrategy()), repository));
    }
}
