package com.aitestpro.desktop.ui.testruns;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.aitestpro.desktop.ui.testruns.PdfTestCaseExtractor.ExtractedCase;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.awt.Color;
import java.awt.Cursor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongConsumer;

/**
 * Project Test Runs: add/import cases, start / resume runs, record Pass/Fail/Skipped, PDF report.
 */
public class ProjectTestRunsPanel extends JPanel {

    private static final String[] STATUS_OPTIONS = {"", "PASS", "FAIL", "SKIPPED", "BLOCKED", "NOT_RUN"};

    private final BackendApiClient apiClient;
    private final DefaultTableModel runsModel;
    private final JTable runsTable;
    private final DefaultTableModel casesModel;
    private final JTable casesTable;
    private final JLabel caseTitle = new JLabel(" ");
    private final JTextArea stepsArea = area(5);
    private final JTextArea expectedArea = area(3);
    private final JTextArea actualArea = area(3);
    private final JComboBox<String> statusCombo = new JComboBox<>(STATUS_OPTIONS);
    private final JLabel hint = new JLabel(" ");
    private final JButton addCaseButton = accent("+ Add Test Case");
    private final JButton importPdfButton = new JButton("Import from PDF");
    private final JButton covNoLinked = new JButton("No linked cases: 0");
    private final JButton covStillToRun = new JButton("Still to run: 0");
    private final JButton covFailures = new JButton("Failures: 0");
    private final JButton covNotIncluded = new JButton("Not in this run: 0");
    private final JButton openLinkedBug = linkStyleButton("Open linked bug");

    private ProjectDto project;
    private Long selectedRunId;
    private Long selectedCaseId;
    private Long selectedResultId;
    private Long selectedBugId;
    private boolean updatingStatusFromCode;
    private LongConsumer onOpenBug;

    public ProjectTestRunsPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setBackground(AppColors.CONTENT_BG);

