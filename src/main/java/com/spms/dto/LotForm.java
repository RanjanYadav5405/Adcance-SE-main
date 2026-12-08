package com.spms.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Administrator request to create a car park (FR14). */
public record LotForm(@NotBlank @Size(max = 100) String name,
                      @NotBlank @Size(max = 200) String address,
                      @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
                      @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude) {
}
