package com.aitestpro.backend.domain;

import com.aitestpro.backend.domain.enums.SmokeCaseStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "smoke_test_run_cases")
public class SmokeTestRunCase extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "run_id", nullable = false)
    private SmokeTestRun run;

    @Column(name = "test_id", nullable = false, length = 40)
    private String testId;

    @Column(nullable = false, length = 300)
    private String scenario;

    @Column(name = "expected_result", nullable = false, length = 500)
    private String expectedResult;

    @Column(name = "actual_result", length = 2000)
    private String actualResult;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SmokeCaseStatus status;

    @Column(name = "duration_ms", nullable = false)
    private long durationMs;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "error_message", length = 2000)
    private String errorMessage;

    protected SmokeTestRunCase() {
    }

    public SmokeTestRunCase(
            String testId,
            String scenario,
            String expectedResult,
            String actualResult,
            SmokeCaseStatus status,
            long durationMs,
            int sortOrder,
            String errorMessage
    ) {
        this.testId = testId;
        this.scenario = scenario;
        this.expectedResult = expectedResult;
        this.actualResult = actualResult;
        this.status = status;
        this.durationMs = durationMs;
        this.sortOrder = sortOrder;
        this.errorMessage = errorMessage;
    }

    public void setRun(SmokeTestRun run) {
        this.run = run;
    }

    public SmokeTestRun getRun() {
        return run;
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

    public SmokeCaseStatus getStatus() {
        return status;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
