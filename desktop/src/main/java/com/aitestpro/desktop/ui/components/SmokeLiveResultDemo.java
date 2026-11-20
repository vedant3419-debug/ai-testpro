package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.SmokeTestResultDto;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Runs a live smoke test against a project id and opens the results window.
 * Optional arg: projectId (default 1). Writes a PDF beside the user home.
 */
public final class SmokeLiveResultDemo {

    private SmokeLiveResultDemo() {
    }

    public static void main(String[] args) throws Exception {
        FlatLightLaf.setup();
        UIManager.setLookAndFeel(new FlatLightLaf());

        long projectId = args.length > 0 ? Long.parseLong(args[0]) : 1L;
        BackendApiClient client = new BackendApiClient("http://localhost:8080");
        SmokeTestResultDto result = client.runSmokeTest(projectId);

        Path pdf = Path.of(System.getProperty("user.home"), ".ai-testpro",
                "smoke-report-run-" + result.getRunId() + ".pdf");
        Files.createDirectories(pdf.getParent());
        SmokeTestPdfReport.write(result, pdf);

        SwingUtilities.invokeLater(() -> {
            SmokeTestResultWindow.show(null, result);
            JOptionPane.showMessageDialog(
                    null,
                    "Live smoke finished: " + result.getStatus()
                            + "\nRun ID: " + result.getRunId()
                            + "\nPDF: " + pdf,
                    "Live Smoke + PDF",
                    JOptionPane.INFORMATION_MESSAGE
            );
        });
    }
}
