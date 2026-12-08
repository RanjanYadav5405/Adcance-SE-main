package com.spms.service;

import com.spms.dto.PaymentView;
import com.spms.event.ParkingEventPublisher;
import com.spms.event.ReservationConfirmedEvent;
import com.spms.exception.IllegalReservationStateException;
import com.spms.exception.NotFoundException;
import com.spms.model.Payment;
import com.spms.model.PaymentStatus;
import com.spms.model.Reservation;
import com.spms.model.ReservationStatus;
import com.spms.payment.PaymentGateway;
import com.spms.payment.PaymentRequest;
import com.spms.payment.PaymentResult;
import com.spms.repository.PaymentRepository;
import com.spms.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/**
 * Digital payment (FR07) and refunds (FR08). A reservation is confirmed only after the
 * gateway has captured the payment.
 */
@Service
public class PaymentService {

    private final PaymentRepository payments;
    private final ReservationRepository reservations;
    private final PaymentGateway gateway;
    private final ParkingEventPublisher events;
    private final Clock clock;

    public PaymentService(PaymentRepository payments, ReservationRepository reservations,
                          PaymentGateway gateway, ParkingEventPublisher events, Clock clock) {
        this.payments = payments;
        this.reservations = reservations;
        this.gateway = gateway;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Pays for the driver's PENDING reservation.
     *
     * <ul>
     *   <li><b>Idempotent:</b> repeating a request with the same key returns the first result
     *       instead of charging again (protects against double clicks and retries).</li>
     *   <li><b>Serialised:</b> the reservation row is locked, so two concurrent payments for the
     *       same booking cannot both reach the gateway.</li>
     *   <li><b>Declines are not exceptions:</b> a FAILED payment is stored and returned, and the
     *       booking stays PENDING so the driver can retry within the hold.</li>
     * </ul>
     */
    @Transactional
    public PaymentView pay(Long reservationId, Long driverId, String paymentToken, String idempotencyKey) {
        Optional<Payment> previous = payments.findByIdempotencyKey(idempotencyKey);
        if (previous.isPresent()) {
            Payment p = previous.get();
            // A key belongs to one reservation of one driver; reuse elsewhere is treated as not found.
            if (!p.getReservation().getId().equals(reservationId)
                    || !p.getReservation().getDriver().getId().equals(driverId)) {
                throw new NotFoundException("Reservation", reservationId);
            }
            return PaymentView.from(p);
        }

        Instant now = clock.instant();
        Reservation r = reservations.findOwnedForUpdate(reservationId, driverId)
                .orElseThrow(() -> new NotFoundException("Reservation", reservationId));
        if (r.getStatus() != ReservationStatus.PENDING || r.isPaymentHoldElapsed(now)) {
            throw new IllegalReservationStateException(r.getId(), r.getStatus(), "pay for");
        }

        PaymentResult result = gateway.authorise(
                new PaymentRequest(r.getQuotedCost(), "GBP", paymentToken, idempotencyKey));

        if (!result.success()) {
            return PaymentView.from(payments.save(Payment.failed(r, r.getQuotedCost(), idempotencyKey, now)));
        }
        Payment captured = payments.save(Payment.captured(r, r.getQuotedCost(), result.gatewayReference(), idempotencyKey, now));
        r.confirm();                                                    // PENDING -> CONFIRMED
        events.publish(new ReservationConfirmedEvent(r.getId(), driverId, r.getSpot().getSpotCode(), now));
        return PaymentView.from(captured);
    }

    /**
     * Refunds the captured payment of a reservation, if there is one. Called by
     * ReservationService.cancel() inside its transaction.
     *
     * @return true if a refund was issued
     */
    @Transactional
    public boolean refundCaptured(Reservation reservation) {
        Optional<Payment> captured = payments.findFirstByReservationIdAndStatus(reservation.getId(), PaymentStatus.CAPTURED);
        if (captured.isEmpty()) {
            return false;
        }
        Payment p = captured.get();
        PaymentResult result = gateway.refund(p.getGatewayReference(), p.getAmount());
        if (result.success()) {
            p.markRefunded();
        }
        return result.success();
    }
}
