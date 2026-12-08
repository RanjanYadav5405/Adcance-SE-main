package com.spms.dto;

import com.spms.model.Payment;
import com.spms.model.PaymentStatus;
import com.spms.model.ReservationStatus;

import java.math.BigDecimal;

/** Result of a payment attempt, including the reservation status it led to. */
public record PaymentView(Long paymentId,
                          Long reservationId,
                          BigDecimal amount,
                          String currency,
                          PaymentStatus status,
                          String gatewayReference,
                          ReservationStatus reservationStatus) {

    public static PaymentView from(Payment p) {
        return new PaymentView(p.getId(), p.getReservation().getId(), p.getAmount(), p.getCurrency(),
                p.getStatus(), p.getGatewayReference(), p.getReservation().getStatus());
    }
}
