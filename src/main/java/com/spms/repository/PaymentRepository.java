package com.spms.repository;

import com.spms.model.Payment;
import com.spms.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /** Idempotency: a repeated request with the same key returns the original payment. */
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    /** The captured payment of a reservation, if any (used for refunds). */
    Optional<Payment> findFirstByReservationIdAndStatus(Long reservationId, PaymentStatus status);

    /** Revenue report (FR16): captured payments in a period. Refunded payments are excluded. */
    @Query("""
            select coalesce(sum(p.amount), 0) from Payment p
            where p.status = com.spms.model.PaymentStatus.CAPTURED
              and p.createdAt >= :from and p.createdAt < :to
            """)
    BigDecimal sumCapturedBetween(@Param("from") Instant from, @Param("to") Instant to);
}
