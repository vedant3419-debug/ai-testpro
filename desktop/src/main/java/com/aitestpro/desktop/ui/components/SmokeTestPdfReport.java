package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.api.SmokeTestResultDto;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates an A4 Smoke Test Execution Report from persisted run results.
 * Does not include passwords, tokens, or other secrets.
 */
public final class SmokeTestPdfReport {

    private SmokeTestPdfReport() {
    }

    public static void write(SmokeTestResultDto result, Path destination) throws IOException {
        String generatedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        try (PDDocument doc = new PDDocument()) {
            PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            List<String> lines = buildLines(result, generatedAt);
            float margin = 48f;
            float yStart = PDRectangle.A4.getHeight() - margin;
            float leading = 14f;
            float fontSize = 10f;
            float width = PDRectangle.A4.getWidth() - 2 * margin;

            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            PDPageContentStream cs = new PDPageContentStream(doc, page);
            float y = yStart;
            int pageNo = 1;

            for (String line : lines) {
                List<String> wrapped = wrap(line, regular, fontSize, width);
                for (String part : wrapped) {
                    if (y < margin + 40) {
                        drawFooter(cs, regular, pageNo, generatedAt, margin);
                        cs.close();
                        page = new PDPage(PDRectangle.A4);
                        doc.addPage(page);
                        cs = new PDPageContentStream(doc, page);
                        y = yStart;
                        pageNo++;
                    }
                    boolean heading = part.startsWith("## ") || part.startsWith("# ");
                    String text = part.startsWith("## ") ? part.substring(3)
                            : part.startsWith("# ") ? part.substring(2) : part;
                    PDType1Font font = heading ? bold : regular;
                    float size = part.startsWith("# ") ? 14f : heading ? 12f : fontSize;
                    cs.beginText();
                    cs.setFont(font, size);
                    cs.newLineAtOffset(margin, y);
                    cs.showText(sanitize(text));
                    cs.endText();
                    y -= leading + (heading ? 4 : 0);
                }
            }
            drawFooter(cs, regular, pageNo, generatedAt, margin);
            cs.close();
            doc.save(destination.toFile());
        }
    }

    private static List<String> buildLines(SmokeTestResultDto result, String generatedAt) {
        List<String> lines = new ArrayList<>();
        lines.add("# AI TestPro");
        lines.add("## Smoke Test Execution Report");
        lines.add("Project: " + safe(result.getProjectName()));
        lines.add("Website URL: " + safe(result.getWebsiteUrl()));
        lines.add("Final URL: " + safe(
                result.getFinalUrl() == null || result.getFinalUrl().isBlank()
                        ? result.getWebsiteUrl()
                        : result.getFinalUrl()
        ));
        lines.add("Run ID: " + (result.getRunId() == null ? "—" : result.getRunId()));
        lines.add("Executed at: " + safe(result.getExecutedAt()));
        lines.add("Report generated: " + generatedAt);
        lines.add("");
        lines.add("## Execution Summary");
        lines.add("Overall status: " + safe(result.getStatus()));
        lines.add("Total tests: " + result.getTotalTests());
        lines.add("Passed: " + result.getPassedCount());
        lines.add("Failed: " + result.getFailedCount());
        lines.add("Skipped: " + result.getSkippedCount() + " (not counted as passed)");
        lines.add("Blocked: " + result.getBlockedCount() + " (not counted as passed)");
        lines.add("Duration: " + result.getDurationMs() + " ms");
        lines.add("Message: " + safe(result.getMessage()));
        lines.add("");
        lines.add("## Detailed Results");
        for (SmokeTestResultDto.Case c : result.getCases()) {
            lines.add(c.getTestId() + " | " + c.getScenario());
            lines.add("  Expected: " + safe(c.getExpectedResult()));
            lines.add("  Actual  : " + safe(c.getActualResult()));
            lines.add("  Status  : " + safe(c.getStatus()) + "   Duration: " + c.getDurationMs() + " ms");
            lines.add("");
        }
        lines.add("## Failure Details");
        boolean anyFail = false;
        for (SmokeTestResultDto.Case c : result.getCases()) {
            if ("FAILED".equalsIgnoreCase(c.getStatus())) {
                anyFail = true;
                lines.add(c.getTestId() + " — " + c.getScenario());
                lines.add("  Error   : " + safe(c.getErrorMessage()));
                lines.add("  Expected: " + safe(c.getExpectedResult()));
                lines.add("  Actual  : " + safe(c.getActualResult()));
                lines.add("");
            }
        }
        if (!anyFail) {
            lines.add("No failed tests.");
        }
        if (result.getScreenshotPath() != null && !result.getScreenshotPath().isBlank()) {
            lines.add("Screenshot reference: " + result.getScreenshotPath());
        } else {
            lines.add("Screenshot reference: (none)");
        }
        lines.add("");
        lines.add("Generated by AI TestPro");
        return lines;
    }

    private static void drawFooter(
            PDPageContentStream cs,
            PDType1Font font,
            int pageNo,
            String generatedAt,
            float margin
    ) throws IOException {
        cs.beginText();
        cs.setFont(font, 8);
        cs.newLineAtOffset(margin, 28);
        cs.showText(sanitize("Generated by AI TestPro  |  Page " + pageNo + "  |  " + generatedAt));
        cs.endText();
    }

    private static List<String> wrap(String text, PDType1Font font, float fontSize, float maxWidth) throws IOException {
        String clean = sanitize(text);
        if (clean.isBlank()) {
            return List.of("");
        }
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : clean.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (font.getStringWidth(candidate) / 1000 * fontSize > maxWidth) {
                if (!line.isEmpty()) {
                    out.add(line.toString());
                }
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (!line.isEmpty()) {
            out.add(line.toString());
        }
        return out;
    }

    private static String sanitize(String text) {
        if (text == null) {
            return "";
        }
        // WinAnsi-safe: strip characters PDF Type1 fonts cannot encode
        StringBuilder sb = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            if (c == '\t') {
                sb.append(' ');
            } else if (c >= 32 && c <= 126) {
                sb.append(c);
            } else if (c == '\n' || c == '\r') {
                sb.append(' ');
            } else {
                sb.append('?');
            }
        }
        return sb.toString();
    }

    private static String safe(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }
}
