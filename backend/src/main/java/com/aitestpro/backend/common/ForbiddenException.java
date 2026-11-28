package com.aitestpro.backend.common;

/**
 * Access denied — mapped to HTTP 403.
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
