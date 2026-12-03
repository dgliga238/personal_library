package com.pls.exception;

/**
 * Thrown when something that must be unique already exists, e.g. a username at registration (FR-AUTH-02).
 * A special case of a business rule, so it is also mapped to 409 Conflict.
 */
public class DuplicateResourceException extends BusinessRuleException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
