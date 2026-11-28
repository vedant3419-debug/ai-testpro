package com.aitestpro.desktop.ui.testcases;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.session.ProjectContext;
import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.ui.bugs.BugTicketPanel;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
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
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sidebar Test Cases: project-scoped saved cases with manual Passed / Failed / Skipped status,
 * Bugs column (Log Bug + linked ticket IDs / View all), and in-panel Bug Ticket overlay.
 */
public class SidebarSavedTestCasesPanel extends JPanel {

    private static final String[] STATUS_UI = {"Not Run", "Passed", "Failed", "Skipped"};
    private static final String CARD_CASES = "cases";
    private static final String CARD_TICKET = "ticket";
    private static final int COL_ID = 0;
    private static final int COL_TITLE = 1;
    private static final int COL_STEPS = 2;
    private static final int COL_EXPECTED = 3;
    private static final int COL_ACTUAL = 4;
    private static final int COL_STATUS = 5;
    private static final int COL_BUGS = 6;

    private final BackendApiClient apiClient;
    private final CardLayout cards = new CardLayout();
    private final JPanel cardHost = new JPanel(cards);

    private final JComboBox<ProjectItem> projectCombo = new JComboBox<>();
    private final JTextField searchField = new JTextField();
    private final JComboBox<String> statusFilter =
            new JComboBox<>(new String[]{"All statuses", "Not Run", "Passed", "Failed", "Skipped"});
    private final JButton addButton = accent("+ Add Test Case");
    private final JButton saveRowButton = accent("Save Selected");
    private final JButton deleteButton = com.aitestpro.desktop.ui.components.UiKit.dangerButton("Delete");
    private final JButton refreshButton = new JButton("Refresh");
    private final JButton retryButton = new JButton("Retry");
    private final JLabel hint = new JLabel(" ");
    private final JLabel emptyLabel = new JLabel("No saved test cases yet", javax.swing.SwingConstants.CENTER);
    private final JProgressBar progress = new JProgressBar();
    private final DefaultTableModel model;
    private final JTable table;
    private final BugTicketPanel ticketPanel;
    private final javax.swing.table.TableRowSorter<DefaultTableModel> rowSorter;

    private boolean suppressProjectEvent;
    private boolean updatingTable;
    private Long restoreProjectId;
    private Long restoreTestCaseId;
    private String visibleCard = CARD_CASES;
    private volatile int loadGeneration;
    private final Map<Long, List<BugRef>> bugsByCaseId = new HashMap<>();

    public SidebarSavedTestCasesPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        ticketPanel = new BugTicketPanel(apiClient, ignored -> closeTicket());
        ticketPanel.setOnSaved(ignored -> {
            ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
            if (item != null) {
                ProjectContext.setLastProjectId(item.project().getId());
            }
            ProjectContext.markBugsChanged();
            refreshBugsOnly();
        });

