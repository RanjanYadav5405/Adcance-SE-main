package com.spms.dto;

import jakarta.validation.constraints.NotNull;

/** Attendant request to change a bay's physical status (FR13). */
public record SpotStatusUpdate(@NotNull Action action) {

    /** The changes an attendant may record. RESERVED is set only by the system. */
    public enum Action {
        OCCUPIED,
        AVAILABLE,
        OUT_OF_SERVICE
    }
}
