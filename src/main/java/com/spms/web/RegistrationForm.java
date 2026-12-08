package com.spms.web;

import com.spms.dto.RegisterDriverForm;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Backing object for the registration page. Thymeleaf form binding needs a mutable bean with
 * getters and setters, so this mirrors the API's {@link RegisterDriverForm} record with the same
 * validation rules and converts to it; UserService is the single place that creates accounts.
 */
public class RegistrationForm {

    @NotBlank @Email @Size(max = 254)
    private String email;

    /** At least 15 characters, as NIST SP 800-63B-4 recommends when there is no second factor. */
    @NotBlank @Size(min = 15, max = 64)
    private String password;

    @NotBlank @Size(max = 100)
    private String fullName;

    @NotBlank @Pattern(regexp = "[A-Za-z0-9 ]{2,10}", message = "use 2 to 10 letters, digits or spaces")
    private String vehicleRegistration;

    private boolean blueBadgeHolder;
    private boolean electricVehicle;

    public RegisterDriverForm toApiForm() {
        return new RegisterDriverForm(email, password, fullName, vehicleRegistration, blueBadgeHolder, electricVehicle);
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getVehicleRegistration() { return vehicleRegistration; }
    public void setVehicleRegistration(String vehicleRegistration) { this.vehicleRegistration = vehicleRegistration; }
    public boolean isBlueBadgeHolder() { return blueBadgeHolder; }
    public void setBlueBadgeHolder(boolean blueBadgeHolder) { this.blueBadgeHolder = blueBadgeHolder; }
    public boolean isElectricVehicle() { return electricVehicle; }
    public void setElectricVehicle(boolean electricVehicle) { this.electricVehicle = electricVehicle; }

    /** Never print the password in logs. */
    @Override
    public String toString() {
        return "RegistrationForm[email=" + email + ", password=****]";
    }
}
