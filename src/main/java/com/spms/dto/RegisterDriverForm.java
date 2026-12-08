package com.spms.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Driver registration (FR01).
 * Password length follows NIST SP 800-63B-4 for single-factor passwords: at least 15
 * characters, with a generous maximum and no composition rules.
 */
public record RegisterDriverForm(@NotBlank @Email @Size(max = 254) String email,
                                 @NotBlank @Size(min = 15, max = 64) String password,
                                 @NotBlank @Size(max = 100) String fullName,
                                 @NotBlank @Pattern(regexp = "[A-Za-z0-9 ]{2,10}") String vehicleRegistration,
                                 boolean blueBadgeHolder,
                                 boolean electricVehicle) {

    /** Never print the password in logs or error messages. */
    @Override
    public String toString() {
        return "RegisterDriverForm[email=" + email + ", password=****]";
    }
}
