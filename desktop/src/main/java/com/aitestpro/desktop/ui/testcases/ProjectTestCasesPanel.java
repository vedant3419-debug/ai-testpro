package com.aitestpro.desktop.ui.testcases;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.session.ProjectContext;
import com.aitestpro.desktop.ui.bugs.BugTicketPanel;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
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
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manual test cases for one project, with Bugs column (Log Bug + linked ticket IDs)
 * and in-panel Bug Ticket view.
 */
public class ProjectTestCasesPanel extends JPanel {

    private static final String CARD_CASES = "cases";
    private static final String CARD_TICKET = "ticket";
    private static final int COL_LAST_CHANGE = 4;
    private static final int COL_BUGS = 5;

    private final BackendApiClient apiClient;
    private final CardLayout cards = new CardLayout();
    private final JPanel cardHost = new JPanel(cards);

    private final DefaultTableModel model;
    private final JTable table;
    private final JTextField titleField = new JTextField();
    private final JTextArea preconditionsArea = multi(3);
    private final JTextArea stepsArea = multi(6);
    private final JTextArea expectedArea = multi(4);
    private final JComboBox<String> typeCombo = new JComboBox<>(new String[]{
            "POSITIVE", "NEGATIVE", "BOUNDARY", "EDGE", "SECURITY", "OTHER"
    });
    private final JComboBox<ReqItem> requirementCombo = new JComboBox<>();
    private final JLabel hint = new JLabel(" ");
    private final BugTicketPanel ticketPanel;
    private final JButton addButton;
    private final JButton saveButton;
    private final JButton clearButton;

    private ProjectDto project;
    private Long editingId;
    private Long restoreTestCaseId;
    private final Map<Long, List<BugRef>> bugsByCaseId = new HashMap<>();
    private volatile int loadGeneration;

