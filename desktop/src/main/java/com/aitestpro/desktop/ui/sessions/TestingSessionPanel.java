package com.aitestpro.desktop.ui.sessions;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.api.TestingSessionDto;
import com.aitestpro.desktop.api.UserDto;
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
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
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
 * Universal Testing Session — Phase B (Website).
 * Capture URL, start page, browser, what to check, and what is allowed to test.
 * Plan generation / execution come in later phases.
 */
public class TestingSessionPanel extends JPanel {

    private final BackendApiClient apiClient;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JComboBox<ProjectItem> projectCombo;
    private final JComboBox<String> browserCombo;
    private final JTextField nameField;
    private final JTextField websiteUrlField;
    private final JTextField startPageField;
    private final JTextArea instructionsArea;
    private final JTextArea scopeArea;
    private final JLabel statusLabel;
    private final JLabel formHint;
    private final JLabel effectiveUrlLabel;
    private final JButton newButton;
    private final JButton saveButton;
    private final JButton readyButton;
    private final JButton cancelButton;
    private final JButton deleteButton;
    private final JButton refreshButton;

    private List<TestingSessionDto> sessions = new ArrayList<>();
    private List<ProjectDto> projects = new ArrayList<>();
    private Long selectedSessionId;
    private Long currentUserId;
    private boolean busy;

    public TestingSessionPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        statusLabel = new JLabel("Loading…");
        formHint = new JLabel("Create a website testing session");
        effectiveUrlLabel = new JLabel("Effective start URL: —");
        nameField = new JTextField();
        websiteUrlField = new JTextField();
        startPageField = new JTextField();
        projectCombo = new JComboBox<>();
        browserCombo = new JComboBox<>(new String[]{"CHROME", "EDGE", "FIREFOX"});
        instructionsArea = area(8);
        scopeArea = area(6);

        newButton = new JButton("New Session");
        saveButton = new JButton("Save Draft");
        readyButton = new JButton("Mark Ready for Plan");
        cancelButton = new JButton("Cancel Session");
        deleteButton = new JButton("Delete");
        refreshButton = new JButton("Refresh");

        saveButton.setBackground(AppColors.ACCENT);
        saveButton.setForeground(Color.WHITE);
        saveButton.setFocusPainted(false);

