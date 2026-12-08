package com.spms.controller;

import com.spms.dto.PaymentForm;
import com.spms.dto.PaymentView;
import com.spms.model.PaymentStatus;
import com.spms.security.SpmsUserDetails;
import com.spms.service.ParkingSystem;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Digital payment for a reservation (FR07). */
@RestController
@RequestMapping("/api/reservations/{reservationId}/payments")
public class PaymentController {

    private final ParkingSystem parkingSystem;

    public PaymentController(ParkingSystem parkingSystem) {
        this.parkingSystem = parkingSystem;
    }

    /**
     * 201 Created when the payment is captured and the booking confirmed;
     * 402 Payment Required when the card is declined (the booking stays PENDING for a retry).
     */
    @PostMapping
    public ResponseEntity<PaymentView> pay(@PathVariable Long reservationId,
                                           @Valid @RequestBody PaymentForm form,
                                           @AuthenticationPrincipal SpmsUserDetails driver) {
        PaymentView result = parkingSystem.pay(reservationId, driver.getId(), form.paymentToken(), form.idempotencyKey());
        HttpStatus status = result.status() == PaymentStatus.FAILED ? HttpStatus.PAYMENT_REQUIRED : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(result);
    }
}
