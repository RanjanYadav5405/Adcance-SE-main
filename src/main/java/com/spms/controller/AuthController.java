package com.spms.controller;

import com.spms.dto.RegisterDriverForm;
import com.spms.security.SpmsUserDetails;
import com.spms.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Registration (FR01) and "who am I" for the front end (FR02). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService users;

    public AuthController(UserService users) {
        this.users = users;
    }

    /** Creates a driver account. @Valid applies the rules declared on RegisterDriverForm. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> register(@Valid @RequestBody RegisterDriverForm form) {
        return Map.of("userId", users.registerDriver(form));
    }

    /** Returns the authenticated user's ID, e-mail and role. */
    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal SpmsUserDetails user) {
        return Map.of("userId", user.getId(), "email", user.getUsername(),
                "roles", user.getAuthorities().stream().map(Object::toString).toList());
    }
}
