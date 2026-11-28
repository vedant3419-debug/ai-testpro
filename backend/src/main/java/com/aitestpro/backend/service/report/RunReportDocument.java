package com.aitestpro.backend.service.report;

import java.util.List;

/**
 * Structured report content shared by preview UI and PDF export.
 */
public record RunReportDocument(
        String projectName,
        String runName,
        String buildVersion,
        String startedAt,
        String completedAt,
        RunReportTotals totals,
        List<FailedCaseLine> failedCases,
        List<BugLine> bugs,
        List<RetestLine> retests
) {
    public record FailedCaseLine(String caseTitle, String expected, String actual) {
    }

    public record BugLine(Long bugId, String publicId, String title, String severity, String status) {
    }

    public record RetestLine(Long bugId, String bugTitle, String buildVersion, String outcome, String actual, String when) {
    }
}
