package com.aitestpro.backend.dto;

import java.time.Instant;

public class HealthResponse {

    private final String status;
    private final String application;
    private final String database;
    private final Instant timestamp;

    public HealthResponse(String status, String application, String database, Instant timestamp) {
        this.status = status;
        this.application = application;
        this.database = database;
        this.timestamp = timestamp;
    }

    public String getStatus() {
        return status;
    }

    public String getApplication() {
        return application;
    }

    public String getDatabase() {
        return database;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
