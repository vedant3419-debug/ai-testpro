package com.aitestpro.backend.service.report;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.dto.report.ChartSliceResponse;
import com.aitestpro.backend.dto.report.ReportDataResponse;
import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ReportExportService {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public ExportFile export(ReportDataResponse data, String format) {
        return export(data, format, null);
    }

    public ExportFile export(ReportDataResponse data, String format, String filterSummary) {
        String normalized = format == null ? "CSV" : format.trim().toUpperCase(Locale.ROOT);
        String stamp = LocalDateTime.now().format(STAMP);
        String base = "ai-testpro-" + data.getReportKey() + "-" + stamp;
        String filters = filterSummary == null ? "" : filterSummary;
        return switch (normalized) {
            case "CSV" -> new ExportFile(base + ".csv", "text/csv", toCsv(data, filters));
            case "XLSX", "EXCEL" -> new ExportFile(base + ".xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", toXlsx(data, filters));
            case "PDF" -> new ExportFile(base + ".pdf", "application/pdf", toPdf(data, filters));
            default -> throw new BusinessException("Unsupported export format: " + format);
        };
    }

    private byte[] toCsv(ReportDataResponse data, String filterSummary) {
        StringBuilder sb = new StringBuilder();
        sb.append("AI TestPro Report,").append(escape(data.getReportName())).append('\n');
        sb.append("Generated,").append(escape(LocalDateTime.now().format(DISPLAY))).append('\n');
        sb.append("Description,").append(escape(data.getDescription())).append('\n');
        if (filterSummary != null && !filterSummary.isBlank()) {
            sb.append("Filters,").append(escape(filterSummary)).append('\n');
        }
        sb.append('\n');
        if (data.getChart() != null && !data.getChart().isEmpty()) {
            sb.append("Status Distribution\n");
            sb.append("Label,Count\n");
            for (ChartSliceResponse slice : data.getChart()) {
                sb.append(escape(slice.getLabel())).append(',')
                        .append(slice.getValue()).append('\n');
            }
            sb.append('\n');
        }
        List<String> columns = data.getColumns();
        sb.append(String.join(",", columns.stream().map(this::escape).toList())).append('\n');
        for (Map<String, Object> row : data.getRows()) {
            for (int i = 0; i < columns.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                Object value = row.get(columns.get(i));
                sb.append(escape(value == null ? "" : String.valueOf(value)));
            }
            sb.append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] toXlsx(ReportDataResponse data, String filterSummary) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet meta = workbook.createSheet("Summary");
            int r = 0;
            meta.createRow(r++).createCell(0).setCellValue("AI TestPro Report");
            meta.createRow(r++).createCell(0).setCellValue(nullToEmpty(data.getReportName()));
            meta.createRow(r++).createCell(0).setCellValue("Generated: " + LocalDateTime.now().format(DISPLAY));
            meta.createRow(r++).createCell(0).setCellValue(nullToEmpty(data.getDescription()));
            if (filterSummary != null && !filterSummary.isBlank()) {
                meta.createRow(r++).createCell(0).setCellValue("Filters: " + filterSummary);
            }
            r++;
            Row headerCounts = meta.createRow(r++);
            headerCounts.createCell(0).setCellValue("Status");
            headerCounts.createCell(1).setCellValue("Count");
            if (data.getChart() != null) {
                for (ChartSliceResponse slice : data.getChart()) {
                    Row row = meta.createRow(r++);
                    row.createCell(0).setCellValue(slice.getLabel());
                    row.createCell(1).setCellValue(slice.getValue());
                }
            }
            meta.autoSizeColumn(0);
            meta.autoSizeColumn(1);

            Sheet sheet = workbook.createSheet("Data");
            List<String> columns = data.getColumns();
            Row header = sheet.createRow(0);
            for (int i = 0; i < columns.size(); i++) {
                header.createCell(i).setCellValue(columns.get(i));
            }
            int rowIdx = 1;
            for (Map<String, Object> rowData : data.getRows()) {
                Row row = sheet.createRow(rowIdx++);
                for (int i = 0; i < columns.size(); i++) {
                    Object value = rowData.get(columns.get(i));
                    row.createCell(i).setCellValue(value == null ? "" : String.valueOf(value));
                }
            }
            for (int i = 0; i < columns.size(); i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Failed to build Excel export: " + ex.getMessage());
        }
    }

    private byte[] toPdf(ReportDataResponse data, String filterSummary) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10);
            document.add(new Paragraph("AI TestPro — " + data.getReportName(), titleFont));
            document.add(new Paragraph("Generated: " + LocalDateTime.now().format(DISPLAY), normal));
            document.add(new Paragraph(nullToEmpty(data.getDescription()), normal));
            if (filterSummary != null && !filterSummary.isBlank()) {
                document.add(new Paragraph("Filters: " + filterSummary, normal));
            }
            document.add(new Paragraph(" "));

            if (data.getChart() != null && !data.getChart().isEmpty()) {
                document.add(new Paragraph("Status distribution", sectionFont));
                document.add(new Paragraph(" "));
                PdfPTable chartTable = new PdfPTable(2);
                chartTable.setWidthPercentage(40);
                chartTable.addCell(new PdfPCell(new Phrase("Status", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9))));
                chartTable.addCell(new PdfPCell(new Phrase("Count", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9))));
                for (ChartSliceResponse slice : data.getChart()) {
                    chartTable.addCell(new Phrase(slice.getLabel(), normal));
                    chartTable.addCell(new Phrase(String.valueOf(slice.getValue()), normal));
                }
                document.add(chartTable);
                document.add(new Paragraph(" "));
            }

            document.add(new Paragraph("Test case details", sectionFont));
            document.add(new Paragraph(" "));

            List<String> columns = data.getColumns();
            if (columns.isEmpty() || data.getRows().isEmpty()) {
                document.add(new Paragraph("No rows for the current filters.", normal));
            } else {
                PdfPTable table = new PdfPTable(columns.size());
                table.setWidthPercentage(100);
                for (String col : columns) {
                    PdfPCell cell = new PdfPCell(new Phrase(col, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9)));
                    table.addCell(cell);
                }
                for (Map<String, Object> row : data.getRows()) {
                    for (String col : columns) {
                        Object value = row.get(col);
                        table.addCell(new Phrase(value == null ? "" : String.valueOf(value), normal));
                    }
                }
                document.add(table);
            }
            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Failed to build PDF export: " + ex.getMessage());
        }
    }

    private String escape(String value) {
        if (value == null) {
            return "\"\"";
        }
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    public record ExportFile(String fileName, String contentType, byte[] bytes) {
    }
}
