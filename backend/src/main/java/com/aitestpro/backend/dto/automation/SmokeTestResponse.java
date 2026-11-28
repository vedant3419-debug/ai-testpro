package com.aitestpro.backend.dto.automation;

import java.time.Instant;
import java.util.List;

public class SmokeTestResponse {

    private final Long runId;
    private final Long projectId;
    private final String projectName;
    private final String websiteUrl;
    private final String status;
    private final long durationMs;
    private final String screenshotPath;
    private final String message;
    private final Instant executedAt;
    private final int totalTests;
    private final int passedCount;
    private final int failedCount;
    private final int skippedCount;
    private final int blockedCount;
    private final List<SmokeTestCaseResult> cases;
    /** @deprecated kept for older clients; prefer {@link #cases}. */
    private final List<SmokeTestStepResult> steps;
    /** Automatically recorded browser URL after navigation/redirects. */
    private final String finalUrl;

    public SmokeTestResponse(
            Long runId,
            Long projectId,
            String projectName,
            String websiteUrl,
            String status,
            long durationMs,
            String screenshotPath,
            String message,
            Instant executedAt,
            int totalTests,
            int passedCount,
            int failedCount,
            int skippedCount,
            int blockedCount,
            List<SmokeTestCaseResult> cases,
            List<SmokeTestStepResult> steps,
            String finalUrl
    ) {
        this.runId = runId;
        this.projectId = projectId;
        this.projectName = projectName;
        this.websiteUrl = websiteUrl;
        this.status = status;
        this.durationMs = durationMs;
        this.screenshotPath = screenshotPath;
        this.message = message;
        this.executedAt = executedAt;
        this.totalTests = totalTests;
        this.passedCount = passedCount;
        this.failedCount = failedCount;
        this.skippedCount = skippedCount;
        this.blockedCount = blockedCount;
        this.cases = cases;
        this.steps = steps;
        this.finalUrl = finalUrl;
    }

    public Long getRunId() {
        return runId;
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

    public Instant getExecutedAt() {
        return executedAt;
    }

    public int getTotalTests() {
        return totalTests;
    }

    public int getPassedCount() {
        return passedCount;
    }

    public int getFailedCount() {
        return failedCount;
    }

    public int getSkippedCount() {
        return skippedCount;
    }

    public int getBlockedCount() {
        return blockedCount;
    }

    public List<SmokeTestCaseResult> getCases() {
        return cases;
    }

    public List<SmokeTestStepResult> getSteps() {
        return steps;
    }

    public String getFinalUrl() {
        return finalUrl;
    }
}
