package com.spms.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;

/**
 * Abstract base class of every person who can log in (Figure 3).
 *
 * <p>Mapped with JOINED (class-table) inheritance: APP_USER holds credentials only, and
 * driver-specific personal data lives in the separate DRIVER table (UK GDPR data
 * minimisation, Section 10 of the report). The table is not called "user" because that
 * is a reserved word in PostgreSQL.</p>
 */
@Entity
@Table(name = "app_user")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long id;

    /** Login name; stored in lower case so that uniqueness is case-insensitive. */
    @Column(nullable = false, unique = true, length = 254)
    private String email;

    /** BCrypt hash only - the plain-text password is never stored (NIST SP 800-63B). */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    /** Required by JPA; protected so application code cannot create half-initialised users. */
    protected User() {
    }

    protected User(String email, String passwordHash, Role role) {
        this.email = Objects.requireNonNull(email, "email").trim().toLowerCase();
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.role = Objects.requireNonNull(role, "role");
    }

    /** Administrators can disable an account without deleting its history. */
    public void disable() {
        this.enabled = false;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public boolean isEnabled() { return enabled; }
    public Instant getCreatedAt() { return createdAt; }
}
