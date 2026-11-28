package com.aitestpro.desktop.ui.requirements;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.api.RequirementDto;
import com.aitestpro.desktop.api.UserDto;
import com.aitestpro.desktop.ui.components.UiKit;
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
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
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
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Requirement Management — live MySQL via Spring Boot.
 * Project dropdown uses the same {@code GET /api/projects} source as Testing Sessions.
 */
public class RequirementsPanel extends JPanel {

    private final BackendApiClient apiClient;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> projectFilter;
    private final JComboBox<ProjectItem> projectCombo;
    private final JButton retryProjectsButton;
    private final JButton refreshButton;
    private final JButton saveButton;
    private final JButton deleteButton;
    private final JButton newButton;
    private final JLabel statusLabel;

    private JTextField titleField;
    private JTextArea descriptionArea;
    private JComboBox<String> priorityCombo;
    private JComboBox<String> statusCombo;
    private JLabel formHint;

    private List<ProjectDto> projects = new ArrayList<>();
    private List<RequirementDto> requirements = new ArrayList<>();
    private final Map<Long, String> projectNames = new HashMap<>();
    private Long currentUserId;
    private Long selectedRequirementId;
    private boolean projectsLoadFailed;
    private boolean busy;

    public RequirementsPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        statusLabel = new JLabel("Loading projects…");
        formHint = new JLabel("Select a row or click New Requirement");
        projectCombo = new JComboBox<>();
        projectFilter = new JComboBox<>(new String[]{"All projects"});
        retryProjectsButton = UiKit.secondaryButton("Retry");
        refreshButton = UiKit.secondaryButton("Refresh");
        newButton = UiKit.primaryButton("New Requirement");
        saveButton = UiKit.primaryButton("Save");
        deleteButton = UiKit.secondaryButton("Delete");
        retryProjectsButton.setVisible(false);

        String[] columns = {"ID", "Project", "Title", "Priority", "Status", "Version"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        UiKit.styleTableDefaults(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(
                    JTable t, Object value, boolean isSelected, boolean hasFocus, int row, int column
            ) {
                java.awt.Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                String text = value == null ? "" : String.valueOf(value);
                setToolTipText(text.isBlank() ? null : text);
                if (column == 4 && !isSelected) {
                    setForeground(AppColors.statusColor(text));
                    setFont(getFont().deriveFont(Font.BOLD));
                } else if (!isSelected) {
                    setForeground(AppColors.TEXT_PRIMARY);
                }
                return c;
            }
        });
        sorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(sorter);

