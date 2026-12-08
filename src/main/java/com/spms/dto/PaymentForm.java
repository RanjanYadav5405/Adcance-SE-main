package com.spms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * JSON body of "POST /api/reservations/{id}/payments".
 *
 * @param paymentToken   single-use token from the provider's hosted card page (never a card number)
 * @param idempotencyKey client-generated unique key; repeating it returns the original result
 */
public record PaymentForm(@NotBlank @Size(max = 64) String paymentToken,
                          @NotBlank @Size(min = 8, max = 64) @Pattern(regexp = "[A-Za-z0-9-]+") String idempotencyKey) {
}
