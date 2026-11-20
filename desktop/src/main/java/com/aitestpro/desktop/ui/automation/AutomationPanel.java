package com.aitestpro.desktop.ui.automation;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.api.SmokeTestResultDto;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Selenium Automation screen.
 * Live: Run Smoke Test on Project Website (allowlisted actions only).
 * Demo scripts remain for UI walkthrough — never execute arbitrary AI Java.
 */
public class AutomationPanel extends JPanel {

    private static final Map<String, String> DEMO_SCRIPTS = new LinkedHashMap<>();

    static {
        DEMO_SCRIPTS.put("AUTO-001 · Login happy path", """
                # Allowlisted automation config (DEMO)
                browser: chrome
                baseUrl: https://demo.testpro.local
                actions:
                  - open: /login
                  - type: #username = demo.user
                  - type: #password = ******
                  - click: #login-button
                  - assertText: .welcome contains "Welcome"
                """);
        DEMO_SCRIPTS.put("AUTO-002 · Invalid password", """
                # Allowlisted automation config (DEMO)
                browser: chrome
                baseUrl: https://demo.testpro.local
                actions:
                  - open: /login
                  - type: #username = demo.user
                  - type: #password = wrong
                  - click: #login-button
                  - assertText: .error contains "Invalid"
                """);
        DEMO_SCRIPTS.put("AUTO-003 · Transfer funds", """
                # Allowlisted automation config (DEMO)
                browser: chrome
                baseUrl: https://demo.testpro.local
                actions:
                  - open: /transfers
                  - type: #amount = 100
                  - click: #submit-transfer
                  - assertVisible: .success-banner
                """);
    }

    private final BackendApiClient apiClient;
    private final JComboBox<String> scriptCombo;
    private final JComboBox<String> browserCombo;
    private final JComboBox<ProjectItem> projectCombo;
    private final JTextArea scriptArea;
    private final JTextArea logArea;
    private final JProgressBar progressBar;
    private final JButton generateButton;
    private final JButton approveButton;
    private final JButton executeButton;
    private final JButton smokeTestButton;
    private final JButton refreshProjectsButton;
    private final DefaultTableModel runsModel;
    private final JLabel statusLabel;
    private String scriptStatus = "DRAFT";
    private List<ProjectDto> projects = new ArrayList<>();

    public AutomationPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        statusLabel = new JLabel("Ready · controlled Selenium (allowlisted actions only)");
        add(buildHeader(), BorderLayout.NORTH);

        scriptCombo = new JComboBox<>(DEMO_SCRIPTS.keySet().toArray(new String[0]));
        browserCombo = new JComboBox<>(new String[]{"Chrome (live smoke)", "Chrome (demo)"});
        projectCombo = new JComboBox<>();
        scriptArea = area(14);
        scriptArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea = area(8);
        logArea.setEditable(false);

        progressBar = new JProgressBar();
        progressBar.setStringPainted(true);
        progressBar.setString("Idle");
        progressBar.setVisible(false);

        generateButton = new JButton("Generate draft (demo)");
        approveButton = new JButton("Approve script (demo)");
        executeButton = new JButton("Execute (demo)");
        smokeTestButton = new JButton("Run Smoke Test on Project Website");
        smokeTestButton.setBackground(AppColors.ACCENT);
        smokeTestButton.setForeground(Color.WHITE);
        smokeTestButton.setFocusPainted(false);
        refreshProjectsButton = new JButton("Refresh projects");

        runsModel = new DefaultTableModel(
                new String[]{"Run", "Script", "Result", "Duration", "Screenshot", "When"},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JSplitPane split = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                buildLeftCard(),
                buildRightCard()
        );
        split.setResizeWeight(0.48);
        split.setBorder(null);
        split.setDividerSize(10);
        add(split, BorderLayout.CENTER);

