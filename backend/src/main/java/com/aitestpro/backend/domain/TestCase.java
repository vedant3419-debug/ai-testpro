package com.aitestpro.backend.domain;

import com.aitestpro.backend.domain.enums.ExecutionStatus;
import com.aitestpro.backend.domain.enums.RequirementPriority;
import com.aitestpro.backend.domain.enums.TestCaseStatus;
import com.aitestpro.backend.domain.enums.TestCaseType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "test_cases")
public class TestCase extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requirement_id")
    private Requirement requirement;

    @Column(nullable = false, length = 250)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String preconditions;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String steps;

    @Column(name = "expected_result", nullable = false, columnDefinition = "TEXT")
    private String expectedResult;

    @Enumerated(EnumType.STRING)
    @Column(name = "case_type", nullable = false, length = 30)
    private TestCaseType caseType = TestCaseType.POSITIVE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequirementPriority priority = RequirementPriority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TestCaseStatus status = TestCaseStatus.READY;

    @Enumerated(EnumType.STRING)
    @Column(name = "execution_status", nullable = false, length = 20)
    private ExecutionStatus executionStatus = ExecutionStatus.NOT_RUN;

    @Column(name = "actual_result", columnDefinition = "TEXT")
    private String actualResult;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "last_updated_by_id")
    private User lastUpdatedBy;

    protected TestCase() {
    }

    public TestCase(
            Project project,
            Requirement requirement,
            String title,
            String preconditions,
            String steps,
            String expectedResult,
            TestCaseType caseType,
            RequirementPriority priority,
            User createdBy
    ) {
        this.project = project;
        this.requirement = requirement;
        this.title = title;
        this.preconditions = preconditions;
        this.steps = steps;
        this.expectedResult = expectedResult;
        this.caseType = caseType == null ? TestCaseType.POSITIVE : caseType;
        this.priority = priority == null ? RequirementPriority.MEDIUM : priority;
        this.status = TestCaseStatus.READY;
        this.executionStatus = ExecutionStatus.NOT_RUN;
        this.createdBy = createdBy;
        this.lastUpdatedBy = createdBy;
    }

    public Project getProject() {
        return project;
    }

    public Requirement getRequirement() {
        return requirement;
    }

    public void setRequirement(Requirement requirement) {
        this.requirement = requirement;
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

    public TestCaseStatus getStatus() {
        return status;
    }

    public void setStatus(TestCaseStatus status) {
        this.status = status;
    }

    public ExecutionStatus getExecutionStatus() {
        return executionStatus;
    }

    public void setExecutionStatus(ExecutionStatus executionStatus) {
        this.executionStatus = executionStatus == null ? ExecutionStatus.NOT_RUN : executionStatus;
    }

    public String getActualResult() {
        return actualResult;
    }

    public void setActualResult(String actualResult) {
        this.actualResult = actualResult;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public User getLastUpdatedBy() {
        return lastUpdatedBy;
    }

    public void setLastUpdatedBy(User lastUpdatedBy) {
        this.lastUpdatedBy = lastUpdatedBy;
    }
}
