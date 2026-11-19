package com.aitestpro.desktop.api;

/**
 * Immutable result of a backend health check.
 *
 * OOP concepts:
 * - Encapsulation: private fields + getters.
 * - Composition: holds a {@link BackendStatus} enum instead of raw strings.
 */
public class HealthCheckResult {

    private final BackendStatus status;
    private final String application;
    private final String database;
    private final String message;
    private final String rawBody;

    public HealthCheckResult(
            BackendStatus status,
            String application,
            String database,
            String message,
            String rawBody
    ) {
        this.status = status;
        this.application = application;
        this.database = database;
        this.message = message;
        this.rawBody = rawBody;
    }

    public static HealthCheckResult unreachable(String message) {
        return new HealthCheckResult(BackendStatus.UNREACHABLE, null, null, message, null);
    }

    public BackendStatus getStatus() {
        return status;
    }

    public String getApplication() {
        return application;
    }

    public String getDatabase() {
        return database;
    }

    public String getMessage() {
        return message;
    }

    public String getRawBody() {
        return rawBody;
    }
}
