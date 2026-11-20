package com.aitestpro.backend.dto.automation;

public class SmokeTestStepResult {

    private final String action;
    private final String description;
    private final String status;
    private final String detail;
    private final long durationMs;

    public SmokeTestStepResult(String action, String description, String status, String detail, long durationMs) {
        this.action = action;
        this.description = description;
        this.status = status;
        this.detail = detail;
        this.durationMs = durationMs;
    }

    public String getAction() {
        return action;
    }

    public String getDescription() {
        return description;
    }

    public String getStatus() {
        return status;
    }

    public String getDetail() {
        return detail;
    }

    public long getDurationMs() {
        return durationMs;
    }
}