        model = new DefaultTableModel(
                new String[]{"ID", "Title", "Steps", "Expected", "Actual", "Status", "Bugs"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column >= COL_TITLE && column <= COL_STATUS || column == COL_BUGS;
            }
        };
        table = new JTable(model);
        com.aitestpro.desktop.ui.components.UiKit.styleTableDefaults(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        rowSorter = new javax.swing.table.TableRowSorter<>(model);
        table.setRowSorter(rowSorter);
        table.getColumnModel().getColumn(COL_ID).setMaxWidth(60);
        table.getColumnModel().getColumn(COL_TITLE).setPreferredWidth(180);
        table.getColumnModel().getColumn(COL_STEPS).setPreferredWidth(220);
        table.getColumnModel().getColumn(COL_EXPECTED).setPreferredWidth(160);
        table.getColumnModel().getColumn(COL_ACTUAL).setPreferredWidth(160);
        table.getColumnModel().getColumn(COL_STATUS).setPreferredWidth(100);
        table.getColumnModel().getColumn(COL_STATUS).setCellEditor(new DefaultCellEditor(new JComboBox<>(STATUS_UI)));
        table.getColumnModel().getColumn(COL_STATUS).setCellRenderer((tbl, value, isSelected, hasFocus, row, col) -> {
            JLabel label = new JLabel(value == null ? "" : String.valueOf(value));
            label.setOpaque(true);
            label.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            Color status = AppColors.statusColor(String.valueOf(value));
            if (isSelected) {
                label.setBackground(AppColors.ACCENT_SOFT);
                label.setForeground(status);
            } else {
                label.setBackground(AppColors.CARD_BG);
                label.setForeground(status);
            }
            label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
            return label;
        });
        table.getColumnModel().getColumn(COL_BUGS).setPreferredWidth(240);
        table.getColumnModel().getColumn(COL_BUGS).setMinWidth(180);
        table.getColumnModel().getColumn(COL_BUGS).setCellRenderer(new BugsCellRenderer());
        table.getColumnModel().getColumn(COL_BUGS).setCellEditor(new BugsCellEditor());
        table.setToolTipText("Edit title/steps/status inline; use Bugs column to Log Bug");
        model.addTableModelListener(e -> {
            if (updatingTable || e.getColumn() != COL_STATUS || e.getFirstRow() < 0) {
                return;
            }
            // TableModelListener always reports model row indices.
            saveModelRow(e.getFirstRow(), true);
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int viewRow = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (viewRow < 0 || col != COL_BUGS) {
                    return;
                }
                if (!table.isEditing()) {
                    table.editCellAt(viewRow, col);
                }
            }
        });

        emptyLabel.setForeground(AppColors.TEXT_SECONDARY);
        emptyLabel.setFont(emptyLabel.getFont().deriveFont(Font.ITALIC, 13f));
        progress.setVisible(false);
        retryButton.setVisible(false);

