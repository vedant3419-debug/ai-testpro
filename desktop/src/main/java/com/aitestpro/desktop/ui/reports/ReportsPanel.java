package com.aitestpro.desktop.ui.reports;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Reports screen — preview demo reports and export placeholder PDF/Excel files.
 * Real PDF/Excel libraries will be wired after UI approval.
 */
public class ReportsPanel extends JPanel {

    private final JComboBox<String> reportTypeCombo;
    private final JComboBox<String> projectCombo;
    private final JTextArea previewArea;
    private final JProgressBar progressBar;
    private final JButton previewButton;
    private final JButton exportPdfButton;
    private final JButton exportExcelButton;
    private final JLabel statusLabel;

    public ReportsPanel() {
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        statusLabel = new JLabel("Ready · demo exports write simple text files");
        add(buildHeader(), BorderLayout.NORTH);

        reportTypeCombo = new JComboBox<>(new String[]{
                "Test Execution Report",
                "Requirement Coverage Report",
                "Bug Summary Report",
                "Automation Report"
        });
        projectCombo = new JComboBox<>(new String[]{
                "All projects",
                "Demo Banking App",
                "HR Portal",
                "Inventory API"
        });
        previewArea = new JTextArea(18, 60);
        previewArea.setEditable(false);
        previewArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        previewArea.setText("Choose a report type and click Preview.");

        progressBar = new JProgressBar();
        progressBar.setStringPainted(true);
        progressBar.setVisible(false);

        previewButton = new JButton("Preview (demo)");
        exportPdfButton = new JButton("Export PDF (demo)");
        exportExcelButton = new JButton("Export Excel (demo)");
        exportPdfButton.setBackground(AppColors.ACCENT);
        exportPdfButton.setForeground(Color.WHITE);
        exportPdfButton.setFocusPainted(false);

        previewButton.addActionListener(e -> previewReport());
        exportPdfButton.addActionListener(e -> exportDemo("pdf"));
        exportExcelButton.addActionListener(e -> exportDemo("xlsx"));

        add(buildBody(), BorderLayout.CENTER);
        previewReport();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Reports");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Generate and export testing reports  ·  DEMO DATA / DEMO EXPORT");
        subtitle.setFont(subtitle.getFont().deriveFont(14f));
        subtitle.setForeground(AppColors.TEXT_SECONDARY);
        subtitle.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 13f));
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        header.add(statusLabel, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));

        JPanel controls = new JPanel(new GridBagLayout());
        controls.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 0, 8, 12);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        controls.add(label("Report type"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        controls.add(reportTypeCombo, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        controls.add(label("Project"), gbc);
        gbc.gridx = 3;
        gbc.weightx = 1;
        controls.add(projectCombo, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(previewButton);
        buttons.add(exportExcelButton);
        buttons.add(exportPdfButton);

        JPanel north = new JPanel(new BorderLayout(0, 8));
        north.setOpaque(false);
        north.add(controls, BorderLayout.CENTER);
        north.add(buttons, BorderLayout.SOUTH);

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(progressBar, BorderLayout.CENTER);
        JLabel tip = new JLabel("Note: demo export writes a .txt stand-in. Real PDF/Excel libraries come after UI approval.");
        tip.setForeground(AppColors.TEXT_SECONDARY);
        tip.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        south.add(tip, BorderLayout.SOUTH);

        card.add(north, BorderLayout.NORTH);
        card.add(new JScrollPane(previewArea), BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    private void previewReport() {
        String type = String.valueOf(reportTypeCombo.getSelectedItem());
        String project = String.valueOf(projectCombo.getSelectedItem());
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

        previewArea.setText("""
                ============================================================
                AI TestPro — %s
                Generated: %s
                Scope: %s
                Mode: DEMO DATA
                ============================================================

                Summary
                --------
                Projects covered     : 4
                Requirements        : 28
                Test cases          : 146
                Executions (7 days) : 129
                Passed              : 118
                Failed              : 17
                Skipped             : 11
                Open defects        : 9
                Automation coverage : 62%%

                Highlights
                ----------
                • Demo Banking App has the highest failure count (demo)
                • 3 critical bugs remain open (demo)
                • Requirement coverage estimated at 81%% (demo)

                Export
                ------
                Use Export PDF / Export Excel to save a demo file.
                Real binary PDF/XLSX generation will be added later.
                """.formatted(type, now, project));
        previewArea.setCaretPosition(0);
        statusLabel.setText("Preview ready");
        statusLabel.setForeground(AppColors.SUCCESS);
    }

    private void exportDemo(String kind) {
        JFileChooser chooser = new JFileChooser();
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String baseName = "ai-testpro-" + kind + "-demo-" + stamp;
        // Demo stand-in files (txt) so export works without extra libraries yet
        chooser.setSelectedFile(new java.io.File(baseName + "." + kind + ".txt"));
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path target = chooser.getSelectedFile().toPath();
        setBusy(true, "Exporting " + kind.toUpperCase() + " (demo)...");

        SwingWorker<Path, Void> worker = new SwingWorker<>() {
            @Override
            protected Path doInBackground() throws Exception {
                Thread.sleep(700);
                String content = """
                        AI TestPro DEMO EXPORT (%s)
                        ==========================
                        This is a placeholder file for the %s export button.

                        Report type : %s
                        Project     : %s
                        Created     : %s

                        Next phase will generate real PDF/Excel binaries.
                        ------------------------------------------------------------
                        %s
                        """.formatted(
                        kind.toUpperCase(),
                        kind.toUpperCase(),
                        reportTypeCombo.getSelectedItem(),
                        projectCombo.getSelectedItem(),
                        LocalDateTime.now(),
                        previewArea.getText()
                );
                Files.writeString(target, content, StandardCharsets.UTF_8);
                return target;
            }

            @Override
            protected void done() {
                try {
                    Path saved = get();
                    statusLabel.setText("Exported: " + saved.getFileName());
                    statusLabel.setForeground(AppColors.SUCCESS);
                    JOptionPane.showMessageDialog(
                            ReportsPanel.this,
                            "Demo export saved to:\n" + saved.toAbsolutePath()
                                    + "\n\n(This is a .txt stand-in for now.)",
                            "Export complete",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (Exception ex) {
                    statusLabel.setText("Export failed");
                    statusLabel.setForeground(AppColors.DANGER);
                    JOptionPane.showMessageDialog(
                            ReportsPanel.this,
                            "Could not export: " + rootMessage(ex),
                            "Export failed",
                            JOptionPane.ERROR_MESSAGE
                    );
                } finally {
                    setBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    private void setBusy(boolean busy, String text) {
        previewButton.setEnabled(!busy);
        exportPdfButton.setEnabled(!busy);
        exportExcelButton.setEnabled(!busy);
        progressBar.setVisible(busy);
        progressBar.setIndeterminate(busy);
        progressBar.setString(text);
        statusLabel.setText(text);
        statusLabel.setForeground(busy ? AppColors.WARNING : AppColors.TEXT_SECONDARY);
    }

    private String rootMessage(Exception ex) {
        Throwable t = ex;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        if (t instanceof IOException) {
            return t.getMessage();
        }
        return ex.getMessage();
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(AppColors.TEXT_SECONDARY);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        return label;
    }
}
