package com.spms.pricing;

import com.spms.model.PricingPolicy;
import com.spms.model.spot.SpotType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests of the three Strategy implementations with the hypothetical tariffs (TC09 - TC11). */
class PricingStrategiesTest {

    private final PricingPolicy hourlyPolicy =
            PricingPolicy.hourly(null, SpotType.STANDARD, new BigDecimal("2.40"), new BigDecimal("15.00"));
    private final PricingPolicy flatPolicy =
            PricingPolicy.flatRate(null, SpotType.STANDARD, new BigDecimal("8.00"), 12);
    private final PricingPolicy evPolicy =
            PricingPolicy.evPremium(null, new BigDecimal("2.40"), new BigDecimal("1.60"));

    // 1441 min starts a second 24-hour period, so the cap doubles to GBP 30.00 (gross would be 58.20).
    @ParameterizedTest(name = "hourly: {0} minutes costs GBP {1}")
    @CsvSource({"15, 0.60", "16, 1.20", "60, 2.40", "150, 6.00", "195, 7.80", "480, 15.00", "1440, 15.00", "1441, 30.00"})
    void hourlyChargesPerStartedBlockWithADailyCap(long minutes, String expected) {
        assertEquals(new BigDecimal(expected),
                new HourlyPricingStrategy().calculate(Duration.ofMinutes(minutes), hourlyPolicy));
    }

    @ParameterizedTest(name = "flat: {0} minutes costs GBP {1}")
    @CsvSource({"15, 8.00", "720, 8.00", "721, 16.00"})
    void flatRateChargesOncePerStartedTwelveHours(long minutes, String expected) {
        assertEquals(new BigDecimal(expected),
                new FlatRatePricingStrategy().calculate(Duration.ofMinutes(minutes), flatPolicy));
    }

    @ParameterizedTest(name = "EV: {0} minutes costs GBP {1}")
    @CsvSource({"15, 1.00", "90, 6.00", "600, 40.00"})
    void evPremiumHasNoCap(long minutes, String expected) {
        assertEquals(new BigDecimal(expected),
                new EVPremiumPricingStrategy().calculate(Duration.ofMinutes(minutes), evPolicy));
    }

    @Test
    void flatRateBecomesCheaperThanHourlyAfterThreeHoursFifteen() {
        HourlyPricingStrategy hourly = new HourlyPricingStrategy();
        FlatRatePricingStrategy flat = new FlatRatePricingStrategy();
        Duration atCrossOver = Duration.ofMinutes(195);   // 13 blocks = 7.80 < 8.00
        Duration justAfter = Duration.ofMinutes(196);     // 14 blocks = 8.40 > 8.00
        assertTrue(hourly.calculate(atCrossOver, hourlyPolicy).compareTo(flat.calculate(atCrossOver, flatPolicy)) < 0);
        assertTrue(hourly.calculate(justAfter, hourlyPolicy).compareTo(flat.calculate(justAfter, flatPolicy)) > 0);
    }

    @Test
    void rejectsAZeroDuration() {
        assertThrows(IllegalArgumentException.class,
                () -> new HourlyPricingStrategy().calculate(Duration.ZERO, hourlyPolicy));
    }
}