        scriptCombo.addActionListener(e -> loadSelectedScript());
        generateButton.addActionListener(e -> generateDraft());
        approveButton.addActionListener(e -> approveScript());
        executeButton.addActionListener(e -> executeDemo());
        smokeTestButton.addActionListener(e -> runLiveSmokeTest());
        refreshProjectsButton.addActionListener(e -> reloadProjects());
        loadSelectedScript();
        reloadProjects();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Automation");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JLabel subtitle = new JLabel(
                "Live smoke test against project website URL  ·  allowlisted actions only (no AI Java)"
        );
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

    private JPanel buildLeftCard() {
        JPanel card = card();

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 8, 0);

        int row = 0;
        gbc.gridy = row++;
        fields.add(label("Project (live website URL)"), gbc);
        gbc.gridy = row++;
        JPanel projectRow = new JPanel(new BorderLayout(8, 0));
        projectRow.setOpaque(false);
        projectRow.add(projectCombo, BorderLayout.CENTER);
        projectRow.add(refreshProjectsButton, BorderLayout.EAST);
        fields.add(projectRow, gbc);

        gbc.gridy = row++;
        fields.add(label("Automation script (demo drafts)"), gbc);
        gbc.gridy = row++;
        fields.add(scriptCombo, gbc);
        gbc.gridy = row++;
        fields.add(label("Browser"), gbc);
        gbc.gridy = row++;
        fields.add(browserCombo, gbc);
        gbc.gridy = row++;
        fields.add(label("Allowlisted action config"), gbc);
        gbc.gridy = row++;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        fields.add(new JScrollPane(scriptArea), gbc);

        JPanel notice = new JPanel();
        notice.setOpaque(false);
        notice.setLayout(new BoxLayout(notice, BoxLayout.Y_AXIS));
        JLabel n1 = new JLabel("Live: OPEN → WAIT_READY → ASSERT title/body (Selenium).");
        JLabel n2 = new JLabel("AI-generated Java is never compiled or executed.");
        n1.setForeground(AppColors.WARNING);
        n2.setForeground(AppColors.WARNING);
        notice.add(n1);
        notice.add(Box.createVerticalStrut(4));
        notice.add(n2);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(generateButton);
        buttons.add(approveButton);
        buttons.add(executeButton);
        buttons.add(smokeTestButton);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(progressBar, BorderLayout.NORTH);
        south.add(notice, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.SOUTH);

        card.add(sectionTitle("Script designer + live smoke"), BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildRightCard() {
        JPanel card = card();

        JTable runs = new JTable(runsModel);
        runs.setRowHeight(34);
        runs.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        runs.getTableHeader().setReorderingAllowed(false);
        runs.setFillsViewportHeight(true);

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(sectionTitle("Execution results"), BorderLayout.NORTH);
        top.add(new JScrollPane(runs), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.add(label("Execution log"), BorderLayout.NORTH);
        bottom.add(new JScrollPane(logArea), BorderLayout.CENTER);

        JSplitPane vertical = new JSplitPane(JSplitPane.VERTICAL_SPLIT, top, bottom);
        vertical.setResizeWeight(0.45);
        vertical.setBorder(null);
        vertical.setDividerSize(8);

        card.add(vertical, BorderLayout.CENTER);
        return card;
    }

    private void reloadProjects() {
        setBusy(true);
        statusLabel.setText("Loading projects...");
        SwingWorker<List<ProjectDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<ProjectDto> doInBackground() throws Exception {
                return apiClient.listProjects();
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    projects = get();
                    DefaultComboBoxModel<ProjectItem> model = new DefaultComboBoxModel<>();
                    for (ProjectDto p : projects) {
                        model.addElement(new ProjectItem(p));
                    }
                    projectCombo.setModel(model);
                    statusLabel.setText(projects.isEmpty()
                            ? "No projects — create one with a website URL first"
                            : projects.size() + " project(s) loaded");
                    statusLabel.setForeground(AppColors.TEXT_SECONDARY);
                } catch (Exception ex) {
                    statusLabel.setText("Could not load projects");
                    statusLabel.setForeground(AppColors.DANGER);
                    appendLog("ERROR loading projects: " + rootMessage(ex));
                }
            }
        };
        worker.execute();
    }

    private void runLiveSmokeTest() {
        ProjectItem selected = (ProjectItem) projectCombo.getSelectedItem();
        if (selected == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Select a project first (and ensure it has a website URL).",
                    "Smoke Test",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        ProjectDto project = selected.project();
        if (project.getWebsiteUrl() == null || project.getWebsiteUrl().isBlank()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Project \"" + project.getName() + "\" has no website URL.\n"
                            + "Save one on the Projects screen (e.g. https://www.spicejet.com/).",
                    "Smoke Test",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        setBusy(true);
        progressBar.setString("Running live Selenium smoke test...");
        statusLabel.setText("Smoke test running against " + project.getWebsiteUrl());
        statusLabel.setForeground(AppColors.WARNING);
        appendLog("LIVE smoke start → project=" + project.getName() + " url=" + project.getWebsiteUrl());

        Long projectId = project.getId();
        SwingWorker<SmokeTestResultDto, String> worker = new SwingWorker<>() {
            @Override
            protected SmokeTestResultDto doInBackground() throws Exception {
                publish("Calling POST /api/projects/" + projectId + "/smoke-test");
                return apiClient.runSmokeTest(projectId);
            }

            @Override
            protected void process(List<String> chunks) {
                for (String line : chunks) {
                    appendLog(line);
                }
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    SmokeTestResultDto result = get();
                    for (SmokeTestResultDto.Step step : result.getSteps()) {
                        appendLog("[" + step.getStatus() + "] " + step.getAction()
                                + " · " + step.getDescription()
                                + (step.getDetail() == null || step.getDetail().isBlank()
                                ? "" : " → " + step.getDetail())
                                + " (" + step.getDurationMs() + " ms)");
                    }
                    String shot = result.getScreenshotPath() == null || result.getScreenshotPath().isBlank()
                            ? "—"
                            : result.getScreenshotPath();
                    runsModel.insertRow(0, new Object[]{
                            "SMOKE-" + (runsModel.getRowCount() + 1),
                            result.getProjectName(),
                            result.getStatus(),
                            result.getDurationMs() + " ms",
                            shot,
                            LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                    });
                    if ("PASSED".equals(result.getStatus())) {
                        statusLabel.setText("Smoke PASSED · " + result.getDurationMs() + " ms");
                        statusLabel.setForeground(AppColors.SUCCESS);
                    } else {
                        statusLabel.setText("Smoke FAILED · " + result.getDurationMs() + " ms");
                        statusLabel.setForeground(AppColors.DANGER);
                    }
                    appendLog(result.getMessage());
                    if (!"—".equals(shot)) {
                        appendLog("Screenshot: " + shot);
                    }
                    showSmokeDialog(result);
                } catch (Exception ex) {
                    statusLabel.setText("Smoke test error");
                    statusLabel.setForeground(AppColors.DANGER);
                    appendLog("ERROR: " + rootMessage(ex));
                    JOptionPane.showMessageDialog(
                            AutomationPanel.this,
                            rootMessage(ex),
                            "Smoke Test Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void showSmokeDialog(SmokeTestResultDto result) {
        StringBuilder sb = new StringBuilder();
        sb.append("Project : ").append(result.getProjectName()).append('\n');
        sb.append("Website : ").append(result.getWebsiteUrl()).append('\n');
        sb.append("Status  : ").append(result.getStatus()).append('\n');
        sb.append("Duration: ").append(result.getDurationMs()).append(" ms\n");
        sb.append("Message : ").append(result.getMessage()).append("\n\n");
        sb.append("Steps:\n");
        for (SmokeTestResultDto.Step step : result.getSteps()) {
            sb.append(" - [").append(step.getStatus()).append("] ")
                    .append(step.getAction()).append(" · ")
                    .append(step.getDescription());
            if (step.getDetail() != null && !step.getDetail().isBlank()) {
                sb.append(" → ").append(step.getDetail());
            }
            sb.append(" (").append(step.getDurationMs()).append(" ms)\n");
        }
        if (result.getScreenshotPath() != null && !result.getScreenshotPath().isBlank()) {
            sb.append("\nScreenshot: ").append(result.getScreenshotPath()).append('\n');
        } else {
            sb.append("\nScreenshot: (none)\n");
        }

        JOptionPane.showMessageDialog(
                this,
                sb.toString(),
                "Smoke Test Result — " + result.getStatus(),
                "PASSED".equals(result.getStatus()) ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE
        );
    }

    private void loadSelectedScript() {
        String key = String.valueOf(scriptCombo.getSelectedItem());
        scriptArea.setText(DEMO_SCRIPTS.getOrDefault(key, ""));
        scriptArea.setCaretPosition(0);
        scriptStatus = key.contains("Login happy") ? "APPROVED" : "DRAFT";
        statusLabel.setText("Script status: " + scriptStatus);
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
    }

    private void generateDraft() {
        String key = String.valueOf(scriptCombo.getSelectedItem());
        scriptArea.setText(DEMO_SCRIPTS.get(key) + "\n# draft regenerated at "
                + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                + " (demo)\n");
        scriptStatus = "DRAFT";
        statusLabel.setText("Draft generated · status DRAFT");
        statusLabel.setForeground(AppColors.WARNING);
        appendLog("Generated draft config for " + key);
    }

    private void approveScript() {
        scriptStatus = "APPROVED";
        statusLabel.setText("Script approved · ready to execute (demo)");
        statusLabel.setForeground(AppColors.SUCCESS);
        appendLog("Approved script: " + scriptCombo.getSelectedItem());
    }

    private void executeDemo() {
        if (!"APPROVED".equals(scriptStatus)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Approve the script first.\nOnly approved allowlisted configs can run in demo mode.",
                    "Execute blocked",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        setBusy(true);
        String script = String.valueOf(scriptCombo.getSelectedItem());
        String browser = String.valueOf(browserCombo.getSelectedItem());

        SwingWorker<Object[], String> worker = new SwingWorker<>() {
            @Override
            protected Object[] doInBackground() throws Exception {
                publish("Starting controlled demo run on " + browser);
                Thread.sleep(500);
                publish("Validating allowlisted actions...");
                Thread.sleep(400);
                publish("open /login");
                Thread.sleep(350);
                publish("type #username");
                Thread.sleep(350);
                publish("type #password");
                Thread.sleep(350);
                publish("click #login-button");
                Thread.sleep(500);

                boolean fail = script.contains("Invalid") || script.contains("Transfer");
                if (fail) {
                    publish("ASSERT FAILED: expected success banner");
                    publish("Screenshot captured: screenshots/demo-fail-" + System.currentTimeMillis() + ".png");
                    return new Object[]{
                            "RUN-" + (runsModel.getRowCount() + 1),
                            shortName(script),
                            "FAILED",
                            "2.4s",
                            "captured",
                            LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                    };
                }
                publish("All assertions passed");
                return new Object[]{
                        "RUN-" + (runsModel.getRowCount() + 1),
                        shortName(script),
                        "PASSED",
                        "1.9s",
                        "—",
                        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                };
            }

            @Override
            protected void process(java.util.List<String> chunks) {
                for (String line : chunks) {
                    appendLog(line);
                }
            }

            @Override
            protected void done() {
                try {
                    Object[] row = get();
                    runsModel.insertRow(0, row);
                    String result = String.valueOf(row[2]);
                    if ("PASSED".equals(result)) {
                        statusLabel.setText("Demo run PASSED");
                        statusLabel.setForeground(AppColors.SUCCESS);
                    } else {
                        statusLabel.setText("Demo run FAILED · screenshot recorded");
                        statusLabel.setForeground(AppColors.DANGER);
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Execution error");
                    statusLabel.setForeground(AppColors.DANGER);
                    appendLog("ERROR: " + ex.getMessage());
                } finally {
                    setBusy(false);
                }
            }
        };
        worker.execute();
    }

    private String shortName(String script) {
        int idx = script.indexOf('·');
        return idx > 0 ? script.substring(0, idx).trim() : script;
    }

    private void setBusy(boolean busy) {
        generateButton.setEnabled(!busy);
        approveButton.setEnabled(!busy);
        executeButton.setEnabled(!busy);
        smokeTestButton.setEnabled(!busy);
        refreshProjectsButton.setEnabled(!busy);
        projectCombo.setEnabled(!busy);
        progressBar.setVisible(busy);
        progressBar.setIndeterminate(busy);
        if (!busy) {
            progressBar.setString("Idle");
        }
    }

    private void appendLog(String line) {
        String stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        logArea.append("[" + stamp + "] " + line + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private String rootMessage(Exception ex) {
        Throwable t = ex;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        if (t instanceof ApiException apiEx) {
            return apiEx.getMessage();
        }
        return t.getMessage() == null ? ex.toString() : t.getMessage();
    }

    private JPanel card() {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));
        return card;
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 15f));
        label.setForeground(AppColors.TEXT_PRIMARY);
        return label;
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(AppColors.TEXT_SECONDARY);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        return label;
    }

    private JTextArea area(int rows) {
        JTextArea area = new JTextArea(rows, 20);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }

    private record ProjectItem(ProjectDto project) {
        @Override
        public String toString() {
            String url = project.getWebsiteUrl();
            if (url == null || url.isBlank()) {
                return project.getName() + "  ·  (no website URL)";
            }
            return project.getName() + "  ·  " + url;
        }
    }
}
