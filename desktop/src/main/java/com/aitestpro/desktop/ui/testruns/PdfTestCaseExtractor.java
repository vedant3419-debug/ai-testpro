package com.aitestpro.desktop.ui.testruns;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Heuristic extraction of test cases from a PDF (title / steps / expected / optional actual & status).
 */
public final class PdfTestCaseExtractor {

    private static final Pattern CASE_SPLIT = Pattern.compile(
            "(?m)^(?:\\s*(?:Test\\s*Case|TC)[\\s#:.-]*\\d*|\\s*\\d+[.)]\\s+|\\s*Title\\s*:)",
            Pattern.CASE_INSENSITIVE
    );

    private PdfTestCaseExtractor() {
    }

    public static List<ExtractedCase> extract(File pdfFile) throws IOException {
        String text;
        try (PDDocument doc = Loader.loadPDF(pdfFile)) {
            if (doc.getNumberOfPages() == 0) {
                throw new IOException("This PDF has no pages.");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            text = stripper.getText(doc);
        }
        if (text == null || text.isBlank()) {
            throw new IOException("Could not read any text from this PDF. It may be scanned or image-only.");
        }
        List<ExtractedCase> cases = parse(text);
        if (cases.isEmpty()) {
            throw new IOException("No test cases were found in this PDF.");
        }
        return cases;
    }

    static List<ExtractedCase> parse(String text) {
        List<ExtractedCase> out = new ArrayList<>();
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
        Matcher matcher = CASE_SPLIT.matcher(normalized);
        List<Integer> starts = new ArrayList<>();
        while (matcher.find()) {
            starts.add(matcher.start());
        }
        if (starts.isEmpty()) {
            ExtractedCase single = fromBlock(normalized.trim());
            if (single != null && looksLikeCase(single)) {
                out.add(single);
            }
            return out;
        }
        for (int i = 0; i < starts.size(); i++) {
            int from = starts.get(i);
            int to = i + 1 < starts.size() ? starts.get(i + 1) : normalized.length();
            ExtractedCase c = fromBlock(normalized.substring(from, to).trim());
            if (c != null && looksLikeCase(c)) {
                out.add(c);
            }
        }
        return out;
    }

    private static boolean looksLikeCase(ExtractedCase c) {
        return c.title() != null && !c.title().isBlank()
                && ((c.steps() != null && !c.steps().isBlank())
                || (c.expectedResult() != null && !c.expectedResult().isBlank()));
    }

    private static ExtractedCase fromBlock(String block) {
        if (block.isBlank()) {
            return null;
        }
        String title = firstLine(block);
        title = title.replaceFirst("(?i)^(Test\\s*Case|TC)[\\s#:.-]*\\d*\\s*", "");
        title = title.replaceFirst("(?i)^Title\\s*:\\s*", "");
        title = title.replaceFirst("^\\d+[.)]\\s*", "");
        title = title.replaceFirst("^[:\\-–—]\\s*", "").trim();
        if (title.length() > 250) {
            title = title.substring(0, 250);
        }

        String steps = section(block, "steps?", "step");
        String expected = section(block, "expected\\s*results?", "expected");
        String actual = section(block, "actual\\s*results?", "actual");
        String statusRaw = section(block, "status", "result\\s*status");
        String status = mapStatus(statusRaw);

        if ((steps == null || steps.isBlank()) && (expected == null || expected.isBlank())) {
            // Fallback: body after title as steps
            String[] lines = block.split("\n", 2);
            if (lines.length > 1) {
                steps = lines[1].trim();
            }
        }
        if (expected == null || expected.isBlank()) {
            expected = "As described in the imported PDF.";
        }
        if (steps == null || steps.isBlank()) {
            steps = "Follow the procedure described for: " + title;
        }
        return new ExtractedCase(title.isBlank() ? "Imported case" : title, steps, expected, actual, status);
    }

    private static String section(String block, String... labels) {
        for (String label : labels) {
            Pattern p = Pattern.compile(
                    "(?is)(?:^|\\n)\\s*" + label + "\\s*:\\s*(.*?)(?=(?:\\n\\s*(?:title|steps?|expected|actual|status)\\s*:)|\\z)"
            );
            Matcher m = p.matcher(block);
            if (m.find()) {
                return m.group(1).trim();
            }
        }
        return null;
    }

    private static String firstLine(String block) {
        int nl = block.indexOf('\n');
        return (nl < 0 ? block : block.substring(0, nl)).trim();
    }

    private static String mapStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.contains("pass")) {
            return "PASS";
        }
        if (s.contains("fail")) {
            return "FAIL";
        }
        if (s.contains("skip")) {
            return "SKIPPED";
        }
        if (s.contains("block")) {
            return "BLOCKED";
        }
        return "";
    }

    public record ExtractedCase(
            String title,
            String steps,
            String expectedResult,
            String actualResult,
            String status
    ) {
        public ExtractedCase withEdits(
                String title,
                String steps,
                String expectedResult,
                String actualResult,
                String status
        ) {
            return new ExtractedCase(title, steps, expectedResult, actualResult, status);
        }
    }
}
