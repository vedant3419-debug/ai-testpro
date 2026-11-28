package com.aitestpro.backend.dto.report;

import java.util.List;
import java.util.Map;

public class ReportSearchResponse {

    private final List<Map<String, Object>> results;
    private final long total;
    private final int page;
    private final int pageSize;

    public ReportSearchResponse(List<Map<String, Object>> results, long total, int page, int pageSize) {
        this.results = results == null ? List.of() : results;
        this.total = total;
        this.page = page;
        this.pageSize = pageSize;
    }

    public List<Map<String, Object>> getResults() {
        return results;
    }

    public long getTotal() {
        return total;
    }

    public int getPage() {
        return page;
    }

    public int getPageSize() {
        return pageSize;
    }
}
