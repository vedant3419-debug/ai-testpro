package com.aitestpro.desktop.ui.projects;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.ui.components.UiKit;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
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
import java.util.List;
import java.util.function.LongConsumer;

/**
 * Project Management screen — LIVE data from Spring Boot + MySQL.
 */
public class ProjectsPanel extends JPanel {

    private final BackendApiClient apiClient;
    private final LongConsumer onOpenProject;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField searchField;
    private final JLabel listTitle;
    private final JButton refreshButton;
    private final JButton newButton;
    private final JButton openButton;
    private final JButton saveButton;
    private final JButton archiveButton;
    private final JButton deleteButton;
    private final JButton verifyButton;
    private final JButton openWebsiteButton;

    private JTextField nameField;
    private JComboBox<String> projectTypeCombo;
    private JTextField websiteUrlField;
    private JTextField buildVersionField;
    private JTextField platformNotesField;
    private JLabel websiteUrlLabel;
    private JLabel buildVersionLabel;
    private JLabel platformNotesLabel;
    private JTextArea descriptionArea;
    private JComboBox<String> statusCombo;
    private JLabel formHint;
    private JLabel subtitleLabel;

    private final List<ProjectDto> projects = new ArrayList<>();
    private Long currentUserId;
    private Long selectedProjectId;

    public ProjectsPanel(BackendApiClient apiClient) {
        this(apiClient, id -> {
        });
    }

