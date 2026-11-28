package com.aitestpro.backend.domain;

import com.aitestpro.backend.domain.enums.ResultStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "test_run_results")
public class TestRunResult extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_run_id", nullable = false)
    private TestRun testRun;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_case_id", nullable = false)
    private TestCase testCase;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResultStatus status = ResultStatus.NOT_RUN;

    @Column(name = "actual_result", columnDefinition = "TEXT")
    private String actualResult;

    @Column(name = "executed_at")
    private Instant executedAt;

    protected TestRunResult() {
    }

    public TestRunResult(TestRun testRun, TestCase testCase, int sortOrder) {
        this.testRun = testRun;
        this.testCase = testCase;
        this.sortOrder = sortOrder;
        this.status = ResultStatus.NOT_RUN;
    }

    public TestRun getTestRun() {
        return testRun;
    }

    public TestCase getTestCase() {
        return testCase;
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

    public void recordOutcome(ResultStatus newStatus, String actual) {
        this.status = newStatus == null ? ResultStatus.NOT_RUN : newStatus;
        this.actualResult = actual;
        this.executedAt = newStatus == ResultStatus.NOT_RUN ? null : Instant.now();
    }
}
