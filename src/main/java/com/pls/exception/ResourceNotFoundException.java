package com.pls.exception;

/**
 * Thrown by services when a resource does not exist or does not belong to the current user.
 * Both cases give 404, so nobody can find out that another user's resource exists (FR-API-03).
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