    public ProjectsPanel(BackendApiClient apiClient, LongConsumer onOpenProject) {
        this.apiClient = apiClient;
        this.onOpenProject = onOpenProject == null ? id -> {
        } : onOpenProject;
        setLayout(new BorderLayout(0, 0));
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        refreshButton = UiKit.secondaryButton("Refresh");
        newButton = UiKit.primaryButton("New Project");
        openButton = UiKit.secondaryButton("Open Project");
        saveButton = UiKit.primaryButton("Save");
        archiveButton = UiKit.secondaryButton("Archive");
        deleteButton = UiKit.secondaryButton("Delete Permanently");
        verifyButton = UiKit.secondaryButton("Verify in MySQL");
        openWebsiteButton = UiKit.secondaryButton("Open Website");

        add(buildHeader(), BorderLayout.NORTH);

        String[] columns = {
                "ID", "Project Name", "Type", "Target", "Status", "Members", "Requirements", "Last change", "Updated"
        };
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
                return c;
            }
        });
        if (table.getColumnModel().getColumnCount() > 1) {
            table.getColumnModel().getColumn(1).setPreferredWidth(180);
            table.getColumnModel().getColumn(3).setPreferredWidth(160);
        }
        sorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(sorter);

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
        listTitle = new JLabel("Your projects");
        listTitle.setFont(listTitle.getFont().deriveFont(Font.BOLD, 14f));
        listTitle.setForeground(AppColors.TEXT_PRIMARY);
        searchField = new JTextField();
        searchField.putClientProperty("JTextField.placeholderText", "Search your projects...");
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
        filterRow.add(listTitle, BorderLayout.WEST);
        filterRow.add(searchField, BorderLayout.CENTER);
        listCard.add(filterRow, BorderLayout.NORTH);
        listCard.add(tableScroll, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listCard, buildFormCard());
        split.setResizeWeight(0.62);
        split.setBorder(null);
        split.setDividerSize(10);
        add(split, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedIntoForm();
            }
        });
        refreshButton.addActionListener(e -> reloadFromBackend());
        newButton.addActionListener(e -> clearFormForCreate());
        openButton.addActionListener(e -> openSelected());
        saveButton.addActionListener(e -> saveProject());
        archiveButton.addActionListener(e -> archiveSelected());
        deleteButton.addActionListener(e -> permanentDeleteSelected());
        verifyButton.addActionListener(e -> verifySelected());
        openWebsiteButton.addActionListener(e -> openWebsite());

        reloadFromBackend();
    }

    private JPanel buildHeader() {
        JPanel header = UiKit.pageHeader(
                "Projects",
                "Create a Website, Mobile App, or Desktop App project — saved in MySQL");
        subtitleLabel = new JLabel(" ");
        subtitleLabel.setForeground(AppColors.INDIGO);
        subtitleLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        ((JPanel) header.getComponent(0)).add(subtitleLabel);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(refreshButton);
        actions.add(openButton);
        actions.add(newButton);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    public void focusNewProject() {
        clearFormForCreate();
        nameField.requestFocusInWindow();
    }

    private void openSelected() {
        if (selectedProjectId == null) {
            JOptionPane.showMessageDialog(this, "Select a project in the list, then Open Project.",
                    "Open Project", JOptionPane.WARNING_MESSAGE);
            return;
        }
        onOpenProject.accept(selectedProjectId);
    }

    private JPanel buildFormCard() {
        JPanel formCard = new JPanel(new BorderLayout(0, 12));
        formCard.setBackground(AppColors.CARD_BG);
        formCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));
        formCard.setPreferredSize(new Dimension(360, 0));

        JLabel formTitle = new JLabel("Project details");
        formTitle.setFont(formTitle.getFont().deriveFont(Font.BOLD, 15f));
        formTitle.setForeground(AppColors.TEXT_PRIMARY);

        formHint = new JLabel("Loading from backend...");
        formHint.setForeground(AppColors.TEXT_SECONDARY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 8, 0);

        nameField = new JTextField();
        projectTypeCombo = new JComboBox<>(new String[]{"Website", "Mobile App", "Desktop App"});
        projectTypeCombo.addActionListener(e -> updateTypeFieldsVisibility());
        websiteUrlField = new JTextField();
        websiteUrlField.putClientProperty("JTextField.placeholderText", "https://your-test-website.com");
        buildVersionField = new JTextField();
        buildVersionField.putClientProperty("JTextField.placeholderText", "e.g. 1.0.0");
        platformNotesField = new JTextField();
        platformNotesField.putClientProperty("JTextField.placeholderText", "e.g. Android 14 / Windows 11");
        descriptionArea = new JTextArea(5, 20);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        statusCombo = new JComboBox<>(new String[]{"ACTIVE", "ARCHIVED"});
        statusCombo.setEnabled(false);
        websiteUrlLabel = label("Website URL");
        buildVersionLabel = label("Build version");
        platformNotesLabel = label("Platform notes (optional)");

        int row = 0;
        gbc.gridy = row++;
        fields.add(label("Project name"), gbc);
        gbc.gridy = row++;
        fields.add(nameField, gbc);
        gbc.gridy = row++;
        fields.add(label("Project type"), gbc);
        gbc.gridy = row++;
        fields.add(projectTypeCombo, gbc);
        gbc.gridy = row++;
        fields.add(websiteUrlLabel, gbc);
        gbc.gridy = row++;
        fields.add(websiteUrlField, gbc);
        gbc.gridy = row++;
        fields.add(buildVersionLabel, gbc);
        gbc.gridy = row++;
        fields.add(buildVersionField, gbc);
        gbc.gridy = row++;
        fields.add(platformNotesLabel, gbc);
        gbc.gridy = row++;
        fields.add(platformNotesField, gbc);
        gbc.gridy = row++;
        fields.add(label("Description"), gbc);
        gbc.gridy = row++;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        fields.add(new JScrollPane(descriptionArea), gbc);
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridy = row++;
        fields.add(label("Status"), gbc);
        gbc.gridy = row++;
        fields.add(statusCombo, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(openWebsiteButton);
        buttons.add(verifyButton);
        buttons.add(archiveButton);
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
        updateTypeFieldsVisibility();
        return formCard;
    }

    public void onActivated() {
        if (UserSession.isSignedIn()) {
            currentUserId = UserSession.getUserId();
            subtitleLabel.setText("Signed in as " + UserSession.getFullName()
                    + "  ·  New Project is the primary action  ·  MySQL schema ai_testpro");
        }
        reloadFromBackend();
    }

    private void updateTypeFieldsVisibility() {
        String type = selectedApiProjectType();
        boolean website = "WEBSITE".equals(type);
        websiteUrlLabel.setVisible(website);
        websiteUrlField.setVisible(website);
        buildVersionLabel.setVisible(!website);
        buildVersionField.setVisible(!website);
        platformNotesLabel.setVisible(!website);
        platformNotesField.setVisible(!website);
        openWebsiteButton.setEnabled(website);
        revalidate();
        repaint();
    }

    private String selectedApiProjectType() {
        String label = String.valueOf(projectTypeCombo.getSelectedItem());
        return switch (label) {
            case "Mobile App" -> "MOBILE_APP";
            case "Desktop App" -> "DESKTOP_APP";
            default -> "WEBSITE";
        };
    }

    private void selectProjectTypeInCombo(String apiType) {
        if (apiType == null) {
            projectTypeCombo.setSelectedItem("Website");
            return;
        }
        switch (apiType) {
            case "MOBILE_APP" -> projectTypeCombo.setSelectedItem("Mobile App");
            case "DESKTOP_APP" -> projectTypeCombo.setSelectedItem("Desktop App");
            default -> projectTypeCombo.setSelectedItem("Website");
        }
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(AppColors.TEXT_SECONDARY);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        return label;
    }

    private void applyFilter() {
        String text = searchField.getText().trim();
        if (text.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(text), 1));
        }
    }

    private void setBusy(boolean busy) {
        refreshButton.setEnabled(!busy);
        newButton.setEnabled(!busy);
        openButton.setEnabled(!busy);
        saveButton.setEnabled(!busy);
        archiveButton.setEnabled(!busy);
        deleteButton.setEnabled(!busy);
        verifyButton.setEnabled(!busy);
        openWebsiteButton.setEnabled(!busy);
    }

    private void reloadFromBackend() {
        setBusy(true);
        currentUserId = UserSession.getUserId();
        formHint.setText("Loading your projects…");
        SwingWorker<List<ProjectDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<ProjectDto> doInBackground() throws Exception {
                return apiClient.listProjects();
            }

            @Override
            protected void done() {
                try {
                    List<ProjectDto> loaded = get();
                    projects.clear();
                    projects.addAll(loaded);
                    renderTable();
                    if (projects.isEmpty()) {
                        listTitle.setText("No projects yet");
                        formHint.setText("Your account is empty — click New Project to begin.");
                        clearFormForCreate();
                    } else {
                        listTitle.setText("Your projects (" + projects.size() + ")");
                        formHint.setText("Loaded " + projects.size() + " project(s) for "
                                + (UserSession.getUsername() == null ? "you" : UserSession.getUsername()));
                        table.setRowSelectionInterval(0, 0);
                    }
                } catch (Exception ex) {
                    formHint.setText("Failed to load projects");
                    JOptionPane.showMessageDialog(
                            ProjectsPanel.this,
                            rootMessage(ex),
                            "Load failed",
                            JOptionPane.ERROR_MESSAGE
                    );
                } finally {
                    setBusy(false);
                }
            }
        };
        worker.execute();
    }

    private void renderTable() {
        tableModel.setRowCount(0);
        for (ProjectDto project : projects) {
            String type = project.getProjectType() == null ? "WEBSITE" : project.getProjectType();
            String target = "WEBSITE".equals(type)
                    ? blankToDash(project.getWebsiteUrl())
                    : blankToDash(project.getBuildVersion());
            String lastChange = project.attributionLabel();
            if (project.isChangedByDeveloper() && !lastChange.isBlank()) {
                lastChange = "Developer change · " + lastChange;
            } else if (lastChange.isBlank()) {
                lastChange = "—";
            }
            tableModel.addRow(new Object[]{
                    project.getId(),
                    project.getName(),
                    displayType(type),
                    target,
                    project.getStatus(),
                    project.getMemberCount(),
                    project.getRequirementCount(),
                    lastChange,
                    project.getUpdatedAt()
            });
        }
    }

    private String displayType(String apiType) {
        return switch (apiType) {
            case "MOBILE_APP" -> "Mobile App";
            case "DESKTOP_APP" -> "Desktop App";
            default -> "Website";
        };
    }

    private void clearFormForCreate() {
        table.clearSelection();
        selectedProjectId = null;
        nameField.setText("");
        projectTypeCombo.setSelectedItem("Website");
        websiteUrlField.setText("");
        buildVersionField.setText("");
        platformNotesField.setText("");
        descriptionArea.setText("");
        statusCombo.setSelectedItem("ACTIVE");
        updateTypeFieldsVisibility();
        formHint.setText("New Project — choose a type, fill the fields, then Save");
        nameField.requestFocusInWindow();
    }

    private void loadSelectedIntoForm() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        Long id = ((Number) tableModel.getValueAt(modelRow, 0)).longValue();
        ProjectDto project = projects.stream()
                .filter(p -> p.getId().equals(id))
                .findFirst()
                .orElse(null);
        if (project == null) {
            return;
        }
        selectedProjectId = project.getId();
        nameField.setText(project.getName());
        selectProjectTypeInCombo(project.getProjectType());
        websiteUrlField.setText(project.getWebsiteUrl() == null ? "" : project.getWebsiteUrl());
        buildVersionField.setText(project.getBuildVersion() == null ? "" : project.getBuildVersion());
        platformNotesField.setText(project.getPlatformNotes() == null ? "" : project.getPlatformNotes());
        descriptionArea.setText(project.getDescription());
        statusCombo.setSelectedItem(project.getStatus());
        updateTypeFieldsVisibility();
        String attr = project.attributionLabel();
        if (project.isChangedByDeveloper() && attr != null && !attr.isBlank()) {
            formHint.setText("Editing #" + project.getId() + " · created by "
                    + project.getCreatedByUsername() + " · last change by " + attr);
        } else {
            formHint.setText("Editing project #" + project.getId()
                    + " · created by " + project.getCreatedByUsername()
                    + (attr == null || attr.isBlank() ? "" : " · last change " + attr));
        }
    }

    private void saveProject() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Project name is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String projectType = selectedApiProjectType();
        String websiteUrl = websiteUrlField.getText().trim();
        String buildVersion = buildVersionField.getText().trim();
        String platformNotes = platformNotesField.getText().trim();
        if ("WEBSITE".equals(projectType)) {
            if (websiteUrl.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Website projects need a URL.", "Validation",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!websiteUrl.toLowerCase().startsWith("http://")
                    && !websiteUrl.toLowerCase().startsWith("https://")) {
                JOptionPane.showMessageDialog(
                        this,
                        "Website URL must start with http:// or https://",
                        "Validation",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }
        } else if (buildVersion.isEmpty()) {
            JOptionPane.showMessageDialog(this, "App projects need a build version (e.g. 1.0.0).",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (currentUserId == null && !UserSession.isSignedIn()) {
            JOptionPane.showMessageDialog(this, "Please sign in again.", "Save blocked", JOptionPane.WARNING_MESSAGE);
            return;
        }

        setBusy(true);
        formHint.setText("Saving to backend...");
        final Long editingId = selectedProjectId;
        final String description = descriptionArea.getText();
        final Long ownerId = UserSession.getUserId();

        SwingWorker<ProjectDto, Void> worker = new SwingWorker<>() {
            @Override
            protected ProjectDto doInBackground() throws Exception {
                if (editingId == null) {
                    return apiClient.createProject(
                            name, description, projectType, websiteUrl, buildVersion, platformNotes, ownerId
                    );
                }
                return apiClient.updateProject(
                        editingId, name, description, projectType, websiteUrl, buildVersion, platformNotes
                );
            }

            @Override
            protected void done() {
                try {
                    ProjectDto saved = get();
                    formHint.setText("Saved project #" + saved.getId());
                    reloadFromBackend();
                } catch (Exception ex) {
                    setBusy(false);
                    formHint.setText("Save failed");
                    JOptionPane.showMessageDialog(ProjectsPanel.this, rootMessage(ex), "Save failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void archiveSelected() {
        if (selectedProjectId == null) {
            JOptionPane.showMessageDialog(this, "Select a project first.", "Archive", JOptionPane.WARNING_MESSAGE);
            return;
        }
        setBusy(true);
        formHint.setText("Archiving project...");
        Long id = selectedProjectId;
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                apiClient.archiveProject(id);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    formHint.setText("Archived project #" + id);
                    reloadFromBackend();
                } catch (Exception ex) {
                    setBusy(false);
                    formHint.setText("Archive failed");
                    JOptionPane.showMessageDialog(ProjectsPanel.this, rootMessage(ex), "Archive failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void permanentDeleteSelected() {
        if (selectedProjectId == null) {
            JOptionPane.showMessageDialog(this, "Select a project first.", "Delete", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (currentUserId == null) {
            JOptionPane.showMessageDialog(this, "No backend user available for audit.", "Delete", JOptionPane.WARNING_MESSAGE);
            return;
        }

        ProjectDto selected = projects.stream()
                .filter(p -> p.getId().equals(selectedProjectId))
                .findFirst()
                .orElse(null);
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Selected project is stale. Refreshing list.", "Delete", JOptionPane.INFORMATION_MESSAGE);
            reloadFromBackend();
            return;
        }

        final Long id = selected.getId();
        final String name = selected.getName();
        final Long actorId = currentUserId;

        int first = JOptionPane.showConfirmDialog(
                this,
                "Permanently delete project #" + id + " — \"" + name + "\"?\n\n"
                        + "This removes the row from MySQL (schema ai_testpro).\n"
                        + "Related members / requirements / sessions for THIS project\n"
                        + "are removed by foreign-key cascade. Other projects are not touched.\n\n"
                        + "This cannot be undone from the application.",
                "Confirm permanent delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (first != JOptionPane.YES_OPTION) {
            return;
        }

        String typed = JOptionPane.showInputDialog(
                this,
                "Type the exact project name to confirm permanent deletion:\n" + name,
                "Second confirmation",
                JOptionPane.WARNING_MESSAGE
        );
        if (typed == null || !typed.equals(name)) {
            JOptionPane.showMessageDialog(this, "Name did not match. Delete cancelled.", "Cancelled", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        setBusy(true);
        formHint.setText("Deleting project #" + id + " from MySQL...");
        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                try {
                    apiClient.permanentDeleteProject(id, actorId, name, true);
                } catch (ApiException ex) {
                    // Already gone / stale UI — treat as success and refresh
                    if (ex.getStatusCode() == 404) {
                        return "already-absent";
                    }
                    throw ex;
                }
                var verify = apiClient.verifyProjectInMysql(id);
                if (verify.path("exists").asBoolean(false)) {
                    throw new ApiException("Delete reported success but project still exists in MySQL");
                }
                return "deleted";
            }

            @Override
            protected void done() {
                try {
                    String outcome = get();
                    selectedProjectId = null;
                    formHint.setText("already-absent".equals(outcome)
                            ? "Project #" + id + " was already gone — list refreshed"
                            : "Permanently deleted project #" + id + " from MySQL");
                    reloadFromBackend();
                } catch (Exception ex) {
                    setBusy(false);
                    formHint.setText("Delete failed");
                    // Still refresh so UI drops stale rows after partial/raced deletes
                    reloadFromBackend();
                    JOptionPane.showMessageDialog(
                            ProjectsPanel.this,
                            rootMessage(ex),
                            "Delete failed",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void verifySelected() {
        if (selectedProjectId == null) {
            JOptionPane.showMessageDialog(this, "Select a project first.", "Verify", JOptionPane.WARNING_MESSAGE);
            return;
        }
        setBusy(true);
        formHint.setText("Verifying project in MySQL...");
        Long id = selectedProjectId;
        SwingWorker<com.fasterxml.jackson.databind.JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected com.fasterxml.jackson.databind.JsonNode doInBackground() throws Exception {
                return apiClient.verifyProjectInMysql(id);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    com.fasterxml.jackson.databind.JsonNode result = get();
                    boolean exists = result.path("exists").asBoolean(false);
                    String status = result.path("deletionStatus").asText("UNKNOWN");
                    String db = result.path("databaseName").asText("?");
                    StringBuilder msg = new StringBuilder();
                    msg.append("Database: ").append(db).append('\n');
                    msg.append("Table: ").append(result.path("tableName").asText("projects")).append('\n');
                    msg.append("Exists: ").append(exists).append('\n');
                    msg.append("Status: ").append(status).append('\n');
                    if (exists && result.has("record")) {
                        var record = result.get("record");
                        msg.append("ID: ").append(record.path("id").asText()).append('\n');
                        msg.append("Name: ").append(record.path("name").asText()).append('\n');
                        msg.append("Website: ").append(record.path("websiteUrl").asText("—")).append('\n');
                        msg.append("Updated: ").append(record.path("updatedAt").asText(""));
                    }
                    formHint.setText("Verified #" + id + " · " + status);
                    JOptionPane.showMessageDialog(
                            ProjectsPanel.this,
                            msg.toString(),
                            "MySQL verification",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (Exception ex) {
                    formHint.setText("Verify failed");
                    JOptionPane.showMessageDialog(ProjectsPanel.this, rootMessage(ex), "Verify failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void openWebsite() {
        String url = websiteUrlField.getText().trim();
        if (url.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No website URL set for this project.", "Open Website", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            java.awt.Desktop.getDesktop().browse(java.net.URI.create(url));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not open URL: " + ex.getMessage(), "Open Website", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String blankToDash(String value) {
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

}
