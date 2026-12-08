package com.spms.model;

/** Outcome of a payment attempt. A reservation may have several attempts (failed, then captured). */
public enum PaymentStatus {
    CAPTURED,
    FAILED,
    REFUNDED
}
