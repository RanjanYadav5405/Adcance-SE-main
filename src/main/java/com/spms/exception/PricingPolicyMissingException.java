package com.spms.exception;

/** No active tariff exists for the lot and spot type, so no price can be quoted (HTTP 409). */
public class PricingPolicyMissingException extends SpmsException {

    public PricingPolicyMissingException(Long lotId, Object spotType) {
        super("No active pricing policy for lot " + lotId + " and spot type " + spotType);
    }
}
