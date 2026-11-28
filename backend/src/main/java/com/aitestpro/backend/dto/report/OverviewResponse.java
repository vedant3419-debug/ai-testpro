package com.aitestpro.backend.dto.report;

import java.util.List;

/**
 * Jira-style Reports Overview: six KPIs plus three chart series from MySQL.
 */
public class OverviewResponse {

    private final AnalyticsKpiResponse kpis;
    private final List<ChartSliceResponse> executionStatus;
    private final List<ChartSliceResponse> bugStatus;
    private final List<ChartSliceResponse> executionTrend;
    private final String executionStatusDescription;
    private final String bugStatusDescription;
    private final String executionTrendDescription;
    private final boolean empty;
    private final String emptyMessage;

    public OverviewResponse(
            AnalyticsKpiResponse kpis,
            List<ChartSliceResponse> executionStatus,
            List<ChartSliceResponse> bugStatus,
            List<ChartSliceResponse> executionTrend,
            String executionStatusDescription,
            String bugStatusDescription,
            String executionTrendDescription
    ) {
        this.kpis = kpis;
        this.executionStatus = executionStatus == null ? List.of() : List.copyOf(executionStatus);
        this.bugStatus = bugStatus == null ? List.of() : List.copyOf(bugStatus);
        this.executionTrend = executionTrend == null ? List.of() : List.copyOf(executionTrend);
        this.executionStatusDescription = executionStatusDescription;
        this.bugStatusDescription = bugStatusDescription;
        this.executionTrendDescription = executionTrendDescription;
        this.empty = kpis != null && kpis.isEmpty();
        this.emptyMessage = this.empty
                ? "No testing data yet. Create projects, test cases, and bugs to see your overview."
                : null;
    }

    public AnalyticsKpiResponse getKpis() {
        return kpis;
    }

    public List<ChartSliceResponse> getExecutionStatus() {
        return executionStatus;
    }

    public List<ChartSliceResponse> getBugStatus() {
        return bugStatus;
    }

    public List<ChartSliceResponse> getExecutionTrend() {
        return executionTrend;
    }

    public String getExecutionStatusDescription() {
        return executionStatusDescription;
    }

    public String getBugStatusDescription() {
        return bugStatusDescription;
    }

    public String getExecutionTrendDescription() {
        return executionTrendDescription;
    }

    public boolean isEmpty() {
        return empty;
    }

    public String getEmptyMessage() {
        return emptyMessage;
    }
}