        runsModel = new DefaultTableModel(
                new String[]{"ID", "Name", "Status", "Pass", "Fail", "Skipped", "Not Run"}, 0
        ) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        runsTable = new JTable(runsModel);
        com.aitestpro.desktop.ui.components.UiKit.styleTableDefaults(runsTable);
        runsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        runsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && runsTable.getSelectedRow() >= 0) {
                selectedRunId = ((Number) runsModel.getValueAt(runsTable.getSelectedRow(), 0)).longValue();
                loadRun(selectedRunId);
            }
        });

        casesModel = new DefaultTableModel(
                new String[]{"Case ID", "Title", "Steps", "Expected", "Actual", "Status", "Bug", "Result ID", "Bug ID"}, 0
        ) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return c == 5;
            }
        };
        casesTable = new JTable(casesModel);
        com.aitestpro.desktop.ui.components.UiKit.styleTableDefaults(casesTable);
        casesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        hideColumn(7);
        hideColumn(8);
        casesTable.getColumnModel().getColumn(5).setCellRenderer((tbl, value, isSelected, hasFocus, row, col) -> {
            JLabel label = new JLabel(value == null ? "" : String.valueOf(value));
            label.setOpaque(true);
            label.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            Color status = AppColors.statusColor(String.valueOf(value));
            label.setBackground(isSelected ? AppColors.ACCENT_SOFT : AppColors.CARD_BG);
            label.setForeground(status);
            label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
            return label;
        });
        casesTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        casesTable.getColumnModel().getColumn(2).setPreferredWidth(200);
        casesTable.getColumnModel().getColumn(5).setPreferredWidth(90);
        JComboBox<String> statusEditor = new JComboBox<>(new String[]{"", "PASS", "FAIL", "SKIPPED"});
        casesTable.getColumnModel().getColumn(5).setCellEditor(new DefaultCellEditor(statusEditor));
        casesModel.addTableModelListener(e -> {
            if (updatingStatusFromCode || e.getColumn() != 5 || e.getFirstRow() < 0) {
                return;
            }
            int row = e.getFirstRow();
            updateStatusFromTable(row);
        });
        casesTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadCaseDetailFromTable();
            }
        });
        casesTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = casesTable.rowAtPoint(e.getPoint());
                int col = casesTable.columnAtPoint(e.getPoint());
                if (row < 0 || col != 6) {
                    return;
                }
                Object bugId = casesModel.getValueAt(row, 8);
                if (bugId instanceof Number n && n.longValue() > 0) {
                    openBug(n.longValue());
                }
            }
        });

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.setOpaque(false);
        JButton start = accent("Start Run");
        JButton resume = new JButton("Resume Run");
        JButton saveCase = accent("Save Test Case");
        JButton editCase = new JButton("Edit Selected");
        JButton createBug = new JButton("Create Bug");
        JButton preview = new JButton("Preview Report");
        JButton pdf = new JButton("Download PDF");
        JButton refresh = new JButton("Refresh");
        addCaseButton.addActionListener(e -> openAddCaseDialog(null));
        importPdfButton.addActionListener(e -> importFromPdf());
        start.addActionListener(e -> startRun());
        resume.addActionListener(e -> {
            if (selectedRunId != null) {
                loadRun(selectedRunId);
            }
        });
        saveCase.addActionListener(e -> saveSelectedCaseEdits());
        editCase.addActionListener(e -> {
            if (selectedCaseId == null) {
                JOptionPane.showMessageDialog(this, "Select a case in the table first.",
                        "Edit Selected", JOptionPane.WARNING_MESSAGE);
                return;
            }
            openAddCaseDialog(selectedCaseId);
        });
        createBug.addActionListener(e -> createBug());
        preview.addActionListener(e -> previewReport());
        pdf.addActionListener(e -> downloadPdf());
        refresh.addActionListener(e -> {
            reloadRuns();
            reloadCasesTable();
        });
        top.add(addCaseButton);
        top.add(importPdfButton);
        top.add(start);
        top.add(resume);
        top.add(saveCase);
        top.add(editCase);
        top.add(createBug);
        top.add(preview);
        top.add(pdf);
        top.add(refresh);
        hint.setForeground(AppColors.TEXT_SECONDARY);
        top.add(hint);

        JPanel coverage = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        coverage.setOpaque(false);
        coverage.add(new JLabel("Coverage:"));
        for (JButton b : new JButton[]{covNoLinked, covStillToRun, covFailures, covNotIncluded}) {
            b.setFocusPainted(false);
            coverage.add(b);
        }
        covNoLinked.addActionListener(e -> hint.setText(
                "Requirements with no linked cases — add cases here or from Test Cases."));
        covStillToRun.addActionListener(e -> filterCases("NOT_RUN"));
        covFailures.addActionListener(e -> filterCases("FAIL"));
        covNotIncluded.addActionListener(e -> hint.setText(
                "Project cases not included in this run — Start Run or add them with a status."));

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        north.add(coverage, BorderLayout.SOUTH);

        JPanel detail = new JPanel(new BorderLayout(0, 6));
        detail.setOpaque(false);
        detail.add(caseTitle, BorderLayout.NORTH);
        JPanel fields = new JPanel(new GridLayout(0, 1, 4, 4));
        fields.setOpaque(false);
        fields.add(label("Steps"));
        fields.add(new JScrollPane(stepsArea));
        fields.add(label("Expected result"));
        fields.add(new JScrollPane(expectedArea));
        fields.add(label("Actual result (optional)"));
        fields.add(new JScrollPane(actualArea));
        fields.add(label("Status"));
        fields.add(statusCombo);
        openLinkedBug.setVisible(false);
        openLinkedBug.addActionListener(e -> {
            if (selectedBugId != null) {
                openBug(selectedBugId);
            }
        });
        fields.add(openLinkedBug);
        detail.add(fields, BorderLayout.CENTER);
        stepsArea.setEditable(true);
        expectedArea.setEditable(true);

        JSplitPane mid = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(casesTable), detail);
        mid.setResizeWeight(0.45);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(runsTable), mid);
        split.setResizeWeight(0.32);

        add(north, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);

        setCaseActionsEnabled(false);
    }

    public void setOnOpenBug(LongConsumer onOpenBug) {
        this.onOpenBug = onOpenBug;
    }

    private void openBug(long bugId) {
        if (onOpenBug != null) {
            onOpenBug.accept(bugId);
        } else {
            hint.setText("Bug #" + bugId + " — open the Bugs tab to view details.");
        }
    }

    private void hideColumn(int index) {
        casesTable.getColumnModel().getColumn(index).setMinWidth(0);
        casesTable.getColumnModel().getColumn(index).setMaxWidth(0);
        casesTable.getColumnModel().getColumn(index).setPreferredWidth(0);
    }

    private void filterCases(String status) {
        for (int i = 0; i < casesModel.getRowCount(); i++) {
            if (status.equals(String.valueOf(casesModel.getValueAt(i, 5)))) {
                casesTable.setRowSelectionInterval(i, i);
                casesTable.scrollRectToVisible(casesTable.getCellRect(i, 0, true));
                return;
            }
        }
        hint.setText("No " + status + " cases in the current view.");
    }

    public void bindProject(ProjectDto project) {
        this.project = project;
        this.selectedRunId = null;
        this.selectedCaseId = null;
        this.selectedResultId = null;
        this.selectedBugId = null;
        openLinkedBug.setVisible(false);
        setCaseActionsEnabled(project != null);
        hint.setText(project == null
                ? "Open a project to manage test runs."
                : "Add cases anytime — even when the project has none yet.");
        reloadRuns();
        reloadCasesTable();
    }

    private void setCaseActionsEnabled(boolean enabled) {
        addCaseButton.setEnabled(enabled);
        importPdfButton.setEnabled(enabled);
    }

    private void reloadRuns() {
        if (project == null) {
            runsModel.setRowCount(0);
            return;
        }
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.listTestRuns(project.getId());
            }

            @Override
            protected void done() {
                try {
                    JsonNode root = get();
                    runsModel.setRowCount(0);
                    for (JsonNode n : root) {
                        JsonNode t = n.path("totals");
                        runsModel.addRow(new Object[]{
                                n.path("id").asLong(),
                                n.path("name").asText(),
                                n.path("status").asText(),
                                t.path("pass").asInt(),
                                t.path("fail").asInt(),
                                t.path("skipped").asInt(),
                                t.path("notRun").asInt()
                        });
                    }
                } catch (Exception ex) {
                    hint.setText("Could not load runs: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void reloadCasesTable() {
        if (project == null) {
            updatingStatusFromCode = true;
            casesModel.setRowCount(0);
            updatingStatusFromCode = false;
            return;
        }
        final Long runId = selectedRunId;
        SwingWorker<CaseTableBundle, Void> worker = new SwingWorker<>() {
            @Override
            protected CaseTableBundle doInBackground() throws Exception {
                JsonNode cases = apiClient.listTestCases(project.getId());
                Map<Long, JsonNode> byCaseId = new HashMap<>();
                if (runId != null) {
                    JsonNode run = apiClient.getTestRun(runId);
                    for (JsonNode r : run.path("results")) {
                        byCaseId.put(r.path("testCaseId").asLong(), r);
                    }
                }
                return new CaseTableBundle(cases, byCaseId);
            }

            @Override
            protected void done() {
                try {
                    CaseTableBundle bundle = get();
                    updatingStatusFromCode = true;
                    casesModel.setRowCount(0);
                    for (JsonNode c : bundle.cases()) {
                        long caseId = c.path("id").asLong();
                        JsonNode result = bundle.resultsByCaseId().get(caseId);
                        String bugLabel = "";
                        Long bugId = null;
                        if (result != null && result.path("hasBug").asBoolean(false)) {
                            bugId = result.path("bugId").asLong(0);
                            if (bugId <= 0) {
                                bugId = null;
                            }
                            String publicId = result.path("bugPublicId").asText("");
                            bugLabel = publicId.isBlank()
                                    ? (bugId == null ? "Bug" : ("Bug #" + bugId))
                                    : publicId;
                        }
                        casesModel.addRow(new Object[]{
                                caseId,
                                c.path("title").asText(),
                                c.path("steps").asText(""),
                                c.path("expectedResult").asText(""),
                                result == null ? "" : result.path("actualResult").asText(""),
                                result == null ? "" : displayStatus(result.path("status").asText("")),
                                bugLabel,
                                result == null ? null : result.path("id").asLong(),
                                bugId
                        });
                    }
                    updatingStatusFromCode = false;
                    hint.setText(casesModel.getRowCount() + " case(s)"
                            + (runId == null ? " — select or start a run to record status."
                            : " for run #" + runId));
                } catch (Exception ex) {
                    updatingStatusFromCode = false;
                    hint.setText("Could not load cases: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private static String displayStatus(String status) {
        if (status == null || status.isBlank() || "NOT_RUN".equals(status)) {
            return "";
        }
        return status;
    }

    private void loadRun(long runId) {
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.getTestRun(runId);
            }

            @Override
            protected void done() {
                try {
                    JsonNode run = get();
                    JsonNode cov = run.path("coverage");
                    covNoLinked.setText("No linked cases: " + cov.path("requirementsWithNoLinkedCases").asInt());
                    covStillToRun.setText("Still to run: " + cov.path("linkedCasesStillToRun").asInt());
                    covFailures.setText("Failures: " + cov.path("failures").asInt());
                    covNotIncluded.setText("Not in this run: " + cov.path("casesNotIncludedInRun").asInt());
                    reloadCasesTable();
                    hint.setText("Run #" + runId + " · " + run.path("status").asText());
                } catch (Exception ex) {
                    hint.setText("Load run failed: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void loadCaseDetailFromTable() {
        int row = casesTable.getSelectedRow();
        if (row < 0) {
            selectedCaseId = null;
            selectedResultId = null;
            selectedBugId = null;
            openLinkedBug.setVisible(false);
            return;
        }
        selectedCaseId = ((Number) casesModel.getValueAt(row, 0)).longValue();
        Object resultId = casesModel.getValueAt(row, 7);
        selectedResultId = resultId instanceof Number n ? n.longValue() : null;
        Object bugId = casesModel.getValueAt(row, 8);
        selectedBugId = bugId instanceof Number n && n.longValue() > 0 ? n.longValue() : null;
        String bugLabel = String.valueOf(casesModel.getValueAt(row, 6));
        if (selectedBugId != null) {
            openLinkedBug.setText("Open " + (bugLabel == null || bugLabel.isBlank() ? "linked bug" : bugLabel));
            openLinkedBug.setVisible(true);
        } else {
            openLinkedBug.setVisible(false);
        }
        caseTitle.setText(String.valueOf(casesModel.getValueAt(row, 1)));
        caseTitle.setFont(caseTitle.getFont().deriveFont(Font.BOLD, 14f));
        stepsArea.setText(String.valueOf(casesModel.getValueAt(row, 2)));
        expectedArea.setText(String.valueOf(casesModel.getValueAt(row, 3)));
        actualArea.setText(String.valueOf(casesModel.getValueAt(row, 4)));
        String status = String.valueOf(casesModel.getValueAt(row, 5));
        statusCombo.setSelectedItem(status == null ? "" : status);
    }

    private void openAddCaseDialog(Long editCaseId) {
        if (project == null) {
            return;
        }
        Window owner = javax.swing.SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null,
                editCaseId == null ? "Add Test Case" : "Edit Test Case", true);
        dialog.setLayout(new BorderLayout(8, 8));
        JTextField titleField = new JTextField(40);
        JTextArea stepsField = area(6);
        JTextArea expectedField = area(4);
        JTextArea actualField = area(3);
        JComboBox<String> statusField = new JComboBox<>(new String[]{"", "PASS", "FAIL", "SKIPPED"});
        if (editCaseId != null) {
            int row = findCaseRow(editCaseId);
            if (row >= 0) {
                titleField.setText(String.valueOf(casesModel.getValueAt(row, 1)));
                stepsField.setText(String.valueOf(casesModel.getValueAt(row, 2)));
                expectedField.setText(String.valueOf(casesModel.getValueAt(row, 3)));
                actualField.setText(String.valueOf(casesModel.getValueAt(row, 4)));
                statusField.setSelectedItem(String.valueOf(casesModel.getValueAt(row, 5)));
            }
        }
        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        form.add(label("Title"));
        form.add(titleField);
        form.add(label("Test Steps"));
        form.add(new JScrollPane(stepsField));
        form.add(label("Expected Result"));
        form.add(new JScrollPane(expectedField));
        form.add(label("Actual Result (optional)"));
        form.add(new JScrollPane(actualField));
        form.add(label("Status (Pass / Fail / Skipped — leave blank if not run)"));
        form.add(statusField);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancel = new JButton("Cancel");
        JButton save = accent("Save Test Case");
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            String title = titleField.getText().trim();
            String steps = stepsField.getText().trim();
            String expected = expectedField.getText().trim();
            if (title.isBlank() || steps.isBlank() || expected.isBlank()) {
                JOptionPane.showMessageDialog(dialog, "Title, Test Steps, and Expected Result are required.",
                        "Save Test Case", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String status = String.valueOf(statusField.getSelectedItem());
            String actual = actualField.getText().trim();
            if (("FAIL".equals(status)) && actual.isBlank()) {
                JOptionPane.showMessageDialog(dialog, "Enter a short note in Actual Result for Fail.",
                        "Save Test Case", JOptionPane.WARNING_MESSAGE);
                return;
            }
            save.setEnabled(false);
            SwingWorker<Void, Void> worker = new SwingWorker<>() {
                @Override
                protected Void doInBackground() throws Exception {
                    ObjectNode body = apiClient.mapper().createObjectNode();
                    body.put("projectId", project.getId());
                    body.put("title", title);
                    body.put("steps", steps);
                    body.put("expectedResult", expected);
                    body.put("caseType", "POSITIVE");
                    body.put("priority", "MEDIUM");
                    JsonNode saved;
                    if (editCaseId == null) {
                        saved = apiClient.createTestCase(body);
                    } else {
                        saved = apiClient.updateTestCase(editCaseId, body);
                    }
                    long caseId = saved.path("id").asLong();
                    applyCaseStatus(caseId, status, actual.isBlank() ? null : actual);
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        dialog.dispose();
                        reloadRuns();
                        reloadCasesTable();
                        hint.setText("Test case saved.");
                        hint.setForeground(AppColors.SUCCESS);
                    } catch (Exception ex) {
                        save.setEnabled(true);
                        JOptionPane.showMessageDialog(dialog, root(ex),
                                "Save Test Case", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        });
        actions.add(cancel);
        actions.add(save);
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.setSize(560, 640);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private int findCaseRow(long caseId) {
        for (int i = 0; i < casesModel.getRowCount(); i++) {
            if (((Number) casesModel.getValueAt(i, 0)).longValue() == caseId) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Ensures an in-progress run exists, includes the case, and records status when provided.
     * Each run keeps its own result row so reusing a case elsewhere does not overwrite history.
     */
    private void applyCaseStatus(long caseId, String status, String actual) throws Exception {
        String normalized = status == null ? "" : status.trim();
        if (normalized.isBlank() && selectedRunId == null) {
            return;
        }
        long runId = ensureWorkingRunId();
        JsonNode run = apiClient.addCaseToTestRun(runId, caseId);
        selectedRunId = runId;
        if (normalized.isBlank()) {
            return;
        }
        Long resultId = null;
        for (JsonNode r : run.path("results")) {
            if (r.path("testCaseId").asLong() == caseId) {
                resultId = r.path("id").asLong();
                break;
            }
        }
        if (resultId == null) {
            run = apiClient.getTestRun(runId);
            for (JsonNode r : run.path("results")) {
                if (r.path("testCaseId").asLong() == caseId) {
                    resultId = r.path("id").asLong();
                    break;
                }
            }
        }
        if (resultId != null) {
            apiClient.recordRunResult(resultId, normalized, actual);
        }
    }

    private long ensureWorkingRunId() throws Exception {
        if (selectedRunId != null) {
            JsonNode run = apiClient.getTestRun(selectedRunId);
            if ("IN_PROGRESS".equals(run.path("status").asText())) {
                return selectedRunId;
            }
        }
        JsonNode runs = apiClient.listTestRuns(project.getId());
        for (JsonNode n : runs) {
            if ("IN_PROGRESS".equals(n.path("status").asText())) {
                selectedRunId = n.path("id").asLong();
                return selectedRunId;
            }
        }
        ObjectNode body = apiClient.mapper().createObjectNode();
        body.put("projectId", project.getId());
        body.put("name", "Working run " + java.time.LocalDateTime.now().withNano(0));
        body.put("buildVersion", project.getBuildVersion() == null ? "1.0.0" : project.getBuildVersion());
        ArrayNode ids = body.putArray("testCaseIds");
        // create requires ≥1 case — use a temporary placeholder by listing; if empty, caller already has caseId
        JsonNode cases = apiClient.listTestCases(project.getId());
        if (cases.isArray() && !cases.isEmpty()) {
            ids.add(cases.get(0).path("id").asLong());
        } else {
            throw new IllegalStateException("Save the test case first, then set a status.");
        }
        JsonNode created = apiClient.createTestRun(body);
        selectedRunId = created.path("id").asLong();
        return selectedRunId;
    }

    private void updateStatusFromTable(int row) {
        if (project == null || row < 0 || row >= casesModel.getRowCount()) {
            return;
        }
        long caseId = ((Number) casesModel.getValueAt(row, 0)).longValue();
        String status = String.valueOf(casesModel.getValueAt(row, 5));
        if (status == null) {
            status = "";
        }
        String actual = String.valueOf(casesModel.getValueAt(row, 4));
        if ("FAIL".equals(status) && (actual == null || actual.isBlank())) {
            JOptionPane.showMessageDialog(this,
                    "Enter an Actual Result note before setting Fail (use the detail panel, then change status).",
                    "Update Status", JOptionPane.WARNING_MESSAGE);
            updatingStatusFromCode = true;
            casesModel.setValueAt("", row, 5);
            updatingStatusFromCode = false;
            return;
        }
        final String statusFinal = status;
        final String actualFinal = actual == null || actual.isBlank() || "null".equals(actual) ? null : actual;
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                applyCaseStatus(caseId, statusFinal, actualFinal);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    reloadRuns();
                    reloadCasesTable();
                    hint.setText("Status updated for case #" + caseId + ".");
                    hint.setForeground(AppColors.SUCCESS);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectTestRunsPanel.this, root(ex),
                            "Update Status", JOptionPane.ERROR_MESSAGE);
                    reloadCasesTable();
                }
            }
        };
        worker.execute();
    }

    private void saveSelectedCaseEdits() {
        if (project == null || selectedCaseId == null) {
            JOptionPane.showMessageDialog(this, "Select a case in the table first.",
                    "Save Test Case", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String title = caseTitle.getText().trim();
        String steps = stepsArea.getText().trim();
        String expected = expectedArea.getText().trim();
        String actual = actualArea.getText().trim();
        String status = String.valueOf(statusCombo.getSelectedItem());
        if (title.isBlank() || steps.isBlank() || expected.isBlank()) {
            JOptionPane.showMessageDialog(this, "Title, steps, and expected result are required.",
                    "Save Test Case", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if ("FAIL".equals(status) && actual.isBlank()) {
            JOptionPane.showMessageDialog(this, "Enter a short note in Actual Result for Fail.",
                    "Save Test Case", JOptionPane.WARNING_MESSAGE);
            return;
        }
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                ObjectNode body = apiClient.mapper().createObjectNode();
                body.put("projectId", project.getId());
                body.put("title", title);
                body.put("steps", steps);
                body.put("expectedResult", expected);
                body.put("caseType", "POSITIVE");
                body.put("priority", "MEDIUM");
                apiClient.updateTestCase(selectedCaseId, body);
                applyCaseStatus(selectedCaseId, status, actual.isBlank() ? null : actual);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    reloadRuns();
                    reloadCasesTable();
                    hint.setText("Case #" + selectedCaseId + " saved.");
                    hint.setForeground(AppColors.SUCCESS);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectTestRunsPanel.this, root(ex),
                            "Save Test Case", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void importFromPdf() {
        if (project == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Import test cases from PDF");
        chooser.setFileFilter(new FileNameExtensionFilter("PDF files", "pdf"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        SwingWorker<List<ExtractedCase>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<ExtractedCase> doInBackground() throws Exception {
                return PdfTestCaseExtractor.extract(file);
            }

            @Override
            protected void done() {
                try {
                    showImportPreview(get());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectTestRunsPanel.this,
                            root(ex) + "\n\nExisting cases were not changed.",
                            "Import from PDF", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void showImportPreview(List<ExtractedCase> extracted) {
        DefaultTableModel previewModel = new DefaultTableModel(
                new String[]{"Import", "Title", "Steps", "Expected", "Actual", "Status"}, 0
        ) {
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 0 ? Boolean.class : String.class;
            }

            @Override
            public boolean isCellEditable(int row, int column) {
                return true;
            }
        };
        for (ExtractedCase c : extracted) {
            previewModel.addRow(new Object[]{
                    Boolean.TRUE,
                    c.title(),
                    c.steps(),
                    c.expectedResult(),
                    c.actualResult() == null ? "" : c.actualResult(),
                    c.status() == null ? "" : c.status()
            });
        }
        JTable previewTable = new JTable(previewModel);
        previewTable.setRowHeight(26);
        previewTable.getColumnModel().getColumn(5).setCellEditor(
                new DefaultCellEditor(new JComboBox<>(new String[]{"", "PASS", "FAIL", "SKIPPED"})));
        JScrollPane scroll = new JScrollPane(previewTable);
        scroll.setPreferredSize(new Dimension(780, 360));

        int choice = JOptionPane.showConfirmDialog(this, scroll,
                "Review extracted cases — edit fields, then Import Selected",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        List<ExtractedCase> selected = new ArrayList<>();
        for (int i = 0; i < previewModel.getRowCount(); i++) {
            if (Boolean.TRUE.equals(previewModel.getValueAt(i, 0))) {
                selected.add(new ExtractedCase(
                        String.valueOf(previewModel.getValueAt(i, 1)).trim(),
                        String.valueOf(previewModel.getValueAt(i, 2)).trim(),
                        String.valueOf(previewModel.getValueAt(i, 3)).trim(),
                        String.valueOf(previewModel.getValueAt(i, 4)).trim(),
                        String.valueOf(previewModel.getValueAt(i, 5)).trim()
                ));
            }
        }
        if (selected.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select at least one case to import.",
                    "Import from PDF", JOptionPane.WARNING_MESSAGE);
            return;
        }

        SwingWorker<Integer, Void> importer = new SwingWorker<>() {
            @Override
            protected Integer doInBackground() throws Exception {
                int count = 0;
                for (ExtractedCase c : selected) {
                    if (c.title().isBlank() || c.steps().isBlank() || c.expectedResult().isBlank()) {
                        continue;
                    }
                    ObjectNode body = apiClient.mapper().createObjectNode();
                    body.put("projectId", project.getId());
                    body.put("title", c.title());
                    body.put("steps", c.steps());
                    body.put("expectedResult", c.expectedResult());
                    body.put("caseType", "POSITIVE");
                    body.put("priority", "MEDIUM");
                    JsonNode saved = apiClient.createTestCase(body);
                    long caseId = saved.path("id").asLong();
                    String status = c.status() == null ? "" : c.status();
                    String actual = c.actualResult();
                    if (!status.isBlank()) {
                        applyCaseStatus(caseId, status, actual == null || actual.isBlank() ? null : actual);
                    }
                    count++;
                }
                return count;
            }

            @Override
            protected void done() {
                try {
                    int n = get();
                    reloadRuns();
                    reloadCasesTable();
                    hint.setText("Imported " + n + " case(s) from PDF.");
                    hint.setForeground(AppColors.SUCCESS);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectTestRunsPanel.this,
                            root(ex) + "\n\nExisting cases were left intact where possible.",
                            "Import from PDF", JOptionPane.ERROR_MESSAGE);
                    reloadCasesTable();
                }
            }
        };
        importer.execute();
    }

    private void startRun() {
        if (project == null) {
            return;
        }
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                JsonNode cases = apiClient.listTestCases(project.getId());
                if (!cases.isArray() || cases.isEmpty()) {
                    throw new IllegalStateException(
                            "No saved test cases yet. Use + Add Test Case or Import from PDF first.");
                }
                ObjectNode body = apiClient.mapper().createObjectNode();
                body.put("projectId", project.getId());
                body.put("name", "Run " + java.time.LocalDateTime.now().withNano(0));
                body.put("buildVersion", project.getBuildVersion() == null ? "1.0.0" : project.getBuildVersion());
                ArrayNode ids = body.putArray("testCaseIds");
                for (JsonNode c : cases) {
                    ids.add(c.path("id").asLong());
                }
                JsonNode run = apiClient.createTestRun(body);
                selectedRunId = run.path("id").asLong();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    reloadRuns();
                    loadRun(selectedRunId);
                    hint.setText("Run started. Update status in the table or detail panel.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectTestRunsPanel.this,
                            root(ex), "Start Run", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void createBug() {
        if (selectedResultId == null) {
            JOptionPane.showMessageDialog(this,
                    "Select a case that has a recorded Fail result in the current run.",
                    "Create Bug", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JTextField titleField = new JTextField(caseTitle.getText(), 40);
        JComboBox<String> severityCombo = new JComboBox<>(new String[]{
                "Critical", "High", "Medium", "Low"
        });
        JComboBox<String> priorityCombo = new JComboBox<>(new String[]{
                "P1 (Urgent)", "P2 (High)", "P3 (Normal)", "P4 (Low)"
        });
        severityCombo.setSelectedItem("Medium");
        priorityCombo.setSelectedItem("P3 (Normal)");
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        form.add(new JLabel("Bug title *"));
        form.add(titleField);
        form.add(new JLabel("Severity * (impact on the application)"));
        form.add(severityCombo);
        form.add(new JLabel("Priority * (urgency to fix)"));
        form.add(priorityCombo);
        int ok = JOptionPane.showConfirmDialog(this, form, "Create Bug", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        String title = titleField.getText().trim();
        if (title.isBlank()) {
            JOptionPane.showMessageDialog(this, "Title is required.", "Create Bug", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int sevIdx = severityCombo.getSelectedIndex();
        int priIdx = priorityCombo.getSelectedIndex();
        if (sevIdx < 0 || priIdx < 0) {
            JOptionPane.showMessageDialog(this,
                    "Severity and Priority are required.", "Create Bug", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String[] severityValues = {"CRITICAL", "HIGH", "MEDIUM", "LOW"};
        String[] priorityValues = {"P1", "P2", "P3", "P4"};
        ObjectNode body = apiClient.mapper().createObjectNode();
        body.put("testRunResultId", selectedResultId);
        body.put("title", title);
        body.put("description", "Expected:\n" + expectedArea.getText() + "\n\nActual:\n" + actualArea.getText());
        body.put("severity", severityValues[sevIdx]);
        body.put("priority", priorityValues[priIdx]);
        body.put("environmentNotes", project == null ? "" : displayEnv(project));
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.createBug(body);
            }

            @Override
            protected void done() {
                try {
                    JsonNode bug = get();
                    long bugId = bug.path("id").asLong();
                    String publicId = bug.path("publicId").asText("");
                    String label = publicId.isBlank() ? ("Bug #" + bugId) : publicId;
                    if (selectedRunId != null) {
                        loadRun(selectedRunId);
                    }
                    int choice = JOptionPane.showConfirmDialog(ProjectTestRunsPanel.this,
                            label + " saved.\nOpen Bug Details now?",
                            "Create Bug", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
                    if (choice == JOptionPane.YES_OPTION) {
                        openBug(bugId);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectTestRunsPanel.this, root(ex),
                            "Create Bug", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void previewReport() {
        if (selectedRunId == null) {
            JOptionPane.showMessageDialog(this, "Select a run first.", "Preview Report",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.getRunReport(selectedRunId);
            }

            @Override
            protected void done() {
                try {
                    JsonNode report = get();
                    showReportPreview(report);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectTestRunsPanel.this, root(ex),
                            "Preview Report", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void showReportPreview(JsonNode report) {
        Window owner = javax.swing.SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null, "Preview Report", true);
        dialog.setLayout(new BorderLayout(8, 8));

        JTextArea area = new JTextArea(formatReport(report), 18, 70);
        area.setEditable(false);
        dialog.add(new JScrollPane(area), BorderLayout.CENTER);

        JPanel bugsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        bugsPanel.setOpaque(false);
        bugsPanel.add(new JLabel("Linked bugs:"));
        JsonNode bugs = report.path("bugs");
        if (!bugs.isArray() || bugs.isEmpty()) {
            bugsPanel.add(new JLabel("none"));
        } else {
            for (JsonNode b : bugs) {
                long bugId = b.path("bugId").asLong();
                String publicId = b.path("publicId").asText("");
                String title = b.path("title").asText("");
                String label = publicId.isBlank() ? ("#" + bugId) : publicId;
                if (!title.isBlank()) {
                    label = label + " — " + title;
                }
                JButton link = linkStyleButton(label);
                link.setToolTipText("Open Bug Details");
                link.addActionListener(e -> {
                    dialog.dispose();
                    openBug(bugId);
                });
                bugsPanel.add(link);
            }
        }

        JPanel south = new JPanel(new BorderLayout());
        south.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
        south.add(bugsPanel, BorderLayout.CENTER);
        JButton close = new JButton("Close");
        close.addActionListener(e -> dialog.dispose());
        JPanel closeRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        closeRow.add(close);
        south.add(closeRow, BorderLayout.SOUTH);
        dialog.add(south, BorderLayout.SOUTH);

        dialog.setSize(780, 560);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void downloadPdf() {
        if (selectedRunId == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("AI-TestPro-Run-" + selectedRunId + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path dest = chooser.getSelectedFile().toPath();
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                JsonNode report = apiClient.getRunReport(selectedRunId);
                writePdf(report, dest);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(ProjectTestRunsPanel.this,
                            "PDF saved to:\n" + dest, "Download PDF", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectTestRunsPanel.this, root(ex),
                            "Download PDF", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private static String formatReport(JsonNode report) {
        StringBuilder sb = new StringBuilder();
        sb.append("Project: ").append(report.path("projectName").asText()).append('\n');
        sb.append("Run: ").append(report.path("runName").asText()).append('\n');
        sb.append("Build: ").append(report.path("buildVersion").asText("—")).append('\n');
        sb.append("Started: ").append(report.path("startedAt").asText()).append('\n');
        JsonNode t = report.path("totals");
        sb.append("Totals — Pass ").append(t.path("pass").asInt())
                .append(" / Fail ").append(t.path("fail").asInt())
                .append(" / Blocked ").append(t.path("blocked").asInt())
                .append(" / Skipped ").append(t.path("skipped").asInt())
                .append(" / Not Run ").append(t.path("notRun").asInt()).append("\n\n");
        sb.append("Failed cases\n");
        for (JsonNode f : report.path("failedCases")) {
            sb.append("- ").append(f.path("caseTitle").asText())
                    .append("\n  Expected: ").append(f.path("expected").asText())
                    .append("\n  Actual: ").append(f.path("actual").asText()).append("\n");
        }
        sb.append("\nBugs\n");
        for (JsonNode b : report.path("bugs")) {
            String publicId = b.path("publicId").asText("");
            sb.append("- ");
            if (!publicId.isBlank()) {
                sb.append(publicId).append(' ');
            } else {
                sb.append('#').append(b.path("bugId").asLong()).append(' ');
            }
            sb.append(b.path("title").asText())
                    .append(" [").append(b.path("status").asText()).append("]\n");
        }
        sb.append("\nRetest history (original failure preserved)\n");
        for (JsonNode r : report.path("retests")) {
            sb.append("- Bug #").append(r.path("bugId").asLong())
                    .append(" build ").append(r.path("buildVersion").asText())
                    .append(" → ").append(r.path("outcome").asText())
                    .append(" @ ").append(r.path("when").asText()).append('\n');
        }
        return sb.toString();
    }

    private static void writePdf(JsonNode report, Path dest) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String line : formatReport(report).split("\n")) {
            lines.add(line);
        }
        try (PDDocument doc = new PDDocument()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            float margin = 48f;
            float y = PDRectangle.A4.getHeight() - margin;
            float leading = 13f;
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            PDPageContentStream cs = new PDPageContentStream(doc, page);
            cs.beginText();
            cs.setFont(font, 10);
            cs.newLineAtOffset(margin, y);
            for (String line : lines) {
                String safe = line.replace('\t', ' ');
                if (y < margin + leading) {
                    cs.endText();
                    cs.close();
                    page = new PDPage(PDRectangle.A4);
                    doc.addPage(page);
                    cs = new PDPageContentStream(doc, page);
                    cs.beginText();
                    cs.setFont(font, 10);
                    y = PDRectangle.A4.getHeight() - margin;
                    cs.newLineAtOffset(margin, y);
                }
                cs.showText(safe.length() > 100 ? safe.substring(0, 100) : safe);
                cs.newLineAtOffset(0, -leading);
                y -= leading;
            }
            cs.endText();
            cs.close();
            doc.save(dest.toFile());
        }
    }

    private static String displayEnv(ProjectDto project) {
        if (project.getWebsiteUrl() != null && !project.getWebsiteUrl().isBlank()) {
            return "Website: " + project.getWebsiteUrl();
        }
        return "Build: " + project.getBuildVersion();
    }

    private static JTextArea area(int rows) {
        JTextArea a = new JTextArea(rows, 40);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        return a;
    }

    private static JLabel label(String t) {
        JLabel l = new JLabel(t);
        l.setForeground(AppColors.TEXT_SECONDARY);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 12f));
        return l;
    }

    private static JButton accent(String t) {
        JButton b = new JButton(t);
        b.setBackground(AppColors.ACCENT);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        return b;
    }

    private static JButton linkStyleButton(String t) {
        JButton b = new JButton(t);
        b.setForeground(AppColors.ACCENT);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setHorizontalAlignment(JButton.LEFT);
        return b;
    }

    private static String root(Exception ex) {
        Throwable t = ex;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        return t.getMessage() == null ? ex.toString() : t.getMessage();
    }

    private record CaseTableBundle(JsonNode cases, Map<Long, JsonNode> resultsByCaseId) {
    }
}
