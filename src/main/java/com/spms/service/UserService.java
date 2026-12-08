package com.spms.service;

import com.spms.dto.RegisterDriverForm;
import com.spms.exception.DuplicateAccountException;
import com.spms.model.Driver;
import com.spms.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Driver registration (FR01). Passwords are hashed with BCrypt before they are stored. */
@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Long registerDriver(RegisterDriverForm form) {
        String email = form.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new DuplicateAccountException();
        }
        Driver driver = new Driver(email, passwordEncoder.encode(form.password()), form.fullName(),
                form.vehicleRegistration(), form.blueBadgeHolder(), form.electricVehicle());
        return users.save(driver).getId();
    }
}
