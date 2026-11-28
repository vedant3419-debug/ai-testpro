package com.aitestpro.backend.service.report;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Static catalog of Reports & Analytics cards. {@code aggregated} means real MySQL aggregation is wired.
 */
public enum ReportCatalog {

    // A. Test Case Reports
    TC_STATUS_DISTRIBUTION("tc-status-distribution", "Test Case Status",
            "A", "Test Case Reports",
            "How many test cases are Passed, Failed, Skipped, or still Not Run.", true),
    TC_EXECUTION_RESULTS("tc-execution-results", "Test Execution Results",
            "A", "Test Case Reports",
            "Shows how many test cases have been executed and their results.", true),
    TC_PASS_FAIL_BY_PROJECT("tc-pass-fail-by-project", "Pass vs Fail",
            "A", "Test Case Reports",
            "Passed and failed case counts grouped by project.", true),
    TC_BY_PRIORITY("tc-by-priority", "Test Cases by Priority",
            "A", "Test Case Reports",
            "Distribution of test cases by priority (LOW–CRITICAL).", true),
    TC_NOT_RUN("tc-not-run", "Unexecuted Test Cases",
            "A", "Test Case Reports",
            "Test cases that have not been run yet — your pending backlog.", true),

    // B. Bug Reports
    BUG_BY_STATUS("bug-by-status", "Bugs by Status",
            "B", "Bug Reports",
            "How many bugs are Open, In Progress, Ready for Retest, Resolved, or Closed.", true),
    BUG_BY_SEVERITY("bug-by-severity", "Bugs by Severity",
            "B", "Bug Reports",
            "How serious the bugs are (Low to Critical).", true),
    BUG_BY_PRIORITY("bug-by-priority", "Bugs by Priority",
            "B", "Bug Reports",
            "Which bugs should be fixed first.", true),
    BUG_OPEN_AGING("bug-open-aging", "Bug Aging",
            "B", "Bug Reports",
            "Shows how long bugs have remained unresolved.", true),
    BUG_CRITICAL_OPEN("bug-critical-open", "Critical Open Bugs",
            "B", "Bug Reports",
            "Open or in-progress bugs with CRITICAL severity.", true),
    BUG_RESOLVED_VS_OPEN("bug-resolved-vs-open", "Open vs Resolved Bugs",
            "B", "Bug Reports",
            "Compares open bugs with ones already fixed or closed.", true),
    BUG_BY_REPORTER("bug-by-reporter", "Bugs Reported by Tester",
            "B", "Bug Reports",
            "How many bugs each tester reported.", true),
    BUG_BY_DEVELOPER("bug-by-developer", "Bugs Assigned to Developer",
            "B", "Bug Reports",
            "How many bugs are assigned to each developer.", true),

    // C. Team Performance
    TESTER_WORKLOAD("tester-workload", "Tester Workload",
            "C", "Team Performance",
            "Shows test cases assigned to each tester and bugs they reported.", true),
    DEVELOPER_ASSIGNMENT_LOAD("developer-assignment-load", "Developer Workload",
            "C", "Team Performance",
            "Bugs assigned to each developer by status.", true),
    TESTER_BUG_ACTIVITY("tester-bug-activity", "Bugs Reported by Tester",
            "C", "Team Performance",
            "Bug reports created by each tester over time.", true),
    ACTIVE_CONTRIBUTORS("active-contributors", "Active Contributors",
            "C", "Team Performance",
            "Users who created cases, reported bugs, or hold assignments.", true),
    BUGS_READY_FOR_RETEST("bugs-ready-for-retest", "Bugs Ready for Retest",
            "C", "Team Performance",
            "Defects waiting on tester retest.", true),

    // D. Agile & Project Reports
    PROJECT_OVERVIEW("project-overview", "Project Progress",
            "D", "Agile & Project Reports",
            "Per-project totals for cases, executions, and bugs.", true),
    PROJECT_BUG_DENSITY("project-bug-density", "Project Bug Density",
            "D", "Agile & Project Reports",
            "Bugs per test case by project.", true),
    PROJECT_TEST_COVERAGE("project-test-coverage", "Sprint Progress",
            "D", "Agile & Project Reports",
            "Share of executed vs total cases per project (sprint-style progress).", true),
    RECENT_TEST_ACTIVITY("recent-test-activity", "Team Activity",
            "D", "Agile & Project Reports",
            "Recently updated test cases and bug tickets.", true),
    PROJECT_HEALTH("project-health", "Sprint Burndown",
            "D", "Agile & Project Reports",
            "Project health from pass rate and open critical bugs — a simple burndown-style view.", true),

    // E. Management Reports
    EXECUTIVE_KPI("executive-kpi", "Executive KPI Summary",
            "E", "Management Reports",
            "Top-level quality KPIs across accessible projects.", true),
    CROSS_PROJECT_DEFECTS("cross-project-defects", "Cross-Project Defect Trends",
            "E", "Management Reports",
            "Open and critical bugs by project for leadership view.", true),
    QUALITY_GATE("quality-gate", "Quality Gate Status",
            "E", "Management Reports",
            "Pass-rate and open-critical thresholds per project.", true),
    RESOURCE_UTILIZATION("resource-utilization", "Resource Utilization",
            "E", "Management Reports",
            "Active testers and developers with assignment counts.", true),
    EXPORT_AUDIT("export-audit", "Report Export History",
            "E", "Management Reports",
            "Your recent report exports (CSV / Excel / PDF).", true);

    private final String key;
    private final String name;
    private final String categoryCode;
    private final String categoryName;
    private final String description;
    private final boolean aggregated;

    ReportCatalog(
            String key,
            String name,
            String categoryCode,
            String categoryName,
            String description,
            boolean aggregated
    ) {
        this.key = key;
        this.name = name;
        this.categoryCode = categoryCode;
        this.categoryName = categoryName;
        this.description = description;
        this.aggregated = aggregated;
    }

    public String getKey() {
        return key;
    }

    public String getName() {
        return name;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getDescription() {
        return description;
    }

    public boolean isAggregated() {
        return aggregated;
    }

    public static Optional<ReportCatalog> findByKey(String key) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values()).filter(r -> r.key.equalsIgnoreCase(key.trim())).findFirst();
    }

    public static List<ReportCatalog> all() {
        return Arrays.asList(values());
    }
}
