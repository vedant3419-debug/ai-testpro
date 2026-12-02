package com.aitestpro.desktop.ui.bugs;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.ui.components.NestedScrollFix;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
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
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Bug ticket detail view. */
public class BugTicketPanel extends JPanel {

    private static final String[] SEVERITY_LABELS = {"Critical", "High", "Medium", "Low"};
    private static final String[] SEVERITY_VALUES = {"CRITICAL", "HIGH", "MEDIUM", "LOW"};
    private static final String[] PRIORITY_LABELS = {
            "P1 Urgent", "P2 High", "P3 Normal", "P4 Low"
    };
    private static final String[] PRIORITY_VALUES = {"P1", "P2", "P3", "P4"};
    private static final String[] STATUS_LABELS = {
            "Open", "In Progress", "Ready for Retest", "Closed", "Duplicate"
    };
    private static final String[] STATUS_VALUES = {
            "OPEN", "IN_PROGRESS", "READY_FOR_RETEST", "CLOSED", "DUPLICATE"
    };

    private final BackendApiClient apiClient;
    private final Consumer<Void> onClose;
    private Consumer<JsonNode> onSaved;

    private final JLabel headerId = new JLabel(" ");
    private final JLabel headerStatus = new JLabel(" ");
    private final JTextField titleField = new JTextField();
    private final JTextArea descriptionArea = multi(5);
    private final JTextArea stepsArea = multi(5);
    private final JTextArea expectedArea = multi(3);
    private final JTextArea actualArea = multi(3);
    private final JPanel attachmentsList = new JPanel();
    private final JPanel linksList = new JPanel();
    private final JPanel subtasksList = new JPanel();

    private final JComboBox<String> statusCombo = new JComboBox<>(STATUS_LABELS);
    private final JComboBox<String> severityCombo = new JComboBox<>(SEVERITY_LABELS);
    private final JComboBox<String> priorityCombo = new JComboBox<>(PRIORITY_LABELS);
    private final JLabel reportedByLabel = new JLabel("—");
    private final JComboBox<MemberOption> developerCombo = new JComboBox<>();
    private final JComboBox<MemberOption> testerCombo = new JComboBox<>();
    private final DefaultListModel<MemberOption> ccModel = new DefaultListModel<>();
    private final JList<MemberOption> ccList = new JList<>(ccModel);

    private final BugThreadedCommentsPanel commentsPanel;
    private final JPanel historyList = new JPanel();
    private final JLabel hint = new JLabel(" ");

    private final JButton editBtn = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Edit");
    private final JButton saveBtn = com.aitestpro.desktop.ui.components.UiKit.primaryButton("Save");
    private final JButton cancelBtn = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Cancel");
    private final JButton attachBtn = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Attach File");
    private final JButton subtaskBtn = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Create Subtask");
    private final JButton linkBtn = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Link Bug");
    private final JButton savePeopleBtn = com.aitestpro.desktop.ui.components.UiKit.primaryButton("Save Assignments");

    private ProjectDto project;
    private Long bugId;
    private Long draftTestCaseId;
    private String draftCaseTitle;
    private JsonNode currentBug;
    private List<MemberOption> projectMembers = List.of();
    private boolean reporterEditable;
    private boolean editing;
    private boolean draftMode;
    private boolean suppressStatusEvent;
    private volatile int ticketLoadGeneration;
    /** Files chosen while drafting; uploaded after the bug is created. */
    private final List<Path> pendingAttachments = new ArrayList<>();

    public BugTicketPanel(BackendApiClient apiClient, Consumer<Void> onClose) {
        this.apiClient = apiClient;
        this.onClose = onClose;
        this.commentsPanel = new BugThreadedCommentsPanel(apiClient, "Post Comment");
        this.commentsPanel.setOnBugUpdated(updated -> {
            currentBug = updated;
            // Refresh comments only — keep ticket edit state.
            boolean keepEditing = editing;
            renderHistory(updated.path("history"));
            editing = keepEditing;
            applyEditMode();
        });
        this.commentsPanel.setOnStatus(msg -> {
            hint.setText(msg);
            hint.setForeground(AppColors.SUCCESS);
        });
        this.commentsPanel.setDraftComposeHandler(this::postComment);
        setLayout(new BorderLayout(0, 8));
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);
        JButton back = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("← Back");
        back.addActionListener(e -> {
            if (onClose != null) {
                onClose.accept(null);
            }
        });
        headerId.setFont(headerId.getFont().deriveFont(Font.BOLD, 18f));
        headerId.setForeground(AppColors.TEXT_PRIMARY);
        headerStatus.setForeground(AppColors.TEXT_SECONDARY);

        JPanel headerCenter = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        headerCenter.setOpaque(false);
        headerCenter.add(headerId);
        headerCenter.add(headerStatus);

        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        headerActions.setOpaque(false);
        headerActions.add(editBtn);
        headerActions.add(saveBtn);
        headerActions.add(cancelBtn);