        projectCombo.addActionListener(e -> {
            if (!suppressProjectEvent) {
                ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
                if (item != null) {
                    ProjectContext.setLastProjectId(item.project().getId());
                }
                reloadCases();
            }
        });
        addButton.addActionListener(e -> openAddDialog());
        saveRowButton.addActionListener(e -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(this, "Select a case in the table first.",
                        "Save Selected", JOptionPane.WARNING_MESSAGE);
                return;
            }
            saveModelRow(toModelRow(viewRow), false);
        });
        deleteButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        deleteButton.addActionListener(e -> deleteSelectedCase());
        refreshButton.addActionListener(e -> reloadAll());
        retryButton.addActionListener(e -> reloadCases());

        JPanel casesCard = new JPanel(new BorderLayout());
        casesCard.setOpaque(false);
        casesCard.add(buildHeader(), BorderLayout.NORTH);
        casesCard.add(buildBody(), BorderLayout.CENTER);

        cardHost.setOpaque(false);
        cardHost.add(casesCard, CARD_CASES);
        cardHost.add(ticketPanel, CARD_TICKET);
        add(cardHost, BorderLayout.CENTER);
        showCard(CARD_CASES);
        setProjectActionsEnabled(false);
    }

    public void onActivated() {
        if (CARD_TICKET.equals(visibleCard)) {
            return;
        }
        reloadAll();
    }

    private void showCard(String card) {
        visibleCard = card;
        cards.show(cardHost, card);
    }

    private int toModelRow(int viewRow) {
        if (viewRow < 0) {
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    private int toViewRow(int modelRow) {
        if (modelRow < 0) {
            return -1;
        }
        return table.convertRowIndexToView(modelRow);
    }

    private void cancelEditing() {
        if (table.isEditing()) {
            table.getCellEditor().cancelCellEditing();
        }
    }

    private void applyTableFilters() {
        java.util.List<javax.swing.RowFilter<Object, Object>> filters = new ArrayList<>();
        String q = searchField.getText() == null ? "" : searchField.getText().trim();
        if (!q.isEmpty()) {
            filters.add(javax.swing.RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q), COL_TITLE));
        }
        String status = String.valueOf(statusFilter.getSelectedItem());
        if (status != null && !"All statuses".equals(status)) {
            filters.add(javax.swing.RowFilter.regexFilter("^" + java.util.regex.Pattern.quote(status) + "$", COL_STATUS));
        }
        if (filters.isEmpty()) {
            rowSorter.setRowFilter(null);
        } else if (filters.size() == 1) {
            rowSorter.setRowFilter(filters.get(0));
        } else {
            rowSorter.setRowFilter(javax.swing.RowFilter.andFilter(filters));
        }
    }

    private void selectCaseInView(long caseId) {
        for (int modelRow = 0; modelRow < model.getRowCount(); modelRow++) {
            Object id = model.getValueAt(modelRow, COL_ID);
            if (id instanceof Number && ((Number) id).longValue() == caseId) {
                int viewRow = toViewRow(modelRow);
                if (viewRow >= 0) {
                    table.setRowSelectionInterval(viewRow, viewRow);
                    table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
                }
                return;
            }
        }
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        header.add(com.aitestpro.desktop.ui.components.UiKit.pageHeader(
                "Test Cases",
                "Save cases, mark Passed / Failed / Skipped, and Log Bug from the Bugs column"),
                BorderLayout.CENTER);
        return header;
    }

    private JPanel buildBody() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setOpaque(true);
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        top.setOpaque(false);
        top.add(label("Project"));
        projectCombo.setPreferredSize(new Dimension(240, 28));
        top.add(projectCombo);
        searchField.putClientProperty("JTextField.placeholderText", "Search title…");
        searchField.setPreferredSize(new Dimension(160, 28));
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { applyTableFilters(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { applyTableFilters(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { applyTableFilters(); }
        });
        top.add(searchField);
        statusFilter.addActionListener(e -> applyTableFilters());
        top.add(statusFilter);
        top.add(addButton);
        top.add(saveRowButton);
        top.add(deleteButton);
        top.add(refreshButton);
        top.add(retryButton);
        top.add(hint);

        JPanel tableHost = new JPanel(new BorderLayout());
        tableHost.setOpaque(false);
        tableHost.add(new JScrollPane(table), BorderLayout.CENTER);
        tableHost.add(emptyLabel, BorderLayout.SOUTH);

        card.add(top, BorderLayout.NORTH);
        card.add(tableHost, BorderLayout.CENTER);
        card.add(progress, BorderLayout.SOUTH);
        return card;
    }

    private void showBugTicket(long bugId) {
        ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
        if (item == null) {
            return;
        }
        cancelEditing();
        restoreProjectId = item.project().getId();
        int viewRow = table.getSelectedRow();
        int modelRow = toModelRow(viewRow);
        if (modelRow >= 0) {
            restoreTestCaseId = ((Number) model.getValueAt(modelRow, COL_ID)).longValue();
        }
        showCard(CARD_TICKET);
        ticketPanel.openBug(item.project(), bugId);
    }

    /** @param modelRow table-model row (not view row) */
    private void showBugDraft(int modelRow) {
        ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
        if (item == null || modelRow < 0 || modelRow >= model.getRowCount()) {
            return;
        }
        cancelEditing();
        long caseId = ((Number) model.getValueAt(modelRow, COL_ID)).longValue();
        String caseTitle = String.valueOf(model.getValueAt(modelRow, COL_TITLE));
        String steps = String.valueOf(model.getValueAt(modelRow, COL_STEPS));
        String expected = String.valueOf(model.getValueAt(modelRow, COL_EXPECTED));
        String actual = String.valueOf(model.getValueAt(modelRow, COL_ACTUAL));
        restoreProjectId = item.project().getId();
        ProjectContext.setLastProjectId(restoreProjectId);
        restoreTestCaseId = caseId;
        selectCaseInView(caseId);
        showCard(CARD_TICKET);
        ticketPanel.openDraft(item.project(), caseId, caseTitle, steps, expected, actual);
    }

    private void closeTicket() {
        showCard(CARD_CASES);
        Long projectId = restoreProjectId;
        Long caseId = restoreTestCaseId;
        reloadAllPreserving(projectId, caseId);
    }

    private void reloadAllPreserving(Long projectId, Long caseId) {
        final int gen = ++loadGeneration;
        setBusy(true, "Loading projects…");
        SwingWorker<List<ProjectDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<ProjectDto> doInBackground() throws Exception {
                return apiClient.listProjects();
            }

            @Override
            protected void done() {
                if (gen != loadGeneration) {
                    return;
                }
                try {
                    List<ProjectDto> projects = get();
                    suppressProjectEvent = true;
                    projectCombo.removeAllItems();
                    ProjectItem select = null;
                    for (ProjectDto p : projects) {
                        ProjectItem pi = new ProjectItem(p);
                        projectCombo.addItem(pi);
                        if (projectId != null && projectId.equals(p.getId())) {
                            select = pi;
                        }
                    }
                    if (select != null) {
                        projectCombo.setSelectedItem(select);
                    } else if (projectCombo.getItemCount() > 0) {
                        projectCombo.setSelectedIndex(0);
                    }
                    suppressProjectEvent = false;
                    if (projects.isEmpty()) {
                        setProjectActionsEnabled(false);
                        clearTable();
                        hint.setText("Create a project first, then return to Test Cases.");
                        hint.setForeground(AppColors.WARNING);
                        setBusy(false, "Idle");
                    } else {
                        setProjectActionsEnabled(true);
                        reloadCasesSelecting(caseId);
                    }
                } catch (Exception ex) {
                    suppressProjectEvent = false;
                    hint.setText("Could not load projects: " + root(ex));
                    hint.setForeground(AppColors.DANGER);
                    retryButton.setVisible(true);
                    setBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    private void reloadAll() {
        reloadAllPreserving(selectedProjectId(), selectedCaseId());
    }

    private void reloadCases() {
        reloadCasesSelecting(null);
    }

    private void reloadCasesSelecting(Long selectCaseId) {
        ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
        if (item == null) {
            clearTable();
            return;
        }
        cancelEditing();
        retryButton.setVisible(false);
        final int gen = ++loadGeneration;
        setBusy(true, "Loading test cases…");
        long projectId = item.project().getId();
        Long preferCase = selectCaseId != null ? selectCaseId : restoreTestCaseId;
        SwingWorker<CasesBundle, Void> worker = new SwingWorker<>() {
            @Override
            protected CasesBundle doInBackground() throws Exception {
                JsonNode cases = apiClient.listTestCases(projectId);
                JsonNode bugs = apiClient.listBugs(projectId);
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
                    cancelEditing();
                    updatingTable = true;
                    model.setRowCount(0);
                    for (JsonNode n : bundle.cases()) {
                        long id = n.path("id").asLong();
                        model.addRow(new Object[]{
                                id,
                                n.path("title").asText(""),
                                n.path("steps").asText(""),
                                n.path("expectedResult").asText(""),
                                n.path("actualResult").asText(""),
                                toUiStatus(n.path("executionStatus").asText("NOT_RUN")),
                                bugsByCaseId.getOrDefault(id, List.of())
                        });
                    }
                    updatingTable = false;
                    applyTableFilters();
                    boolean empty = model.getRowCount() == 0;
                    emptyLabel.setVisible(empty);
                    emptyLabel.setText("No saved test cases yet");
                    if (preferCase != null) {
                        selectCaseInView(preferCase);
                    }
                    hint.setText(empty
                            ? "No saved test cases yet. Click + Add Test Case to create the first one."
                            : model.getRowCount() + " case(s). Use Bugs → Log Bug to file a ticket.");
                    hint.setForeground(empty ? AppColors.WARNING : AppColors.TEXT_SECONDARY);
                } catch (Exception ex) {
                    updatingTable = false;
                    clearTable();
                    hint.setText("Could not load test cases: " + root(ex));
                    hint.setForeground(AppColors.DANGER);
                    retryButton.setVisible(true);
                } finally {
                    if (gen == loadGeneration) {
                        setBusy(false, "Idle");
                    }
                }
            }
        };
        worker.execute();
    }

    private void refreshBugsOnly() {
        ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
        if (item == null) {
            return;
        }
        final int gen = loadGeneration;
        long projectId = item.project().getId();
        SwingWorker<BugsRefresh, Void> worker = new SwingWorker<>() {
            @Override
            protected BugsRefresh doInBackground() throws Exception {
                JsonNode bugs = apiClient.listBugs(projectId);
                Map<Long, List<BugRef>> map = new HashMap<>();
                for (JsonNode b : bugs) {
                    if (!b.hasNonNull("testCaseId")) {
                        continue;
                    }
                    long caseId = b.path("testCaseId").asLong();
                    map.computeIfAbsent(caseId, k -> new ArrayList<>())
                            .add(new BugRef(b.path("id").asLong(), b.path("publicId").asText("")));
                }
                return new BugsRefresh(map);
            }

            @Override
            protected void done() {
                if (gen != loadGeneration) {
                    return;
                }
                try {
                    BugsRefresh refresh = get();
                    bugsByCaseId.clear();
                    bugsByCaseId.putAll(refresh.bugsByCase());
                    cancelEditing();
                    updatingTable = true;
                    for (int i = 0; i < model.getRowCount(); i++) {
                        long id = ((Number) model.getValueAt(i, COL_ID)).longValue();
                        model.setValueAt(bugsByCaseId.getOrDefault(id, List.of()), i, COL_BUGS);
                    }
                    updatingTable = false;
                    table.repaint();
                } catch (Exception ignored) {
                    updatingTable = false;
                }
            }
        };
        worker.execute();
    }

    private void openAddDialog() {
        ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
        if (item == null) {
            JOptionPane.showMessageDialog(this, "Select a project first.",
                    "Add Test Case", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Window owner = javax.swing.SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner instanceof Frame f ? f : null, "Add Test Case", true);
        dialog.setLayout(new BorderLayout(8, 8));

        JLabel projectLabel = new JLabel("Project: " + item.project().getName());
        projectLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        JTextField titleField = new JTextField(36);
        JTextArea stepsField = multi(6);
        JTextArea expectedField = multi(4);

        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        form.add(projectLabel);
        form.add(label("Title"));
        form.add(titleField);
        form.add(label("Test Steps"));
        form.add(new JScrollPane(stepsField));
        form.add(label("Expected Result"));
        form.add(new JScrollPane(expectedField));

        JButton cancel = new JButton("Cancel");
        JButton save = accent("Save Test Case");
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            String title = titleField.getText().trim();
            String steps = stepsField.getText().trim();
            String expected = expectedField.getText().trim();
            if (title.isBlank() || steps.isBlank() || expected.isBlank()) {
                JOptionPane.showMessageDialog(dialog, "Title, Test Steps, and Expected Result are required.",
                        "Add Test Case", JOptionPane.WARNING_MESSAGE);
                return;
            }
            save.setEnabled(false);
            SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
                @Override
                protected JsonNode doInBackground() throws Exception {
                    ObjectNode body = apiClient.mapper().createObjectNode();
                    body.put("projectId", item.project().getId());
                    body.put("title", title);
                    body.put("steps", steps);
                    body.put("expectedResult", expected);
                    body.put("caseType", "POSITIVE");
                    body.put("priority", "MEDIUM");
                    body.put("executionStatus", "NOT_RUN");
                    return apiClient.createTestCase(body);
                }

                @Override
                protected void done() {
                    try {
                        JsonNode saved = get();
                        dialog.dispose();
                        restoreTestCaseId = saved.path("id").asLong();
                        reloadCasesSelecting(restoreTestCaseId);
                        hint.setText("Case #" + saved.path("id").asLong() + " saved as Not Run.");
                        hint.setForeground(AppColors.SUCCESS);
                    } catch (Exception ex) {
                        save.setEnabled(true);
                        JOptionPane.showMessageDialog(dialog, root(ex),
                                "Add Test Case", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(cancel);
        actions.add(save);
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.setSize(520, 520);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    /** @param modelRow table-model row index */
    private void saveModelRow(int modelRow, boolean statusOnly) {
        if (modelRow < 0 || modelRow >= model.getRowCount()) {
            return;
        }
        ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
        if (item == null) {
            return;
        }
        long id = ((Number) model.getValueAt(modelRow, COL_ID)).longValue();
        String title = String.valueOf(model.getValueAt(modelRow, COL_TITLE)).trim();
        String steps = String.valueOf(model.getValueAt(modelRow, COL_STEPS)).trim();
        String expected = String.valueOf(model.getValueAt(modelRow, COL_EXPECTED)).trim();
        String actual = String.valueOf(model.getValueAt(modelRow, COL_ACTUAL)).trim();
        String uiStatus = String.valueOf(model.getValueAt(modelRow, COL_STATUS)).trim();
        String apiStatus = toApiStatus(uiStatus);

        if (title.isBlank() || steps.isBlank() || expected.isBlank()) {
            JOptionPane.showMessageDialog(this, "Title, Steps, and Expected Result are required.",
                    "Save", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if ("FAIL".equals(apiStatus) && actual.isBlank()) {
            JOptionPane.showMessageDialog(this,
                    "Enter an Actual Result note before marking Failed.",
                    "Save", JOptionPane.WARNING_MESSAGE);
            if (statusOnly) {
                updatingTable = true;
                model.setValueAt("Not Run", modelRow, COL_STATUS);
                updatingTable = false;
                refreshBugsCellModel(modelRow);
            }
            return;
        }

        final int gen = loadGeneration;
        setBusy(true, "Saving…");
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                ObjectNode body = apiClient.mapper().createObjectNode();
                body.put("projectId", item.project().getId());
                body.put("title", title);
                body.put("steps", steps);
                body.put("expectedResult", expected);
                body.put("caseType", "POSITIVE");
                body.put("priority", "MEDIUM");
                body.put("executionStatus", apiStatus);
                body.put("actualResult", actual);
                return apiClient.updateTestCase(id, body);
            }

            @Override
            protected void done() {
                if (gen != loadGeneration) {
                    return;
                }
                try {
                    JsonNode saved = get();
                    updatingTable = true;
                    model.setValueAt(saved.path("title").asText(title), modelRow, COL_TITLE);
                    model.setValueAt(saved.path("steps").asText(steps), modelRow, COL_STEPS);
                    model.setValueAt(saved.path("expectedResult").asText(expected), modelRow, COL_EXPECTED);
                    model.setValueAt(saved.path("actualResult").asText(actual), modelRow, COL_ACTUAL);
                    model.setValueAt(toUiStatus(saved.path("executionStatus").asText(apiStatus)), modelRow, COL_STATUS);
                    updatingTable = false;
                    refreshBugsCellModel(modelRow);
                    if (saved.path("changedByDeveloper").asBoolean(false)) {
                        hint.setText("Case #" + id + " saved · changed by Developer ("
                                + saved.path("lastUpdatedByName").asText("Developer") + ").");
                        hint.setForeground(AppColors.WARNING);
                    } else {
                        hint.setText("Case #" + id + " saved (" + toUiStatus(apiStatus) + ").");
                        hint.setForeground(AppColors.SUCCESS);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(SidebarSavedTestCasesPanel.this, root(ex),
                            "Save", JOptionPane.ERROR_MESSAGE);
                    reloadCases();
                } finally {
                    if (gen == loadGeneration) {
                        setBusy(false, "Idle");
                    }
                }
            }
        };
        worker.execute();
    }

    private List<BugRef> bugsForModelRow(int modelRow) {
        if (modelRow < 0 || modelRow >= model.getRowCount()) {
            return List.of();
        }
        Object val = model.getValueAt(modelRow, COL_BUGS);
        if (val instanceof List<?> list) {
            List<BugRef> out = new ArrayList<>();
            for (Object o : list) {
                if (o instanceof BugRef ref) {
                    out.add(ref);
                }
            }
            return out;
        }
        long caseId = ((Number) model.getValueAt(modelRow, COL_ID)).longValue();
        return bugsByCaseId.getOrDefault(caseId, List.of());
    }

    private boolean isFailedStatusModel(int modelRow) {
        if (modelRow < 0 || modelRow >= model.getRowCount()) {
            return false;
        }
        return "Failed".equals(String.valueOf(model.getValueAt(modelRow, COL_STATUS)).trim());
    }

    private void refreshBugsCellModel(int modelRow) {
        int viewRow = toViewRow(modelRow);
        if (viewRow < 0) {
            return;
        }
        if (table.isEditing() && table.getEditingColumn() == COL_BUGS && table.getEditingRow() == viewRow) {
            table.getCellEditor().cancelCellEditing();
        }
        table.repaint(table.getCellRect(viewRow, COL_BUGS, false));
    }

    private JPanel buildBugsCellForModel(int modelRow, boolean interactive) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        panel.setOpaque(true);
        panel.setBackground(table.getBackground());

        if (isFailedStatusModel(modelRow) && !UserSession.isDeveloper()) {
            JButton log = new JButton("Log Bug");
            log.setFont(log.getFont().deriveFont(Font.PLAIN, 11f));
            log.setFocusable(false);
            if (interactive) {
                log.addActionListener(e -> {
                    cancelEditing();
                    showBugDraft(modelRow);
                });
            }
            panel.add(log);
        }

        List<BugRef> refs = bugsForModelRow(modelRow);
        if (refs.isEmpty()) {
            return panel;
        }
        if (refs.size() == 1) {
            panel.add(bugLink(refs.get(0), modelRow, interactive));
        } else {
            panel.add(bugLink(refs.get(0), modelRow, interactive));
            JLabel viewAll = new JLabel("<html><a href='#'>View all</a></html>");
            viewAll.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            viewAll.setForeground(AppColors.ACCENT);
            if (interactive) {
                viewAll.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        cancelEditing();
                        showViewAllBugs(modelRow, refs);
                    }
                });
            }
            panel.add(viewAll);
        }
        return panel;
    }

    private JLabel bugLink(BugRef ref, int modelRow, boolean interactive) {
        JLabel link = new JLabel("<html><a href='#'>" + ref.publicId() + "</a></html>");
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.setForeground(AppColors.ACCENT);
        if (interactive) {
            link.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    cancelEditing();
                    restoreTestCaseId = ((Number) model.getValueAt(modelRow, COL_ID)).longValue();
                    selectCaseInView(restoreTestCaseId);
                    showBugTicket(ref.id());
                }
            });
        }
        return link;
    }

    private void showViewAllBugs(int modelRow, List<BugRef> refs) {
        String[] labels = refs.stream()
                .map(r -> r.publicId() + " (#" + r.id() + ")")
                .toArray(String[]::new);
        String pick = (String) JOptionPane.showInputDialog(
                this,
                "Linked bug tickets for this test case:",
                "View all bugs",
                JOptionPane.PLAIN_MESSAGE,
                null,
                labels,
                labels[0]
        );
        if (pick == null) {
            return;
        }
        int idx = -1;
        for (int i = 0; i < labels.length; i++) {
            if (labels[i].equals(pick)) {
                idx = i;
                break;
            }
        }
        if (idx < 0) {
            return;
        }
        restoreTestCaseId = ((Number) model.getValueAt(modelRow, COL_ID)).longValue();
        selectCaseInView(restoreTestCaseId);
        showBugTicket(refs.get(idx).id());
    }

    private class BugsCellRenderer implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column
        ) {
            int modelRow = table.convertRowIndexToModel(row);
            JPanel panel = buildBugsCellForModel(modelRow, false);
            if (isSelected) {
                panel.setBackground(table.getSelectionBackground());
            }
            return panel;
        }
    }

    private class BugsCellEditor extends AbstractCellEditor implements TableCellEditor {
        private JPanel editor;
        private int editingModelRow = -1;

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean isSelected, int row, int column
        ) {
            editingModelRow = table.convertRowIndexToModel(row);
            editor = buildBugsCellForModel(editingModelRow, true);
            return editor;
        }

        @Override
        public Object getCellEditorValue() {
            return bugsForModelRow(editingModelRow >= 0 ? editingModelRow : 0);
        }
    }

    private void clearTable() {
        cancelEditing();
        updatingTable = true;
        model.setRowCount(0);
        updatingTable = false;
        emptyLabel.setVisible(true);
        emptyLabel.setText("No saved test cases yet");
        bugsByCaseId.clear();
    }

    private void setProjectActionsEnabled(boolean enabled) {
        addButton.setEnabled(enabled);
        saveRowButton.setEnabled(enabled);
        deleteButton.setEnabled(enabled);
        addButton.setVisible(true);
        saveRowButton.setVisible(true);
        deleteButton.setVisible(true);
        projectCombo.setEnabled(enabled);
    }

    private void deleteSelectedCase() {
        int viewRow = table.getSelectedRow();
        int modelRow = toModelRow(viewRow);
        if (modelRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a test case first.",
                    "Delete", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (UserSession.isDeveloper()) {
            JOptionPane.showMessageDialog(this,
                    "Only testers can delete test cases.",
                    "Delete", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        long id = ((Number) model.getValueAt(modelRow, COL_ID)).longValue();
        String title = String.valueOf(model.getValueAt(modelRow, COL_TITLE));
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Permanently delete case #" + id + "?\n" + title
                        + "\n\nLinked bugs stay in Track Bugs but lose this case link.",
                "Confirm delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        cancelEditing();
        final int gen = loadGeneration;
        setBusy(true, "Deleting…");
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                apiClient.deleteTestCase(id);
                return null;
            }

            @Override
            protected void done() {
                if (gen != loadGeneration) {
                    return;
                }
                try {
                    get();
                    ProjectContext.markBugsChanged();
                    restoreTestCaseId = null;
                    hint.setText("Case #" + id + " deleted.");
                    hint.setForeground(AppColors.SUCCESS);
                    reloadCases();
                } catch (Exception ex) {
                    hint.setText("Delete failed: " + root(ex));
                    hint.setForeground(AppColors.DANGER);
                    JOptionPane.showMessageDialog(SidebarSavedTestCasesPanel.this, root(ex),
                            "Delete", JOptionPane.ERROR_MESSAGE);
                    setBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    private void setBusy(boolean busy, String msg) {
        progress.setVisible(busy);
        progress.setIndeterminate(busy);
        progress.setStringPainted(true);
        progress.setString(msg);
        boolean projectReady = !busy && projectCombo.getSelectedItem() != null;
        addButton.setEnabled(projectReady);
        saveRowButton.setEnabled(projectReady);
        deleteButton.setEnabled(projectReady && !UserSession.isDeveloper());
        addButton.setVisible(true);
        saveRowButton.setVisible(true);
        deleteButton.setVisible(true);
        refreshButton.setEnabled(!busy);
        retryButton.setEnabled(!busy);
        projectCombo.setEnabled(!busy);
        // Keep the table interactive during loads so controls never "disappear".
        table.setEnabled(true);
        table.setCursor(Cursor.getDefaultCursor());
        if (busy) {
            hint.setText(msg);
            hint.setForeground(AppColors.WARNING);
        }
    }

    private Long selectedProjectId() {
        ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
        return item == null ? null : item.project().getId();
    }

    private Long selectedCaseId() {
        int viewRow = table.getSelectedRow();
        int modelRow = toModelRow(viewRow);
        if (modelRow < 0) {
            return restoreTestCaseId;
        }
        return ((Number) model.getValueAt(modelRow, COL_ID)).longValue();
    }

    private static String toUiStatus(String api) {
        return switch (api == null ? "" : api) {
            case "PASS" -> "Passed";
            case "FAIL" -> "Failed";
            case "SKIPPED" -> "Skipped";
            default -> "Not Run";
        };
    }

    private static String toApiStatus(String ui) {
        return switch (ui == null ? "" : ui) {
            case "Passed" -> "PASS";
            case "Failed" -> "FAIL";
            case "Skipped" -> "SKIPPED";
            default -> "NOT_RUN";
        };
    }

    private static JTextArea multi(int rows) {
        JTextArea a = new JTextArea(rows, 40);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        return a;
    }

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 12f));
        l.setForeground(AppColors.TEXT_SECONDARY);
        return l;
    }

    private static JButton accent(String text) {
        return com.aitestpro.desktop.ui.components.UiKit.primaryButton(text);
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

    private record ProjectItem(ProjectDto project) {
        @Override
        public String toString() {
            return project.getName();
        }
    }

    private record BugRef(long id, String publicId) {
    }

    private record CasesBundle(JsonNode cases, Map<Long, List<BugRef>> bugsByCase) {
    }

    private record BugsRefresh(Map<Long, List<BugRef>> bugsByCase) {
    }
}
