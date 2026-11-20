package com.aitestpro.desktop.ui.projects;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.api.SmokeTestResultDto;
import com.aitestpro.desktop.api.UserDto;
import com.aitestpro.desktop.ui.components.SmokeTestResultWindow;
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
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

/**
 * Project Management screen — LIVE data from Spring Boot + MySQL.
 */
public class ProjectsPanel extends JPanel {

    private final BackendApiClient apiClient;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField searchField;
    private final JLabel listTitle;
    private final JButton refreshButton;
    private final JButton newButton;
    private final JButton saveButton;
    private final JButton archiveButton;
    private final JButton deleteButton;
    private final JButton verifyButton;
    private final JButton openWebsiteButton;
    private final JButton smokeTestButton;

    private JTextField nameField;
    private JTextField websiteUrlField;
    private JTextArea descriptionArea;
    private JComboBox<String> statusCombo;
    private JLabel formHint;

    private final List<ProjectDto> projects = new ArrayList<>();
    private Long currentUserId;
    private Long selectedProjectId;

    public ProjectsPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout(0, 0));
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        refreshButton = new JButton("Refresh");
        newButton = new JButton("New Project");
        saveButton = new JButton("Save");
        archiveButton = new JButton("Archive");
        deleteButton = new JButton("Soft Delete");
        verifyButton = new JButton("Verify in MySQL");
        openWebsiteButton = new JButton("Open Website");
        smokeTestButton = new JButton("Run Smoke Test on Website");

        add(buildHeader(), BorderLayout.NORTH);

        String[] columns = {"ID", "Project Name", "Website", "Status", "Members", "Requirements", "Updated"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(34);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setFillsViewportHeight(true);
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
        listTitle = new JLabel("All projects  ·  LIVE DATA");
        listTitle.setFont(listTitle.getFont().deriveFont(Font.BOLD, 14f));
        listTitle.setForeground(AppColors.TEXT_PRIMARY);
        searchField = new JTextField();
        searchField.putClientProperty("JTextField.placeholderText", "Search projects...");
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
        saveButton.addActionListener(e -> saveProject());
        archiveButton.addActionListener(e -> archiveSelected());
        deleteButton.addActionListener(e -> softDeleteSelected());
        verifyButton.addActionListener(e -> verifySelected());
        openWebsiteButton.addActionListener(e -> openWebsite());
        smokeTestButton.addActionListener(e -> runSmokeTest());

        reloadFromBackend();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Projects");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Create and manage software projects  ·  connected to Spring Boot / MySQL");
        subtitle.setFont(subtitle.getFont().deriveFont(14f));
        subtitle.setForeground(AppColors.TEXT_SECONDARY);
        subtitle.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        newButton.setBackground(AppColors.ACCENT);
        newButton.setForeground(Color.WHITE);
        newButton.setFocusPainted(false);
        actions.add(refreshButton);
        actions.add(newButton);
        header.add(actions, BorderLayout.EAST);
        return header;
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
        websiteUrlField = new JTextField();
        websiteUrlField.putClientProperty("JTextField.placeholderText", "https://your-test-website.com");
        descriptionArea = new JTextArea(6, 20);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        statusCombo = new JComboBox<>(new String[]{"ACTIVE", "ARCHIVED"});
        statusCombo.setEnabled(false);

        int row = 0;
        gbc.gridy = row++;
        fields.add(label("Project name"), gbc);
        gbc.gridy = row++;
        fields.add(nameField, gbc);
        gbc.gridy = row++;
        fields.add(label("Website URL (application under test)"), gbc);
        gbc.gridy = row++;
        fields.add(websiteUrlField, gbc);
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
        buttons.add(smokeTestButton);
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
        return formCard;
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
        saveButton.setEnabled(!busy);
        archiveButton.setEnabled(!busy);
        deleteButton.setEnabled(!busy);
        verifyButton.setEnabled(!busy);
        openWebsiteButton.setEnabled(!busy);
        smokeTestButton.setEnabled(!busy);
    }

    private void reloadFromBackend() {
        setBusy(true);
        formHint.setText("Loading projects from backend...");
        SwingWorker<LoadResult, Void> worker = new SwingWorker<>() {
            @Override
            protected LoadResult doInBackground() throws Exception {
                List<UserDto> users = apiClient.listUsers();
                List<ProjectDto> loaded = apiClient.listProjects();
                return new LoadResult(users, loaded);
            }

            @Override
            protected void done() {
                try {
                    LoadResult result = get();
                    if (result.users().isEmpty()) {
                        currentUserId = null;
                        formHint.setText("No users found. Create a user via API first.");
                    } else {
                        currentUserId = result.users().getFirst().getId();
                    }
                    projects.clear();
                    projects.addAll(result.projects());
                    renderTable();
                    listTitle.setText("All projects  ·  LIVE DATA (" + projects.size() + ")");
                    formHint.setText("Loaded " + projects.size() + " project(s) from MySQL");
                    if (!projects.isEmpty()) {
                        table.setRowSelectionInterval(0, 0);
                    } else {
                        clearFormForCreate();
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
            tableModel.addRow(new Object[]{
                    project.getId(),
                    project.getName(),
                    blankToDash(project.getWebsiteUrl()),
                    project.getStatus(),
                    project.getMemberCount(),
                    project.getRequirementCount(),
                    project.getUpdatedAt()
            });
        }
    }

    private void clearFormForCreate() {
        table.clearSelection();
        selectedProjectId = null;
        nameField.setText("");
        websiteUrlField.setText("");
        descriptionArea.setText("");
        statusCombo.setSelectedItem("ACTIVE");
        formHint.setText("Creating new project — click Save");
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
        websiteUrlField.setText(project.getWebsiteUrl() == null ? "" : project.getWebsiteUrl());
        descriptionArea.setText(project.getDescription());
        statusCombo.setSelectedItem(project.getStatus());
        formHint.setText("Editing project #" + project.getId() + " · by " + project.getCreatedByUsername());
    }

    private void saveProject() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Project name is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String websiteUrl = websiteUrlField.getText().trim();
        if (!websiteUrl.isEmpty()
                && !websiteUrl.toLowerCase().startsWith("http://")
                && !websiteUrl.toLowerCase().startsWith("https://")) {
            JOptionPane.showMessageDialog(
                    this,
                    "Website URL must start with http:// or https://",
                    "Validation",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        if (currentUserId == null) {
            JOptionPane.showMessageDialog(this, "No backend user available to own the project.", "Save blocked", JOptionPane.WARNING_MESSAGE);
            return;
        }

        setBusy(true);
        formHint.setText("Saving to backend...");
        final Long editingId = selectedProjectId;
        final String description = descriptionArea.getText();

        SwingWorker<ProjectDto, Void> worker = new SwingWorker<>() {
            @Override
            protected ProjectDto doInBackground() throws Exception {
                if (editingId == null) {
                    return apiClient.createProject(name, description, websiteUrl, currentUserId);
                }
                return apiClient.updateProject(editingId, name, description, websiteUrl);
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

    private void softDeleteSelected() {
        if (selectedProjectId == null) {
            JOptionPane.showMessageDialog(this, "Select a project first.", "Soft Delete", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (currentUserId == null) {
            JOptionPane.showMessageDialog(this, "No backend user available for audit.", "Soft Delete", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Move project #" + selectedProjectId + " to the Recycle Bin?\n"
                        + "It stays in MySQL and can be restored from Data Management.",
                "Confirm soft delete",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        setBusy(true);
        formHint.setText("Soft-deleting project...");
        Long id = selectedProjectId;
        Long actorId = currentUserId;
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                apiClient.softDeleteProject(id, actorId);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    selectedProjectId = null;
                    formHint.setText("Moved project #" + id + " to Recycle Bin");
                    reloadFromBackend();
                } catch (Exception ex) {
                    setBusy(false);
                    formHint.setText("Soft delete failed");
                    JOptionPane.showMessageDialog(ProjectsPanel.this, rootMessage(ex), "Soft delete failed", JOptionPane.ERROR_MESSAGE);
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

    private void runSmokeTest() {
        if (selectedProjectId == null) {
            JOptionPane.showMessageDialog(this, "Select a project first.", "Smoke Test", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String url = websiteUrlField.getText().trim();
        if (url.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Save a website URL first (example: https://www.spicejet.com/).",
                    "Smoke Test",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        setBusy(true);
        formHint.setText("Running controlled Selenium smoke test...");
        Long projectId = selectedProjectId;

        SwingWorker<SmokeTestResultDto, Void> worker = new SwingWorker<>() {
            @Override
            protected SmokeTestResultDto doInBackground() throws Exception {
                return apiClient.runSmokeTest(projectId);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    SmokeTestResultDto result = get();
                    formHint.setText("Smoke test " + result.getStatus() + " · " + result.getDurationMs() + " ms");
                    showSmokeResult(result);
                } catch (Exception ex) {
                    formHint.setText("Smoke test failed to start");
                    JOptionPane.showMessageDialog(
                            ProjectsPanel.this,
                            rootMessage(ex),
                            "Smoke Test Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void showSmokeResult(SmokeTestResultDto result) {
        SmokeTestResultWindow.show(this, result);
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

    private record LoadResult(List<UserDto> users, List<ProjectDto> projects) {
    }
}
