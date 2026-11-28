package com.aitestpro.backend.dto.testcase;

import com.aitestpro.backend.domain.TestCase;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.ExecutionStatus;
import com.aitestpro.backend.domain.enums.RequirementPriority;
import com.aitestpro.backend.domain.enums.TestCaseStatus;
import com.aitestpro.backend.domain.enums.TestCaseType;
import com.aitestpro.backend.domain.enums.UserRole;

import java.time.Instant;

public class TestCaseResponse {

    private final Long id;
    private final Long projectId;
    private final Long requirementId;
    private final String requirementTitle;
    private final String title;
    private final String preconditions;
    private final String steps;
    private final String expectedResult;
    private final String actualResult;
    private final TestCaseType caseType;
    private final RequirementPriority priority;
    private final TestCaseStatus status;
    private final ExecutionStatus executionStatus;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final Long createdByUserId;
    private final String createdByName;
    private final String createdByRole;
    private final Long lastUpdatedByUserId;
    private final String lastUpdatedByName;
    private final String lastUpdatedByRole;
    private final boolean changedByDeveloper;

    public TestCaseResponse(
            Long id,
            Long projectId,
            Long requirementId,
            String requirementTitle,
            String title,
            String preconditions,
            String steps,
            String expectedResult,
            String actualResult,
            TestCaseType caseType,
            RequirementPriority priority,
            TestCaseStatus status,
            ExecutionStatus executionStatus,
            Instant createdAt,
            Instant updatedAt,
            Long createdByUserId,
            String createdByName,
            String createdByRole,
            Long lastUpdatedByUserId,
            String lastUpdatedByName,
            String lastUpdatedByRole,
            boolean changedByDeveloper
    ) {
        this.id = id;
        this.projectId = projectId;
        this.requirementId = requirementId;
        this.requirementTitle = requirementTitle;
        this.title = title;
        this.preconditions = preconditions;
        this.steps = steps;
        this.expectedResult = expectedResult;
        this.actualResult = actualResult;
        this.caseType = caseType;
        this.priority = priority;
        this.status = status;
        this.executionStatus = executionStatus;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdByUserId = createdByUserId;
        this.createdByName = createdByName;
        this.createdByRole = createdByRole;
        this.lastUpdatedByUserId = lastUpdatedByUserId;
        this.lastUpdatedByName = lastUpdatedByName;
        this.lastUpdatedByRole = lastUpdatedByRole;
        this.changedByDeveloper = changedByDeveloper;
    }

    public static TestCaseResponse from(TestCase testCase) {
        Long reqId = testCase.getRequirement() == null ? null : testCase.getRequirement().getId();
        String reqTitle = testCase.getRequirement() == null ? null : testCase.getRequirement().getTitle();
        User created = testCase.getCreatedBy();
        User updated = testCase.getLastUpdatedBy() != null ? testCase.getLastUpdatedBy() : created;
        return new TestCaseResponse(
                testCase.getId(),
                testCase.getProject().getId(),
                reqId,
                reqTitle,
                testCase.getTitle(),
                testCase.getPreconditions(),
                testCase.getSteps(),
                testCase.getExpectedResult(),
                testCase.getActualResult(),
                testCase.getCaseType(),
                testCase.getPriority(),
                testCase.getStatus(),
                testCase.getExecutionStatus() == null ? ExecutionStatus.NOT_RUN : testCase.getExecutionStatus(),
                testCase.getCreatedAt(),
                testCase.getUpdatedAt(),
                created == null ? null : created.getId(),
                personName(created),
                roleLabel(created),
                updated == null ? null : updated.getId(),
                personName(updated),
                roleLabel(updated),
                updated != null && updated.getRole() == UserRole.DEVELOPER
        );
    }

    private static String personName(User user) {
        if (user == null) {
            return null;
        }
        if (user.getFullName() != null && !user.getFullName().isBlank()) {
            return user.getFullName();
        }
        return user.getUsername();
    }

    private static String roleLabel(User user) {
        if (user == null || user.getRole() == null) {
            return null;
        }
        return switch (user.getRole()) {
            case DEVELOPER -> "Developer";
            case ADMIN -> "Admin";
            case QA_TESTER -> "Tester";
        };
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getRequirementId() {
        return requirementId;
    }

    public String getRequirementTitle() {
        return requirementTitle;
    }

    public String getTitle() {
        return title;
    }

    public String getPreconditions() {
        return preconditions;
    }

    public String getSteps() {
        return steps;
    }

    public String getExpectedResult() {
        return expectedResult;
    }

    public String getActualResult() {
        return actualResult;
    }

    public TestCaseType getCaseType() {
        return caseType;
    }

    public RequirementPriority getPriority() {
        return priority;
    }

    public TestCaseStatus getStatus() {
        return status;
    }

    public ExecutionStatus getExecutionStatus() {
        return executionStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getCreatedByUserId() {
        return createdByUserId;
    }

    public String getCreatedByName() {
        return createdByName;
    }

    public String getCreatedByRole() {
        return createdByRole;
    }

    public Long getLastUpdatedByUserId() {
        return lastUpdatedByUserId;
    }

    public String getLastUpdatedByName() {
        return lastUpdatedByName;
    }

    public String getLastUpdatedByRole() {
        return lastUpdatedByRole;
    }

    public boolean isChangedByDeveloper() {
        return changedByDeveloper;
    }
}
