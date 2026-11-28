package com.aitestpro.desktop.ui.datamanagement;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.api.UserDto;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.fasterxml.jackson.databind.JsonNode;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Data Management — active projects, recycle bin, MySQL verification, operation history.
 * Phase 1 focuses on PROJECT records.
 */
public class DataManagementPanel extends JPanel {

    private final BackendApiClient apiClient;

    private final DefaultTableModel activeModel;
    private final DefaultTableModel recycleModel;
    private final DefaultTableModel opsModel;
    private final JTable activeTable;
    private final JTable recycleTable;
    private final JTable opsTable;
    private final TableRowSorter<DefaultTableModel> activeSorter;
    private final TableRowSorter<DefaultTableModel> recycleSorter;

    private final JTextField searchField;
    private final JLabel statusLabel;
    private final JTextArea verificationArea;

    private final JButton refreshButton;
    private final JButton viewButton;
    private final JButton softDeleteButton;
    private final JButton restoreButton;
    private final JButton permanentDeleteButton;
    private final JButton verifyButton;

    private final List<ProjectDto> activeProjects = new ArrayList<>();
    private final List<ProjectDto> deletedProjects = new ArrayList<>();
    private Long currentUserId;
    private int currentTab;

    public DataManagementPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout(0, 0));
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        refreshButton = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Refresh");
        viewButton = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("View");
        softDeleteButton = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Soft Delete");
        restoreButton = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Restore");
        permanentDeleteButton = com.aitestpro.desktop.ui.components.UiKit.dangerButton("Permanently Delete");
        verifyButton = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Verify Record in MySQL");
        searchField = new JTextField();
        statusLabel = new JLabel(" ");
        verificationArea = new JTextArea(12, 40);
        verificationArea.setEditable(false);
        verificationArea.setLineWrap(true);
        verificationArea.setWrapStyleWord(true);

        String[] columns = {"ID", "Type", "Name", "Created", "Updated", "Deletion Status"};
        activeModel = readOnlyModel(columns);
        recycleModel = readOnlyModel(columns);
        opsModel = readOnlyModel(new String[]{"When", "Operation", "Type", "ID", "Name", "By", "Details"});

        activeTable = buildTable(activeModel);
        recycleTable = buildTable(recycleModel);
        opsTable = buildTable(opsModel);
        activeSorter = new TableRowSorter<>(activeModel);
        recycleSorter = new TableRowSorter<>(recycleModel);
        activeTable.setRowSorter(activeSorter);
        recycleTable.setRowSorter(recycleSorter);

        add(buildHeader(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Active Records", wrapTable(activeTable));
        tabs.addTab("Recycle Bin", wrapTable(recycleTable));
        tabs.addTab("Database Verification", buildVerificationTab());
        tabs.addTab("Data Operations History", wrapTable(opsTable));
        tabs.addChangeListener(e -> {
            currentTab = tabs.getSelectedIndex();
            updateActionEnablement();
            if (currentTab == 2) {
                loadVerification();
            }
        });
        add(tabs, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        south.add(statusLabel, BorderLayout.WEST);
        south.add(buildActions(), BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });
        refreshButton.addActionListener(e -> reloadAll());
        viewButton.addActionListener(e -> viewSelected());
        softDeleteButton.addActionListener(e -> softDeleteSelected());
        restoreButton.addActionListener(e -> restoreSelected());
        permanentDeleteButton.addActionListener(e -> permanentDeleteSelected());
        verifyButton.addActionListener(e -> verifySelected());

        activeTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateActionEnablement();
            }
        });
        recycleTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateActionEnablement();
            }
        });

        updateActionEnablement();
        reloadAll();
    }

    private DefaultTableModel readOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable buildTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        com.aitestpro.desktop.ui.components.UiKit.styleTableDefaults(table);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setFillsViewportHeight(true);
        return table;
    }

    private JScrollPane wrapTable(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        return scroll;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));

        header.add(com.aitestpro.desktop.ui.components.UiKit.pageHeader(
                "Data Management",
                "Projects · MySQL CRUD · Recycle Bin · Verification"), BorderLayout.WEST);

        JPanel right = new JPanel(new BorderLayout(8, 0));
        right.setOpaque(false);
        searchField.putClientProperty("JTextField.placeholderText", "Search by name...");
        searchField.setColumns(22);
        right.add(searchField, BorderLayout.CENTER);
        right.add(refreshButton, BorderLayout.EAST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(viewButton);
        actions.add(verifyButton);
        actions.add(softDeleteButton);
        actions.add(restoreButton);
        actions.add(permanentDeleteButton);
        return actions;
    }

    private JPanel buildVerificationTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(AppColors.CARD_BG);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JLabel hint = new JLabel("Connection status and table counts (no passwords shown).");
        hint.setForeground(AppColors.TEXT_SECONDARY);
        JButton check = new JButton("Refresh verification");
        check.addActionListener(e -> loadVerification());
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(hint, BorderLayout.WEST);
        top.add(check, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(verificationArea), BorderLayout.CENTER);
        return panel;
    }

    private void applyFilter() {
        String text = searchField.getText().trim();
        RowFilter<DefaultTableModel, Object> filter = text.isEmpty()
                ? null
                : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(text), 2);
        activeSorter.setRowFilter(filter);
        recycleSorter.setRowFilter(filter);
    }

    private void setBusy(boolean busy) {
        refreshButton.setEnabled(!busy);
        viewButton.setEnabled(!busy);
        softDeleteButton.setEnabled(!busy);
        restoreButton.setEnabled(!busy);
        permanentDeleteButton.setEnabled(!busy);
        verifyButton.setEnabled(!busy);
        if (!busy) {
            updateActionEnablement();
        }
    }

    private void updateActionEnablement() {
        boolean activeSelected = currentTab == 0 && activeTable.getSelectedRow() >= 0;
        boolean recycleSelected = currentTab == 1 && recycleTable.getSelectedRow() >= 0;
        softDeleteButton.setEnabled(activeSelected);
        restoreButton.setEnabled(recycleSelected);
        permanentDeleteButton.setEnabled(recycleSelected);
        viewButton.setEnabled(activeSelected || recycleSelected);
        verifyButton.setEnabled(activeSelected || recycleSelected || currentTab == 2);
    }

    private void reloadAll() {
        setBusy(true);
        statusLabel.setText("Loading from MySQL...");
        SwingWorker<Bundle, Void> worker = new SwingWorker<>() {
            @Override
            protected Bundle doInBackground() throws Exception {
                List<UserDto> users = apiClient.listUsers();
                List<ProjectDto> active = apiClient.listProjects();
                List<ProjectDto> deleted = apiClient.listDeletedProjects();
                JsonNode ops = apiClient.listDataOperations();
                return new Bundle(users, active, deleted, ops);
            }

            @Override
            protected void done() {
                try {
                    Bundle bundle = get();
                    currentUserId = bundle.users().isEmpty() ? null : bundle.users().getFirst().getId();
                    activeProjects.clear();
                    activeProjects.addAll(bundle.active());
                    deletedProjects.clear();
                    deletedProjects.addAll(bundle.deleted());
                    fillProjectTable(activeModel, activeProjects, "ACTIVE");
                    fillProjectTable(recycleModel, deletedProjects, "SOFT_DELETED");
                    fillOps(bundle.ops());
                    statusLabel.setText("Active: " + activeProjects.size()
                            + "  ·  Recycle Bin: " + deletedProjects.size()
                            + "  ·  LIVE MySQL");
                } catch (Exception ex) {
                    statusLabel.setText("Load failed");
                    JOptionPane.showMessageDialog(DataManagementPanel.this, rootMessage(ex), "Load failed", JOptionPane.ERROR_MESSAGE);
                } finally {
                    setBusy(false);
                }
            }
        };
        worker.execute();
    }

    private void fillProjectTable(DefaultTableModel model, List<ProjectDto> projects, String deletionStatus) {
        model.setRowCount(0);
        for (ProjectDto p : projects) {
            model.addRow(new Object[]{
                    p.getId(),
                    "PROJECT",
                    p.getName(),
                    p.getCreatedAt(),
                    p.getUpdatedAt(),
                    deletionStatus
            });
        }
    }

    private void fillOps(JsonNode ops) {
        opsModel.setRowCount(0);
        for (JsonNode node : asArray(ops)) {
            opsModel.addRow(new Object[]{
                    node.path("createdAt").asText(""),
                    node.path("operation").asText(""),
                    node.path("recordType").asText(""),
                    node.path("recordId").asLong(),
                    node.path("recordName").asText(""),
                    node.path("performedByUsername").asText("—"),
                    node.path("details").asText("")
            });
        }
    }

    private void loadVerification() {
        setBusy(true);
        verificationArea.setText("Checking MySQL...");
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.getDatabaseVerification();
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    JsonNode v = get();
                    StringBuilder sb = new StringBuilder();
                    sb.append("Connection: ").append(v.path("connectionStatus").asText()).append('\n');
                    sb.append("Connected: ").append(v.path("connected").asBoolean()).append('\n');
                    sb.append("Database: ").append(v.path("databaseName").asText()).append('\n');
                    sb.append("Checked at: ").append(v.path("checkedAt").asText()).append("\n\n");
                    sb.append("Tables:\n");
                    for (JsonNode t : asArray(v.path("tables"))) {
                        sb.append("  • ").append(t.asText()).append('\n');
                    }
                    sb.append("\nRecord counts:\n");
                    JsonNode counts = v.path("recordCounts");
                    if (counts.isObject()) {
                        Iterator<Map.Entry<String, JsonNode>> fields = counts.fields();
                        while (fields.hasNext()) {
                            Map.Entry<String, JsonNode> e = fields.next();
                            sb.append("  • ").append(e.getKey()).append(": ").append(e.getValue().asLong()).append('\n');
                        }
                    }
                    sb.append("\nLast successful operation:\n  ")
                            .append(v.path("lastSuccessfulOperation").asText("None")).append('\n');
                    if (v.hasNonNull("lastSuccessfulOperationAt")) {
                        sb.append("  at ").append(v.path("lastSuccessfulOperationAt").asText()).append('\n');
                    }
                    if (v.hasNonNull("lastDatabaseError")) {
                        sb.append("\nLast database error:\n  ").append(v.path("lastDatabaseError").asText());
                    }
                    verificationArea.setText(sb.toString());
                    statusLabel.setText("Verification refreshed");
                } catch (Exception ex) {
                    verificationArea.setText("Verification failed:\n" + rootMessage(ex));
                    statusLabel.setText("Verification failed");
                }
            }
        };
        worker.execute();
    }

    private Long selectedIdFrom(JTable table, DefaultTableModel model) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return ((Number) model.getValueAt(modelRow, 0)).longValue();
    }

    private String selectedNameFrom(JTable table, DefaultTableModel model) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return String.valueOf(model.getValueAt(modelRow, 2));
    }

    private void viewSelected() {
        Long id = currentTab == 1
                ? selectedIdFrom(recycleTable, recycleModel)
                : selectedIdFrom(activeTable, activeModel);
        if (id == null) {
            return;
        }
        ProjectDto project = findProject(id);
        if (project == null) {
            return;
        }
        String msg = "ID: " + project.getId()
                + "\nName: " + project.getName()
                + "\nWebsite: " + blank(project.getWebsiteUrl())
                + "\nStatus: " + project.getStatus()
                + "\nDeleted: " + project.isDeleted()
                + "\nCreated: " + project.getCreatedAt()
                + "\nUpdated: " + project.getUpdatedAt()
                + "\n\n" + blank(project.getDescription());
        JOptionPane.showMessageDialog(this, msg, "View project", JOptionPane.INFORMATION_MESSAGE);
    }

    private ProjectDto findProject(Long id) {
        for (ProjectDto p : activeProjects) {
            if (p.getId().equals(id)) {
                return p;
            }
        }
        for (ProjectDto p : deletedProjects) {
            if (p.getId().equals(id)) {
                return p;
            }
        }
        return null;
    }

    private void softDeleteSelected() {
        Long id = selectedIdFrom(activeTable, activeModel);
        if (id == null || currentUserId == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Soft-delete PROJECT #" + id + "?\nIt will move to the Recycle Bin (still in MySQL).",
                "Soft Delete",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        setBusy(true);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                try {
                    apiClient.softDeleteProject(id, currentUserId);
                } catch (ApiException ex) {
                    if (ex.getStatusCode() == 404) {
                        return null; // already gone — refresh UI
                    }
                    throw ex;
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusLabel.setText("Soft-deleted #" + id);
                    reloadAll();
                } catch (Exception ex) {
                    setBusy(false);
                    reloadAll();
                    JOptionPane.showMessageDialog(DataManagementPanel.this, rootMessage(ex), "Soft delete failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void restoreSelected() {
        Long id = selectedIdFrom(recycleTable, recycleModel);
        if (id == null) {
            return;
        }
        setBusy(true);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                apiClient.restoreProject(id);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusLabel.setText("Restored #" + id);
                    reloadAll();
                } catch (Exception ex) {
                    setBusy(false);
                    JOptionPane.showMessageDialog(DataManagementPanel.this, rootMessage(ex), "Restore failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void permanentDeleteSelected() {
        Long id = selectedIdFrom(recycleTable, recycleModel);
        String name = selectedNameFrom(recycleTable, recycleModel);
        if (id == null || name == null || currentUserId == null) {
            return;
        }
        setBusy(true);
        SwingWorker<JsonNode, Void> prep = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.getProjectRelatedCounts(id);
            }

            @Override
            protected void done() {
                try {
                    JsonNode related = get();
                    StringBuilder warn = new StringBuilder();
                    warn.append("PERMANENT DELETE cannot be undone.\n\n");
                    warn.append("Project #").append(id).append(" — ").append(name).append("\n\n");
                    warn.append("Related records that will also be removed (FK CASCADE):\n");
                    if (related.isObject()) {
                        Iterator<Map.Entry<String, JsonNode>> fields = related.fields();
                        while (fields.hasNext()) {
                            Map.Entry<String, JsonNode> e = fields.next();
                            warn.append("  • ").append(e.getKey()).append(": ").append(e.getValue().asLong()).append('\n');
                        }
                    }
                    warn.append("\nClick Yes only if you understand this.");
                    int first = JOptionPane.showConfirmDialog(
                            DataManagementPanel.this,
                            warn.toString(),
                            "Permanent delete — warning",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.WARNING_MESSAGE
                    );
                    if (first != JOptionPane.YES_OPTION) {
                        setBusy(false);
                        return;
                    }
                    String typed = JOptionPane.showInputDialog(
                            DataManagementPanel.this,
                            "Type the exact project name to confirm permanent deletion:\n" + name,
                            "Second confirmation",
                            JOptionPane.WARNING_MESSAGE
                    );
                    if (typed == null || !typed.equals(name)) {
                        setBusy(false);
                        JOptionPane.showMessageDialog(
                                DataManagementPanel.this,
                                "Name did not match. Permanent delete cancelled.",
                                "Cancelled",
                                JOptionPane.INFORMATION_MESSAGE
                        );
                        return;
                    }
                    executePermanentDelete(id, name);
                } catch (Exception ex) {
                    setBusy(false);
                    JOptionPane.showMessageDialog(DataManagementPanel.this, rootMessage(ex), "Permanent delete failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        prep.execute();
    }

    private void executePermanentDelete(Long id, String name) {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                apiClient.permanentDeleteProject(id, currentUserId, name, true);
                JsonNode verify = apiClient.verifyProjectInMysql(id);
                if (verify.path("exists").asBoolean(true)) {
                    throw new ApiException("Record still exists in MySQL after permanent delete");
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusLabel.setText("Permanently deleted #" + id + " (verified absent)");
                    reloadAll();
                } catch (Exception ex) {
                    setBusy(false);
                    JOptionPane.showMessageDialog(DataManagementPanel.this, rootMessage(ex), "Permanent delete failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void verifySelected() {
        if (currentTab == 2) {
            loadVerification();
            return;
        }
        Long id = currentTab == 1
                ? selectedIdFrom(recycleTable, recycleModel)
                : selectedIdFrom(activeTable, activeModel);
        if (id == null) {
            JOptionPane.showMessageDialog(this, "Select a record first.", "Verify", JOptionPane.WARNING_MESSAGE);
            return;
        }
        setBusy(true);
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.verifyProjectInMysql(id);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    JsonNode result = get();
                    StringBuilder msg = new StringBuilder();
                    msg.append("Exists: ").append(result.path("exists").asBoolean()).append('\n');
                    msg.append("Status: ").append(result.path("deletionStatus").asText()).append('\n');
                    msg.append("Database: ").append(result.path("databaseName").asText()).append('\n');
                    msg.append("Table: ").append(result.path("tableName").asText()).append('\n');
                    if (result.has("record") && !result.path("record").isNull()) {
                        JsonNode r = result.path("record");
                        msg.append("\nStored values:\n");
                        msg.append("  ID: ").append(r.path("id").asText()).append('\n');
                        msg.append("  Name: ").append(r.path("name").asText()).append('\n');
                        msg.append("  Website: ").append(r.path("websiteUrl").asText("—")).append('\n');
                        msg.append("  Status: ").append(r.path("status").asText()).append('\n');
                        msg.append("  Updated: ").append(r.path("updatedAt").asText());
                    }
                    statusLabel.setText("Verified #" + id);
                    JOptionPane.showMessageDialog(DataManagementPanel.this, msg.toString(), "MySQL verification", JOptionPane.INFORMATION_MESSAGE);
                    reloadAll();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DataManagementPanel.this, rootMessage(ex), "Verify failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private Iterable<JsonNode> asArray(JsonNode root) {
        if (root != null && root.isArray()) {
            return root;
        }
        return List.of();
    }

    private String blank(String value) {
        return value == null || value.isBlank() ? "—" : value;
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

    private record Bundle(List<UserDto> users, List<ProjectDto> active, List<ProjectDto> deleted, JsonNode ops) {
    }
}
