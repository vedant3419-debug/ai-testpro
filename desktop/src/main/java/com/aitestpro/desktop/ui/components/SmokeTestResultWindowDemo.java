package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.api.SmokeTestResultDto;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.List;

/**
 * Manual demo for the upgraded smoke results window.
 */
public final class SmokeTestResultWindowDemo {

    private SmokeTestResultWindowDemo() {
    }

    public static void main(String[] args) throws Exception {
        FlatLightLaf.setup();
        UIManager.setLookAndFeel(new FlatLightLaf());

        SmokeTestResultDto result = new SmokeTestResultDto();
        result.setRunId(42L);
        result.setProjectId(5L);
        result.setProjectName("Lufthansa Live");
        result.setWebsiteUrl(
                "https://www.lufthansa.com/in/en/homepage?gad_source=1&gad_campaignid=1122334455&gclid="
                        + "L".repeat(200)
        );
        result.setStatus("PASSED");
        result.setDurationMs(18420);
        result.setMessage("Smoke test PASSED (demo sample with mixed statuses)");
        result.setExecutedAt("2026-11-20T06:30:00Z");
        result.setTotalTests(4);
        result.setPassedCount(2);
        result.setFailedCount(0);
        result.setSkippedCount(1);
        result.setBlockedCount(1);

        result.setCases(List.of(
                caseOf("SMK-001", "Website loads successfully", "URL opens", "Opened https://…", "PASSED", 12000, 1),
                caseOf("SMK-003", "Page title is available", "Non-empty title", "Title=Lufthansa", "PASSED", 15, 2),
                caseOf("SMK-006", "Important forms are visible", "Form visible", "No form element detected", "SKIPPED", 8, 3),
                caseOf("SMK-009", "Basic authorized navigation", "Same-host nav", "Not executed", "BLOCKED", 0, 4)
        ));

        SwingUtilities.invokeLater(() -> SmokeTestResultWindow.show(null, result));
    }

    private static SmokeTestResultDto.Case caseOf(
            String id, String scenario, String expected, String actual, String status, long ms, int order
    ) {
        SmokeTestResultDto.Case c = new SmokeTestResultDto.Case();
        c.setTestId(id);
        c.setScenario(scenario);
        c.setExpectedResult(expected);
        c.setActualResult(actual);
        c.setStatus(status);
        c.setDurationMs(ms);
        c.setSortOrder(order);
        return c;
    }
}
