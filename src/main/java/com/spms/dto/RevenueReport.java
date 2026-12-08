package com.spms.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Administrator report (FR16): captured revenue in a period plus current occupancy of every lot. */
public record RevenueReport(Instant from, Instant to, BigDecimal capturedRevenue, List<OccupancySnapshot> occupancy) {
}
