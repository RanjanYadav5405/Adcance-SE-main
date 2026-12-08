package com.spms.payment;

import java.math.BigDecimal;

/**
 * Port to an external payment provider (Adapter; Dependency Inversion).
 *
 * <p>Services depend on this small interface, not on a provider SDK, so the sandbox adapter
 * used for the pilot and tests can be replaced by a real PCI DSS-compliant provider without
 * changing PaymentService. Only two operations are exposed (Interface Segregation).</p>
 */
public interface PaymentGateway {

    /** Authorises and captures a payment using a single-use token created by the provider's page. */
    PaymentResult authorise(PaymentRequest request);

    /** Refunds a previously captured payment. */
    PaymentResult refund(String gatewayReference, BigDecimal amount);
}
