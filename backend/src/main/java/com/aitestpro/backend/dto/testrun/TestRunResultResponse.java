package com.aitestpro.backend.dto.testrun;

import com.aitestpro.backend.domain.Bug;
import com.aitestpro.backend.domain.TestRunResult;
import com.aitestpro.backend.domain.enums.ResultStatus;

import java.time.Instant;

public class TestRunResultResponse {

    private final Long id;
    private final Long testCaseId;
    private final String caseTitle;
    private final String steps;
    private final String expectedResult;
    private final int sortOrder;
    private final ResultStatus status;
    private final String actualResult;
    private final Instant executedAt;
    private final boolean hasBug;
    private final Long bugId;
    private final String bugPublicId;

    public TestRunResultResponse(
            Long id,
            Long testCaseId,
            String caseTitle,
            String steps,
            String expectedResult,
            int sortOrder,
            ResultStatus status,
            String actualResult,
            Instant executedAt,
            boolean hasBug,
            Long bugId,
            String bugPublicId
    ) {
        this.id = id;
        this.testCaseId = testCaseId;
        this.caseTitle = caseTitle;
        this.steps = steps;
        this.expectedResult = expectedResult;
        this.sortOrder = sortOrder;
        this.status = status;
        this.actualResult = actualResult;
        this.executedAt = executedAt;
        this.hasBug = hasBug;
        this.bugId = bugId;
        this.bugPublicId = bugPublicId;
    }

    public static TestRunResultResponse from(TestRunResult result, Bug bug) {
        boolean linked = bug != null;
        return new TestRunResultResponse(
                result.getId(),
                result.getTestCase().getId(),
                result.getTestCase().getTitle(),
                result.getTestCase().getSteps(),
                result.getTestCase().getExpectedResult(),
                result.getSortOrder(),
                result.getStatus(),
                result.getActualResult(),
                result.getExecutedAt(),
                linked,
                linked ? bug.getId() : null,
                linked ? bug.getPublicId() : null
        );
    }

    public Long getId() {
        return id;
    }

    public Long getTestCaseId() {
        return testCaseId;
    }

    public String getCaseTitle() {
        return caseTitle;
    }

    public String getSteps() {
        return steps;
    }

    public String getExpectedResult() {
        return expectedResult;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public ResultStatus getStatus() {
        return status;
    }

    public String getActualResult() {
        return actualResult;
    }

    public Instant getExecutedAt() {
        return executedAt;
    }

    public boolean isHasBug() {
        return hasBug;
    }

    public Long getBugId() {
        return bugId;
    }

    public String getBugPublicId() {
        return bugPublicId;
    }
}
