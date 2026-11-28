package com.aitestpro.backend.dto.testcase;

import com.aitestpro.backend.domain.enums.ExecutionStatus;
import com.aitestpro.backend.domain.enums.RequirementPriority;
import com.aitestpro.backend.domain.enums.TestCaseType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class TestCaseRequest {

    @NotNull
    private Long projectId;

    private Long requirementId;

    @NotBlank
    @Size(max = 250)
    private String title;

    @Size(max = 10000)
    private String preconditions;

    @NotBlank
    @Size(max = 20000)
    private String steps;

    @NotBlank
    @Size(max = 10000)
    private String expectedResult;

    private TestCaseType caseType = TestCaseType.POSITIVE;

    private RequirementPriority priority = RequirementPriority.MEDIUM;

    /** Manual testing outcome: NOT_RUN, PASS, FAIL, SKIPPED. */
    private ExecutionStatus executionStatus;

    @Size(max = 20000)
    private String actualResult;

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public Long getRequirementId() {
        return requirementId;
    }

    public void setRequirementId(Long requirementId) {
        this.requirementId = requirementId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getPreconditions() {
        return preconditions;
    }

    public void setPreconditions(String preconditions) {
        this.preconditions = preconditions;
    }

    public String getSteps() {
        return steps;
    }

    public void setSteps(String steps) {
        this.steps = steps;
    }

    public String getExpectedResult() {
        return expectedResult;
    }

    public void setExpectedResult(String expectedResult) {
        this.expectedResult = expectedResult;
    }

    public TestCaseType getCaseType() {
        return caseType;
    }

    public void setCaseType(TestCaseType caseType) {
        this.caseType = caseType;
    }

    public RequirementPriority getPriority() {
        return priority;
    }

    public void setPriority(RequirementPriority priority) {
        this.priority = priority;
    }

    public ExecutionStatus getExecutionStatus() {
        return executionStatus;
    }

    public void setExecutionStatus(ExecutionStatus executionStatus) {
        this.executionStatus = executionStatus;
    }

    public String getActualResult() {
        return actualResult;
    }

    public void setActualResult(String actualResult) {
        this.actualResult = actualResult;
    }
}
