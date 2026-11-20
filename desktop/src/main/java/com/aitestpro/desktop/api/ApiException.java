package com.aitestpro.desktop.api;

/**
 * Thrown when a backend API call fails.
 */
public class ApiException extends Exception {

    private final int statusCode;

    public ApiException(String message) {
        this(message, -1);
    }

    public ApiException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