    public ProjectTestCasesPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);

        ticketPanel = new BugTicketPanel(apiClient, ignored -> closeTicket());
        ticketPanel.setOnSaved(ignored -> {
            if (project != null) {
                ProjectContext.setLastProjectId(project.getId());
            }
            ProjectContext.markBugsChanged();
            reload();
        });

        model = new DefaultTableModel(
                new String[]{"ID", "Title", "Type", "Priority", "Last change", "Bugs"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return c == COL_BUGS;
            }
        };
        table = new JTable(model);
        com.aitestpro.desktop.ui.components.UiKit.styleTableDefaults(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(70);
        table.getColumnModel().getColumn(COL_BUGS).setPreferredWidth(220);
        table.getColumnModel().getColumn(COL_BUGS).setCellRenderer(new BugsCellRenderer());
        table.getColumnModel().getColumn(COL_BUGS).setCellEditor(new BugsCellEditor());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelected();
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row < 0 || col != COL_BUGS) {
                    return;
                }
                // Let the editor handle Log Bug / ID clicks when editing starts
                if (!table.isEditing()) {
                    table.editCellAt(row, col);
                }
            }
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setOpaque(false);
        addButton = accent("Add Test Case");
        saveButton = new JButton("Save");
        clearButton = new JButton("Clear form");
        JButton refresh = new JButton("Refresh");
        addButton.addActionListener(e -> clearForm());
        saveButton.addActionListener(e -> saveCase());
        clearButton.addActionListener(e -> clearForm());
        refresh.addActionListener(e -> reload());
        actions.add(addButton);
        actions.add(saveButton);
        actions.add(clearButton);
        actions.add(refresh);
        hint.setForeground(AppColors.TEXT_SECONDARY);
        actions.add(hint);

        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.setOpaque(false);
        form.add(label("Title"));
        form.add(titleField);
        form.add(label("Type"));
        form.add(typeCombo);
        form.add(label("Link to requirement (optional — leave as Standalone)"));
        form.add(requirementCombo);
        form.add(label("Preconditions (optional)"));
        form.add(new JScrollPane(preconditionsArea));
        form.add(label("Steps"));
        form.add(new JScrollPane(stepsArea));
        form.add(label("Expected result (what you can observe)"));
        form.add(new JScrollPane(expectedArea));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(table), form);
        split.setResizeWeight(0.55);

        JPanel casesCard = new JPanel(new BorderLayout(0, 10));
        casesCard.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        casesCard.setBackground(AppColors.CONTENT_BG);
        casesCard.add(actions, BorderLayout.NORTH);
        casesCard.add(split, BorderLayout.CENTER);

        cardHost.add(casesCard, CARD_CASES);
        cardHost.add(ticketPanel, CARD_TICKET);
        add(cardHost, BorderLayout.CENTER);
        cards.show(cardHost, CARD_CASES);
        applyRoleAccess();
    }

    public void bindProject(ProjectDto project) {
        this.project = project;
        applyRoleAccess();
        if (UserSession.isDeveloper()) {
            hint.setText("Project #" + project.getId()
                    + " — full case data. Your edits are marked as Developer changes.");
        } else {
            hint.setText("Project #" + project.getId() + " — add cases, then Log Bug from the Bugs column");
        }
        cards.show(cardHost, CARD_CASES);
        reloadRequirements();
        reload();
    }

    private void applyRoleAccess() {
        addButton.setEnabled(true);
        saveButton.setEnabled(true);
        clearButton.setEnabled(true);
        titleField.setEditable(true);
        preconditionsArea.setEditable(true);
        stepsArea.setEditable(true);
        expectedArea.setEditable(true);
        typeCombo.setEnabled(true);
        requirementCombo.setEnabled(true);
        addButton.setVisible(true);
        saveButton.setVisible(true);
        clearButton.setVisible(true);
    }

    /** Called after Generate Drafts saves selected cases into this project. */
    public void reloadFromOutside() {
        reload();
    }

    public void showBugTicket(long bugId) {
        if (project == null) {
            return;
        }
        restoreTestCaseId = editingId;
        cards.show(cardHost, CARD_TICKET);
        ticketPanel.openBug(project, bugId);
    }

    private void closeTicket() {
        cards.show(cardHost, CARD_CASES);
        Long keep = restoreTestCaseId;
        reload(keep);
    }

    private void selectTestCase(long testCaseId) {
        for (int i = 0; i < model.getRowCount(); i++) {
            Object id = model.getValueAt(i, 0);
            if (id instanceof Number && ((Number) id).longValue() == testCaseId) {
                int viewRow = table.convertRowIndexToView(i);
                if (viewRow >= 0) {
                    table.setRowSelectionInterval(viewRow, viewRow);
                    table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
                }
                editingId = testCaseId;
                loadSelected();
                return;
            }
        }
    }

    private void reloadRequirements() {
        if (project == null) {
            return;
        }
        SwingWorker<java.util.List<ReqItem>, Void> worker = new SwingWorker<>() {
            @Override
            protected java.util.List<ReqItem> doInBackground() throws Exception {
                java.util.List<ReqItem> items = new java.util.ArrayList<>();
                items.add(new ReqItem(null, "Standalone (no requirement)"));
                for (var req : apiClient.listRequirements(project.getId())) {
                    items.add(new ReqItem(req.getId(), "#" + req.getId() + " " + req.getTitle()));
                }
                return items;
            }

            @Override
            protected void done() {
                try {
                    requirementCombo.removeAllItems();
                    for (ReqItem item : get()) {
                        requirementCombo.addItem(item);
                    }
                } catch (Exception ex) {
                    hint.setText("Could not load requirements: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void reload() {
        reload(editingId != null ? editingId : restoreTestCaseId);
    }

    private void reload(Long selectCaseId) {
        if (project == null) {
            return;
        }
        if (table.isEditing()) {
            table.getCellEditor().cancelCellEditing();
        }
        final int gen = ++loadGeneration;
        SwingWorker<CasesBundle, Void> worker = new SwingWorker<>() {
            @Override
            protected CasesBundle doInBackground() throws Exception {
                JsonNode cases = apiClient.listTestCases(project.getId());
                JsonNode bugs = apiClient.listBugs(project.getId());
                Map<Long, List<BugRef>> map = new HashMap<>();
                for (JsonNode b : bugs) {
                    if (!b.hasNonNull("testCaseId")) {
                        continue;
                    }
                    long caseId = b.path("testCaseId").asLong();
                    map.computeIfAbsent(caseId, k -> new ArrayList<>())
                            .add(new BugRef(b.path("id").asLong(), b.path("publicId").asText("")));
                }
                return new CasesBundle(cases, map);
            }

            @Override
            protected void done() {
                if (gen != loadGeneration) {
                    return;
                }
                try {
                    CasesBundle bundle = get();
                    bugsByCaseId.clear();
                    bugsByCaseId.putAll(bundle.bugsByCase());
                    if (table.isEditing()) {
                        table.getCellEditor().cancelCellEditing();
                    }
                    model.setRowCount(0);
                    for (JsonNode n : bundle.cases()) {
                        long id = n.path("id").asLong();
                        String lastChange = attributionFrom(n);
                        model.addRow(new Object[]{
                                id,
                                n.path("title").asText(),
                                n.path("caseType").asText(),
                                n.path("priority").asText(),
                                lastChange,
                                bugsByCaseId.getOrDefault(id, List.of())
                        });
                    }
                    if (model.getRowCount() == 0) {
                        hint.setText(UserSession.isDeveloper()
                                ? "No cases yet. You can add one — it will be marked as a Developer change."
                                : "No cases yet. Add Test Case is your next step.");
                    } else {
                        hint.setText(model.getRowCount() + " case(s). "
                                + (UserSession.isDeveloper()
                                ? "Select a row to see full data; edits are attributed to Developer."
                                : "Use Bugs → Log Bug to open a ticket."));
                    }
                    if (selectCaseId != null) {
                        selectTestCase(selectCaseId);
                    }
                } catch (Exception ex) {
                    hint.setText("Load failed: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void clearForm() {
        editingId = null;
        titleField.setText("");
        preconditionsArea.setText("");
        stepsArea.setText("");
        expectedArea.setText("");
        typeCombo.setSelectedItem("POSITIVE");
        if (requirementCombo.getItemCount() > 0) {
            requirementCombo.setSelectedIndex(0);
        }
        table.clearSelection();
    }

    private void loadSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || project == null) {
            return;
        }
        editingId = ((Number) model.getValueAt(row, 0)).longValue();
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                for (JsonNode n : apiClient.listTestCases(project.getId())) {
                    if (n.path("id").asLong() == editingId) {
                        return n;
                    }
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    JsonNode n = get();
                    if (n == null) {
                        return;
                    }
                    titleField.setText(n.path("title").asText());
                    preconditionsArea.setText(n.path("preconditions").asText(""));
                    stepsArea.setText(n.path("steps").asText());
                    expectedArea.setText(n.path("expectedResult").asText());
                    typeCombo.setSelectedItem(n.path("caseType").asText("POSITIVE"));
                    Long reqId = n.path("requirementId").isNull() ? null : n.path("requirementId").asLong();
                    for (int i = 0; i < requirementCombo.getItemCount(); i++) {
                        ReqItem item = requirementCombo.getItemAt(i);
                        if ((reqId == null && item.id() == null)
                                || (reqId != null && reqId.equals(item.id()))) {
                            requirementCombo.setSelectedIndex(i);
                            break;
                        }
                    }
                    String attr = attributionFrom(n);
                    if (!attr.isBlank()) {
                        hint.setText(attr);
                        hint.setForeground(n.path("changedByDeveloper").asBoolean(false)
                                ? AppColors.WARNING : AppColors.TEXT_SECONDARY);
                    }
                } catch (Exception ignored) {
                }
            }
        };
        worker.execute();
    }

    private static String attributionFrom(JsonNode n) {
        if (n == null) {
            return "";
        }
        String name = n.path("lastUpdatedByName").asText("");
        String role = n.path("lastUpdatedByRole").asText("");
        if (name.isBlank()) {
            return "";
        }
        if (n.path("changedByDeveloper").asBoolean(false)) {
            return "Changed by Developer · " + name;
        }
        if (role.isBlank()) {
            return "Last change · " + name;
        }
        return "Last change · " + role + ": " + name;
    }

    private void saveCase() {
        if (project == null) {
            return;
        }
        String title = titleField.getText().trim();
        String steps = stepsArea.getText().trim();
        String expected = expectedArea.getText().trim();
        if (title.isEmpty() || steps.isEmpty() || expected.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Title, steps, and expected result are required.",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        ObjectNode body = apiClient.mapper().createObjectNode();
        body.put("projectId", project.getId());
        body.put("title", title);
        body.put("preconditions", preconditionsArea.getText());
        body.put("steps", steps);
        body.put("expectedResult", expected);
        body.put("caseType", String.valueOf(typeCombo.getSelectedItem()));
        body.put("priority", "MEDIUM");
        ReqItem linked = (ReqItem) requirementCombo.getSelectedItem();
        if (linked != null && linked.id() != null) {
            body.put("requirementId", linked.id());
        }
        Long updateId = editingId;
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                if (updateId != null) {
                    return apiClient.updateTestCase(updateId, body);
                }
                return apiClient.createTestCase(body);
            }

            @Override
            protected void done() {
                try {
                    JsonNode saved = get();
                    clearForm();
                    reload();
                    if (saved.path("changedByDeveloper").asBoolean(false)) {
                        hint.setText("Saved · marked as changed by Developer ("
                                + saved.path("lastUpdatedByName").asText("Developer") + ").");
                        hint.setForeground(AppColors.WARNING);
                    } else {
                        hint.setText("Saved to this project.");
                        hint.setForeground(AppColors.SUCCESS);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectTestCasesPanel.this, ex.getMessage(),
                            "Save failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void logBugForRow(int row) {
        if (project == null || row < 0) {
            return;
        }
        if (UserSession.isDeveloper()) {
            JOptionPane.showMessageDialog(this,
                    "Only testers can log bugs. Use Connect to ask a tester.",
                    "Bugs", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        long caseId = ((Number) model.getValueAt(row, 0)).longValue();
        String caseTitle = String.valueOf(model.getValueAt(row, 1));
        String steps = stepsArea.getText();
        String expected = expectedArea.getText();
        table.setRowSelectionInterval(row, row);
        restoreTestCaseId = caseId;
        editingId = caseId;
        ProjectContext.setLastProjectId(project.getId());
        cards.show(cardHost, CARD_TICKET);
        ticketPanel.openDraft(project, caseId, caseTitle, steps, expected, "");
    }

    @SuppressWarnings("unchecked")
    private List<BugRef> bugsForRow(int row) {
        Object val = model.getValueAt(row, COL_BUGS);
        if (val instanceof List<?> list) {
            List<BugRef> out = new ArrayList<>();
            for (Object o : list) {
                if (o instanceof BugRef ref) {
                    out.add(ref);
                }
            }
            return out;
        }
        long caseId = ((Number) model.getValueAt(row, 0)).longValue();
        return bugsByCaseId.getOrDefault(caseId, List.of());
    }

    private JPanel buildBugsCell(int row, boolean interactive) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        panel.setOpaque(true);
        panel.setBackground(table.getBackground());

        if (!UserSession.isDeveloper()) {
            JButton log = new JButton("Log Bug");
            log.setFont(log.getFont().deriveFont(Font.PLAIN, 11f));
            log.setFocusable(false);
            if (interactive) {
                log.addActionListener(e -> {
                    if (table.isEditing()) {
                        table.getCellEditor().stopCellEditing();
                    }
                    logBugForRow(row);
                });
            }
            panel.add(log);
        }

        for (BugRef ref : bugsForRow(row)) {
            JLabel link = new JLabel("<html><a href='#'>" + ref.publicId() + "</a></html>");
            link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            link.setForeground(AppColors.ACCENT);
            if (interactive) {
                link.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (table.isEditing()) {
                            table.getCellEditor().stopCellEditing();
                        }
                        long caseId = ((Number) model.getValueAt(row, 0)).longValue();
                        restoreTestCaseId = caseId;
                        editingId = caseId;
                        showBugTicket(ref.id());
                    }
                });
            }
            panel.add(link);
        }
        return panel;
    }

    private class BugsCellRenderer implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column
        ) {
            JPanel panel = buildBugsCell(row, false);
            if (isSelected) {
                panel.setBackground(table.getSelectionBackground());
            }
            return panel;
        }
    }

    private class BugsCellEditor extends AbstractCellEditor implements TableCellEditor {
        private JPanel editor;
        private int editingRow = -1;

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean isSelected, int row, int column
        ) {
            editingRow = row;
            editor = buildBugsCell(row, true);
            return editor;
        }

        @Override
        public Object getCellEditorValue() {
            return bugsForRow(editingRow >= 0 ? editingRow : 0);
        }
    }

    private static JTextArea multi(int rows) {
        JTextArea a = new JTextArea(rows, 30);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        return a;
    }

    private static JLabel label(String t) {
        JLabel l = new JLabel(t);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 12f));
        l.setForeground(AppColors.TEXT_SECONDARY);
        return l;
    }

    private static JButton accent(String t) {
        JButton b = new JButton(t);
        b.setBackground(AppColors.ACCENT);
        b.setForeground(java.awt.Color.WHITE);
        b.setFocusPainted(false);
        return b;
    }

    private record ReqItem(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record BugRef(long id, String publicId) {
    }

    private record CasesBundle(JsonNode cases, Map<Long, List<BugRef>> bugsByCase) {
    }
}
