package com.aitestpro.desktop.ui.dailyreports;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.ui.components.NestedScrollFix;
import com.aitestpro.desktop.ui.components.StatCard;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.regex.Pattern;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Create / edit a daily test execution report (draft or submitted view).
 */
public class DailyReportFormPanel extends JPanel {

    private static final String[] ENV_OPTIONS = {"Development", "Staging", "Production", "Custom"};
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE;

    private final BackendApiClient apiClient;
    private final Consumer<Long> onSaved;
    private final Runnable onChanged;

    private Long reportId;
    private String reportStatus = "DRAFT";
    private List<ProjectDto> projects = List.of();
    private final List<LineSnapshot> lineSnapshots = new ArrayList<>();
    private javax.swing.Timer autoLoadTimer;
    /** When true, project/date listeners must not re-import all executions (undoes Fetch/Remove). */
    private boolean suppressAutoLoad;

    private final JComboBox<ProjectItem> projectCombo = new JComboBox<>();
    private final JComboBox<ViewModeItem> viewModeCombo = new JComboBox<>(new ViewModeItem[]{
            new ViewModeItem("OVERALL", "Overall Project View"),
            new ViewModeItem("DAILY", "Daily Execution View")
    });
    private final JTextField titleField = new JTextField(32);
    private final JSpinner reportDateSpinner = new JSpinner(new SpinnerDateModel(new Date(), null, null, java.util.Calendar.DAY_OF_MONTH));
    private final JLabel dayLabel = new JLabel(" ");
    private final JLabel testerLabel = new JLabel(UserSession.getFullName());
    private final JComboBox<MemberItem> qaLeadCombo = new JComboBox<>();
    private final JComboBox<String> envCombo = new JComboBox<>(ENV_OPTIONS);
    private final JTextField customEnvField = new JTextField(18);
    private final JTextField buildVersionField = new JTextField(18);
    private final JTextArea testingSummaryArea = new JTextArea(4, 40);
    private final JTextArea testerCommentsArea = new JTextArea(3, 40);
    private final JLabel statusLabel = new JLabel(" ");

    private final StatCard totalCard = new StatCard("Total", "0", "cases", AppColors.ACCENT);
    private final StatCard passedCard = new StatCard("Passed", "0", "cases", AppColors.SUCCESS);
    private final StatCard failedCard = new StatCard("Failed", "0", "cases", AppColors.DANGER);
    private final StatCard skippedCard = new StatCard("Skipped", "0", "cases", AppColors.WARNING);
    private final StatCard blockedCard = new StatCard("Blocked", "0", "cases", AppColors.WARNING);
    private final StatCard notExecutedCard = new StatCard("Not Executed", "0", "cases", AppColors.TEXT_SECONDARY);
    private final JLabel ratesLabel = new JLabel("Pass rate: 0% · Fail rate: 0%");

    private final DefaultListModel<AttachmentItem> attachmentModel = new DefaultListModel<>();
    private final JList<AttachmentItem> attachmentList = new JList<>(attachmentModel);

