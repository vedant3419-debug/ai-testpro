package com.aitestpro.backend.dto.automation;

public class SmokeTestCaseResult {

    private final String testId;
    private final String scenario;
    private final String expectedResult;
    private final String actualResult;
    private final String status;
    private final long durationMs;
    private final String errorMessage;
    private final int sortOrder;

    public SmokeTestCaseResult(
            String testId,
            String scenario,
            String expectedResult,
            String actualResult,
            String status,
            long durationMs,
            String errorMessage,
            int sortOrder
    ) {
        this.testId = testId;
        this.scenario = scenario;
        this.expectedResult = expectedResult;
        this.actualResult = actualResult;
        this.status = status;
        this.durationMs = durationMs;
        this.errorMessage = errorMessage;
        this.sortOrder = sortOrder;
    }

    public String getTestId() {
        return testId;
    }

    public String getScenario() {
        return scenario;
    }

    public String getExpectedResult() {
        return expectedResult;
    }

    public String getActualResult() {
        return actualResult;
    }

    public String getStatus() {
        return status;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
