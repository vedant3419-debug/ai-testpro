package com.aitestpro.backend.dto.report;

import java.util.List;
import java.util.Map;

public class ReportDataResponse {

    private final String reportKey;
    private final String reportName;
    private final String description;
    private final boolean aggregated;
    private final boolean empty;
    private final String emptyMessage;
    private final List<ChartSliceResponse> chart;
    private final List<String> columns;
    private final List<Map<String, Object>> rows;
    private final long totalRows;
    private final int page;
    private final int pageSize;

    public ReportDataResponse(
            String reportKey,
            String reportName,
            String description,
            boolean aggregated,
            List<ChartSliceResponse> chart,
            List<String> columns,
            List<Map<String, Object>> rows,
            long totalRows,
            int page,
            int pageSize
    ) {
        this.reportKey = reportKey;
        this.reportName = reportName;
        this.description = description;
        this.aggregated = aggregated;
        this.chart = chart == null ? List.of() : chart;
        this.columns = columns == null ? List.of() : columns;
        this.rows = rows == null ? List.of() : rows;
        this.totalRows = totalRows;
        this.page = page;
        this.pageSize = pageSize;
        this.empty = totalRows == 0 && this.chart.stream().allMatch(s -> s.getValue() == 0);
        this.emptyMessage = this.empty
                ? (aggregated
                ? "No matching data for the current filters. Counts show as zero."
                : "This report shell is available; aggregation is not fully wired yet. Showing empty/zero state.")
                : null;
    }

    public String getReportKey() {
        return reportKey;
    }

    public String getReportName() {
        return reportName;
    }

    public String getDescription() {
        return description;
    }

    public boolean isAggregated() {
        return aggregated;
    }

    public boolean isEmpty() {
        return empty;
    }

    public String getEmptyMessage() {
        return emptyMessage;
    }

    public List<ChartSliceResponse> getChart() {
        return chart;
    }

    public List<String> getColumns() {
        return columns;
    }

    public List<Map<String, Object>> getRows() {
        return rows;
    }

    public long getTotalRows() {
        return totalRows;
    }

    public int getPage() {
        return page;
    }

    public int getPageSize() {
        return pageSize;
    }
}
