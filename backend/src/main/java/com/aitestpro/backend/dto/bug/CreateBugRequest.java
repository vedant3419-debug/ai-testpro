package com.aitestpro.backend.dto.bug;

import com.aitestpro.backend.domain.enums.BugPriority;
import com.aitestpro.backend.domain.enums.BugSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Create a bug from a failed test-run result and/or a test case.
 * At least one of {@code testRunResultId} or {@code testCaseId} is required.
 */
public class CreateBugRequest {

    private Long testRunResultId;

    private Long testCaseId;

    @NotBlank
    @Size(max = 250)
    private String title;

    @Size(max = 20000)
    private String description;

    @Size(max = 20000)
    private String stepsToReproduce;

    @Size(max = 20000)
    private String expectedResult;

    @Size(max = 20000)
    private String actualResult;

    @NotNull
    private BugSeverity severity;

    @NotNull
    private BugPriority priority;

    @Size(max = 500)
    private String environmentNotes;

    @Size(max = 500)
    private String screenshotPath;

    public Long getTestRunResultId() {
        return testRunResultId;
    }

    public void setTestRunResultId(Long testRunResultId) {
        this.testRunResultId = testRunResultId;
    }

    public Long getTestCaseId() {
        return testCaseId;
    }

    public void setTestCaseId(Long testCaseId) {
        this.testCaseId = testCaseId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStepsToReproduce() {
        return stepsToReproduce;
    }

    public void setStepsToReproduce(String stepsToReproduce) {
        this.stepsToReproduce = stepsToReproduce;
    }

    public String getExpectedResult() {
        return expectedResult;
    }

    public void setExpectedResult(String expectedResult) {
        this.expectedResult = expectedResult;
    }

    public String getActualResult() {
        return actualResult;
    }

    public void setActualResult(String actualResult) {
        this.actualResult = actualResult;
    }

    public BugSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(BugSeverity severity) {
        this.severity = severity;
    }

    public BugPriority getPriority() {
        return priority;
    }

    public void setPriority(BugPriority priority) {
        this.priority = priority;
    }

    public String getEnvironmentNotes() {
        return environmentNotes;
    }

    public void setEnvironmentNotes(String environmentNotes) {
        this.environmentNotes = environmentNotes;
    }

    public String getScreenshotPath() {
        return screenshotPath;
    }

    public void setScreenshotPath(String screenshotPath) {
        this.screenshotPath = screenshotPath;
    }
}
