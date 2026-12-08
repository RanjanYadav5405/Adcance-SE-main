-- ---------------------------------------------------------------------------
-- SPMS - database-level integrity rules for PostgreSQL (report Sections 6.3 and 6.4).
-- Concurrency layer 3: even if a future code path forgets the row lock, the database
-- itself refuses two overlapping active reservations for the same spot.
-- ---------------------------------------------------------------------------

-- btree_gist allows the equality operator on bigint inside a GiST index.
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- No two PENDING / CONFIRMED / ACTIVE reservations for the same spot may overlap in time.
-- '[)' makes the ranges half-open, so 10:00-11:00 and 11:00-12:00 do not conflict.
ALTER TABLE reservation
    ADD CONSTRAINT no_overlapping_active_reservations
    EXCLUDE USING gist (
        spot_id WITH =,
        tstzrange(start_time, end_time, '[)') WITH &&
    ) WHERE (status IN ('PENDING', 'CONFIRMED', 'ACTIVE'));

-- A reservation window must have positive length.
ALTER TABLE reservation
    ADD CONSTRAINT valid_reservation_window CHECK (end_time > start_time);

-- Type-specific columns of the single PARKING_SPOT table must be present for their type.
ALTER TABLE parking_spot
    ADD CONSTRAINT ev_spot_has_charger
    CHECK (spot_type <> 'EV' OR (connector_type IS NOT NULL AND charger_kw > 0));

ALTER TABLE parking_spot
    ADD CONSTRAINT accessible_spot_width
    CHECK (spot_type <> 'ACCESSIBLE' OR bay_width_m >= 3.6);
