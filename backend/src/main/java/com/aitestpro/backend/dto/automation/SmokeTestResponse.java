package com.aitestpro.backend.dto.automation;

import java.util.List;

public class SmokeTestResponse {

    private final Long projectId;
    private final String projectName;
    private final String websiteUrl;
    private final String status;
    private final long durationMs;
    private final String screenshotPath;
    private final String message;
    private final List<SmokeTestStepResult> steps;

    public SmokeTestResponse(
            Long projectId,
            String projectName,
            String websiteUrl,
            String status,
            long durationMs,
            String screenshotPath,
            String message,
            List<SmokeTestStepResult> steps
    ) {
        this.projectId = projectId;
        this.projectName = projectName;
        this.websiteUrl = websiteUrl;
        this.status = status;
        this.durationMs = durationMs;
        this.screenshotPath = screenshotPath;
        this.message = message;
        this.steps = steps;
    }

    public Long getProjectId() {
        return projectId;
    }

    public String getProjectName() {
        return projectName;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public String getStatus() {
        return status;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public String getScreenshotPath() {
        return screenshotPath;
    }

    public String getMessage() {
        return message;
    }

    public List<SmokeTestStepResult> getSteps() {
        return steps;
    }
}
