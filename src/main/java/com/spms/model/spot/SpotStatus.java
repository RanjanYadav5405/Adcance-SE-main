package com.spms.model.spot;

/** Physical condition of a bay <em>now</em> (Table 4). Future availability comes from reservations. */
public enum SpotStatus {
    AVAILABLE,       // empty and usable
    RESERVED,        // held for a confirmed booking starting within 15 minutes
    OCCUPIED,        // a vehicle is parked in the bay
    OUT_OF_SERVICE   // faulty or closed by an attendant
}
