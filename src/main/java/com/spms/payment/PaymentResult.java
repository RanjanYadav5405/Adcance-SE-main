package com.spms.payment;

/** Outcome reported by the gateway. */
public record PaymentResult(boolean success, String gatewayReference, String message) {

    public static PaymentResult approved(String reference) {
        return new PaymentResult(true, reference, "Approved");
    }

    public static PaymentResult declined(String message) {
        return new PaymentResult(false, null, message);
    }
}
