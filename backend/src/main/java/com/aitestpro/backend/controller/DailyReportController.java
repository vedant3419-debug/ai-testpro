package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.AddFailedByBugRequest;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.AddPassedRequest;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.AddSkippedRequest;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.AnalyticsResponse;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.BugLookupResponse;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.CompareResponse;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.HistoryItem;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.ProjectExecutionResponse;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.ProjectExecutionRow;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.ReportResponse;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.ShareRequest;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.ShareResult;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.UpsertRequest;
import com.aitestpro.backend.service.DailyReportService;
import com.aitestpro.backend.service.DailyReportService.AttachmentFile;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/daily-reports")
public class DailyReportController {

    private final DailyReportService dailyReportService;

    public DailyReportController(DailyReportService dailyReportService) {
        this.dailyReportService = dailyReportService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResponse createDraft(@Valid @RequestBody UpsertRequest request) {
        return dailyReportService.createDraft(request);
    }

    @PutMapping("/{id}")
    public ReportResponse updateDraft(@PathVariable long id, @Valid @RequestBody UpsertRequest request) {
        return dailyReportService.updateDraft(id, request);
    }

    @PostMapping("/{id}/submit")
    public ReportResponse submit(@PathVariable long id) {
        return dailyReportService.submit(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        dailyReportService.delete(id);
    }

    @GetMapping("/project-execution")
    public ProjectExecutionResponse projectExecution(
            @RequestParam long projectId,
            @RequestParam LocalDate date,
            @RequestParam(defaultValue = "DAILY") String mode
    ) {
        return dailyReportService.projectExecution(projectId, date, mode);
    }

    @PostMapping("/{id}/import-project")
    public ReportResponse importProject(
            @PathVariable long id,
            @RequestParam(defaultValue = "OVERALL") String mode,
            @RequestParam(defaultValue = "false") boolean reset
    ) {
        return dailyReportService.importProjectExecution(id, mode, reset);
    }

    @PostMapping("/{id}/ensure-lines")
    public ReportResponse ensureLines(
            @PathVariable long id,
            @RequestParam(defaultValue = "OVERALL") String mode
    ) {
        return dailyReportService.ensureProjectLines(id, mode);
    }

    @PostMapping("/{id}/fetch-status")
    public ReportResponse fetchByStatus(
            @PathVariable long id,
            @RequestParam String statuses,
            @RequestParam(defaultValue = "OVERALL") String mode,
            @RequestParam(defaultValue = "true") boolean replace
    ) {
        return dailyReportService.fetchByStatuses(id, List.of(statuses), mode, replace);
    }

    @GetMapping("/lookup/test-case")
    public ProjectExecutionRow lookupTestCase(
            @RequestParam long projectId,
            @RequestParam String testCaseRef,
            @RequestParam(required = false) String preferredStatus
    ) {
        return dailyReportService.lookupTestCaseForReport(projectId, testCaseRef, preferredStatus);
    }

    @GetMapping("/{id}")
    public ReportResponse get(@PathVariable long id) {
        return dailyReportService.get(id);
    }

    @GetMapping
    public List<HistoryItem> history(
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Long testerId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) String q
    ) {
        return dailyReportService.history(projectId, testerId, status, from, to, q);
    }

    @PostMapping("/{id}/duplicate")
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResponse duplicate(@PathVariable long id) {
        return dailyReportService.duplicateAsDraft(id);
    }

    @GetMapping("/lookup/bug")
    public BugLookupResponse lookupByBug(
            @RequestParam String bugPublicId,
            @RequestParam(required = false) Long projectId
    ) {
        return dailyReportService.lookupByBug(bugPublicId, projectId);
    }

    @PostMapping("/{id}/failed-by-bug")
    public ReportResponse addFailedByBug(
            @PathVariable long id,
            @Valid @RequestBody AddFailedByBugRequest request
    ) {
        return dailyReportService.addFailedByBug(id, request);
    }

    @PostMapping("/{id}/passed")
    public ReportResponse addPassed(@PathVariable long id, @Valid @RequestBody AddPassedRequest request) {
        return dailyReportService.addPassed(id, request);
    }

    @PostMapping("/{id}/skipped")
    public ReportResponse addSkipped(@PathVariable long id, @Valid @RequestBody AddSkippedRequest request) {
        return dailyReportService.addSkipped(id, request);
    }

    @DeleteMapping("/{id}/lines/{lineId}")
    public ReportResponse removeLine(@PathVariable long id, @PathVariable long lineId) {
        return dailyReportService.removeLine(id, lineId);
    }

    @PostMapping("/{id}/lines/remove")
    public ReportResponse removeLines(@PathVariable long id, @RequestBody List<Long> lineIds) {
        return dailyReportService.removeLines(id, lineIds);
    }

    @PostMapping(value = "/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResponse uploadAttachment(@PathVariable long id, @RequestPart("file") MultipartFile file) {
        return dailyReportService.uploadAttachment(id, file);
    }

    @GetMapping("/{id}/attachments/{attachmentId}/download")
    public ResponseEntity<byte[]> downloadAttachment(
            @PathVariable long id,
            @PathVariable long attachmentId
    ) {
        AttachmentFile file = dailyReportService.getAttachmentFile(id, attachmentId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.fileName() + "\"")
                .contentType(MediaType.parseMediaType(file.contentType()))
                .body(file.bytes());
    }

    @DeleteMapping("/{id}/attachments/{attachmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAttachment(@PathVariable long id, @PathVariable long attachmentId) {
        dailyReportService.deleteAttachment(id, attachmentId);
    }

    @GetMapping("/compare")
    public CompareResponse compare(
            @RequestParam long projectId,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to
    ) {
        return dailyReportService.compare(projectId, from, to);
    }

    @GetMapping(value = "/compare/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> comparePdf(
            @RequestParam long projectId,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to
    ) {
        byte[] pdf = dailyReportService.exportComparePdf(projectId, from, to);
        String filename = "report-compare-" + from + "-vs-" + to + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/analytics")
    public AnalyticsResponse analytics(
            @RequestParam long projectId,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to
    ) {
        return dailyReportService.analytics(projectId, from, to);
    }

    @PostMapping("/{id}/share")
    public ShareResult share(@PathVariable long id, @Valid @RequestBody ShareRequest request) {
        return dailyReportService.share(id, request);
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@PathVariable long id) {
        byte[] pdf = dailyReportService.exportPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"daily-report-" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
