package com.aitestpro.backend.dto.dailyreport;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class DailyReportDtos {

    private DailyReportDtos() {
    }

    public static class UpsertRequest {
        @NotNull
        private Long projectId;
        @NotBlank
        @Size(max = 250)
        private String title;
        @NotNull
        private LocalDate reportDate;
        private Long qaLeadUserId;
        @NotBlank
        private String environment;
        private String customEnvironment;
        private String buildVersion;
        private String testingSummary;
        private String testerComments;

        public Long getProjectId() { return projectId; }
        public void setProjectId(Long projectId) { this.projectId = projectId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public LocalDate getReportDate() { return reportDate; }
        public void setReportDate(LocalDate reportDate) { this.reportDate = reportDate; }
        public Long getQaLeadUserId() { return qaLeadUserId; }
        public void setQaLeadUserId(Long qaLeadUserId) { this.qaLeadUserId = qaLeadUserId; }
        public String getEnvironment() { return environment; }
        public void setEnvironment(String environment) { this.environment = environment; }
        public String getCustomEnvironment() { return customEnvironment; }
        public void setCustomEnvironment(String customEnvironment) { this.customEnvironment = customEnvironment; }
        public String getBuildVersion() { return buildVersion; }
        public void setBuildVersion(String buildVersion) { this.buildVersion = buildVersion; }
        public String getTestingSummary() { return testingSummary; }
        public void setTestingSummary(String testingSummary) { this.testingSummary = testingSummary; }
        public String getTesterComments() { return testerComments; }
        public void setTesterComments(String testerComments) { this.testerComments = testerComments; }
    }

    public static class AddPassedRequest {
        @NotNull
        private Long testCaseId;
        public Long getTestCaseId() { return testCaseId; }
        public void setTestCaseId(Long testCaseId) { this.testCaseId = testCaseId; }
    }

    public static class AddFailedByBugRequest {
        @NotBlank
        private String bugPublicId;
        private Long linkTestCaseId;
        public String getBugPublicId() { return bugPublicId; }
        public void setBugPublicId(String bugPublicId) { this.bugPublicId = bugPublicId; }
        public Long getLinkTestCaseId() { return linkTestCaseId; }
        public void setLinkTestCaseId(Long linkTestCaseId) { this.linkTestCaseId = linkTestCaseId; }
    }

    public static class AddSkippedRequest {
        @NotNull
        private Long testCaseId;
        @NotBlank
        private String resultStatus;
        private String reason;
        public Long getTestCaseId() { return testCaseId; }
        public void setTestCaseId(Long testCaseId) { this.testCaseId = testCaseId; }
        public String getResultStatus() { return resultStatus; }
        public void setResultStatus(String resultStatus) { this.resultStatus = resultStatus; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class ShareRequest {
        @NotBlank
        private String clientName;
        @NotBlank
        private String clientEmail;
        @NotBlank
        private String subject;
        private String message;
        public String getClientName() { return clientName; }
        public void setClientName(String clientName) { this.clientName = clientName; }
        public String getClientEmail() { return clientEmail; }
        public void setClientEmail(String clientEmail) { this.clientEmail = clientEmail; }
        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public record AttachmentResponse(
            long id,
            String fileName,
            String contentType,
            long fileSize,
            String uploadedByName,
            Instant uploadedAt
    ) {
    }

    public record LineResponse(
            long id,
            String resultStatus,
            Long testCaseId,
            Long bugId,
            String bugPublicId,
            String tcCode,
            String title,
            String description,
            String steps,
            String expected,
            String actual,
            String severity,
            String priority,
            String bugStatus,
            String assignedDev,
            String reportedBy,
            String executedBy,
            LocalDate executionDate,
            String skipReason
    ) {
    }

    public record SummaryCounts(
            int total,
            int passed,
            int failed,
            int skipped,
            int blocked,
            int notExecuted,
            BigDecimal passRate,
            BigDecimal failRate
    ) {
    }

    public record ReportResponse(
            long id,
            String publicId,
            long projectId,
            String projectName,
            String title,
            LocalDate reportDate,
            String dayName,
            Instant submittedAt,
            Instant createdAt,
            long testerUserId,
            String testerName,
            Long qaLeadUserId,
            String qaLeadName,
            String environment,
            String customEnvironment,
            String buildVersion,
            String testingSummary,
            String testerComments,
            String status,
            SummaryCounts summary,
            List<LineResponse> testCases,
            List<AttachmentResponse> attachments
    ) {
    }

    public record HistoryItem(
            long id,
            String publicId,
            String projectName,
            LocalDate reportDate,
            String testerName,
            String status,
            SummaryCounts summary
    ) {
    }

    public record BugLookupResponse(
            String bugPublicId,
            Long bugId,
            Long testCaseId,
            String tcCode,
            String title,
            String description,
            String expected,
            String actual,
            String severity,
            String priority,
            String assignedDev,
            String reportedBy,
            String bugStatus,
            LocalDate executionDate,
            String screenshotPath,
            boolean hasLinkedTestCase,
            String message
    ) {
    }

    public record CompareCaseDetail(
            String tcCode,
            String title,
            String previousStatus,
            String currentStatus
    ) {
    }

    /**
     * One plain-English explanation row for the Compare Reports UI.
     * {@code tone}: POSITIVE | NEGATIVE | NEUTRAL | CAUTION
     */
    public record CompareExplanationItem(
            String key,
            String text,
            String tone,
            List<CompareCaseDetail> details
    ) {
        public CompareExplanationItem {
            details = details == null ? List.of() : List.copyOf(details);
        }
    }

    public record CompareResponse(
            LocalDate leftDate,
            LocalDate rightDate,
            String leftReportPublicId,
            String leftReportTitle,
            String leftReportStatus,
            String rightReportPublicId,
            String rightReportTitle,
            String rightReportStatus,
            SummaryCounts left,
            SummaryCounts right,
            Map<String, Integer> deltas,
            List<String> explanations,
            List<CompareExplanationItem> explanationItems,
            String conclusion,
            List<String> newlyPassing,
            List<String> newlyFailing,
            List<String> stillFailing,
            List<String> newlyAdded,
            List<String> skippedOrBlocked
    ) {
    }

    public record AnalyticsResponse(
            SummaryCounts overall,
            List<Map<String, Object>> executionPie,
            List<Map<String, Object>> dailyBars,
            List<Map<String, Object>> passFailTrend,
            List<Map<String, Object>> bugSeverity,
            Map<String, Object> progress,
            List<HistoryItem> recentReports
    ) {
    }

    public record ShareResult(
            long shareId,
            String deliveryStatus,
            String message,
            String emailDraft
    ) {
    }

    public record ProjectExecutionRow(
            long testCaseId,
            String tcCode,
            String title,
            String status,
            Long bugId,
            String bugPublicId,
            String severity,
            String priority,
            String bugStatus,
            String assignedDev,
            String executedBy,
            LocalDate executionDate,
            String steps,
            String expected,
            String actual,
            String description
    ) {
    }

    public record ProjectExecutionResponse(
            long projectId,
            String projectName,
            String mode,
            LocalDate reportDate,
            int projectTotalCases,
            int executedOnDate,
            SummaryCounts summary,
            List<ProjectExecutionRow> rows
    ) {
    }

    public static SummaryCounts emptySummary() {
        return new SummaryCounts(0, 0, 0, 0, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public static List<LineResponse> emptyLines() {
        return new ArrayList<>();
    }
}
