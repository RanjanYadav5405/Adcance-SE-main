package com.spms.model;

/** Key used by the Strategy pattern to select a pricing algorithm at run time. */
public enum PricingType {
    HOURLY,      // per 15-minute block with a daily cap
    FLAT_RATE,   // one price per booking up to a maximum duration
    EV_PREMIUM   // hourly rate plus an EV charging premium, no cap
}
