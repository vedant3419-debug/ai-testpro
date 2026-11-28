package com.aitestpro.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "report_export_history")
public class ReportExportHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "report_key", nullable = false, length = 80)
    private String reportKey;

    @Column(name = "export_format", nullable = false, length = 10)
    private String exportFormat;

    @Column(name = "filter_json", columnDefinition = "TEXT")
    private String filterJson;

    @Column(name = "row_count", nullable = false)
    private int rowCount;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ReportExportHistory() {
    }

    public ReportExportHistory(
            User user,
            String reportKey,
            String exportFormat,
            String filterJson,
            int rowCount,
            String fileName
    ) {
        this.user = user;
        this.reportKey = reportKey;
        this.exportFormat = exportFormat;
        this.filterJson = filterJson;
        this.rowCount = rowCount;
        this.fileName = fileName;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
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
