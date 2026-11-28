package com.aitestpro.backend.dto.testrun;

import com.aitestpro.backend.domain.TestRun;
import com.aitestpro.backend.domain.enums.TestRunStatus;
import com.aitestpro.backend.service.report.RunReportTotals;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class TestRunResponse {

    private final Long id;
    private final Long projectId;
    private final String projectName;
    private final String name;
    private final String buildVersion;
    private final TestRunStatus status;
    private final Instant startedAt;
    private final Instant completedAt;
    private final RunReportTotals totals;
    private final List<TestRunResultResponse> results;
    private final RunCoverageSummary coverage;

    public TestRunResponse(
            Long id,
            Long projectId,
            String projectName,
            String name,
            String buildVersion,
            TestRunStatus status,
            Instant startedAt,
            Instant completedAt,
            RunReportTotals totals,
            List<TestRunResultResponse> results,
            RunCoverageSummary coverage
    ) {
        this.id = id;
        this.projectId = projectId;
        this.projectName = projectName;
        this.name = name;
        this.buildVersion = buildVersion;
        this.status = status;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.totals = totals;
        this.results = results;
        this.coverage = coverage;
    }

    public static TestRunResponse summary(TestRun run, RunReportTotals totals) {
        return new TestRunResponse(
                run.getId(),
                run.getProject().getId(),
                run.getProject().getName(),
                run.getName(),
                run.getBuildVersion(),
                run.getStatus(),
                run.getStartedAt(),
                run.getCompletedAt(),
                totals,
                List.of(),
                null
        );
    }

    public static TestRunResponse detailed(
            TestRun run,
            RunReportTotals totals,
            List<TestRunResultResponse> results,
            RunCoverageSummary coverage
    ) {
        return new TestRunResponse(
                run.getId(),
                run.getProject().getId(),
                run.getProject().getName(),
                run.getName(),
                run.getBuildVersion(),
                run.getStatus(),
                run.getStartedAt(),
                run.getCompletedAt(),
                totals,
                results == null ? new ArrayList<>() : results,
                coverage
        );
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public String getProjectName() {
        return projectName;
    }

    public String getName() {
        return name;
    }

    public String getBuildVersion() {
        return buildVersion;
    }

    public TestRunStatus getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public RunReportTotals getTotals() {
        return totals;
    }

    public List<TestRunResultResponse> getResults() {
        return results;
    }

    public RunCoverageSummary getCoverage() {
        return coverage;
    }

    /** Cases that already have Pass/Fail/Blocked recorded. */
    public int getRecordedCount() {
        if (totals == null) {
            return 0;
        }
        return totals.pass() + totals.fail() + totals.blocked() + totals.skipped();
    }

    public int getTotalCases() {
        return totals == null ? 0 : totals.total();
    }
}
