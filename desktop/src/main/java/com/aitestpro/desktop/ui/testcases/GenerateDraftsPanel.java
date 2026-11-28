package com.aitestpro.desktop.ui.testcases;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.GenerateBatchResult;
import com.aitestpro.desktop.api.GeneratedTestCaseDto;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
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
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Project-scoped Generate Drafts: situation → 10 drafts → Need More → edit/select → save to MySQL.
 */
public class GenerateDraftsPanel extends JPanel {

    private final BackendApiClient apiClient;
    private final JTextArea situationArea = multi(5);
    private final JButton generateButton = com.aitestpro.desktop.ui.components.UiKit.primaryButton("Generate 10 Drafts");
    private final JButton needMoreButton = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Need More?");
    private final JButton saveButton = com.aitestpro.desktop.ui.components.UiKit.primaryButton("Save Selected Test Cases");
    private final JButton selectAllButton = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Select all");
    private final JButton clearSelectionButton = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Clear selection");
    private final JProgressBar progress = new JProgressBar();
    private final JLabel statusLabel = new JLabel("Describe what you want to test, then generate drafts.");
    private final DraftTableModel tableModel = new DraftTableModel();
    private final JTable table = new JTable(tableModel);
    private final JTextArea titleField = multi(2);
    private final JTextArea stepsField = multi(6);
    private final JTextArea expectedField = multi(4);
    private final JCheckBox selectedCheck = new JCheckBox("Include this draft when saving");

    private ProjectDto project;
    private String lastGeneratedSituation = "";
    private boolean applyingDetail;
    private boolean busy;
    private Runnable onSaved;

    public GenerateDraftsPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setBackground(AppColors.CONTENT_BG);

        situationArea.setToolTipText("Example: I want to test searching for a toy car on a shopping website.");
        needMoreButton.setEnabled(false);
        progress.setIndeterminate(false);
        progress.setStringPainted(true);
        progress.setString("Idle");
        progress.setVisible(false);

