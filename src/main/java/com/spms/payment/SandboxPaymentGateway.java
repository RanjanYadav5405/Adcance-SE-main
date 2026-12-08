package com.spms.payment;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Sandbox adapter that simulates a payment provider for the pilot, the demonstration and
 * the automated tests. No money moves and no external service is called.
 *
 * <ul>
 *   <li>token {@code tok_declined} or a blank token - the payment is declined;</li>
 *   <li>any other token - approved with a reference such as {@code SBX-3f2a...}.</li>
 * </ul>
 */
@Component
public class SandboxPaymentGateway implements PaymentGateway {

    public static final String DECLINED_TOKEN = "tok_declined";

    @Override
    public PaymentResult authorise(PaymentRequest request) {
        if (request.paymentToken() == null || request.paymentToken().isBlank()
                || DECLINED_TOKEN.equals(request.paymentToken())) {
            return PaymentResult.declined("Card declined by issuer (sandbox)");
        }
        if (request.amount() == null || request.amount().signum() <= 0) {
            return PaymentResult.declined("Invalid amount");
        }
        return PaymentResult.approved("SBX-" + UUID.randomUUID());
    }

    @Override
    public PaymentResult refund(String gatewayReference, BigDecimal amount) {
        return PaymentResult.approved("RFD-" + gatewayReference);
    }
}
