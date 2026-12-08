package com.spms.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;

/** Shared arithmetic for the strategies. BigDecimal avoids floating-point rounding errors with money. */
final class PricingMath {

    /** Tariffs are charged in 15-minute blocks (assumption A2). */
    static final long BLOCK_SECONDS = 15 * 60;
    static final BigDecimal BLOCKS_PER_HOUR = BigDecimal.valueOf(4);

    private PricingMath() {
    }

    /** Number of started 15-minute blocks: part blocks are charged in full (16 min = 2 blocks). */
    static long startedBlocks(Duration duration) {
        requirePositive(duration);
        return Math.ceilDiv(duration.toSeconds(), BLOCK_SECONDS);
    }

    /** Number of started periods of the given length (e.g. started 24-hour days for the cap). */
    static long startedPeriods(Duration duration, Duration period) {
        requirePositive(duration);
        return Math.ceilDiv(duration.toSeconds(), period.toSeconds());
    }

    /** Price of one 15-minute block for an hourly rate, e.g. GBP 2.40/h -> GBP 0.60. */
    static BigDecimal blockPrice(BigDecimal hourlyRate) {
        return hourlyRate.divide(BLOCKS_PER_HOUR, 2, RoundingMode.HALF_UP);
    }

    static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static void requirePositive(Duration duration) {
        if (duration == null || duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException("Duration must be positive");
        }
    }
}