        tableModel = new DefaultTableModel(
                new String[]{"ID", "Name", "Project", "Status", "Browser", "Start URL"},
                0
        ) {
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

        add(buildHeader(), BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                buildListCard(),
                buildFormCard()
        );
        split.setResizeWeight(0.42);
        split.setBorder(null);
        split.setDividerSize(10);
        add(split, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedIntoForm();
            }
        });
        newButton.addActionListener(e -> clearForm());
        saveButton.addActionListener(e -> saveSession());
        readyButton.addActionListener(e -> markReady());
        cancelButton.addActionListener(e -> cancelSession());
        deleteButton.addActionListener(e -> deleteSession());
        refreshButton.addActionListener(e -> reloadAll());
        projectCombo.addActionListener(e -> maybePrefillUrlFromProject());
        websiteUrlField.getDocument().addDocumentListener(simpleDocListener(this::updateEffectiveUrlHint));
        startPageField.getDocument().addDocumentListener(simpleDocListener(this::updateEffectiveUrlHint));

        reloadAll();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Testing Sessions");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JLabel subtitle = new JLabel(
                "Website sessions  ·  set the URL, what to check, and what you are allowed to test"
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

    private JPanel buildListCard() {
        JPanel card = card();
        card.add(sectionTitle("Saved sessions"), BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        south.setOpaque(false);
        south.add(refreshButton);
        south.add(newButton);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildFormCard() {
        JPanel card = card();

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.weighty = 0;
        gbc.insets = new Insets(0, 0, 8, 0);

        int row = 0;
        gbc.gridy = row++;
        fields.add(label("Application type"), gbc);
        gbc.gridy = row++;
        JLabel appType = new JLabel("WEBSITE  (Android / API / Desktop come later)");
        appType.setForeground(AppColors.TEXT_PRIMARY);
        fields.add(appType, gbc);

        gbc.gridy = row++;
        fields.add(label("Project"), gbc);
        gbc.gridy = row++;
        fields.add(projectCombo, gbc);

        gbc.gridy = row++;
        fields.add(label("Session name"), gbc);
        gbc.gridy = row++;
        fields.add(nameField, gbc);

        gbc.gridy = row++;
        fields.add(label("Website URL"), gbc);
        gbc.gridy = row++;
        websiteUrlField.putClientProperty("JTextField.placeholderText", "https://www.spicejet.com/");
        fields.add(websiteUrlField, gbc);

        gbc.gridy = row++;
        fields.add(label("Where testing should begin (start page)"), gbc);
        gbc.gridy = row++;
        startPageField.putClientProperty("JTextField.placeholderText", "/  or  /flights  or full URL");
        fields.add(startPageField, gbc);

        gbc.gridy = row++;
        effectiveUrlLabel.setForeground(AppColors.TEXT_SECONDARY);
        fields.add(effectiveUrlLabel, gbc);

        gbc.gridy = row++;
        fields.add(label("Browser"), gbc);
        gbc.gridy = row++;
        fields.add(browserCombo, gbc);

        gbc.gridy = row++;
        fields.add(label("What should we check?"), gbc);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        JLabel instructionsHint = new JLabel(
                "List each check on its own line. Enter adds a new line; long lines wrap."
        );
        instructionsHint.setForeground(AppColors.TEXT_SECONDARY);
        fields.add(instructionsHint, gbc);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 8, 0);
        // Fixed height (HORIZONTAL only) so GridBag cannot crush this to one line.
        instructionsArea.setToolTipText("What should we check? Enter = new line. At least 4 lines stay visible.");
        fields.add(tallScroll(instructionsArea, 6), gbc);

        gbc.gridy = row++;
        fields.add(label("What are we allowed to test?"), gbc);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        JLabel scopeHint = new JLabel(
                "Say what is in scope and what is off-limits (e.g. public pages only — no payments or real logins)."
        );
        scopeHint.setForeground(AppColors.TEXT_SECONDARY);
        fields.add(scopeHint, gbc);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 8, 0);
        scopeArea.setToolTipText("What are we allowed to test? Enter = new line. At least 4 lines stay visible.");
        fields.add(tallScroll(scopeArea, 4), gbc);

        // Spacer so leftover vertical space does not stretch the text areas.
        gbc.gridy = row++;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        fields.add(spacer, gbc);

        JPanel notice = new JPanel();
        notice.setOpaque(false);
        notice.setLayout(new BoxLayout(notice, BoxLayout.Y_AXIS));
        JLabel n1 = new JLabel("Phase B: save & mark ready. AI plan + Selenium run come next.");
        JLabel n2 = new JLabel("Never executes arbitrary AI Java — allowlisted actions only.");
        n1.setForeground(AppColors.WARNING);
        n2.setForeground(AppColors.WARNING);
        notice.add(n1);
        notice.add(Box.createVerticalStrut(4));
        notice.add(n2);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(deleteButton);
        buttons.add(cancelButton);
        buttons.add(readyButton);
        buttons.add(saveButton);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        formHint.setForeground(AppColors.TEXT_SECONDARY);
        south.add(formHint, BorderLayout.NORTH);
        south.add(notice, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.SOUTH);

        // Form scrolls; Save Draft / Mark Ready stay pinned at the bottom on small windows.
        JScrollPane fieldsScroll = new JScrollPane(fields);
        fieldsScroll.setBorder(null);
        fieldsScroll.setOpaque(false);
        fieldsScroll.getViewport().setOpaque(false);
        fieldsScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        fieldsScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        fieldsScroll.getVerticalScrollBar().setUnitIncrement(16);

        card.add(sectionTitle("Session setup"), BorderLayout.NORTH);
        card.add(fieldsScroll, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    private void reloadAll() {
        setBusy(true);
        statusLabel.setText("Loading…");
        SwingWorker<ReloadBundle, Void> worker = new SwingWorker<>() {
            @Override
            protected ReloadBundle doInBackground() throws Exception {
                List<UserDto> users = apiClient.listUsers();
                List<ProjectDto> projectList = apiClient.listProjects();
                List<TestingSessionDto> sessionList = apiClient.listTestingSessions();
                return new ReloadBundle(users, projectList, sessionList);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    ReloadBundle bundle = get();
                    if (bundle.users().isEmpty()) {
                        statusLabel.setText("No users — create a user via API first");
                        statusLabel.setForeground(AppColors.DANGER);
                        return;
                    }
                    currentUserId = bundle.users().get(0).getId();
                    projects = bundle.projects();
                    sessions = bundle.sessions();

                    DefaultComboBoxModel<ProjectItem> model = new DefaultComboBoxModel<>();
                    for (ProjectDto p : projects) {
                        model.addElement(new ProjectItem(p));
                    }
                    projectCombo.setModel(model);
                    refreshTable();
                    statusLabel.setText(sessions.size() + " session(s)  ·  " + projects.size() + " project(s)");
                    statusLabel.setForeground(AppColors.TEXT_SECONDARY);
                    if (selectedSessionId == null) {
                        clearForm();
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Load failed");
                    statusLabel.setForeground(AppColors.DANGER);
                    JOptionPane.showMessageDialog(
                            TestingSessionPanel.this,
                            rootMessage(ex),
                            "Load failed",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        for (TestingSessionDto s : sessions) {
            tableModel.addRow(new Object[]{
                    s.getId(),
                    s.getName(),
                    s.getProjectName(),
                    s.getStatus(),
                    s.getBrowser(),
                    s.getEffectiveStartUrl()
            });
        }
    }

    private void clearForm() {
        selectedSessionId = null;
        table.clearSelection();
        nameField.setText("");
        websiteUrlField.setText("");
        startPageField.setText("/");
        browserCombo.setSelectedItem("CHROME");
        instructionsArea.setText(
                "Check that the home page loads.\n"
                        + "Check that the page title and main text are visible.\n"
                        + "Check that key controls (buttons / links) are visible and usable."
        );
        scopeArea.setText(
                "Allowed: public home page and visible UI only.\n"
                        + "Not allowed: payments, login with real credentials, or destructive actions."
        );
        if (projectCombo.getItemCount() > 0) {
            projectCombo.setSelectedIndex(0);
            maybePrefillUrlFromProject();
        }
        formHint.setText("New website session (DRAFT)");
        updateEffectiveUrlHint();
    }

    private void loadSelectedIntoForm() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= sessions.size()) {
            return;
        }
        TestingSessionDto s = sessions.get(row);
        selectedSessionId = s.getId();
        nameField.setText(s.getName());
        websiteUrlField.setText(s.getWebsiteUrl());
        startPageField.setText(s.getStartPage() == null ? "" : s.getStartPage());
        browserCombo.setSelectedItem(s.getBrowser());
        instructionsArea.setText(s.getInstructions());
        scopeArea.setText(s.getAuthorizedScope());
        for (int i = 0; i < projectCombo.getItemCount(); i++) {
            ProjectItem item = projectCombo.getItemAt(i);
            if (item.project().getId().equals(s.getProjectId())) {
                projectCombo.setSelectedIndex(i);
                break;
            }
        }
        formHint.setText("Editing session #" + s.getId() + "  ·  " + s.getStatus());
        updateEffectiveUrlHint();
    }

    private void maybePrefillUrlFromProject() {
        if (selectedSessionId != null) {
            return;
        }
        ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
        if (item == null) {
            return;
        }
        String url = item.project().getWebsiteUrl();
        if (url != null && !url.isBlank() && websiteUrlField.getText().isBlank()) {
            websiteUrlField.setText(url);
            if (nameField.getText().isBlank()) {
                nameField.setText(item.project().getName() + " — Test session");
            }
            updateEffectiveUrlHint();
        }
    }

    private void saveSession() {
        ProjectItem projectItem = (ProjectItem) projectCombo.getSelectedItem();
        if (projectItem == null) {
            JOptionPane.showMessageDialog(this, "Select a project first.", "Save", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String name = nameField.getText().trim();
        String url = websiteUrlField.getText().trim();
        String startPage = startPageField.getText().trim();
        String browser = String.valueOf(browserCombo.getSelectedItem());
        String instructions = instructionsArea.getText().trim();
        String scope = scopeArea.getText().trim();

        if (name.isEmpty() || url.isEmpty() || instructions.isEmpty() || scope.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Name, website URL, “What should we check?”, and “What are we allowed to test?” are required.",
                    "Save",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        if (!url.toLowerCase().startsWith("http://") && !url.toLowerCase().startsWith("https://")) {
            JOptionPane.showMessageDialog(this, "Website URL must start with http:// or https://", "Save", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (currentUserId == null) {
            JOptionPane.showMessageDialog(this, "No user loaded.", "Save", JOptionPane.ERROR_MESSAGE);
            return;
        }

        setBusy(true);
        formHint.setText("Saving…");
        Long editingId = selectedSessionId;
        Long projectId = projectItem.project().getId();

        SwingWorker<TestingSessionDto, Void> worker = new SwingWorker<>() {
            @Override
            protected TestingSessionDto doInBackground() throws Exception {
                if (editingId == null) {
                    return apiClient.createTestingSession(
                            projectId, name, url, startPage, browser, instructions, scope, currentUserId
                    );
                }
                return apiClient.updateTestingSession(
                        editingId, name, url, startPage, browser, instructions, scope
                );
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    TestingSessionDto saved = get();
                    selectedSessionId = saved.getId();
                    formHint.setText("Saved session #" + saved.getId() + "  ·  " + saved.getStatus());
                    reloadAllKeepSelection(saved.getId());
                } catch (Exception ex) {
                    formHint.setText("Save failed");
                    JOptionPane.showMessageDialog(
                            TestingSessionPanel.this,
                            rootMessage(ex),
                            "Save failed",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void markReady() {
        if (selectedSessionId == null) {
            JOptionPane.showMessageDialog(this, "Save or select a session first.", "Ready", JOptionPane.WARNING_MESSAGE);
            return;
        }
        setBusy(true);
        Long id = selectedSessionId;
        SwingWorker<TestingSessionDto, Void> worker = new SwingWorker<>() {
            @Override
            protected TestingSessionDto doInBackground() throws Exception {
                return apiClient.markSessionReadyForPlan(id);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    TestingSessionDto s = get();
                    formHint.setText("Session #" + s.getId() + " marked READY_FOR_PLAN");
                    reloadAllKeepSelection(s.getId());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            TestingSessionPanel.this,
                            rootMessage(ex),
                            "Ready failed",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void cancelSession() {
        if (selectedSessionId == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Cancel session #" + selectedSessionId + "?",
                "Cancel Session",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        setBusy(true);
        Long id = selectedSessionId;
        SwingWorker<TestingSessionDto, Void> worker = new SwingWorker<>() {
            @Override
            protected TestingSessionDto doInBackground() throws Exception {
                return apiClient.cancelTestingSession(id);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    TestingSessionDto s = get();
                    formHint.setText("Session #" + s.getId() + " CANCELLED");
                    reloadAllKeepSelection(s.getId());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            TestingSessionPanel.this,
                            rootMessage(ex),
                            "Cancel failed",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void deleteSession() {
        if (selectedSessionId == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Permanently delete session #" + selectedSessionId + "?",
                "Delete Session",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        setBusy(true);
        Long id = selectedSessionId;
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                apiClient.deleteTestingSession(id);
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    selectedSessionId = null;
                    formHint.setText("Session deleted");
                    reloadAll();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            TestingSessionPanel.this,
                            rootMessage(ex),
                            "Delete failed",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void reloadAllKeepSelection(Long id) {
        selectedSessionId = id;
        setBusy(true);
        SwingWorker<List<TestingSessionDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<TestingSessionDto> doInBackground() throws Exception {
                return apiClient.listTestingSessions();
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    sessions = get();
                    refreshTable();
                    for (int i = 0; i < sessions.size(); i++) {
                        if (sessions.get(i).getId().equals(id)) {
                            table.setRowSelectionInterval(i, i);
                            loadSelectedIntoForm();
                            break;
                        }
                    }
                    statusLabel.setText(sessions.size() + " session(s)");
                    statusLabel.setForeground(AppColors.TEXT_SECONDARY);
                } catch (Exception ex) {
                    statusLabel.setText("Refresh failed");
                    statusLabel.setForeground(AppColors.DANGER);
                }
            }
        };
        worker.execute();
    }

    private void updateEffectiveUrlHint() {
        String base = websiteUrlField.getText().trim();
        String page = startPageField.getText().trim();
        if (base.isEmpty()) {
            effectiveUrlLabel.setText("Effective start URL: —");
            return;
        }
        if (page.isEmpty()) {
            effectiveUrlLabel.setText("Effective start URL: " + base);
            return;
        }
        if (page.startsWith("http://") || page.startsWith("https://")) {
            effectiveUrlLabel.setText("Effective start URL: " + page);
            return;
        }
        if (base.endsWith("/") && page.startsWith("/")) {
            effectiveUrlLabel.setText("Effective start URL: " + base.substring(0, base.length() - 1) + page);
        } else if (!base.endsWith("/") && !page.startsWith("/")) {
            effectiveUrlLabel.setText("Effective start URL: " + base + "/" + page);
        } else {
            effectiveUrlLabel.setText("Effective start URL: " + base + page);
        }
    }

    private void setBusy(boolean value) {
        busy = value;
        newButton.setEnabled(!busy);
        saveButton.setEnabled(!busy);
        readyButton.setEnabled(!busy);
        cancelButton.setEnabled(!busy);
        deleteButton.setEnabled(!busy);
        refreshButton.setEnabled(!busy);
        projectCombo.setEnabled(!busy);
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
        int visible = Math.max(4, rows);
        JTextArea area = new JTextArea(visible, 32);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(area.getFont().deriveFont(13f));
        // Enter inserts a newline (do not treat as focus traversal).
        area.setFocusTraversalKeysEnabled(true);
        return area;
    }

    /**
     * Multiline editor that always shows at least {@code visibleRows} lines (min 4).
     * Enter = new line, long text wraps, overflow scrolls vertically.
     * Height is locked so GridBagLayout cannot shrink it to a single line.
     */
    private JScrollPane tallScroll(JTextArea area, int visibleRows) {
        int rows = Math.max(4, visibleRows);
        area.setRows(rows);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);

        JScrollPane scroll = new JScrollPane(area);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        int line = Math.max(18, area.getFontMetrics(area.getFont()).getHeight());
        int height = (line * rows) + 20;
        Dimension locked = new Dimension(320, height);
        scroll.setPreferredSize(locked);
        scroll.setMinimumSize(locked);
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        area.setMinimumSize(new Dimension(200, height - 8));
        return scroll;
    }

    private javax.swing.event.DocumentListener simpleDocListener(Runnable action) {
        return new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                action.run();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                action.run();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                action.run();
            }
        };
    }

    private record ProjectItem(ProjectDto project) {
        @Override
        public String toString() {
            String url = project.getWebsiteUrl();
            if (url == null || url.isBlank()) {
                return project.getName();
            }
            return project.getName() + "  ·  " + url;
        }
    }

    private record ReloadBundle(
            List<UserDto> users,
            List<ProjectDto> projects,
            List<TestingSessionDto> sessions
    ) {
    }
}
