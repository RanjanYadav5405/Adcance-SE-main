package com.spms.model;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/** Council administrator who manages lots, spots and pricing policies (FR14 - FR16). */
@Entity
@Table(name = "administrator")
@PrimaryKeyJoinColumn(name = "user_id")
public class Administrator extends User {

    protected Administrator() {
        // JPA only
    }

    public Administrator(String email, String passwordHash) {
        super(email, passwordHash, Role.ADMIN);
    }
}
