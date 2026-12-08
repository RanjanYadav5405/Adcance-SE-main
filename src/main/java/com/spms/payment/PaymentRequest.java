package com.spms.payment;

import java.math.BigDecimal;

/**
 * Data sent to the gateway. It contains a token, never a card number: card details are
 * entered on the provider's hosted page and never reach the SPMS (PCI DSS scope reduction).
 */
public record PaymentRequest(BigDecimal amount, String currency, String paymentToken, String idempotencyKey) {
}
