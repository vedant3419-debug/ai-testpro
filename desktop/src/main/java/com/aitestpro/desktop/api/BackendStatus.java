package com.aitestpro.desktop.api;

/**
 * Enum representing backend connectivity results.
 *
 * OOP concept: Enums — fixed set of named constants with behavior.
 */
public enum BackendStatus {
    UP("Backend is reachable and healthy"),
    DEGRADED("Backend responded but database is down"),
    UNREACHABLE("Cannot reach the backend"),
    UNKNOWN("Status has not been checked yet");

    private final String description;

    BackendStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
