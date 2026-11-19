package com.aitestpro.desktop.ui;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.BackendStatus;
import com.aitestpro.desktop.api.HealthCheckResult;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Phase 1 main window: verifies desktop → backend → MySQL connectivity.
 *
 * Multithreading: {@link SwingWorker} runs the HTTP call off the EDT
 * so the UI stays responsive during network I/O.
 */
public class MainFrame extends JFrame {

    private static final String BACKEND_URL = "http://localhost:8080";

    private final BackendApiClient apiClient;
    private final JLabel statusLabel;
    private final JTextArea detailsArea;
    private final JButton checkButton;

    public MainFrame() {
        super("AI TestPro — Phase 1");
        this.apiClient = new BackendApiClient(BACKEND_URL);

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(720, 480));
        setLocationRelativeTo(null);
        // Phase 1: keep window visible above the IDE while verifying connectivity
        setAlwaysOnTop(true);

        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel header = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 8, 0);

        JLabel title = new JLabel("AI TestPro");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        header.add(title, gbc);

        gbc.gridy = 1;
        JLabel subtitle = new JLabel("Phase 1 — Desktop + Backend + MySQL connection check");
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 14f));
        header.add(subtitle, gbc);

        statusLabel = new JLabel(BackendStatus.UNKNOWN.getDescription());
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 15f));
        statusLabel.setForeground(new Color(90, 90, 90));

        detailsArea = new JTextArea(12, 60);
        detailsArea.setEditable(false);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);
        detailsArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        detailsArea.setText("Click \"Check Backend Health\" to verify:\n"
                + "1) Desktop can reach Spring Boot\n"
                + "2) Spring Boot can reach MySQL\n");

        checkButton = new JButton("Check Backend Health");
        checkButton.addActionListener(e -> runHealthCheck());

        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.add(statusLabel, BorderLayout.NORTH);
        center.add(new JScrollPane(detailsArea), BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout());
        actions.add(checkButton, BorderLayout.EAST);

        root.add(header, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);

        setContentPane(root);
        pack();
    }

    private void runHealthCheck() {
        checkButton.setEnabled(false);
        statusLabel.setText("Checking backend...");
        statusLabel.setForeground(new Color(90, 90, 90));
        detailsArea.setText("Sending GET " + BACKEND_URL + "/api/health ...\n");

        SwingWorker<HealthCheckResult, Void> worker = new SwingWorker<>() {
            @Override
            protected HealthCheckResult doInBackground() {
                return apiClient.checkHealth();
            }

            @Override
            protected void done() {
                try {
                    updateUi(get());
                } catch (Exception ex) {
                    statusLabel.setText(BackendStatus.UNREACHABLE.getDescription());
                    statusLabel.setForeground(new Color(180, 40, 40));
                    detailsArea.setText("Unexpected error: " + ex.getMessage());
                } finally {
                    checkButton.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private void updateUi(HealthCheckResult result) {
        statusLabel.setText(result.getMessage());

        Color color = switch (result.getStatus()) {
            case UP -> new Color(20, 120, 60);
            case DEGRADED -> new Color(180, 120, 20);
            case UNREACHABLE, UNKNOWN -> new Color(180, 40, 40);
        };
        statusLabel.setForeground(color);

        StringBuilder details = new StringBuilder();
        details.append("Status     : ").append(result.getStatus()).append('\n');
        details.append("Message    : ").append(result.getMessage()).append('\n');
        if (result.getApplication() != null) {
            details.append("Application: ").append(result.getApplication()).append('\n');
        }
        if (result.getDatabase() != null) {
            details.append("Database   : ").append(result.getDatabase()).append('\n');
        }
        details.append('\n');
        if (result.getRawBody() != null) {
            details.append("Raw JSON response:\n").append(result.getRawBody()).append('\n');
        } else {
            details.append("Troubleshooting tips:\n");
            details.append("1. Start MySQL (service MySQL2610 should be Running).\n");
            details.append("2. Create DB credentials via application-local.yml or env vars.\n");
            details.append("3. Start backend: mvn -pl backend spring-boot:run\n");
            details.append("4. Open http://localhost:8080/api/health in a browser.\n");
        }
        detailsArea.setText(details.toString());
    }
}