        com.aitestpro.desktop.ui.components.UiKit.styleTableDefaults(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(50);
        table.getColumnModel().getColumn(1).setPreferredWidth(90);
        table.getColumnModel().getColumn(2).setPreferredWidth(360);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedIntoEditor();
            }
        });

        generateButton.addActionListener(e -> generate(false));
        needMoreButton.addActionListener(e -> generate(true));
        saveButton.addActionListener(e -> saveSelected());
        selectAllButton.addActionListener(e -> {
            tableModel.setAllSelected(true);
            syncSelectedCheck();
        });
        clearSelectionButton.addActionListener(e -> {
            tableModel.setAllSelected(false);
            syncSelectedCheck();
        });
        selectedCheck.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                tableModel.setSelected(row, selectedCheck.isSelected());
            }
        });
        DocumentListener sync = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                pushEditorToDraft();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                pushEditorToDraft();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                pushEditorToDraft();
            }
        };
        titleField.getDocument().addDocumentListener(sync);
        stepsField.getDocument().addDocumentListener(sync);
        expectedField.getDocument().addDocumentListener(sync);

        add(buildTop(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(buildSouth(), BorderLayout.SOUTH);
        setEditorEnabled(false);
    }

    public void setOnSaved(Runnable onSaved) {
        this.onSaved = onSaved;
    }

    public void bindProject(ProjectDto project) {
        this.project = project;
        statusLabel.setText(project == null
                ? "Open a project first."
                : "Project #" + project.getId() + " — drafts save only when you select and click Save.");
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
    }

    private JPanel buildTop() {
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);

        JLabel label = new JLabel("What do you want to test?");
        label.setFont(label.getFont().deriveFont(Font.BOLD, 13f));
        label.setForeground(AppColors.TEXT_PRIMARY);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(generateButton);
        actions.add(needMoreButton);
        actions.add(selectAllButton);
        actions.add(clearSelectionButton);
        actions.add(saveButton);

        top.add(label, BorderLayout.NORTH);
        top.add(new JScrollPane(situationArea), BorderLayout.CENTER);
        top.add(actions, BorderLayout.SOUTH);
        return top;
    }

    private JPanel buildBody() {
        JPanel editor = new JPanel(new GridLayout(0, 1, 4, 4));
        editor.setOpaque(false);
        editor.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        editor.add(label("Selected draft — title (editable)"));
        editor.add(new JScrollPane(titleField));
        editor.add(label("Test steps (editable)"));
        editor.add(new JScrollPane(stepsField));
        editor.add(label("Observable expected result (editable)"));
        editor.add(new JScrollPane(expectedField));
        editor.add(selectedCheck);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(table), editor);
        split.setResizeWeight(0.55);
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(split, BorderLayout.CENTER);
        return body;
    }

    private JPanel buildSouth() {
        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.setOpaque(false);
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        south.add(progress, BorderLayout.NORTH);
        south.add(statusLabel, BorderLayout.SOUTH);
        return south;
    }

    private void generate(boolean needMore) {
        if (project == null) {
            JOptionPane.showMessageDialog(this, "Open a project first.", "Generate Drafts",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        String situation = situationArea.getText().trim();
        if (situation.isBlank()) {
            JOptionPane.showMessageDialog(this,
                    "Enter what you want to test first.\nExample: searching for a toy car on a shopping website.",
                    "Generate Drafts", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!needMore && !tableModel.isEmpty()) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Replace the current draft list with 10 new drafts?\n"
                            + "Unsaved edits and selections will be lost.",
                    "Start a new draft list",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }
        if (needMore && tableModel.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Generate 10 Drafts first, then use Need More?",
                    "Need More?", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (needMore && !situation.equals(lastGeneratedSituation) && !tableModel.isEmpty()) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "The situation text changed since the last generation.\n"
                            + "Need More will keep existing drafts and avoid repeating their titles.\nContinue?",
                    "Situation changed", JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }

        List<String> existingTitles = needMore ? tableModel.titles() : List.of();
        setBusy(true, needMore ? "Adding up to 10 more drafts…" : "Generating 10 drafts…");
        SwingWorker<GenerateBatchResult, Void> worker = new SwingWorker<>() {
            @Override
            protected GenerateBatchResult doInBackground() throws Exception {
                return apiClient.generateBatch(situation, existingTitles, 10);
            }

            @Override
            protected void done() {
                try {
                    GenerateBatchResult result = get();
                    List<GeneratedTestCaseDto> fresh = result.getCases() == null
                            ? List.of() : result.getCases();
                    if (!needMore) {
                        tableModel.replaceAll(fresh);
                    } else {
                        tableModel.appendAll(fresh);
                    }
                    lastGeneratedSituation = situation;
                    needMoreButton.setEnabled(!tableModel.isEmpty());
                    if (!tableModel.isEmpty()) {
                        table.setRowSelectionInterval(0, 0);
                    } else {
                        clearEditor();
                    }
                    applyStatus(fresh, result.getMessage(), needMore);
                } catch (Exception ex) {
                    statusLabel.setText("Generation failed — situation and drafts kept. You can retry.");
                    statusLabel.setForeground(AppColors.DANGER);
                    JOptionPane.showMessageDialog(GenerateDraftsPanel.this,
                            "Could not generate drafts.\n\n" + root(ex),
                            "Generate Drafts", JOptionPane.ERROR_MESSAGE);
                } finally {
                    setBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    private void applyStatus(List<GeneratedTestCaseDto> fresh, String message, boolean needMore) {
        if (fresh.isEmpty()) {
            statusLabel.setText(needMore
                    ? "No more distinct ideas for this situation."
                    : "No drafts generated. Add more detail and try again.");
            statusLabel.setForeground(AppColors.WARNING);
            JOptionPane.showMessageDialog(this,
                    message == null
                            ? "No more distinct test cases for this situation. Add more detail and try again."
                            : message,
                    needMore ? "Need More?" : "Generate Drafts",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (message != null && !message.isBlank()) {
            statusLabel.setText("Added " + fresh.size() + " draft(s). Total: " + tableModel.getRowCount());
            statusLabel.setForeground(AppColors.WARNING);
            JOptionPane.showMessageDialog(this, message, "More detail would help",
                    JOptionPane.INFORMATION_MESSAGE);
        } else {
            statusLabel.setText((needMore ? "Added " : "Generated ") + fresh.size()
                    + " draft(s). Total: " + tableModel.getRowCount()
                    + " · Edit, select, then Save Selected.");
            statusLabel.setForeground(AppColors.SUCCESS);
        }
    }

    private void saveSelected() {
        if (project == null) {
            return;
        }
        List<DraftRow> selected = tableModel.selectedRows();
        if (selected.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select at least one draft (checkbox) before saving.",
                    "Save Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        for (DraftRow row : selected) {
            if (row.title().isBlank() || row.steps().isBlank() || row.expected().isBlank()) {
                JOptionPane.showMessageDialog(this,
                        "Each selected draft needs a title, steps, and expected result.",
                        "Save Selected", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }
        setBusy(true, "Saving " + selected.size() + " test case(s)…");
        SwingWorker<Integer, Void> worker = new SwingWorker<>() {
            @Override
            protected Integer doInBackground() throws Exception {
                int saved = 0;
                for (DraftRow row : selected) {
                    ObjectNode body = apiClient.mapper().createObjectNode();
                    body.put("projectId", project.getId());
                    body.put("title", row.title());
                    body.put("preconditions", "");
                    body.put("steps", row.steps());
                    body.put("expectedResult", row.expected());
                    body.put("caseType", row.type() == null || row.type().isBlank() ? "POSITIVE" : row.type());
                    body.put("priority", row.priority() == null || row.priority().isBlank() ? "MEDIUM" : row.priority());
                    apiClient.createTestCase(body);
                    saved++;
                }
                return saved;
            }

            @Override
            protected void done() {
                try {
                    int saved = get();
                    statusLabel.setText("Saved " + saved + " test case(s) to the project.");
                    statusLabel.setForeground(AppColors.SUCCESS);
                    JOptionPane.showMessageDialog(GenerateDraftsPanel.this,
                            "Saved " + saved + " selected test case(s).\nOpen Manual Cases to see them.",
                            "Saved", JOptionPane.INFORMATION_MESSAGE);
                    if (onSaved != null) {
                        onSaved.run();
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Save failed — drafts kept for retry.");
                    statusLabel.setForeground(AppColors.DANGER);
                    JOptionPane.showMessageDialog(GenerateDraftsPanel.this, root(ex),
                            "Save Selected", JOptionPane.ERROR_MESSAGE);
                } finally {
                    setBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    private void loadSelectedIntoEditor() {
        int row = table.getSelectedRow();
        if (row < 0) {
            clearEditor();
            return;
        }
        DraftRow draft = tableModel.get(row);
        applyingDetail = true;
        try {
            titleField.setText(draft.title());
            stepsField.setText(draft.steps());
            expectedField.setText(draft.expected());
            selectedCheck.setSelected(draft.selected());
            setEditorEnabled(true);
        } finally {
            applyingDetail = false;
        }
    }

    private void pushEditorToDraft() {
        if (applyingDetail) {
            return;
        }
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        tableModel.update(row,
                titleField.getText(),
                stepsField.getText(),
                expectedField.getText(),
                selectedCheck.isSelected());
    }

    private void syncSelectedCheck() {
        int row = table.getSelectedRow();
        if (row >= 0) {
            selectedCheck.setSelected(tableModel.get(row).selected());
        }
    }

    private void clearEditor() {
        applyingDetail = true;
        try {
            titleField.setText("");
            stepsField.setText("");
            expectedField.setText("");
            selectedCheck.setSelected(false);
            setEditorEnabled(false);
        } finally {
            applyingDetail = false;
        }
    }

    private void setEditorEnabled(boolean enabled) {
        titleField.setEditable(enabled);
        stepsField.setEditable(enabled);
        expectedField.setEditable(enabled);
        selectedCheck.setEnabled(enabled);
    }

    private void setBusy(boolean value, String message) {
        busy = value;
        generateButton.setEnabled(!value);
        needMoreButton.setEnabled(!value && !tableModel.isEmpty());
        saveButton.setEnabled(!value);
        selectAllButton.setEnabled(!value);
        clearSelectionButton.setEnabled(!value);
        situationArea.setEditable(!value);
        progress.setVisible(value);
        progress.setIndeterminate(value);
        progress.setString(message);
        if (value) {
            statusLabel.setText(message);
            statusLabel.setForeground(AppColors.WARNING);
        }
    }

    private static JTextArea multi(int rows) {
        JTextArea area = new JTextArea(rows, 40);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }

    private static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        label.setForeground(AppColors.TEXT_SECONDARY);
        return label;
    }

    private static JButton accent(String text) {
        JButton button = new JButton(text);
        button.setBackground(AppColors.ACCENT);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        return button;
    }

    private static String root(Throwable ex) {
        Throwable t = ex;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        if (t instanceof ApiException api) {
            return api.getMessage();
        }
        return t.getMessage() == null ? t.toString() : t.getMessage();
    }

    private record DraftRow(
            String id,
            String type,
            String priority,
            String title,
            String steps,
            String expected,
            boolean selected
    ) {
        DraftRow withEdits(String title, String steps, String expected, boolean selected) {
            return new DraftRow(id, type, priority, title, steps, expected, selected);
        }

        DraftRow withSelected(boolean selected) {
            return new DraftRow(id, type, priority, title, steps, expected, selected);
        }
    }

    private static final class DraftTableModel extends AbstractTableModel {
        private final List<DraftRow> rows = new ArrayList<>();
        private final String[] columns = {"Save", "Type", "Title"};

        void replaceAll(List<GeneratedTestCaseDto> cases) {
            rows.clear();
            appendAll(cases);
        }

        void appendAll(List<GeneratedTestCaseDto> cases) {
            for (GeneratedTestCaseDto c : cases) {
                rows.add(new DraftRow(
                        c.getId(),
                        c.getType(),
                        c.getPriority(),
                        nullToEmpty(c.getTitle()),
                        nullToEmpty(c.getSteps()),
                        nullToEmpty(c.getExpectedResult()),
                        false
                ));
            }
            fireTableDataChanged();
        }

        boolean isEmpty() {
            return rows.isEmpty();
        }

        DraftRow get(int row) {
            return rows.get(row);
        }

        List<String> titles() {
            List<String> titles = new ArrayList<>();
            for (DraftRow row : rows) {
                titles.add(row.title());
            }
            return titles;
        }

        List<DraftRow> selectedRows() {
            List<DraftRow> selected = new ArrayList<>();
            for (DraftRow row : rows) {
                if (row.selected()) {
                    selected.add(row);
                }
            }
            return selected;
        }

        void update(int row, String title, String steps, String expected, boolean selected) {
            rows.set(row, rows.get(row).withEdits(title, steps, expected, selected));
            fireTableRowsUpdated(row, row);
        }

        void setSelected(int row, boolean selected) {
            rows.set(row, rows.get(row).withSelected(selected));
            fireTableRowsUpdated(row, row);
        }

        void setAllSelected(boolean selected) {
            for (int i = 0; i < rows.size(); i++) {
                rows.set(i, rows.get(i).withSelected(selected));
            }
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 ? Boolean.class : String.class;
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 0;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            DraftRow row = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> row.selected();
                case 1 -> row.type() == null ? "" : row.type();
                default -> row.title();
            };
        }

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            if (columnIndex == 0) {
                setSelected(rowIndex, Boolean.TRUE.equals(aValue));
            }
        }

        private static String nullToEmpty(String value) {
            return value == null ? "" : value;
        }
    }
}
