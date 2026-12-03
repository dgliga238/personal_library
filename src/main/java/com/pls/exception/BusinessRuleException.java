package com.pls.exception;

/**
 * Thrown by services when a valid request breaks a business rule, e.g. deleting a copy that is on loan.
 * Mapped to 409 Conflict (FR-API-04).
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
