package com.aitestpro.backend.dto.report;

import com.aitestpro.backend.domain.SavedReportFilter;

import java.time.Instant;

public class SavedFilterResponse {

    private final Long id;
    private final String name;
    private final String reportKey;
    private final String filterJson;
    private final Instant createdAt;
    private final Instant updatedAt;

    public SavedFilterResponse(SavedReportFilter filter) {
        this.id = filter.getId();
        this.name = filter.getName();
        this.reportKey = filter.getReportKey();
        this.filterJson = filter.getFilterJson();
        this.createdAt = filter.getCreatedAt();
        this.updatedAt = filter.getUpdatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getReportKey() {
        return reportKey;
    }

    public String getFilterJson() {
        return filterJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
