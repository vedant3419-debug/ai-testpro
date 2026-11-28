package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.domain.DailyReport;
import com.aitestpro.backend.domain.DailyReportAttachment;
import com.aitestpro.backend.domain.DailyReportTestCase;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.CompareResponse;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.SummaryCounts;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class DailyReportPdfService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter INSTANT_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    public byte[] exportComparePdf(String projectName, CompareResponse compare) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 40, 40, 50, 50);
            PdfWriter writer = PdfWriter.getInstance(document, out);
            writer.setPageEvent(new PageNumbers());
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10);

            document.add(new Paragraph("AI TestPro", titleFont));
            document.add(new Paragraph("Daily Report Comparison", sectionFont));
            document.add(new Paragraph(" "));

            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setWidths(new float[]{1.4f, 3f});
            addMetaRow(meta, "Project", nullToEmpty(projectName), normal);
            addMetaRow(meta, "From date", compare.leftDate() == null ? "" : compare.leftDate().format(DATE_FMT), normal);
            addMetaRow(meta, "From report", formatCompareReport(
                    compare.leftReportPublicId(), compare.leftReportTitle(), compare.leftReportStatus()), normal);
            addMetaRow(meta, "To date", compare.rightDate() == null ? "" : compare.rightDate().format(DATE_FMT), normal);
            addMetaRow(meta, "To report", formatCompareReport(
                    compare.rightReportPublicId(), compare.rightReportTitle(), compare.rightReportStatus()), normal);
            document.add(meta);
            document.add(new Paragraph(" "));

            document.add(new Paragraph("Summary comparison", sectionFont));
            PdfPTable table = new PdfPTable(4);
            table.setWidthPercentage(100);
            addHeader(table, sectionFont, "Metric", "From", "To", "Delta (To − From)");
            SummaryCounts left = compare.left();
            SummaryCounts right = compare.right();
            var deltas = compare.deltas();
            addDataRow(table, normal, "Total", str(left.total()), str(right.total()), delta(deltas, "total"));
            addDataRow(table, normal, "Passed", str(left.passed()), str(right.passed()), delta(deltas, "passed"));
            addDataRow(table, normal, "Failed", str(left.failed()), str(right.failed()), delta(deltas, "failed"));
            addDataRow(table, normal, "Skipped", str(left.skipped()), str(right.skipped()), delta(deltas, "skipped"));
            addDataRow(table, normal, "Blocked", str(left.blocked()), str(right.blocked()), delta(deltas, "blocked"));
            addDataRow(table, normal, "Not executed", str(left.notExecuted()), str(right.notExecuted()),
                    delta(deltas, "notExecuted"));
            addDataRow(table, normal, "Pass %", String.valueOf(left.passRate()), String.valueOf(right.passRate()),
                    rateDelta(left.passRate(), right.passRate()));
            addDataRow(table, normal, "Fail %", String.valueOf(left.failRate()), String.valueOf(right.failRate()),
                    rateDelta(left.failRate(), right.failRate()));
            document.add(table);
            document.add(new Paragraph(" "));

            document.add(new Paragraph("Explanations", sectionFont));
            if (compare.explanations() == null || compare.explanations().isEmpty()) {
                document.add(new Paragraph("No explanations.", normal));
            } else {
                for (String line : compare.explanations()) {
                    document.add(new Paragraph("• " + nullToEmpty(line), normal));
                }
            }
            if (compare.conclusion() != null && !compare.conclusion().isBlank()) {
                document.add(new Paragraph(" "));
                document.add(new Paragraph(compare.conclusion(), sectionFont));
            }
            document.add(new Paragraph(" "));

            addCodeList(document, sectionFont, normal, "Newly passing (details)", compare.newlyPassing());
            addCodeList(document, sectionFont, normal, "Newly failing (details)", compare.newlyFailing());
            addCodeList(document, sectionFont, normal, "Still failing (details)", compare.stillFailing());
            addCodeList(document, sectionFont, normal, "Additional on latest report (details)", compare.newlyAdded());
            addCodeList(document, sectionFont, normal, "Skipped/blocked (details)", compare.skippedOrBlocked());

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Failed to export comparison PDF: " + ex.getMessage());
        }
    }

    private static void addCodeList(Document document, Font sectionFont, Font normal, String title, List<String> codes)
            throws Exception {
        if (codes == null || codes.isEmpty()) {
            return;
        }
        document.add(new Paragraph(title + " (" + codes.size() + ")", sectionFont));
        document.add(new Paragraph(String.join(", ", codes), normal));
        document.add(new Paragraph(" "));
    }

    private static String formatCompareReport(String publicId, String title, String status) {
        if (publicId == null || publicId.isBlank()) {
            return "(no report for this date)";
        }
        StringBuilder sb = new StringBuilder(publicId);
        if (status != null && !status.isBlank()) {
            sb.append(" [").append(status).append(']');
        }
        if (title != null && !title.isBlank()) {
            sb.append(" — ").append(title);
        }
        return sb.toString();
    }

    private static String str(int value) {
        return String.valueOf(value);
    }

    private static String delta(java.util.Map<String, Integer> deltas, String key) {
        if (deltas == null || !deltas.containsKey(key) || deltas.get(key) == null) {
            return "0";
        }
        int value = deltas.get(key);
        return value > 0 ? "+" + value : String.valueOf(value);
    }

    private static String rateDelta(java.math.BigDecimal from, java.math.BigDecimal to) {
        java.math.BigDecimal left = from == null ? java.math.BigDecimal.ZERO : from;
        java.math.BigDecimal right = to == null ? java.math.BigDecimal.ZERO : to;
        java.math.BigDecimal diff = right.subtract(left);
        return String.format(Locale.US, "%+.2f", diff);
    }

    public byte[] exportPdf(DailyReport report) {
        List<DailyReportTestCase> lines = report.getTestCases() == null ? List.of() : report.getTestCases();
        List<DailyReportAttachment> attachments =
                report.getAttachments() == null ? List.of() : report.getAttachments();
        SummaryCounts summary = toSummary(report);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 40, 40, 50, 50);
            PdfWriter writer = PdfWriter.getInstance(document, out);
            writer.setPageEvent(new PageNumbers());
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10);
            Font small = FontFactory.getFont(FontFactory.HELVETICA, 9);

            document.add(new Paragraph("AI TestPro", titleFont));
            document.add(new Paragraph("Daily Test Execution Report", sectionFont));
            document.add(new Paragraph(" "));

            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setWidths(new float[]{1.2f, 3f});
            addMetaRow(meta, "Report ID", report.getPublicId(), normal);
            addMetaRow(meta, "Project", report.getProject().getName(), normal);
            addMetaRow(meta, "Title", nullToEmpty(report.getTitle()), normal);
            addMetaRow(meta, "Date", report.getReportDate().format(DATE_FMT) + " (" + report.getDayName() + ")", normal);
            addMetaRow(meta, "Tester", report.getTester().getFullName(), normal);
            if (report.getQaLead() != null) {
                addMetaRow(meta, "QA Lead", report.getQaLead().getFullName(), normal);
            }
            addMetaRow(meta, "Environment", envLabel(report), normal);
            addMetaRow(meta, "Build", nullToEmpty(report.getBuildVersion()), normal);
            addMetaRow(meta, "Status", report.getStatus(), normal);
            if (report.getSubmittedAt() != null) {
                addMetaRow(meta, "Submitted", INSTANT_FMT.format(report.getSubmittedAt()), normal);
            }
            document.add(meta);
            document.add(new Paragraph(" "));

            document.add(new Paragraph("Executive summary", sectionFont));
            document.add(new Paragraph(nullToEmpty(report.getTestingSummary()), normal));
            if (report.getTesterComments() != null && !report.getTesterComments().isBlank()) {
                document.add(new Paragraph("Tester comments", sectionFont));
                document.add(new Paragraph(report.getTesterComments(), normal));
            }
            document.add(new Paragraph(" "));

            document.add(new Paragraph("Execution summary", sectionFont));
            PdfPTable summaryTable = new PdfPTable(4);
            summaryTable.setWidthPercentage(60);
            addHeader(summaryTable, sectionFont, "Total", "Passed", "Failed", "Skipped+");
            addDataRow(summaryTable, normal,
                    String.valueOf(summary.total()),
                    String.valueOf(summary.passed()),
                    String.valueOf(summary.failed()),
                    String.valueOf(summary.skipped() + summary.blocked() + summary.notExecuted()));
            document.add(summaryTable);
            document.add(new Paragraph(
                    String.format(Locale.US, "Pass rate: %s%%   Fail rate: %s%%",
                            summary.passRate(), summary.failRate()),
                    normal));
            document.add(new Paragraph(" "));

            addLineSection(document, sectionFont, small, "Passed test cases", "PASSED", lines);
            addLineSection(document, sectionFont, small, "Failed test cases", "FAILED", lines);
            addLineSection(document, sectionFont, small, "Skipped / blocked / not executed", null, lines);

            if (!attachments.isEmpty()) {
                document.add(new Paragraph("Attachments", sectionFont));
                PdfPTable att = new PdfPTable(3);
                att.setWidthPercentage(100);
                att.setWidths(new float[]{3f, 1.5f, 2f});
                addHeader(att, sectionFont, "File", "Size (bytes)", "Uploaded by");
                for (DailyReportAttachment a : attachments) {
                    att.addCell(cell(a.getFileName(), small));
                    att.addCell(cell(String.valueOf(a.getFileSize()), small));
                    att.addCell(cell(a.getUploadedBy().getFullName(), small));
                }
                document.add(att);
            }

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Failed to export daily report PDF: " + ex.getMessage());
        }
    }

    private void addLineSection(
            Document document,
            Font sectionFont,
            Font small,
            String title,
            String statusFilter,
            List<DailyReportTestCase> lines
    ) throws Exception {
        List<DailyReportTestCase> section = new ArrayList<>();
        for (DailyReportTestCase line : lines) {
            if (statusFilter == null) {
                if ("SKIPPED".equals(line.getResultStatus())
                        || "BLOCKED".equals(line.getResultStatus())
                        || "NOT_EXECUTED".equals(line.getResultStatus())) {
                    section.add(line);
                }
            } else if (statusFilter.equals(line.getResultStatus())) {
                section.add(line);
            }
        }
        if (section.isEmpty()) {
            return;
        }
        document.add(new Paragraph(title + " (" + section.size() + ")", sectionFont));
        PdfPTable table = new PdfPTable(5);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1.2f, 2.5f, 1f, 1.5f, 2f});
        addHeader(table, sectionFont, "TC / Bug", "Title", "Status", "Severity", "Details");
        for (DailyReportTestCase line : section) {
            String code = line.getSnapshotTcCode() != null
                    ? line.getSnapshotTcCode()
                    : nullToEmpty(line.getSnapshotBugPublicId());
            table.addCell(cell(code, small));
            table.addCell(cell(line.getSnapshotTitle(), small));
            table.addCell(cell(line.getResultStatus(), small));
            table.addCell(cell(nullToEmpty(line.getSnapshotSeverity()), small));
            String details = line.getSkipReason() != null ? line.getSkipReason()
                    : truncate(line.getSnapshotActual(), 120);
            table.addCell(cell(details, small));
        }
        document.add(table);
        document.add(new Paragraph(" "));
    }

    private static SummaryCounts toSummary(DailyReport report) {
        return new SummaryCounts(
                report.getTotalCount(),
                report.getPassedCount(),
                report.getFailedCount(),
                report.getSkippedCount(),
                report.getBlockedCount(),
                report.getNotExecutedCount(),
                report.getPassRate(),
                report.getFailRate()
        );
    }

    private static void addMetaRow(PdfPTable table, String label, String value, Font font) {
        PdfPCell l = new PdfPCell(new Phrase(label, font));
        l.setBorder(PdfPCell.NO_BORDER);
        l.setPadding(4f);
        PdfPCell v = new PdfPCell(new Phrase(nullToEmpty(value), font));
        v.setBorder(PdfPCell.NO_BORDER);
        v.setPadding(4f);
        table.addCell(l);
        table.addCell(v);
    }

    private static void addHeader(PdfPTable table, Font font, String... labels) {
        for (String label : labels) {
            PdfPCell cell = new PdfPCell(new Phrase(label, font));
            cell.setBackgroundColor(new java.awt.Color(230, 230, 230));
            cell.setPadding(5f);
            table.addCell(cell);
        }
    }

    private static void addDataRow(PdfPTable table, Font font, String... values) {
        for (String value : values) {
            table.addCell(cell(value, font));
        }
    }

    private static PdfPCell cell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(nullToEmpty(text), font));
        cell.setPadding(4f);
        return cell;
    }

    private static String envLabel(DailyReport report) {
        if ("Custom".equalsIgnoreCase(report.getEnvironment()) && report.getCustomEnvironment() != null) {
            return "Custom: " + report.getCustomEnvironment();
        }
        return nullToEmpty(report.getEnvironment());
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String truncate(String value, int max) {
        if (value == null || value.isBlank()) {
            return "";
        }
        if (value.length() <= max) {
            return value;
        }
        return value.substring(0, max - 3) + "...";
    }

    private static final class PageNumbers extends PdfPageEventHelper {
        private final Font footer = FontFactory.getFont(FontFactory.HELVETICA, 8);

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            Phrase phrase = new Phrase("Page " + writer.getPageNumber(), footer);
            com.lowagie.text.pdf.ColumnText.showTextAligned(
                    writer.getDirectContent(),
                    Element.ALIGN_CENTER,
                    phrase,
                    (document.left() + document.right()) / 2,
                    document.bottom() - 18,
                    0
            );
        }
    }
}