    private final DefaultTableModel linesModel = new DefaultTableModel(
            new String[]{
                    "Line ID", "TC Code", "Title", "Status", "Bug ID",
                    "Executed By", "Execution Date", "Severity", "Priority", "Reason"
            }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final TableRowSorter<DefaultTableModel> linesSorter = new TableRowSorter<>(linesModel);
    private final JTable linesTable = new JTable(linesModel);

    private final JTextField searchField = new JTextField(14);
    private final JComboBox<String> statusFilterCombo = new JComboBox<>(new String[]{
            "All", "PASSED", "FAILED", "SKIPPED", "BLOCKED", "NOT_EXECUTED"
    });

    private final JLabel fetchStatusLabel = new JLabel(" ");
    private JScrollPane formScroll;
    private JButton fetchFailedBtn;
    private JButton fetchPassedBtn;
    private JButton fetchSkippedBtn;
    private JButton fetchAllBtn;

    public DailyReportFormPanel(BackendApiClient apiClient, Consumer<Long> onSaved, Runnable onChanged) {
        this.apiClient = apiClient;
        this.onSaved = onSaved;
        this.onChanged = onChanged;
        setLayout(new BorderLayout(0, 12));
        setOpaque(false);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Create / Edit Daily Report");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        title.setForeground(AppColors.TEXT_PRIMARY);
        header.add(title, BorderLayout.WEST);
        header.add(statusLabel, BorderLayout.EAST);
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.add(buildMetaSection());
        body.add(Box.createVerticalStrut(10));
        body.add(buildSummaryStrip());
        body.add(Box.createVerticalStrut(10));
        body.add(buildTextSection());
        body.add(Box.createVerticalStrut(10));
        body.add(buildActionBar());
        body.add(Box.createVerticalStrut(10));
        body.add(buildLinesSection());
        body.add(Box.createVerticalStrut(10));
        body.add(buildAttachmentsSection());

        linesTable.setRowSorter(linesSorter);
        linesTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && linesTable.columnAtPoint(e.getPoint()) == 4) {
                    showBugFromSelectedLine();
                }
            }
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyLineFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyLineFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyLineFilters();
            }
        });
        statusFilterCombo.addActionListener(e -> applyLineFilters());

        reportDateSpinner.addChangeListener(e -> {
            updateDayLabel();
            scheduleAutoLoad();
        });
        envCombo.addActionListener(e -> customEnvField.setEnabled("Custom".equals(envCombo.getSelectedItem())));
        projectCombo.addActionListener(e -> {
            loadMembersForProject();
            scheduleAutoLoad();
        });
        viewModeCombo.addActionListener(e -> scheduleAutoLoad());
        customEnvField.setEnabled(false);
        updateDayLabel();

        add(header, BorderLayout.NORTH);
        formScroll = new JScrollPane(body);
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.getVerticalScrollBar().setUnitIncrement(24);
        formScroll.getHorizontalScrollBar().setUnitIncrement(24);
        formScroll.setWheelScrollingEnabled(true);
        add(formScroll, BorderLayout.CENTER);
        NestedScrollFix.install(formScroll);
    }

    public void setProjects(List<ProjectDto> list) {
        projects = list == null ? List.of() : list;
        projectCombo.removeAllItems();
        projectCombo.addItem(new ProjectItem(0, "— Select project —"));
        for (ProjectDto p : projects) {
            projectCombo.addItem(new ProjectItem(p.getId(), p.getName()));
        }
    }

    public void startNew() {
        reportId = null;
        reportStatus = "DRAFT";
        titleField.setText("");
        reportDateSpinner.setValue(new Date());
        qaLeadCombo.removeAllItems();
        qaLeadCombo.addItem(new MemberItem(null, "— Optional —"));
        envCombo.setSelectedItem("Staging");
        customEnvField.setText("");
        buildVersionField.setText("");
        testingSummaryArea.setText("");
        testerCommentsArea.setText("");
        attachmentModel.clear();
        linesModel.setRowCount(0);
        lineSnapshots.clear();
        refreshSummaryCards(null);
        statusLabel.setText("New draft");
        viewModeCombo.setSelectedIndex(0);
        if (projectCombo.getItemCount() > 1) {
            projectCombo.setSelectedIndex(1);
        } else {
            scheduleAutoLoad();
        }
    }

    public void loadReport(long id) {
        statusLabel.setText("Loading…");
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.getDailyReport(id);
            }

            @Override
            protected void done() {
                try {
                    applyReport(get());
                    statusLabel.setText("Loaded " + get().path("publicId").asText(""));
                } catch (Exception ex) {
                    statusLabel.setText("Load failed");
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, ex.getMessage(), "Load report",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void applyReport(JsonNode node) {
        boolean previousSuppress = suppressAutoLoad;
        suppressAutoLoad = true;
        if (autoLoadTimer != null) {
            autoLoadTimer.stop();
        }
        try {
            reportId = node.path("id").asLong();
            selectProject(node.path("projectId").asLong());
            titleField.setText(node.path("title").asText(""));
            String date = node.path("reportDate").asText("");
            if (!date.isBlank()) {
                try {
                    LocalDate ld = LocalDate.parse(date);
                    LocalDate current = reportDateLocal();
                    if (!ld.equals(current)) {
                        reportDateSpinner.setValue(java.sql.Date.valueOf(ld));
                    }
                } catch (Exception ignored) {
                    // keep spinner as-is
                }
            }
            updateDayLabel();
            dayLabel.setText(node.path("dayName").asText(dayLabel.getText()));
            testerLabel.setText(node.path("testerName").asText(UserSession.getFullName()));
            Long qaId = node.hasNonNull("qaLeadUserId") ? node.get("qaLeadUserId").asLong() : null;
            selectQaLead(qaId);
            String env = node.path("environment").asText("Staging");
            envCombo.setSelectedItem(matchEnv(env));
            customEnvField.setText(node.path("customEnvironment").asText(""));
            customEnvField.setEnabled("Custom".equals(envCombo.getSelectedItem()));
            buildVersionField.setText(node.path("buildVersion").asText(""));
            testingSummaryArea.setText(node.path("testingSummary").asText(""));
            testerCommentsArea.setText(node.path("testerComments").asText(""));
            refreshSummaryCards(node.path("summary"));
            fillLines(node.path("testCases"));
            fillAttachments(node.path("attachments"));
            reportStatus = node.path("status").asText("DRAFT");
            boolean draft = "DRAFT".equalsIgnoreCase(reportStatus);
            statusLabel.setText((draft ? "Draft" : "Submitted") + " · " + node.path("publicId").asText(""));
        } finally {
            suppressAutoLoad = previousSuppress;
        }
    }

    private void selectProject(long projectId) {
        for (int i = 0; i < projectCombo.getItemCount(); i++) {
            ProjectItem item = projectCombo.getItemAt(i);
            if (item != null && item.id == projectId) {
                projectCombo.setSelectedIndex(i);
                loadMembersForProject();
                return;
            }
        }
    }

    private void selectQaLead(Long qaId) {
        if (qaId == null) {
            qaLeadCombo.setSelectedIndex(0);
            return;
        }
        for (int i = 0; i < qaLeadCombo.getItemCount(); i++) {
            MemberItem m = qaLeadCombo.getItemAt(i);
            if (m != null && m.userId != null && m.userId.equals(qaId)) {
                qaLeadCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private static String matchEnv(String env) {
        if (env == null) {
            return "Staging";
        }
        for (String opt : ENV_OPTIONS) {
            if (opt.equalsIgnoreCase(env)) {
                return opt;
            }
        }
        return env;
    }

    private JPanel buildMetaSection() {
        JPanel card = formCard();
        card.setLayout(new GridLayout(0, 2, 12, 8));
        card.add(labelPair("Project", projectCombo));
        card.add(labelPair("Title", titleField));
        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        dateRow.setOpaque(false);
        dateRow.add(reportDateSpinner);
        dateRow.add(new JLabel("Day:"));
        dateRow.add(dayLabel);
        card.add(labelPair("Report date", dateRow));
        card.add(labelPair("Tester", testerLabel));
        card.add(labelPair("QA lead", qaLeadCombo));
        JPanel envRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        envRow.setOpaque(false);
        envRow.add(envCombo);
        envRow.add(customEnvField);
        card.add(labelPair("Environment", envRow));
        card.add(labelPair("Build version", buildVersionField));
        card.add(labelPair("View mode", viewModeCombo));
        return card;
    }

    private JPanel buildSummaryStrip() {
        JPanel wrap = new JPanel(new BorderLayout(0, 6));
        wrap.setOpaque(false);
        JPanel row = new JPanel(new GridLayout(1, 6, 8, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        row.add(totalCard);
        row.add(passedCard);
        row.add(failedCard);
        row.add(skippedCard);
        row.add(blockedCard);
        row.add(notExecutedCard);
        ratesLabel.setForeground(AppColors.TEXT_SECONDARY);
        wrap.add(row, BorderLayout.CENTER);
        wrap.add(ratesLabel, BorderLayout.SOUTH);
        return wrap;
    }

    private JPanel buildTextSection() {
        JPanel card = formCard();
        card.setLayout(new GridLayout(0, 1, 0, 8));
        testingSummaryArea.setLineWrap(true);
        testingSummaryArea.setWrapStyleWord(true);
        testerCommentsArea.setLineWrap(true);
        testerCommentsArea.setWrapStyleWord(true);
        card.add(titledScroll("Testing summary", testingSummaryArea));
        card.add(titledScroll("Tester comments", testerCommentsArea));
        return card;
    }

    private JPanel buildActionBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        JButton save = primaryButton("Save Draft");
        JButton submit = primaryButton("Submit");
        JButton pdf = new JButton("Export PDF");
        JButton share = new JButton("Share with Client");
        save.addActionListener(e -> saveDraft(false));
        submit.addActionListener(e -> saveDraft(true));
        pdf.addActionListener(e -> exportPdf());
        share.addActionListener(e -> shareReport());
        bar.add(save);
        bar.add(submit);
        bar.add(pdf);
        bar.add(share);
        return bar;
    }

    private JPanel buildLinesSection() {
        JPanel card = formCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel head = sectionHead("Test execution lines");
        card.add(head);

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterRow.setOpaque(false);
        filterRow.add(new JLabel("Search"));
        filterRow.add(searchField);
        filterRow.add(new JLabel("Status"));
        filterRow.add(statusFilterCombo);
        JButton refreshData = new JButton("Refresh Data");
        refreshData.addActionListener(e -> runAutoLoad(false));
        JButton reloadAll = new JButton("Reload All Executions");
        reloadAll.setToolTipText("Re-import every project test case and clear removals");
        reloadAll.addActionListener(e -> {
            int ok = JOptionPane.showConfirmDialog(this,
                    "Reload all project executions? Removed lines will come back.",
                    "Reload All", JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                runAutoLoad(true);
            }
        });
        JButton viewDetails = new JButton("View Details");
        viewDetails.addActionListener(e -> showLineDetails());
        JButton noteBug = new JButton("Note bug");
        noteBug.addActionListener(e -> showBugFromSelectedLine());
        filterRow.add(refreshData);
        filterRow.add(reloadAll);
        filterRow.add(viewDetails);
        filterRow.add(noteBug);
        card.add(filterRow);

        linesTable.setRowHeight(26);
        linesTable.setSelectionMode(javax.swing.ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JScrollPane tableScroll = new JScrollPane(linesTable);
        tableScroll.setPreferredSize(new Dimension(100, 220));
        card.add(tableScroll);

        JPanel removeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        removeRow.setOpaque(false);
        JButton removeLine = new JButton("Remove Selected Lines");
        removeLine.setToolTipText("Remove from this report only — does not delete test cases, bugs, or executions");
        removeLine.addActionListener(e -> removeSelectedLine());
        removeRow.add(removeLine);
        card.add(removeRow);

        JPanel bulkRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bulkRow.setOpaque(false);
        fetchPassedBtn = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Fetch Passed");
        fetchPassedBtn.setToolTipText("Show only PASSED test cases from the selected project");
        fetchPassedBtn.addActionListener(e -> fetchByStatuses("PASSED", "passed"));
        fetchFailedBtn = com.aitestpro.desktop.ui.components.UiKit.dangerButton("Fetch Failed");
        fetchFailedBtn.setToolTipText("Show only FAILED test cases from the selected project");
        fetchFailedBtn.addActionListener(e -> fetchByStatuses("FAILED", "failed"));
        fetchSkippedBtn = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Fetch Skipped");
        fetchSkippedBtn.setToolTipText("Show only SKIPPED test cases from the selected project");
        fetchSkippedBtn.addActionListener(e -> fetchByStatuses("SKIPPED", "skipped"));
        fetchAllBtn = com.aitestpro.desktop.ui.components.UiKit.primaryButton("Fetch All");
        fetchAllBtn.setToolTipText("Show PASSED, FAILED and SKIPPED test cases together");
        fetchAllBtn.addActionListener(e -> fetchByStatuses("PASSED,FAILED,SKIPPED", "passed/failed/skipped"));
        bulkRow.add(fetchPassedBtn);
        bulkRow.add(fetchFailedBtn);
        bulkRow.add(fetchSkippedBtn);
        bulkRow.add(fetchAllBtn);
        card.add(bulkRow);

        fetchStatusLabel.setForeground(AppColors.TEXT_SECONDARY);
        fetchStatusLabel.setAlignmentX(LEFT_ALIGNMENT);
        card.add(fetchStatusLabel);
        return card;
    }

    private JPanel buildAttachmentsSection() {
        JPanel card = formCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(sectionHead("Attachments"));
        attachmentList.setVisibleRowCount(4);
        card.add(new JScrollPane(attachmentList));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        actions.setOpaque(false);
        JButton addFile = new JButton("Add file…");
        JButton download = new JButton("Download");
        JButton remove = new JButton("Remove");
        addFile.addActionListener(e -> uploadAttachment());
        download.addActionListener(e -> downloadSelectedAttachment());
        remove.addActionListener(e -> deleteSelectedAttachment());
        actions.add(addFile);
        actions.add(download);
        actions.add(remove);
        card.add(actions);
        return card;
    }

    private void updateDayLabel() {
        Date d = (Date) reportDateSpinner.getValue();
        LocalDate ld = new java.sql.Date(d.getTime()).toLocalDate();
        dayLabel.setText(ld.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH));
    }

    private void loadMembersForProject() {
        ProjectItem selected = (ProjectItem) projectCombo.getSelectedItem();
        qaLeadCombo.removeAllItems();
        qaLeadCombo.addItem(new MemberItem(null, "— Optional —"));
        if (selected == null || selected.id <= 0) {
            return;
        }
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.listProjectMembers(selected.id);
            }

            @Override
            protected void done() {
                try {
                    JsonNode root = get();
                    if (root != null && root.isArray()) {
                        for (JsonNode m : root) {
                            qaLeadCombo.addItem(new MemberItem(
                                    m.path("userId").asLong(),
                                    m.path("fullName").asText(m.path("username").asText(""))
                            ));
                        }
                    }
                } catch (Exception ignored) {
                    // optional field
                }
            }
        }.execute();
    }

    private ObjectNode buildUpsert() throws ApiException {
        ProjectItem project = (ProjectItem) projectCombo.getSelectedItem();
        if (project == null || project.id <= 0) {
            throw new ApiException("Select a project.");
        }
        String title = titleField.getText().trim();
        if (title.isBlank()) {
            throw new ApiException("Title is required.");
        }
        Date d = (Date) reportDateSpinner.getValue();
        LocalDate reportDate = new java.sql.Date(d.getTime()).toLocalDate();
        ObjectNode body = apiClient.mapper().createObjectNode();
        body.put("projectId", project.id);
        body.put("title", title);
        body.put("reportDate", reportDate.format(ISO));
        MemberItem qa = (MemberItem) qaLeadCombo.getSelectedItem();
        if (qa != null && qa.userId != null) {
            body.put("qaLeadUserId", qa.userId);
        }
        String env = String.valueOf(envCombo.getSelectedItem());
        body.put("environment", env);
        String custom = customEnvField.getText().trim();
        if (!custom.isBlank()) {
            body.put("customEnvironment", custom);
        }
        String build = buildVersionField.getText().trim();
        if (!build.isBlank()) {
            body.put("buildVersion", build);
        }
        String summary = testingSummaryArea.getText().trim();
        if (!summary.isBlank()) {
            body.put("testingSummary", summary);
        }
        String comments = testerCommentsArea.getText().trim();
        if (!comments.isBlank()) {
            body.put("testerComments", comments);
        }
        return body;
    }

    private void saveDraft(boolean thenSubmit) {
        statusLabel.setText("Saving…");
        final boolean preservePreviewRemovals = reportId == null && !lineSnapshots.isEmpty();
        final java.util.Set<Long> retainedTcIds = new java.util.LinkedHashSet<>();
        if (preservePreviewRemovals) {
            for (LineSnapshot snap : lineSnapshots) {
                if (snap.testCaseId() > 0) {
                    retainedTcIds.add(snap.testCaseId());
                }
            }
        }
        new SwingWorker<JsonNode, Void>() {
            private boolean submit = thenSubmit;

            @Override
            protected JsonNode doInBackground() throws Exception {
                ObjectNode body = buildUpsert();
                JsonNode saved;
                boolean created = reportId == null;
                if (created) {
                    saved = apiClient.createDailyReport(body.toString());
                } else {
                    saved = apiClient.updateDailyReport(reportId, body.toString());
                }
                long id = saved.path("id").asLong();
                if (created) {
                    saved = apiClient.importDailyReportProject(id, selectedViewMode(), true);
                    if (preservePreviewRemovals && !retainedTcIds.isEmpty()) {
                        java.util.List<Long> removeIds = new java.util.ArrayList<>();
                        JsonNode cases = saved.path("testCases");
                        if (cases.isArray()) {
                            for (JsonNode line : cases) {
                                long tcId = line.path("testCaseId").asLong(0);
                                long lineId = line.path("id").asLong(0);
                                if (lineId > 0 && tcId > 0 && !retainedTcIds.contains(tcId)) {
                                    removeIds.add(lineId);
                                }
                            }
                        }
                        if (!removeIds.isEmpty()) {
                            saved = apiClient.removeDailyReportLines(id, removeIds);
                        }
                    }
                }
                if (submit) {
                    saved = apiClient.submitDailyReport(id);
                }
                return saved;
            }

            @Override
            protected void done() {
                try {
                    JsonNode saved = get();
                    applyReport(saved);
                    if (onSaved != null) {
                        onSaved.accept(reportId);
                    }
                    if (onChanged != null) {
                        onChanged.run();
                    }
                    statusLabel.setText(submit ? "Submitted" : "Draft saved");
                } catch (Exception ex) {
                    statusLabel.setText("Save failed");
                    String msg = ex.getCause() instanceof ApiException ? ex.getCause().getMessage() : ex.getMessage();
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, msg, "Save report",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void exportPdf() {
        if (reportId == null) {
            JOptionPane.showMessageDialog(this, "Save the report first.", "Export PDF", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("daily-report-" + reportId + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                byte[] pdf = apiClient.downloadDailyReportPdf(reportId);
                Files.write(target, pdf);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this,
                            "Saved to " + target.toAbsolutePath(), "Export PDF", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, ex.getMessage(), "Export PDF",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void shareReport() {
        if (reportId == null) {
            JOptionPane.showMessageDialog(this, "Save the report first.", "Share", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JTextField clientName = new JTextField(24);
        JTextField clientEmail = new JTextField(24);
        JTextField subject = new JTextField(24);
        JTextArea message = new JTextArea(4, 24);
        message.setLineWrap(true);
        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.add(new JLabel("Client name"));
        form.add(clientName);
        form.add(new JLabel("Client email"));
        form.add(clientEmail);
        form.add(new JLabel("Subject"));
        form.add(subject);
        form.add(new JLabel("Message"));
        form.add(new JScrollPane(message));
        int ok = JOptionPane.showConfirmDialog(this, form, "Share with client", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        ObjectNode body = apiClient.mapper().createObjectNode();
        body.put("clientName", clientName.getText().trim());
        body.put("clientEmail", clientEmail.getText().trim());
        body.put("subject", subject.getText().trim());
        body.put("message", message.getText().trim());
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.shareDailyReport(reportId, body.toString());
            }

            @Override
            protected void done() {
                try {
                    JsonNode result = get();
                    String status = result.path("deliveryStatus").asText("");
                    String draft = result.path("emailDraft").asText("");
                    if ("LOCAL_OUTBOX".equals(status) && !draft.isBlank()) {
                        JTextArea area = new JTextArea(draft, 16, 48);
                        area.setEditable(false);
                        JOptionPane.showMessageDialog(DailyReportFormPanel.this, new JScrollPane(area),
                                "Local outbox — email draft", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(DailyReportFormPanel.this,
                                result.path("message").asText("Shared."), "Share", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, ex.getMessage(), "Share",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void fetchByStatuses(String statusesCsv, String label) {
        if (isSubmitted()) {
            JOptionPane.showMessageDialog(this, "Submitted reports are read-only.", "Fetch",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        ProjectItem project = (ProjectItem) projectCombo.getSelectedItem();
        if (project == null || project.id <= 0) {
            JOptionPane.showMessageDialog(this, "Select a project first.", "Fetch", JOptionPane.WARNING_MESSAGE);
            return;
        }
        setFetchBusy(true, "Fetching " + label + " test cases…");
        ensureReportIdForLines(() -> new SwingWorker<FetchResult, Void>() {
            @Override
            protected FetchResult doInBackground() throws Exception {
                JsonNode report = apiClient.fetchDailyReportByStatus(
                        reportId, statusesCsv, selectedViewMode(), true);
                int total = 0;
                JsonNode cases = report.path("testCases");
                if (cases.isArray()) {
                    total = cases.size();
                }
                return new FetchResult(report, total, total);
            }

            @Override
            protected void done() {
                setFetchBusy(false, null);
                try {
                    FetchResult result = get();
                    applyReport(result.report());
                    syncStatusFilterToFetch(statusesCsv);
                    if (onChanged != null) {
                        onChanged.run();
                    }
                    if (result.matchedTotal() == 0) {
                        fetchStatusLabel.setText("No " + label + " test cases found for this project/date.");
                        JOptionPane.showMessageDialog(DailyReportFormPanel.this,
                                "No " + label + " test cases were found for the selected project and view mode.",
                                "Fetch " + label, JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        fetchStatusLabel.setText("Showing " + result.matchedTotal() + " " + label
                                + " test case(s).");
                    }
                    statusLabel.setText("Draft · executions updated");
                } catch (Exception ex) {
                    Throwable t = ex;
                    while (t.getCause() != null) {
                        t = t.getCause();
                    }
                    fetchStatusLabel.setText(t.getMessage());
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, t.getMessage(),
                            "Fetch failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute());
    }

    /** Align the Status dropdown with the Fetch button that was clicked. */
    private void syncStatusFilterToFetch(String statusesCsv) {
        java.util.Set<String> wanted = parseStatusCsv(statusesCsv);
        String filter = "All";
        if (wanted.size() == 1) {
            filter = wanted.iterator().next();
        }
        statusFilterCombo.setSelectedItem(filter);
        applyLineFilters();
    }

    private static java.util.Set<String> parseStatusCsv(String csv) {
        java.util.Set<String> out = new java.util.LinkedHashSet<>();
        if (csv == null) {
            return out;
        }
        for (String part : csv.split("[,\\s]+")) {
            if (!part.isBlank()) {
                out.add(part.trim().toUpperCase(Locale.ROOT));
            }
        }
        return out;
    }

    private void setFetchBusy(boolean busy, String message) {
        if (fetchFailedBtn != null) {
            fetchFailedBtn.setEnabled(!busy);
        }
        if (fetchPassedBtn != null) {
            fetchPassedBtn.setEnabled(!busy);
        }
        if (fetchSkippedBtn != null) {
            fetchSkippedBtn.setEnabled(!busy);
        }
        if (fetchAllBtn != null) {
            fetchAllBtn.setEnabled(!busy);
        }
        if (message != null) {
            fetchStatusLabel.setText(message);
            statusLabel.setText(message);
        } else if (!busy) {
            // keep last result text
        }
    }

    private void ensureReportIdForLines(Runnable after) {
        if (reportId != null) {
            after.run();
            return;
        }
        statusLabel.setText("Creating draft for lines…");
        fetchStatusLabel.setText("Creating draft…");
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.createDailyReport(buildUpsert().toString());
            }

            @Override
            protected void done() {
                try {
                    applyReport(get());
                    after.run();
                } catch (Exception ex) {
                    setFetchBusy(false, null);
                    Throwable t = ex;
                    while (t.getCause() != null) {
                        t = t.getCause();
                    }
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, t.getMessage(), "Report",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private record FetchResult(JsonNode report, int added, int matchedTotal) {
    }

    private void scheduleAutoLoad() {
        if (suppressAutoLoad) {
            return;
        }
        if (autoLoadTimer != null) {
            autoLoadTimer.stop();
        }
        autoLoadTimer = new Timer(450, e -> {
            if (!suppressAutoLoad) {
                runAutoLoad();
            }
        });
        autoLoadTimer.setRepeats(false);
        autoLoadTimer.start();
    }

    private void runAutoLoad() {
        runAutoLoad(false);
    }

    private void runAutoLoad(boolean resetAll) {
        if (suppressAutoLoad || isSubmitted()) {
            return;
        }
        ProjectItem project = (ProjectItem) projectCombo.getSelectedItem();
        if (project == null || project.id <= 0) {
            return;
        }
        String mode = selectedViewMode();
        LocalDate date = reportDateLocal();
        statusLabel.setText(resetAll ? "Reloading all executions…" : "Loading project data…");
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                if (reportId != null) {
                    if (resetAll) {
                        return apiClient.importDailyReportProject(reportId, mode, true);
                    }
                    // Empty draft: first-time populate. Otherwise reload saved lines only —
                    // never re-import all statuses (that undoes Fetch All Failed/Passed/Skipped).
                    JsonNode current = apiClient.getDailyReport(reportId);
                    if (!current.path("testCases").isArray() || current.path("testCases").isEmpty()) {
                        return apiClient.ensureDailyReportLines(reportId, mode);
                    }
                    return current;
                }
                return apiClient.getDailyReportProjectExecution(project.id, date.format(ISO), mode);
            }

            @Override
            protected void done() {
                try {
                    JsonNode result = get();
                    if (reportId != null) {
                        applyReport(result);
                        if (onChanged != null) {
                            onChanged.run();
                        }
                    } else {
                        applyProjectExecutionPreview(result);
                    }
                    statusLabel.setText(reportId == null ? "Preview · review then Save Draft" : "Draft · executions loaded");
                } catch (Exception ex) {
                    statusLabel.setText("Load failed");
                    Throwable t = ex;
                    while (t.getCause() != null) {
                        t = t.getCause();
                    }
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, t.getMessage(),
                            "Project data", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void applyProjectExecutionPreview(JsonNode node) {
        refreshSummaryCards(node.path("summary"));
        fillLinesFromArray(node.path("rows"), true);
        int total = node.path("summary").path("total").asInt(0);
        int notExec = node.path("summary").path("notExecuted").asInt(0);
        int onDate = node.path("executedOnDate").asInt(0);
        if ("DAILY".equals(selectedViewMode()) && total > 0 && notExec == total) {
            statusLabel.setText("Daily view: no executions on this date (" + onDate
                    + " executed). Switch to Overall Project View for latest Pass/Fail.");
        }
    }

    private boolean isSubmitted() {
        return "SUBMITTED".equalsIgnoreCase(reportStatus);
    }

    private String selectedViewMode() {
        ViewModeItem item = (ViewModeItem) viewModeCombo.getSelectedItem();
        return item == null ? "OVERALL" : item.mode;
    }

    private LocalDate reportDateLocal() {
        Date d = (Date) reportDateSpinner.getValue();
        return new java.sql.Date(d.getTime()).toLocalDate();
    }

    private void applyLineFilters() {
        List<RowFilter<Object, Object>> filters = new ArrayList<>();
        String status = String.valueOf(statusFilterCombo.getSelectedItem());
        if (!"All".equals(status)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(status) + "$", 3));
        }
        String text = searchField.getText().trim();
        if (!text.isEmpty()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(text), 1, 2, 4, 5));
        }
        linesSorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
    }

    private void showLineDetails() {
        LineSnapshot snap = selectedLineSnapshot();
        if (snap == null) {
            return;
        }
        StringBuilder body = new StringBuilder();
        body.append("TC Code: ").append(snap.tcCode()).append('\n');
        body.append("Title: ").append(snap.title()).append('\n');
        body.append("Status: ").append(snap.status()).append('\n');
        body.append("Bug ID: ").append(nullToEmpty(snap.bugPublicId())).append('\n');
        body.append("Severity: ").append(nullToEmpty(snap.severity())).append('\n');
        body.append("Priority: ").append(nullToEmpty(snap.priority())).append('\n');
        body.append("Executed by: ").append(nullToEmpty(snap.executedBy())).append('\n');
        body.append("Execution date: ").append(nullToEmpty(snap.executionDate())).append('\n');
        if (snap.reason() != null && !snap.reason().isBlank()) {
            body.append("Reason: ").append(snap.reason()).append('\n');
        }
        body.append("\nDescription:\n").append(nullToEmpty(snap.description())).append('\n');
        body.append("\nSteps:\n").append(nullToEmpty(snap.steps())).append('\n');
        body.append("\nExpected:\n").append(nullToEmpty(snap.expected())).append('\n');
        body.append("\nActual:\n").append(nullToEmpty(snap.actual())).append('\n');
        JTextArea area = new JTextArea(body.toString(), 18, 52);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Test case details",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void showBugFromSelectedLine() {
        LineSnapshot snap = selectedLineSnapshot();
        if (snap == null || snap.bugPublicId() == null || snap.bugPublicId().isBlank()) {
            JOptionPane.showMessageDialog(this, "No bug on this line.", "Bug", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        StringBuilder body = new StringBuilder();
        body.append("Bug ID: ").append(snap.bugPublicId()).append('\n');
        body.append("Severity: ").append(nullToEmpty(snap.severity())).append('\n');
        body.append("Priority: ").append(nullToEmpty(snap.priority())).append('\n');
        body.append("Status: ").append(nullToEmpty(snap.bugStatus())).append('\n');
        body.append("Assignee: ").append(nullToEmpty(snap.assignedDev())).append('\n');
        body.append("\nLinked TC: ").append(snap.tcCode()).append(" — ").append(snap.title());
        if (snap.reason() != null && !snap.reason().isBlank()) {
            body.append("\nReason: ").append(snap.reason());
        }
        JOptionPane.showMessageDialog(this, body.toString(), "Bug details", JOptionPane.INFORMATION_MESSAGE);
    }

    private LineSnapshot selectedLineSnapshot() {
        int viewRow = linesTable.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = linesTable.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= lineSnapshots.size()) {
            return null;
        }
        return lineSnapshots.get(modelRow);
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private void removeSelectedLine() {
        int[] viewRows = linesTable.getSelectedRows();
        if (viewRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Select one or more lines to remove.", "Remove",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (reportId == null) {
            // Preview mode: remove from local table only
            java.util.Arrays.sort(viewRows);
            for (int i = viewRows.length - 1; i >= 0; i--) {
                int modelRow = linesTable.convertRowIndexToModel(viewRows[i]);
                if (modelRow >= 0 && modelRow < lineSnapshots.size()) {
                    lineSnapshots.remove(modelRow);
                }
                if (modelRow >= 0 && modelRow < linesModel.getRowCount()) {
                    linesModel.removeRow(modelRow);
                }
            }
            linesTable.clearSelection();
            linesTable.setEnabled(true);
            recountFromTable();
            return;
        }
        java.util.List<Long> ids = new java.util.ArrayList<>();
        for (int viewRow : viewRows) {
            int row = linesTable.convertRowIndexToModel(viewRow);
            if (row < 0 || row >= linesModel.getRowCount()) {
                continue;
            }
            long lineId = parseLineId(linesModel.getValueAt(row, 0));
            if (lineId > 0) {
                ids.add(lineId);
            }
        }
        if (ids.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Save the report first so lines have IDs.", "Remove line",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        linesTable.setEnabled(false);
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.removeDailyReportLines(reportId, ids);
            }

            @Override
            protected void done() {
                try {
                    applyReport(get());
                    linesTable.clearSelection();
                    linesTable.setEnabled(true);
                    linesTable.requestFocusInWindow();
                    if (onChanged != null) {
                        onChanged.run();
                    }
                } catch (Exception ex) {
                    linesTable.setEnabled(true);
                    Throwable t = ex;
                    while (t.getCause() != null) {
                        t = t.getCause();
                    }
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, t.getMessage(), "Remove line",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private static long parseLineId(Object rawId) {
        if (rawId instanceof Number number) {
            return number.longValue();
        }
        if (rawId == null) {
            return 0;
        }
        String text = String.valueOf(rawId).trim();
        if (text.isEmpty() || "—".equals(text) || "-".equals(text)) {
            return 0;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private void recountFromTable() {
        int total = linesModel.getRowCount();
        int passed = 0, failed = 0, skipped = 0, blocked = 0, notExec = 0;
        for (int i = 0; i < total; i++) {
            String status = String.valueOf(linesModel.getValueAt(i, 3));
            switch (status) {
                case "PASSED" -> passed++;
                case "FAILED" -> failed++;
                case "SKIPPED" -> skipped++;
                case "BLOCKED" -> blocked++;
                default -> notExec++;
            }
        }
        totalCard.setValue(String.valueOf(total));
        passedCard.setValue(String.valueOf(passed));
        failedCard.setValue(String.valueOf(failed));
        skippedCard.setValue(String.valueOf(skipped));
        blockedCard.setValue(String.valueOf(blocked));
        notExecutedCard.setValue(String.valueOf(notExec));
        int executed = passed + failed;
        double passRate = executed == 0 ? 0 : (passed * 100.0 / executed);
        double failRate = executed == 0 ? 0 : (failed * 100.0 / executed);
        ratesLabel.setText(String.format(Locale.US, "Pass rate: %.2f%% · Fail rate: %.2f%%", passRate, failRate));
    }

    private void uploadAttachment() {
        if (reportId == null) {
            JOptionPane.showMessageDialog(this, "Save the report first.", "Attachment", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "PDF and images", "pdf", "png", "jpg", "jpeg", "gif", "webp"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path file = chooser.getSelectedFile().toPath();
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.uploadDailyReportAttachment(reportId, file);
            }

            @Override
            protected void done() {
                try {
                    applyReport(get());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, ex.getMessage(), "Upload",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void downloadSelectedAttachment() {
        AttachmentItem item = attachmentList.getSelectedValue();
        if (item == null || reportId == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(item.fileName));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                byte[] bytes = apiClient.downloadDailyReportAttachment(reportId, item.id);
                Files.write(target, bytes);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, "Saved.", "Download",
                            JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, ex.getMessage(), "Download",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void deleteSelectedAttachment() {
        AttachmentItem item = attachmentList.getSelectedValue();
        if (item == null || reportId == null) {
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                apiClient.deleteDailyReportAttachment(reportId, item.id);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    loadReport(reportId);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, ex.getMessage(), "Delete attachment",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void refreshSummaryCards(JsonNode summary) {
        if (summary == null || summary.isMissingNode()) {
            totalCard.setValue("0");
            passedCard.setValue("0");
            failedCard.setValue("0");
            skippedCard.setValue("0");
            blockedCard.setValue("0");
            notExecutedCard.setValue("0");
            if (ratesLabel != null) {
                ratesLabel.setText("Pass rate: 0% · Fail rate: 0%");
            }
            return;
        }
        totalCard.setValue(String.valueOf(summary.path("total").asInt(0)));
        passedCard.setValue(String.valueOf(summary.path("passed").asInt(0)));
        failedCard.setValue(String.valueOf(summary.path("failed").asInt(0)));
        skippedCard.setValue(String.valueOf(summary.path("skipped").asInt(0)));
        blockedCard.setValue(String.valueOf(summary.path("blocked").asInt(0)));
        notExecutedCard.setValue(String.valueOf(summary.path("notExecuted").asInt(0)));
        if (ratesLabel != null) {
            ratesLabel.setText("Pass rate: " + summary.path("passRate").asText("0")
                    + "% · Fail rate: " + summary.path("failRate").asText("0") + "%");
        }
    }

    private void fillLines(JsonNode lines) {
        fillLinesFromArray(lines, false);
    }

    private void fillLinesFromArray(JsonNode lines, boolean executionRows) {
        linesTable.clearSelection();
        linesModel.setRowCount(0);
        lineSnapshots.clear();
        if (lines == null || !lines.isArray()) {
            applyLineFilters();
            linesTable.setEnabled(true);
            return;
        }
        for (JsonNode line : lines) {
            long lineId = executionRows ? 0 : line.path("id").asLong(0);
            long testCaseId = executionRows
                    ? line.path("testCaseId").asLong(0)
                    : line.path("testCaseId").asLong(0);
            String status = executionRows
                    ? line.path("status").asText("")
                    : line.path("resultStatus").asText("");
            String tcCode = line.path("tcCode").asText(
                    testCaseId > 0 ? String.format(Locale.US, "TC-%06d", testCaseId) : "");
            String title = line.path("title").asText("");
            String bugPublicId = line.path("bugPublicId").asText("");
            String executedBy = line.path("executedBy").asText("");
            String execDate = line.path("executionDate").asText("");
            String severity = line.path("severity").asText("");
            String priority = line.path("priority").asText("");
            String reason = line.path("skipReason").asText("");
            if (reason.isBlank()) {
                reason = line.path("reason").asText("");
            }
            lineSnapshots.add(new LineSnapshot(
                    lineId,
                    testCaseId,
                    tcCode,
                    title,
                    status,
                    bugPublicId,
                    severity,
                    priority,
                    line.path("bugStatus").asText(""),
                    line.path("assignedDev").asText(""),
                    executedBy,
                    execDate,
                    line.path("steps").asText(""),
                    line.path("expected").asText(""),
                    line.path("actual").asText(""),
                    line.path("description").asText(""),
                    reason
            ));
            linesModel.addRow(new Object[]{
                    lineId > 0 ? lineId : "—",
                    tcCode,
                    title,
                    status,
                    bugPublicId.isBlank() ? "—" : bugPublicId,
                    executedBy.isBlank() ? "—" : executedBy,
                    execDate.isBlank() ? "—" : execDate,
                    severity.isBlank() ? "—" : severity,
                    priority.isBlank() ? "—" : priority,
                    reason.isBlank() ? "—" : reason
            });
        }
        applyLineFilters();
        linesTable.clearSelection();
        linesTable.setEnabled(true);
        linesTable.revalidate();
        linesTable.repaint();
    }

    private void fillAttachments(JsonNode attachments) {
        attachmentModel.clear();
        if (attachments == null || !attachments.isArray()) {
            return;
        }
        for (JsonNode a : attachments) {
            attachmentModel.addElement(new AttachmentItem(
                    a.path("id").asLong(),
                    a.path("fileName").asText("file")
            ));
        }
    }

    private static long parseLong(String text) {
        return parseTestCaseId(text);
    }

    /** Accepts 20, TC-20, TC-000020. Returns <=0 when invalid. */
    private static long parseTestCaseId(String text) {
        if (text == null || text.isBlank()) {
            return -1;
        }
        String digits = text.trim().toUpperCase(Locale.ROOT).replaceAll("[^0-9]", "");
        if (digits.isBlank()) {
            return -1;
        }
        try {
            return Long.parseLong(digits);
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private static JPanel formCard() {
        JPanel card = new JPanel();
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                new EmptyBorder(14, 14, 14, 14)
        ));
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1200));
        return card;
    }

    private static JPanel labelPair(String label, java.awt.Component field) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setForeground(AppColors.TEXT_SECONDARY);
        row.add(l, BorderLayout.NORTH);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    private static JLabel sectionHead(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 14f));
        l.setForeground(AppColors.TEXT_PRIMARY);
        l.setBorder(new EmptyBorder(0, 0, 6, 0));
        return l;
    }

    private static JPanel titledScroll(String title, JTextArea area) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        p.add(new JLabel(title), BorderLayout.NORTH);
        p.add(new JScrollPane(area), BorderLayout.CENTER);
        return p;
    }

    private static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(AppColors.ACCENT);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorderPainted(false);
        return b;
    }

    record ProjectItem(long id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    record MemberItem(Long userId, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    record AttachmentItem(long id, String fileName) {
        @Override
        public String toString() {
            return fileName;
        }
    }

    record ViewModeItem(String mode, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    record LineSnapshot(
            long lineId,
            long testCaseId,
            String tcCode,
            String title,
            String status,
            String bugPublicId,
            String severity,
            String priority,
            String bugStatus,
            String assignedDev,
            String executedBy,
            String executionDate,
            String steps,
            String expected,
            String actual,
            String description,
            String reason
    ) {
    }
}
