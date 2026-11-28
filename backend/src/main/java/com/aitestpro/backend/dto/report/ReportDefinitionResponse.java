package com.aitestpro.backend.dto.report;

import com.aitestpro.backend.service.report.ReportCatalog;

public class ReportDefinitionResponse {

    private final String key;
    private final String name;
    private final String categoryCode;
    private final String categoryName;
    private final String description;
    private final boolean aggregated;

    public ReportDefinitionResponse(ReportCatalog catalog) {
        this.key = catalog.getKey();
        this.name = catalog.getName();
        this.categoryCode = catalog.getCategoryCode();
        this.categoryName = catalog.getCategoryName();
        this.description = catalog.getDescription();
        this.aggregated = catalog.isAggregated();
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
}
