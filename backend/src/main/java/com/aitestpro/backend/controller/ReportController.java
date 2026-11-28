package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.report.AnalyticsKpiResponse;
import com.aitestpro.backend.dto.report.ExportHistoryResponse;
import com.aitestpro.backend.dto.report.OverviewResponse;
import com.aitestpro.backend.dto.report.ReportDataResponse;
import com.aitestpro.backend.dto.report.ReportDefinitionResponse;
import com.aitestpro.backend.dto.report.ReportSearchResponse;
import com.aitestpro.backend.dto.report.SavedFilterRequest;
import com.aitestpro.backend.dto.report.SavedFilterResponse;
import com.aitestpro.backend.service.AnalyticsService;
import com.aitestpro.backend.service.report.ReportExportService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final AnalyticsService analyticsService;

    public ReportController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/catalog")
    public List<ReportDefinitionResponse> catalog() {
        return analyticsService.catalog();
    }

    @GetMapping("/kpis")
    public AnalyticsKpiResponse kpis(@RequestParam(required = false) Long projectId) {
        return analyticsService.kpis(projectId);
    }

    @GetMapping("/overview")
    public OverviewResponse overview(
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return analyticsService.overview(projectId, from, to);
    }

    @GetMapping("/search")
    public ReportSearchResponse search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int pageSize
    ) {
        return analyticsService.search(q, type, projectId, page, pageSize);
    }

    @GetMapping("/filters")
    public List<SavedFilterResponse> listFilters(@RequestParam(required = false) String reportKey) {
        return analyticsService.listFilters(reportKey);
    }

    @PostMapping("/filters")
    public SavedFilterResponse saveFilter(@Valid @RequestBody SavedFilterRequest request) {
        return analyticsService.saveFilter(request);
    }

    @DeleteMapping("/filters/{id}")
    public ResponseEntity<Void> deleteFilter(@PathVariable Long id) {
        analyticsService.deleteFilter(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/export-history")
    public List<ExportHistoryResponse> exportHistory() {
        return analyticsService.exportHistory();
    }

    @GetMapping("/data/{reportKey}")
    public ReportDataResponse report(
            @PathVariable String reportKey,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long testerId,
            @RequestParam(required = false) Long developerId,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int pageSize
    ) {
        return analyticsService.report(
                reportKey, projectId, from, to, testerId, developerId,
                priority, severity, status, search, sort, direction, page, pageSize
        );
    }

    @GetMapping("/data/{reportKey}/export")
    public ResponseEntity<byte[]> export(
            @PathVariable String reportKey,
            @RequestParam(defaultValue = "CSV") String format,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long testerId,
            @RequestParam(required = false) Long developerId,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search
    ) {
        ReportExportService.ExportFile file = analyticsService.export(
                reportKey, format, projectId, from, to, testerId, developerId,
                priority, severity, status, search
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.fileName() + "\"")
                .contentType(MediaType.parseMediaType(file.contentType()))
                .body(file.bytes());
    }
}
