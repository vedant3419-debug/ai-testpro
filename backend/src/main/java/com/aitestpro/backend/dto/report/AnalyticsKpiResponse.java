package com.aitestpro.backend.dto.report;

public class AnalyticsKpiResponse {

    private final long totalProjects;
    private final long totalTestCases;
    private final long testCasesExecuted;
    private final long passed;
    private final long failed;
    private final long blocked;
    private final long notRun;
    private final long openBugs;
    private final long criticalBugs;
    private final long resolvedBugs;
    private final long activeTesters;
    private final boolean empty;
    private final String emptyMessage;

    public AnalyticsKpiResponse(
            long totalProjects,
            long totalTestCases,
            long testCasesExecuted,
            long passed,
            long failed,
            long blocked,
            long openBugs,
            long criticalBugs,
            long resolvedBugs,
            long activeTesters
    ) {
        this(totalProjects, totalTestCases, testCasesExecuted, passed, failed, blocked,
                Math.max(0, totalTestCases - passed - failed - blocked),
                openBugs, criticalBugs, resolvedBugs, activeTesters);
    }

    public AnalyticsKpiResponse(
            long totalProjects,
            long totalTestCases,
            long testCasesExecuted,
            long passed,
            long failed,
            long blocked,
            long notRun,
            long openBugs,
            long criticalBugs,
            long resolvedBugs,
            long activeTesters
    ) {
        this.totalProjects = totalProjects;
        this.totalTestCases = totalTestCases;
        this.testCasesExecuted = testCasesExecuted;
        this.passed = passed;
        this.failed = failed;
        this.blocked = blocked;
        this.notRun = notRun;
        this.openBugs = openBugs;
        this.criticalBugs = criticalBugs;
        this.resolvedBugs = resolvedBugs;
        this.activeTesters = activeTesters;
        this.empty = totalProjects == 0 && totalTestCases == 0 && openBugs == 0;
        this.emptyMessage = this.empty
                ? "No analytics data yet. Create projects, test cases, and bugs to populate these KPIs."
                : null;
    }

    public long getTotalProjects() {
        return totalProjects;
    }

    public long getTotalTestCases() {
        return totalTestCases;
    }

    public long getTestCasesExecuted() {
        return testCasesExecuted;
    }

    public long getPassed() {
        return passed;
    }

    public long getFailed() {
        return failed;
    }

    public long getBlocked() {
        return blocked;
    }

    public long getNotRun() {
        return notRun;
    }

    public long getOpenBugs() {
        return openBugs;
    }

    public long getCriticalBugs() {
        return criticalBugs;
    }

    public long getResolvedBugs() {
        return resolvedBugs;
    }

    public long getActiveTesters() {
        return activeTesters;
    }

    public boolean isEmpty() {
        return empty;
    }

    public String getEmptyMessage() {
        return emptyMessage;
    }
}
