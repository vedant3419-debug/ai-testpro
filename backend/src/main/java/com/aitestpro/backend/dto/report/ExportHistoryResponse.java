package com.aitestpro.backend.dto.report;

import com.aitestpro.backend.domain.ReportExportHistory;

import java.time.Instant;

public class ExportHistoryResponse {

    private final Long id;
    private final String reportKey;
    private final String exportFormat;
    private final String filterJson;
    private final int rowCount;
    private final String fileName;
    private final Instant createdAt;

    public ExportHistoryResponse(ReportExportHistory history) {
        this.id = history.getId();
        this.reportKey = history.getReportKey();
        this.exportFormat = history.getExportFormat();
        this.filterJson = history.getFilterJson();
        this.rowCount = history.getRowCount();
        this.fileName = history.getFileName();
        this.createdAt = history.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getReportKey() {
        return reportKey;
    }

    public String getExportFormat() {
        return exportFormat;
    }

    public String getFilterJson() {
        return filterJson;
    }

    public int getRowCount() {
        return rowCount;
    }

    public String getFileName() {
        return fileName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
