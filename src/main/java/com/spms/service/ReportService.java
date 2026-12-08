package com.spms.service;

import com.spms.dto.RevenueReport;
import com.spms.exception.InvalidBookingWindowException;
import com.spms.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Occupancy and revenue reporting for administrators (FR16). */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final PaymentRepository payments;
    private final AvailabilityService availability;

    public ReportService(PaymentRepository payments, AvailabilityService availability) {
        this.payments = payments;
        this.availability = availability;
    }

    public RevenueReport revenue(Instant from, Instant to) {
        if (from == null || to == null || !to.isAfter(from)) {
            throw new InvalidBookingWindowException("The report period must have a start before its end");
        }
        return new RevenueReport(from, to, payments.sumCapturedBetween(from, to), availability.allOccupancy());
    }
}