        top.add(back, BorderLayout.WEST);
        top.add(headerCenter, BorderLayout.CENTER);
        top.add(headerActions, BorderLayout.EAST);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildMain(), buildDetails());
        split.setResizeWeight(0.72);
        split.setDividerLocation(720);

        add(top, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(hint, BorderLayout.SOUTH);
        hint.setForeground(AppColors.TEXT_SECONDARY);

        editBtn.addActionListener(e -> {
            editing = true;
            applyEditMode();
        });
        saveBtn.addActionListener(e -> saveTicket());
        cancelBtn.addActionListener(e -> cancelEdit());
        attachBtn.addActionListener(e -> attachFile());
        subtaskBtn.addActionListener(e -> createSubtask());
        linkBtn.addActionListener(e -> linkBug());
        savePeopleBtn.addActionListener(e -> saveAssignments());
        statusCombo.addActionListener(e -> {
            // Status (incl. Duplicate) is available to reporter testers and developers
            // without entering full Edit mode.
            if (suppressStatusEvent || draftMode || !reporterEditable || bugId == null) {
                return;
            }
            String selected = statusValue();
            String current = currentBug == null ? "" : normalizeStatus(currentBug.path("status").asText(""));
            if (!selected.equals(current)) {
                changeStatus(selected);
            }
        });
    }

    public void setOnSaved(Consumer<JsonNode> onSaved) {
        this.onSaved = onSaved;
    }

    public void openBug(ProjectDto project, long bugId) {
        this.project = project;
        this.bugId = bugId;
        this.draftMode = false;
        this.draftTestCaseId = null;
        this.draftCaseTitle = null;
        this.editing = false;
        final int gen = ++ticketLoadGeneration;
        hint.setText("Loading ticket…");
        SwingWorker<TicketBundle, Void> worker = new SwingWorker<>() {
            @Override
            protected TicketBundle doInBackground() throws Exception {
                JsonNode bug = apiClient.getBug(bugId);
                JsonNode members = project == null
                        ? apiClient.mapper().createArrayNode()
                        : apiClient.listProjectMembers(project.getId());
                return new TicketBundle(bug, members);
            }

            @Override
            protected void done() {
                if (gen != ticketLoadGeneration) {
                    return;
                }
                try {
                    TicketBundle bundle = get();
                    currentBug = bundle.bug();
                    projectMembers = mapMembers(bundle.members());
                    populate(currentBug);
                    hint.setText(" ");
                } catch (Exception ex) {
                    hint.setText("Load failed: " + ex.getMessage());
                    JOptionPane.showMessageDialog(BugTicketPanel.this, ex.getMessage(),
                            "Bug Ticket", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    /**
     * Draft ticket form inside Test Cases — prefilled from the linked case; Save creates BUG-######.
     */
    public void openDraft(
            ProjectDto project,
            long testCaseId,
            String caseTitle,
            String steps,
            String expected,
            String actual
    ) {
        this.project = project;
        this.bugId = null;
        this.draftMode = true;
        this.draftTestCaseId = testCaseId;
        this.draftCaseTitle = caseTitle == null ? "" : caseTitle;
        this.currentBug = null;
        this.reporterEditable = true;
        this.editing = true;
        final int gen = ++ticketLoadGeneration;
        hint.setText("Draft — fill required fields, then Save to create BUG-######.");

        headerId.setText("New Bug (draft)");
        headerStatus.setText("  Open  ");
        headerStatus.setOpaque(true);
        headerStatus.setForeground(AppColors.statusColor("OPEN"));
        headerStatus.setBackground(AppColors.softTint(AppColors.statusColor("OPEN")));
        headerStatus.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        headerStatus.setFont(headerStatus.getFont().deriveFont(Font.BOLD, 12f));
        titleField.setText(draftCaseTitle.isBlank() ? "" : ("Bug: " + draftCaseTitle));
        descriptionArea.setText(draftCaseTitle.isBlank()
                ? ""
                : ("Logged from test case: " + draftCaseTitle));
        stepsArea.setText(steps == null ? "" : steps);
        expectedArea.setText(expected == null ? "" : expected);
        actualArea.setText(actual == null ? "" : actual);
        setSeverity("MEDIUM");
        setPriority("P3");
        suppressStatusEvent = true;
        statusCombo.setSelectedIndex(0);
        suppressStatusEvent = false;
        reportedByLabel.setText(displayMe());
        pendingAttachments.clear();
        renderPendingAttachments();
        linksList.removeAll();
        subtasksList.removeAll();
        commentsPanel.clear();
        commentsPanel.bind(null, true);
        commentsPanel.setDraftComposeHandler(this::postComment);
        historyList.removeAll();
        historyList.add(muted("History starts after save."));

        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return project == null
                        ? apiClient.mapper().createArrayNode()
                        : apiClient.listProjectMembers(project.getId());
            }

            @Override
            protected void done() {
                if (gen != ticketLoadGeneration) {
                    return;
                }
                try {
                    projectMembers = mapMembers(get());
                    fillMemberCombo(developerCombo, null);
                    fillMemberCombo(testerCombo, null);
                    fillCcList(null);
                } catch (Exception ignored) {
                    projectMembers = List.of();
                    fillMemberCombo(developerCombo, null);
                    fillMemberCombo(testerCombo, null);
                    fillCcList(null);
                }
                applyEditMode();
            }
        };
        worker.execute();
        applyEditMode();
    }

    private JPanel buildMain() {
        JPanel main = new JPanel();
        main.setLayout(new BoxLayout(main, BoxLayout.Y_AXIS));
        main.setOpaque(false);
        main.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));

        main.add(section("Title"));
        titleField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        main.add(titleField);
        main.add(Box.createVerticalStrut(8));

        main.add(section("Description"));
        main.add(wrap(descriptionArea, 100));
        main.add(Box.createVerticalStrut(8));

        main.add(section("Steps to reproduce"));
        main.add(wrap(stepsArea, 100));
        main.add(Box.createVerticalStrut(8));

        main.add(section("Expected result"));
        main.add(wrap(expectedArea, 70));
        main.add(Box.createVerticalStrut(8));

        main.add(section("Actual result"));
        main.add(wrap(actualArea, 70));
        main.add(Box.createVerticalStrut(8));

        main.add(section("Attachments"));
        attachmentsList.setLayout(new BoxLayout(attachmentsList, BoxLayout.Y_AXIS));
        attachmentsList.setOpaque(false);
        main.add(attachmentsList);
        main.add(Box.createVerticalStrut(4));

        main.add(section("Links & Subtasks"));
        linksList.setLayout(new BoxLayout(linksList, BoxLayout.Y_AXIS));
        linksList.setOpaque(false);
        subtasksList.setLayout(new BoxLayout(subtasksList, BoxLayout.Y_AXIS));
        subtasksList.setOpaque(false);
        main.add(linksList);
        main.add(subtasksList);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(LEFT_ALIGNMENT);
        actions.add(attachBtn);
        actions.add(subtaskBtn);
        actions.add(linkBtn);
        main.add(Box.createVerticalStrut(8));
        main.add(actions);

        main.add(Box.createVerticalStrut(12));
        main.add(section("Activity"));
        JTabbedPane activity = new JTabbedPane();
        historyList.setLayout(new BoxLayout(historyList, BoxLayout.Y_AXIS));
        historyList.setOpaque(false);

        activity.addTab("Comments", commentsPanel);
        activity.addTab("History", new JScrollPane(historyList));
        activity.setPreferredSize(new Dimension(100, 320));
        activity.setMaximumSize(new Dimension(Integer.MAX_VALUE, 360));
        activity.setAlignmentX(LEFT_ALIGNMENT);
        main.add(activity);

        JPanel host = new JPanel(new BorderLayout());
        host.setOpaque(false);
        JScrollPane mainScroll = new JScrollPane(main);
        mainScroll.setBorder(BorderFactory.createEmptyBorder());
        mainScroll.setWheelScrollingEnabled(true);
        mainScroll.getVerticalScrollBar().setUnitIncrement(28);
        mainScroll.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        NestedScrollFix.install(mainScroll);
        host.add(mainScroll, BorderLayout.CENTER);
        return host;
    }

    private JPanel buildDetails() {
        JPanel details = new JPanel(new BorderLayout());
        details.setBackground(AppColors.CARD_BG);
        details.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)
        ));
        details.setPreferredSize(new Dimension(280, 100));

        JLabel title = new JLabel("Details");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 2, 4, 2);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;
        addLabeled(form, gc, 0, "Status", statusCombo);
        addLabeled(form, gc, 1, "Severity", severityCombo);
        addLabeled(form, gc, 2, "Priority", priorityCombo);
        addLabeled(form, gc, 3, "Reported By", reportedByLabel);
        addLabeled(form, gc, 4, "Assigned Developer", developerCombo);
        addLabeled(form, gc, 5, "Assigned Tester", testerCombo);
        gc.gridx = 0;
        gc.gridy = 6;
        gc.weightx = 0;
        form.add(new JLabel("CC"), gc);
        gc.gridx = 1;
        gc.weightx = 1;
        ccList.setVisibleRowCount(5);
        ccList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        form.add(new JScrollPane(ccList), gc);
        gc.gridx = 1;
        gc.gridy = 7;
        gc.weightx = 0;
        gc.fill = GridBagConstraints.NONE;
        form.add(savePeopleBtn, gc);

        details.add(title, BorderLayout.NORTH);
        details.add(form, BorderLayout.CENTER);
        return details;
    }

    private void populate(JsonNode b) {
        draftMode = false;
        String publicId = b.path("publicId").asText("");
        headerId.setText(publicId.isBlank() ? ("Bug #" + b.path("id").asLong()) : publicId);
        String statusApi = normalizeStatus(b.path("status").asText("OPEN"));
        String dupOf = b.path("duplicateOfPublicId").asText("");
        String statusBadgeText = "DUPLICATE".equals(statusApi) && !dupOf.isBlank()
                ? ("Duplicate → " + dupOf)
                : statusLabel(statusApi);
        headerStatus.setText("  " + statusBadgeText + "  ");
        headerStatus.setOpaque(true);
        Color statusColor = AppColors.statusColor(statusApi);
        headerStatus.setForeground(statusColor);
        headerStatus.setBackground(AppColors.softTint(statusColor));
        headerStatus.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        headerStatus.setFont(headerStatus.getFont().deriveFont(Font.BOLD, 12f));
        titleField.setText(b.path("title").asText(""));
        descriptionArea.setText(b.path("description").asText(""));
        stepsArea.setText(firstNonBlank(
                b.path("stepsToReproduce").asText(""),
                b.path("steps").asText("")));
        expectedArea.setText(firstNonBlank(
                b.path("ticketExpectedResult").asText(""),
                b.path("expectedResult").asText("")));
        actualArea.setText(firstNonBlank(
                b.path("ticketActualResult").asText(""),
                b.path("failedActualResult").asText("")));

        reporterEditable = b.path("editableByCurrentUser").asBoolean(false);
        if (!reporterEditable) {
            Long reporterId = b.path("reportedBy").path("id").isMissingNode()
                    ? null : b.path("reportedBy").path("id").asLong();
            Long me = UserSession.getUserId();
            reporterEditable = me != null && reporterId != null && me.equals(reporterId);
        }
        // Developers (and assigned testers) can change status / Duplicate on both portals.
        if (!reporterEditable && UserSession.isDeveloper()) {
            reporterEditable = true;
        }
        if (!reporterEditable && UserSession.isTester()) {
            Long assignedTesterId = b.path("assignedTester").path("id").isMissingNode()
                    ? null : b.path("assignedTester").path("id").asLong();
            Long me = UserSession.getUserId();
            if (me != null && assignedTesterId != null && me.equals(assignedTesterId)) {
                reporterEditable = true;
            }
        }
        editing = false;

        suppressStatusEvent = true;
        setStatus(statusApi);
        suppressStatusEvent = false;
        setSeverity(b.path("severity").asText("MEDIUM"));
        setPriority(b.path("priority").asText("P3"));

        JsonNode reporter = b.path("reportedBy");
        if (reporter.isMissingNode() || reporter.isNull()) {
            reportedByLabel.setText("—");
        } else {
            reportedByLabel.setText(reporter.path("displayName").asText("—")
                    + " · " + reporter.path("role").asText(""));
        }

        fillMemberCombo(developerCombo, b.path("assignedDeveloper"));
        fillMemberCombo(testerCombo, b.path("assignedTester"));
        fillCcList(b.path("cc"));

        renderAttachments(b.path("attachments"));
        renderLinks(b.path("links"));
        renderSubtasks(b.path("subtasks"));
        commentsPanel.bind(bugId, true);
        commentsPanel.restoreDefaultPostHandler();
        commentsPanel.showFromBug(b);
        renderHistory(b.path("history"));
        applyEditMode();
    }

    private void applyEditMode() {
        boolean fieldsOn = draftMode || (reporterEditable && editing);
        boolean statusOn = !draftMode && reporterEditable && bugId != null;
        titleField.setEditable(fieldsOn);
        descriptionArea.setEditable(fieldsOn);
        stepsArea.setEditable(fieldsOn);
        expectedArea.setEditable(fieldsOn);
        actualArea.setEditable(fieldsOn);
        statusCombo.setEnabled(statusOn);
        severityCombo.setEnabled(fieldsOn);
        priorityCombo.setEnabled(fieldsOn);
        developerCombo.setEnabled(fieldsOn);
        testerCombo.setEnabled(fieldsOn);
        ccList.setEnabled(fieldsOn);
        saveBtn.setEnabled(draftMode || (reporterEditable && editing));
        cancelBtn.setEnabled(draftMode || (reporterEditable && editing));
        editBtn.setEnabled(!draftMode && reporterEditable && !editing);
        // Attachments queue locally in draft mode; upload after create. After create: reporter + edit only.
        attachBtn.setEnabled(draftMode || (reporterEditable && editing && bugId != null));
        subtaskBtn.setEnabled(!draftMode && reporterEditable && editing && bugId != null);
        linkBtn.setEnabled(!draftMode && reporterEditable && editing && bugId != null);
        savePeopleBtn.setEnabled(!draftMode && reporterEditable && editing && bugId != null);
        commentsPanel.bind(draftMode ? null : bugId, draftMode || bugId != null);
        if (draftMode) {
            hint.setText("Draft — title, severity, and priority are required. Comments and attachments apply when you save.");
            hint.setForeground(AppColors.WARNING);
        } else if (!reporterEditable) {
            hint.setText("Read-only (you can still post comments). Creator, assigned tester, or developer can change status / Duplicate.");
            hint.setForeground(AppColors.TEXT_SECONDARY);
        } else if (!editing) {
            hint.setText(UserSession.isDeveloper()
                    ? "Change Status anytime (incl. Duplicate). Click Edit to correct details or assignments."
                    : "Change Status anytime (incl. Duplicate). Click Edit for other fields. Closing needs a comment.");
            hint.setForeground(AppColors.TEXT_SECONDARY);
        }
    }

    private void cancelEdit() {
        if (draftMode) {
            if (onClose != null) {
                onClose.accept(null);
            }
            return;
        }
        editing = false;
        if (currentBug != null) {
            populate(currentBug);
        } else {
            applyEditMode();
        }
    }

    private void saveTicket() {
        String title = titleField.getText().trim();
        if (title.isBlank()) {
            JOptionPane.showMessageDialog(this, "Title is required.", "Save", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (draftMode) {
            createDraft();
            return;
        }
        if (bugId == null || !reporterEditable || !editing) {
            return;
        }
        ObjectNode body = apiClient.mapper().createObjectNode();
        body.put("title", title);
        body.put("description", descriptionArea.getText());
        body.put("stepsToReproduce", stepsArea.getText());
        body.put("expectedResult", expectedArea.getText());
        body.put("actualResult", actualArea.getText());
        body.put("severity", severityValue());
        body.put("priority", priorityValue());
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                JsonNode updated = apiClient.updateBug(bugId, body);
                if (hasAssignmentSelection()) {
                    apiClient.updateBugAssignments(bugId, assignmentBody());
                    return apiClient.getBug(bugId);
                }
                return updated;
            }

            @Override
            protected void done() {
                try {
                    currentBug = get();
                    bugId = currentBug.path("id").asLong();
                    populate(currentBug);
                    hint.setText("Ticket saved.");
                    hint.setForeground(AppColors.SUCCESS);
                    if (onSaved != null) {
                        onSaved.accept(currentBug);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(BugTicketPanel.this, ex.getMessage(),
                            "Save Ticket", JOptionPane.ERROR_MESSAGE);
                    hint.setText("Save failed — draft kept.");
                    hint.setForeground(AppColors.DANGER);
                }
            }
        };
        worker.execute();
    }

    private void createDraft() {
        createDraft(false);
    }

    /**
     * Creates the bug from the draft form. If {@code fromPostComment} is true, or the compose
     * field has text, posts that comment after create. Pending attachments upload after create.
     */
    private void createDraft(boolean fromPostComment) {
        if (project == null || draftTestCaseId == null) {
            return;
        }
        String title = titleField.getText().trim();
        if (title.isBlank()) {
            JOptionPane.showMessageDialog(this, "Title is required.",
                    fromPostComment ? "Post Comment" : "Save", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String pendingComment = commentsPanel.getComposeText();
        if (fromPostComment && pendingComment.isEmpty()) {
            return;
        }
        List<Path> toUpload = new ArrayList<>(pendingAttachments);
        ObjectNode body = apiClient.mapper().createObjectNode();
        body.put("testCaseId", draftTestCaseId);
        body.put("title", title);
        body.put("description", descriptionArea.getText());
        body.put("stepsToReproduce", stepsArea.getText());
        body.put("expectedResult", expectedArea.getText());
        body.put("actualResult", actualArea.getText());
        body.put("severity", severityValue());
        body.put("priority", priorityValue());
        saveBtn.setEnabled(false);
        attachBtn.setEnabled(false);
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                JsonNode created = apiClient.createBug(body);
                long id = created.path("id").asLong();
                if (hasAssignmentSelection()) {
                    apiClient.updateBugAssignments(id, assignmentBody());
                }
                if (!pendingComment.isEmpty()) {
                    ObjectNode commentBody = apiClient.mapper().createObjectNode();
                    commentBody.put("body", pendingComment);
                    apiClient.addBugComment(id, commentBody);
                }
                for (Path file : toUpload) {
                    apiClient.uploadBugAttachment(id, file);
                }
                if (!pendingComment.isEmpty() || !toUpload.isEmpty() || hasAssignmentSelection()) {
                    return apiClient.getBug(id);
                }
                return created;
            }

            @Override
            protected void done() {
                try {
                    currentBug = get();
                    bugId = currentBug.path("id").asLong();
                    draftMode = false;
                    draftTestCaseId = null;
                    pendingAttachments.clear();
                    populate(currentBug);
                    String publicId = currentBug.path("publicId").asText();
                    boolean hadComment = !pendingComment.isEmpty();
                    boolean hadFiles = !toUpload.isEmpty();
                    if (hadComment && hadFiles) {
                        hint.setText("Bug " + publicId + " created — comment posted, files attached.");
                    } else if (hadComment) {
                        hint.setText("Bug " + publicId + " created — comment posted.");
                    } else if (hadFiles) {
                        hint.setText("Bug " + publicId + " created — files attached.");
                    } else {
                        hint.setText("Bug " + publicId + " created.");
                    }
                    hint.setForeground(AppColors.SUCCESS);
                    if (onSaved != null) {
                        onSaved.accept(currentBug);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(BugTicketPanel.this, ex.getMessage(),
                            fromPostComment ? "Post Comment" : "Create Bug", JOptionPane.ERROR_MESSAGE);
                    hint.setText("Save failed — draft kept. Comment and pending files were preserved.");
                    hint.setForeground(AppColors.DANGER);
                    applyEditMode();
                }
            }
        };
        worker.execute();
    }

    private void changeStatus(String status) {
        if (bugId == null || !reporterEditable) {
            return;
        }
        final String closeComment;
        final String originalBugPublicId;
        if ("CLOSED".equals(status)) {
            closeComment = promptCloseComment();
            originalBugPublicId = null;
            if (closeComment == null) {
                revertStatusCombo();
                return;
            }
        } else if ("DUPLICATE".equals(status)) {
            closeComment = null;
            originalBugPublicId = promptOriginalBugId();
            if (originalBugPublicId == null) {
                revertStatusCombo();
                return;
            }
        } else {
            closeComment = null;
            originalBugPublicId = null;
        }
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.updateBugStatus(bugId, status, closeComment, originalBugPublicId);
            }

            @Override
            protected void done() {
                try {
                    currentBug = get();
                    populate(currentBug);
                    editing = true;
                    applyEditMode();
                    if ("CLOSED".equals(status)) {
                        hint.setText("Bug closed — close comment posted for the developer.");
                    } else if ("DUPLICATE".equals(status)) {
                        hint.setText("Marked Duplicate of " + originalBugPublicId + ".");
                    } else {
                        hint.setText("Status updated.");
                    }
                    hint.setForeground(AppColors.SUCCESS);
                    if (onSaved != null) {
                        onSaved.accept(currentBug);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(BugTicketPanel.this, ex.getMessage(),
                            "Status", JOptionPane.ERROR_MESSAGE);
                    revertStatusCombo();
                }
            }
        };
        worker.execute();
    }

    private void revertStatusCombo() {
        if (currentBug != null) {
            suppressStatusEvent = true;
            setStatus(normalizeStatus(currentBug.path("status").asText("OPEN")));
            suppressStatusEvent = false;
        }
    }

    private String promptOriginalBugId() {
        String suggested = currentBug != null && currentBug.hasNonNull("duplicateOfPublicId")
                ? currentBug.path("duplicateOfPublicId").asText("")
                : "";
        String input = JOptionPane.showInputDialog(
                this,
                "Enter the original Bug ID this ticket duplicates (e.g. BUG-000001):",
                suggested == null ? "" : suggested);
        if (input == null) {
            return null;
        }
        String trimmed = input.trim();
        if (trimmed.isBlank()) {
            JOptionPane.showMessageDialog(this,
                    "Original Bug ID is required for Duplicate status.",
                    "Duplicate", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return trimmed;
    }

    private String promptCloseComment() {
        JTextArea area = new JTextArea(5, 40);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        int ok = JOptionPane.showConfirmDialog(
                this,
                new Object[]{
                        "Explain why you are closing this bug (required).",
                        "The developer will see this comment.",
                        new JScrollPane(area)
                },
                "Close Bug",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return null;
        }
        String text = area.getText() == null ? "" : area.getText().trim();
        if (text.isBlank()) {
            JOptionPane.showMessageDialog(this,
                    "A close comment is required so the developer knows why you closed the bug.",
                    "Close Bug", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return text;
    }

    private void saveAssignments() {
        if (bugId == null || !reporterEditable) {
            return;
        }
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.updateBugAssignments(bugId, assignmentBody());
            }

            @Override
            protected void done() {
                try {
                    currentBug = get();
                    populate(currentBug);
                    editing = true;
                    applyEditMode();
                    hint.setText("Assignments saved.");
                    hint.setForeground(AppColors.SUCCESS);
                    if (onSaved != null) {
                        onSaved.accept(currentBug);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(BugTicketPanel.this, ex.getMessage(),
                            "Assignments", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private ObjectNode assignmentBody() {
        ObjectNode body = apiClient.mapper().createObjectNode();
        MemberOption dev = (MemberOption) developerCombo.getSelectedItem();
        MemberOption tester = (MemberOption) testerCombo.getSelectedItem();
        if (dev != null && dev.userId() != null) {
            body.put("assignedDeveloperUserId", dev.userId());
        } else {
            body.putNull("assignedDeveloperUserId");
        }
        if (tester != null && tester.userId() != null) {
            body.put("assignedTesterUserId", tester.userId());
        } else {
            body.putNull("assignedTesterUserId");
        }
        ArrayNode cc = body.putArray("ccUserIds");
        for (MemberOption m : ccList.getSelectedValuesList()) {
            if (m.userId() != null) {
                cc.add(m.userId());
            }
        }
        return body;
    }

    private boolean hasAssignmentSelection() {
        MemberOption dev = (MemberOption) developerCombo.getSelectedItem();
        MemberOption tester = (MemberOption) testerCombo.getSelectedItem();
        return (dev != null && dev.userId() != null)
                || (tester != null && tester.userId() != null)
                || !ccList.getSelectedValuesList().isEmpty();
    }

    private void postComment() {
        // Draft create flow: save ticket first (if valid), then post the comment.
        if (draftMode || bugId == null) {
            if (commentsPanel.getComposeText().isEmpty()) {
                return;
            }
            createDraft(true);
        }
        // Existing bugs: BugThreadedCommentsPanel posts directly.
    }

    private void attachFile() {
        if (draftMode) {
            queuePendingAttachments();
            return;
        }
        if (bugId == null || !reporterEditable) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setMultiSelectionEnabled(true);
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File[] selected = chooser.getSelectedFiles();
        if (selected == null || selected.length == 0) {
            File one = chooser.getSelectedFile();
            if (one == null) {
                return;
            }
            selected = new File[]{one};
        }
        List<Path> files = new ArrayList<>();
        for (File f : selected) {
            if (f != null) {
                files.add(f.toPath());
            }
        }
        if (files.isEmpty()) {
            return;
        }
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                for (Path file : files) {
                    apiClient.uploadBugAttachment(bugId, file);
                }
                return apiClient.getBug(bugId);
            }

            @Override
            protected void done() {
                try {
                    currentBug = get();
                    boolean keepEditing = editing;
                    populate(currentBug);
                    editing = keepEditing;
                    applyEditMode();
                    hint.setText(files.size() == 1 ? "File attached." : files.size() + " files attached.");
                    hint.setForeground(AppColors.SUCCESS);
                    if (onSaved != null) {
                        onSaved.accept(currentBug);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(BugTicketPanel.this, ex.getMessage(),
                            "Attach File", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    /** Queue files locally while drafting; they upload after Save creates the bug. */
    private void queuePendingAttachments() {
        JFileChooser chooser = new JFileChooser();
        chooser.setMultiSelectionEnabled(true);
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File[] selected = chooser.getSelectedFiles();
        if (selected == null || selected.length == 0) {
            File one = chooser.getSelectedFile();
            if (one == null) {
                return;
            }
            selected = new File[]{one};
        }
        int added = 0;
        for (File f : selected) {
            if (f == null) {
                continue;
            }
            Path path = f.toPath();
            if (!pendingAttachments.contains(path)) {
                pendingAttachments.add(path);
                added++;
            }
        }
        if (added == 0) {
            return;
        }
        renderPendingAttachments();
        hint.setText(added == 1
                ? "File queued — will upload when you save the ticket."
                : added + " files queued — will upload when you save the ticket.");
        hint.setForeground(AppColors.WARNING);
    }

    private void renderPendingAttachments() {
        attachmentsList.removeAll();
        if (pendingAttachments.isEmpty()) {
            attachmentsList.add(muted("No attachments yet. Attach files now — they upload when you save."));
        } else {
            for (Path path : new ArrayList<>(pendingAttachments)) {
                JPanel row = new JPanel(new BorderLayout(8, 0));
                row.setOpaque(false);
                row.setAlignmentX(LEFT_ALIGNMENT);
                JLabel label = new JLabel("Pending: " + path.getFileName());
                label.setForeground(AppColors.TEXT_PRIMARY);
                JButton remove = new JButton("Remove");
                remove.setFont(remove.getFont().deriveFont(10f));
                remove.addActionListener(e -> {
                    pendingAttachments.remove(path);
                    renderPendingAttachments();
                });
                row.add(label, BorderLayout.CENTER);
                row.add(remove, BorderLayout.EAST);
                attachmentsList.add(row);
                attachmentsList.add(Box.createVerticalStrut(4));
            }
        }
        attachmentsList.revalidate();
        attachmentsList.repaint();
    }

    private void createSubtask() {
        if (bugId == null || !reporterEditable) {
            return;
        }
        String title = JOptionPane.showInputDialog(this, "Subtask title:", "Create Subtask",
                JOptionPane.QUESTION_MESSAGE);
        if (title == null || title.isBlank()) {
            return;
        }
        ObjectNode body = apiClient.mapper().createObjectNode();
        body.put("title", title.trim());
        body.put("description", "");
        body.put("severity", severityValue());
        body.put("priority", priorityValue());
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                apiClient.createBugSubtask(bugId, body);
                return apiClient.getBug(bugId);
            }

            @Override
            protected void done() {
                try {
                    currentBug = get();
                    boolean keepEditing = editing;
                    populate(currentBug);
                    editing = keepEditing;
                    applyEditMode();
                    hint.setText("Subtask created.");
                    hint.setForeground(AppColors.SUCCESS);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(BugTicketPanel.this, ex.getMessage(),
                            "Create Subtask", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void linkBug() {
        if (bugId == null || !reporterEditable || project == null) {
            return;
        }
        String input = JOptionPane.showInputDialog(this,
                "Enter target Bug ID (numeric database id or public ID like BUG-000123):",
                "Link Bug", JOptionPane.QUESTION_MESSAGE);
        if (input == null || input.isBlank()) {
            return;
        }
        String raw = input.trim();
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                long toId;
                if (raw.toUpperCase().startsWith("BUG-")) {
                    JsonNode all = apiClient.listBugs(project.getId());
                    Long found = null;
                    for (JsonNode n : all) {
                        if (raw.equalsIgnoreCase(n.path("publicId").asText())) {
                            found = n.path("id").asLong();
                            break;
                        }
                    }
                    if (found == null) {
                        throw new Exception("No bug with public ID " + raw);
                    }
                    toId = found;
                } else {
                    toId = Long.parseLong(raw);
                }
                ObjectNode body = apiClient.mapper().createObjectNode();
                body.put("toBugId", toId);
                body.put("linkType", "RELATED");
                apiClient.linkBug(bugId, body);
                return apiClient.getBug(bugId);
            }

            @Override
            protected void done() {
                try {
                    currentBug = get();
                    boolean keepEditing = editing;
                    populate(currentBug);
                    editing = keepEditing;
                    applyEditMode();
                    hint.setText("Bug linked.");
                    hint.setForeground(AppColors.SUCCESS);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(BugTicketPanel.this, ex.getMessage(),
                            "Link Bug", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void renderAttachments(JsonNode nodes) {
        attachmentsList.removeAll();
        if (nodes == null || !nodes.isArray() || nodes.isEmpty()) {
            attachmentsList.add(muted("No attachments"));
        } else {
            for (JsonNode n : nodes) {
                JLabel row = new JLabel("• " + n.path("fileName").asText()
                        + " (by " + n.path("uploadedByName").asText("") + ")");
                row.setForeground(AppColors.TEXT_PRIMARY);
                attachmentsList.add(row);
            }
        }
        attachmentsList.revalidate();
        attachmentsList.repaint();
    }

    private void renderLinks(JsonNode nodes) {
        linksList.removeAll();
        if (nodes != null && nodes.isArray()) {
            for (JsonNode n : nodes) {
                linksList.add(muted("Link → " + n.path("toPublicId").asText()
                        + " " + n.path("toTitle").asText("") + " [" + n.path("linkType").asText() + "]"));
            }
        }
        linksList.revalidate();
        linksList.repaint();
    }

    private void renderSubtasks(JsonNode nodes) {
        subtasksList.removeAll();
        if (nodes != null && nodes.isArray()) {
            for (JsonNode n : nodes) {
                subtasksList.add(muted("Subtask · " + n.path("publicId").asText()
                        + " " + n.path("title").asText("")));
            }
        }
        subtasksList.revalidate();
        subtasksList.repaint();
    }

    private void renderHistory(JsonNode history) {
        historyList.removeAll();
        if (history == null || !history.isArray() || history.isEmpty()) {
            historyList.add(muted("No history yet."));
        } else {
            for (JsonNode h : history) {
                String line = h.path("actorName").asText("Someone")
                        + " changed " + h.path("fieldName").asText()
                        + " from " + nullDash(h.path("oldValue").asText(null))
                        + " to " + nullDash(h.path("newValue").asText(null))
                        + " · " + h.path("createdAt").asText("");
                historyList.add(activityCard(line, ""));
                historyList.add(Box.createVerticalStrut(4));
            }
        }
        historyList.revalidate();
        historyList.repaint();
    }

    private JPanel activityCard(String header, String body) {
        JPanel card = new JPanel(new BorderLayout(4, 2));
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, body.isBlank() ? 40 : 120));
        JLabel h = new JLabel(header);
        h.setFont(h.getFont().deriveFont(Font.BOLD, 12f));
        h.setForeground(AppColors.TEXT_SECONDARY);
        card.add(h, BorderLayout.NORTH);
        if (!body.isBlank()) {
            JTextArea t = new JTextArea(body);
            t.setEditable(false);
            t.setLineWrap(true);
            t.setWrapStyleWord(true);
            t.setOpaque(false);
            t.setForeground(AppColors.TEXT_PRIMARY);
            card.add(t, BorderLayout.CENTER);
        }
        return card;
    }

    private void fillMemberCombo(JComboBox<MemberOption> combo, JsonNode assigned) {
        combo.removeAllItems();
        combo.addItem(MemberOption.none());
        Long selectedId = assigned != null && !assigned.isNull() && assigned.hasNonNull("id")
                ? assigned.path("id").asLong() : null;
        MemberOption select = MemberOption.none();
        for (MemberOption m : projectMembers) {
            combo.addItem(m);
            if (selectedId != null && selectedId.equals(m.userId())) {
                select = m;
            }
        }
        if (selectedId != null && select.userId() == null) {
            MemberOption orphan = new MemberOption(
                    selectedId,
                    assigned.path("displayName").asText("User #" + selectedId),
                    assigned.path("role").asText("")
            );
            combo.addItem(orphan);
            select = orphan;
        }
        combo.setSelectedItem(select);
    }

    private void fillCcList(JsonNode ccNode) {
        ccModel.clear();
        Set<Long> selected = new HashSet<>();
        if (ccNode != null && ccNode.isArray()) {
            for (JsonNode n : ccNode) {
                selected.add(n.path("id").asLong());
            }
        }
        List<Integer> indices = new ArrayList<>();
        int i = 0;
        for (MemberOption m : projectMembers) {
            ccModel.addElement(m);
            if (selected.contains(m.userId())) {
                indices.add(i);
            }
            i++;
        }
        ccList.setSelectedIndices(indices.stream().mapToInt(Integer::intValue).toArray());
    }

    private List<MemberOption> mapMembers(JsonNode members) {
        List<MemberOption> list = new ArrayList<>();
        if (members != null && members.isArray()) {
            for (JsonNode n : members) {
                long uid = n.hasNonNull("userId") ? n.path("userId").asLong() : n.path("id").asLong();
                String name = n.hasNonNull("fullName")
                        ? n.path("fullName").asText()
                        : n.path("displayName").asText("User #" + uid);
                String role = n.path("role").asText("");
                list.add(new MemberOption(uid, name, role));
            }
        }
        return list;
    }

    private void setStatus(String value) {
        String norm = normalizeStatus(value);
        for (int i = 0; i < STATUS_VALUES.length; i++) {
            if (STATUS_VALUES[i].equalsIgnoreCase(norm)) {
                statusCombo.setSelectedIndex(i);
                return;
            }
        }
        statusCombo.setSelectedIndex(0);
    }

    private void setSeverity(String value) {
        for (int i = 0; i < SEVERITY_VALUES.length; i++) {
            if (SEVERITY_VALUES[i].equalsIgnoreCase(value)) {
                severityCombo.setSelectedIndex(i);
                return;
            }
        }
        severityCombo.setSelectedIndex(2);
    }

    private void setPriority(String value) {
        for (int i = 0; i < PRIORITY_VALUES.length; i++) {
            if (PRIORITY_VALUES[i].equalsIgnoreCase(value)) {
                priorityCombo.setSelectedIndex(i);
                return;
            }
        }
        priorityCombo.setSelectedIndex(2);
    }

    private String statusValue() {
        int i = statusCombo.getSelectedIndex();
        return i >= 0 ? STATUS_VALUES[i] : "OPEN";
    }

    private String severityValue() {
        int i = severityCombo.getSelectedIndex();
        return i >= 0 ? SEVERITY_VALUES[i] : "MEDIUM";
    }

    private String priorityValue() {
        int i = priorityCombo.getSelectedIndex();
        return i >= 0 ? PRIORITY_VALUES[i] : "P3";
    }

    private static String normalizeStatus(String api) {
        if (api == null) {
            return "OPEN";
        }
        if ("RESOLVED".equalsIgnoreCase(api)) {
            return "READY_FOR_RETEST";
        }
        return api;
    }

    private static String statusLabel(String api) {
        String norm = normalizeStatus(api);
        for (int i = 0; i < STATUS_VALUES.length; i++) {
            if (STATUS_VALUES[i].equalsIgnoreCase(norm)) {
                return STATUS_LABELS[i];
            }
        }
        return norm;
    }

    private static String displayMe() {
        String name = UserSession.getFullName();
        if (name == null || name.isBlank()) {
            name = UserSession.getUsername();
        }
        String role = UserSession.getRole();
        if (name == null || name.isBlank()) {
            return "You";
        }
        return role == null || role.isBlank() ? name : name + " · " + role;
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a;
        }
        return b == null ? "" : b;
    }

    private static String nullDash(String v) {
        return v == null || v.isBlank() ? "—" : v;
    }

    private static JLabel section(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 13f));
        l.setForeground(AppColors.TEXT_PRIMARY);
        l.setAlignmentX(LEFT_ALIGNMENT);
        l.setBorder(BorderFactory.createEmptyBorder(2, 0, 4, 0));
        return l;
    }

    private static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(AppColors.TEXT_SECONDARY);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private static JScrollPane wrap(JTextArea area, int height) {
        JScrollPane sp = new JScrollPane(area);
        sp.setPreferredSize(new Dimension(100, height));
        sp.setMaximumSize(new Dimension(Integer.MAX_VALUE, height + 20));
        sp.setAlignmentX(LEFT_ALIGNMENT);
        return sp;
    }

    private static JTextArea multi(int rows) {
        JTextArea a = new JTextArea(rows, 40);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        return a;
    }

    private static void addLabeled(JPanel panel, GridBagConstraints gc, int row, String label, java.awt.Component field) {
        gc.gridx = 0;
        gc.gridy = row;
        gc.weightx = 0;
        gc.gridwidth = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(new JLabel(label), gc);
        gc.gridx = 1;
        gc.weightx = 1;
        panel.add(field, gc);
    }

    private record TicketBundle(JsonNode bug, JsonNode members) {
    }

    private record MemberOption(Long userId, String name, String role) {
        static MemberOption none() {
            return new MemberOption(null, "— Unassigned —", "");
        }

        @Override
        public String toString() {
            if (userId == null) {
                return name;
            }
            return role == null || role.isBlank() ? name : name + " (" + role + ")";
        }
    }
}