        add(buildHeader(), BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildListCard(), buildFormCard());
        split.setResizeWeight(0.60);
        split.setBorder(null);
        split.setDividerSize(10);
        add(split, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedIntoForm();
            }
        });
        projectFilter.addActionListener(e -> applyFilters());
        searchField.getDocument().addDocumentListener(simpleFilterListener());
        newButton.addActionListener(e -> clearFormForCreate());
        saveButton.addActionListener(e -> saveRequirement());
        deleteButton.addActionListener(e -> deleteSelected());
        refreshButton.addActionListener(e -> reloadAll());
        retryProjectsButton.addActionListener(e -> reloadAll());
    }

    /** Called when the Requirements screen is shown — refreshes projects without app restart. */
    public void onActivated() {
        reloadAll();
    }

    private JPanel buildHeader() {
        JPanel header = UiKit.pageHeader(
                "Requirements",
                "Enter and manage software requirements · linked to live Projects");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 13f));
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        actions.add(statusLabel);
        actions.add(retryProjectsButton);
        actions.add(refreshButton);
        actions.add(newButton);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildListCard() {
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));

        JPanel listCard = new JPanel(new BorderLayout(0, 12));
        listCard.setBackground(AppColors.CARD_BG);
        listCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));

        JPanel filterRow = new JPanel(new BorderLayout(10, 0));
        filterRow.setOpaque(false);
        JLabel listTitle = new JLabel("Requirements  ·  live from MySQL");
        listTitle.setFont(listTitle.getFont().deriveFont(Font.BOLD, 14f));
        listTitle.setForeground(AppColors.TEXT_PRIMARY);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        searchField.putClientProperty("JTextField.placeholderText", "Search title...");
        filters.add(new JLabel("Project:"));
        filters.add(projectFilter);
        filters.add(searchField);

        filterRow.add(listTitle, BorderLayout.WEST);
        filterRow.add(filters, BorderLayout.EAST);
        listCard.add(filterRow, BorderLayout.NORTH);
        listCard.add(tableScroll, BorderLayout.CENTER);
        return listCard;
    }

    private JPanel buildFormCard() {
        JPanel formCard = new JPanel(new BorderLayout(0, 12));
        formCard.setBackground(AppColors.CARD_BG);
        formCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));
        formCard.setPreferredSize(new Dimension(380, 0));

        JLabel formTitle = new JLabel("Requirement details");
        formTitle.setFont(formTitle.getFont().deriveFont(Font.BOLD, 15f));
        formTitle.setForeground(AppColors.TEXT_PRIMARY);
        formHint.setForeground(AppColors.TEXT_SECONDARY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 8, 0);

        titleField = new JTextField();
        descriptionArea = new JTextArea(10, 24);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setFont(descriptionArea.getFont().deriveFont(13.5f));
        priorityCombo = new JComboBox<>(new String[]{"LOW", "MEDIUM", "HIGH", "CRITICAL"});
        statusCombo = new JComboBox<>(new String[]{"DRAFT", "ACTIVE", "DEPRECATED"});

        int row = 0;
        gbc.gridy = row++;
        fields.add(label("Project"), gbc);
        gbc.gridy = row++;
        fields.add(projectCombo, gbc);
        gbc.gridy = row++;
        fields.add(label("Title"), gbc);
        gbc.gridy = row++;
        fields.add(titleField, gbc);
        gbc.gridy = row++;
        fields.add(label("Description"), gbc);
        gbc.gridy = row++;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        fields.add(new JScrollPane(descriptionArea), gbc);
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridy = row++;
        fields.add(label("Priority"), gbc);
        gbc.gridy = row++;
        fields.add(priorityCombo, gbc);
        gbc.gridy = row++;
        fields.add(label("Status"), gbc);
        gbc.gridy = row++;
        fields.add(statusCombo, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(deleteButton);
        buttons.add(saveButton);

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        formTitle.setAlignmentX(LEFT_ALIGNMENT);
        formHint.setAlignmentX(LEFT_ALIGNMENT);
        north.add(formTitle);
        north.add(Box.createVerticalStrut(4));
        north.add(formHint);

        formCard.add(north, BorderLayout.NORTH);
        formCard.add(fields, BorderLayout.CENTER);
        formCard.add(buttons, BorderLayout.SOUTH);
        return formCard;
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(AppColors.TEXT_SECONDARY);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        return label;
    }

    private DocumentListener simpleFilterListener() {
        return new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilters();
            }
        };
    }

    private void applyFilters() {
        String project = String.valueOf(projectFilter.getSelectedItem());
        String text = searchField.getText().trim();
        List<RowFilter<Object, Object>> filters = new ArrayList<>();
        if (project != null && !project.isBlank() && !"All projects".equals(project)
                && !"No projects yet".equals(project)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(project) + "$", 1));
        }
        if (!text.isEmpty()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(text), 2));
        }
        if (filters.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.andFilter(filters));
        }
    }

    private void reloadAll() {
        setBusy(true);
        statusLabel.setText("Loading projects…");
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        retryProjectsButton.setVisible(false);
        projectsLoadFailed = false;

        SwingWorker<LoadBundle, Void> worker = new SwingWorker<>() {
            @Override
            protected LoadBundle doInBackground() throws Exception {
                List<UserDto> users = apiClient.listUsers();
                // Same active project source as Testing Sessions
                List<ProjectDto> projectList = apiClient.listProjects();
                List<RequirementDto> allReqs = new ArrayList<>();
                Map<Long, String> names = new HashMap<>();
                for (ProjectDto p : projectList) {
                    names.put(p.getId(), p.getName());
                    List<RequirementDto> forProject = apiClient.listRequirements(p.getId());
                    for (RequirementDto r : forProject) {
                        r.setProjectName(p.getName());
                        allReqs.add(r);
                    }
                }
                return new LoadBundle(users, projectList, allReqs, names);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    LoadBundle bundle = get();
                    if (bundle.users().isEmpty()) {
                        statusLabel.setText("No users — create a user via API first");
                        statusLabel.setForeground(AppColors.DANGER);
                        showProjectsLoadError("No backend users found. Create a user first, then retry.");
                        return;
                    }
                    currentUserId = bundle.users().get(0).getId();
                    projects = bundle.projects();
                    requirements = bundle.requirements();
                    projectNames.clear();
                    projectNames.putAll(bundle.projectNames());
                    applyProjectModels(true);
                    refreshTable();
                    statusLabel.setText(projects.size() + " project(s) · " + requirements.size() + " requirement(s)");
                    statusLabel.setForeground(AppColors.TEXT_SECONDARY);
                    if (selectedRequirementId != null) {
                        selectRequirementInTable(selectedRequirementId);
                    }
                } catch (Exception ex) {
                    projectsLoadFailed = true;
                    String msg = rootMessage(ex);
                    statusLabel.setText("Failed to load projects");
                    statusLabel.setForeground(AppColors.DANGER);
                    showProjectsLoadError(msg);
                }
            }
        };
        worker.execute();
    }

    private void showProjectsLoadError(String detail) {
        retryProjectsButton.setVisible(true);
        projectCombo.removeAllItems();
        projectCombo.addItem(new ProjectItem(null, "Could not load projects"));
        projectCombo.setEnabled(false);
        int choice = JOptionPane.showOptionDialog(
                this,
                "Could not load projects for Requirements.\n\n" + detail,
                "Projects load failed",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.ERROR_MESSAGE,
                null,
                new Object[]{"Retry", "Close"},
                "Retry"
        );
        if (choice == JOptionPane.YES_OPTION) {
            reloadAll();
        }
    }

    private void applyProjectModels(boolean selectFirstIfEmptySelection) {
        DefaultComboBoxModel<ProjectItem> formModel = new DefaultComboBoxModel<>();
        DefaultComboBoxModel<String> filterModel = new DefaultComboBoxModel<>();
        filterModel.addElement("All projects");

        if (projects.isEmpty()) {
            formModel.addElement(new ProjectItem(null, "No projects yet"));
            projectCombo.setModel(formModel);
            projectCombo.setEnabled(false);
            projectFilter.setModel(filterModel);
            return;
        }

        for (ProjectDto p : projects) {
            formModel.addElement(new ProjectItem(p, p.getName()));
            filterModel.addElement(p.getName());
        }
        projectCombo.setModel(formModel);
        projectCombo.setEnabled(true);
        projectFilter.setModel(filterModel);

        if (selectFirstIfEmptySelection && projectCombo.getItemCount() > 0) {
            projectCombo.setSelectedIndex(0);
        }
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        for (RequirementDto r : requirements) {
            String projectName = r.getProjectName();
            if (projectName == null || projectName.isBlank()) {
                projectName = projectNames.getOrDefault(r.getProjectId(), "Project #" + r.getProjectId());
            }
            tableModel.addRow(new Object[]{
                    r.getId(),
                    projectName,
                    r.getTitle(),
                    r.getPriority(),
                    r.getStatus(),
                    String.valueOf(r.getVersionNo())
            });
        }
        applyFilters();
    }

    private void clearFormForCreate() {
        selectedRequirementId = null;
        table.clearSelection();
        if (projectCombo.getItemCount() > 0 && projectCombo.isEnabled()) {
            // Prefer SpiceJet when present
            boolean spiceJetSelected = false;
            for (int i = 0; i < projectCombo.getItemCount(); i++) {
                ProjectItem item = projectCombo.getItemAt(i);
                if (item.project() != null && "SpiceJet".equalsIgnoreCase(item.project().getName())) {
                    projectCombo.setSelectedIndex(i);
                    spiceJetSelected = true;
                    break;
                }
            }
            if (!spiceJetSelected) {
                projectCombo.setSelectedIndex(0);
            }
        }
        titleField.setText("");
        descriptionArea.setText("");
        priorityCombo.setSelectedItem("MEDIUM");
        statusCombo.setSelectedItem("DRAFT");
        formHint.setText(projectsLoadFailed
                ? "Fix project load first (Retry), then create"
                : "Creating new requirement — click Save");
        titleField.requestFocusInWindow();
    }

    private void loadSelectedIntoForm() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        Long id = ((Number) tableModel.getValueAt(modelRow, 0)).longValue();
        RequirementDto match = requirements.stream()
                .filter(r -> id.equals(r.getId()))
                .findFirst()
                .orElse(null);
        if (match == null) {
            return;
        }
        selectedRequirementId = match.getId();
        selectProjectInCombo(match.getProjectId());
        titleField.setText(match.getTitle());
        descriptionArea.setText(match.getDescription() == null ? "" : match.getDescription());
        priorityCombo.setSelectedItem(match.getPriority());
        statusCombo.setSelectedItem(match.getStatus());
        formHint.setText("Editing requirement #" + match.getId() + " · version " + match.getVersionNo()
                + " · project " + projectNames.getOrDefault(match.getProjectId(), String.valueOf(match.getProjectId())));
    }

    private void selectProjectInCombo(Long projectId) {
        if (projectId == null) {
            return;
        }
        for (int i = 0; i < projectCombo.getItemCount(); i++) {
            ProjectItem item = projectCombo.getItemAt(i);
            if (item.project() != null && projectId.equals(item.project().getId())) {
                projectCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void selectRequirementInTable(Long id) {
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            Object cell = tableModel.getValueAt(i, 0);
            if (cell instanceof Number n && id.equals(n.longValue())) {
                int view = table.convertRowIndexToView(i);
                if (view >= 0) {
                    table.setRowSelectionInterval(view, view);
                    table.scrollRectToVisible(table.getCellRect(view, 0, true));
                }
                return;
            }
        }
    }

    private void saveRequirement() {
        if (projectsLoadFailed || projects.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    projectsLoadFailed
                            ? "Projects failed to load. Click Retry first."
                            : "No projects yet. Create a project in Projects, then Refresh.",
                    "Save",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        ProjectItem projectItem = (ProjectItem) projectCombo.getSelectedItem();
        if (projectItem == null || projectItem.project() == null) {
            JOptionPane.showMessageDialog(this, "Select a project first.", "Save", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String title = titleField.getText().trim();
        String description = descriptionArea.getText().trim();
        if (title.isEmpty() || description.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Title and description are required.", "Save", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (currentUserId == null) {
            JOptionPane.showMessageDialog(this, "No backend user available.", "Save", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Long projectId = projectItem.project().getId();
        String priority = String.valueOf(priorityCombo.getSelectedItem());
        String status = String.valueOf(statusCombo.getSelectedItem());
        Long editingId = selectedRequirementId;

        setBusy(true);
        formHint.setText("Saving to MySQL…");
        SwingWorker<RequirementDto, Void> worker = new SwingWorker<>() {
            @Override
            protected RequirementDto doInBackground() throws Exception {
                if (editingId == null) {
                    return apiClient.createRequirement(projectId, title, description, priority, currentUserId);
                }
                return apiClient.updateRequirement(
                        editingId, title, description, priority, status, currentUserId, "Updated from Requirements UI"
                );
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    RequirementDto saved = get();
                    saved.setProjectName(projectItem.project().getName());
                    selectedRequirementId = saved.getId();
                    formHint.setText("Saved requirement #" + saved.getId() + " · " + saved.getProjectName());
                    reloadAllKeepSelection(saved.getId());
                } catch (Exception ex) {
                    formHint.setText("Save failed");
                    JOptionPane.showMessageDialog(
                            RequirementsPanel.this,
                            "Could not save requirement:\n" + rootMessage(ex),
                            "Save",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void reloadAllKeepSelection(Long id) {
        selectedRequirementId = id;
        reloadAll();
    }

    private void deleteSelected() {
        if (selectedRequirementId == null) {
            JOptionPane.showMessageDialog(this, "Select a requirement first.", "Delete", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Delete requirement #" + selectedRequirementId + " from MySQL?",
                "Confirm delete",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        Long id = selectedRequirementId;
        setBusy(true);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                apiClient.deleteRequirement(id);
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    selectedRequirementId = null;
                    clearFormForCreate();
                    reloadAll();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            RequirementsPanel.this,
                            "Delete failed:\n" + rootMessage(ex),
                            "Delete",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void setBusy(boolean value) {
        busy = value;
        newButton.setEnabled(!busy);
        saveButton.setEnabled(!busy);
        deleteButton.setEnabled(!busy);
        refreshButton.setEnabled(!busy);
        retryProjectsButton.setEnabled(!busy);
        projectCombo.setEnabled(!busy && !projects.isEmpty() && !projectsLoadFailed);
        projectFilter.setEnabled(!busy);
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

    private record ProjectItem(ProjectDto project, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record LoadBundle(
            List<UserDto> users,
            List<ProjectDto> projects,
            List<RequirementDto> requirements,
            Map<Long, String> projectNames
    ) {
    }
}
