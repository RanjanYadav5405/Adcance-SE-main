package com.spms.model;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/** Council staff member who monitors occupancy and updates spot status (FR12, FR13). */
@Entity
@Table(name = "attendant")
@PrimaryKeyJoinColumn(name = "user_id")
public class Attendant extends User {

    protected Attendant() {
        // JPA only
    }

    public Attendant(String email, String passwordHash) {
        super(email, passwordHash, Role.ATTENDANT);
    }
}
