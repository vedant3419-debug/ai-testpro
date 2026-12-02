package com.aitestpro.desktop.ui.bugs;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.session.UserSession;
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
import javax.swing.JLabel;
import javax.swing.JList;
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
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Bug list and Bug Details page (people assignments + comments).
 */
public class ProjectBugsPanel extends JPanel {

    private static final String CARD_LIST = "list";
    private static final String CARD_DETAIL = "detail";

    private static final String[] SEVERITY_LABELS = {"Critical", "High", "Medium", "Low"};
    private static final String[] SEVERITY_VALUES = {"CRITICAL", "HIGH", "MEDIUM", "LOW"};
    private static final String[] PRIORITY_LABELS = {
            "P1 (Urgent)", "P2 (High)", "P3 (Normal)", "P4 (Low)"
    };
    private static final String[] PRIORITY_VALUES = {"P1", "P2", "P3", "P4"};

    private final BackendApiClient apiClient;
    private final CardLayout cards = new CardLayout();
    private final JPanel cardHost = new JPanel(cards);

    private final DefaultTableModel model;
    private final JTable table;
    private final JTextArea listPreview = new JTextArea();
    private final JLabel hint = new JLabel(" ");
    private final List<Long> rowBugIds = new ArrayList<>();
    private final List<JsonNode> rowBugs = new ArrayList<>();

    private final JLabel detailTitle = new JLabel("Bug Details");
    private final JTextField detailPublicId = new JTextField();
    private final JTextField detailTitleField = new JTextField();
    private final JTextArea detailDescription = new JTextArea(4, 40);
    private final JLabel detailStatus = new JLabel(" ");
    private final JLabel detailPriority = new JLabel(" ");
    private final JLabel detailSeverity = new JLabel(" ");
    private final JTextArea detailContext = new JTextArea();
    private final JComboBox<MemberOption> developerCombo = new JComboBox<>();
    private final JComboBox<MemberOption> testerCombo = new JComboBox<>();
    private final DefaultListModel<MemberOption> ccModel = new DefaultListModel<>();
    private final JList<MemberOption> ccList = new JList<>(ccModel);
    private final BugThreadedCommentsPanel commentsPanel;
    private final JLabel detailHint = new JLabel(" ");

    private ProjectDto project;
    private Long selectedBugId;
    private JsonNode currentBug;
    private List<MemberOption> projectMembers = List.of();
    private boolean detailVisible;

    public ProjectBugsPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        this.commentsPanel = new BugThreadedCommentsPanel(apiClient, "Post Comment");
        this.commentsPanel.setOnBugUpdated(updated -> {
            currentBug = updated;
            commentsPanel.showFromBug(updated);
        });
        this.commentsPanel.setOnStatus(msg -> {
            detailHint.setText(msg);
            detailHint.setForeground(AppColors.SUCCESS);
        });
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);

        model = new DefaultTableModel(
                new String[]{"Bug ID", "Title", "Severity", "Priority", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                int row = table.getSelectedRow();
                if (row >= 0 && row < rowBugIds.size()) {
                    selectedBugId = rowBugIds.get(row);
                    showListPreview(rowBugs.get(row));
                }
            }
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && selectedBugId != null) {
                    openBugDetails(selectedBugId);
                }
            }
        });
        listPreview.setEditable(false);
        listPreview.setLineWrap(true);
        listPreview.setWrapStyleWord(true);

        JPanel listActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        listActions.setOpaque(false);
        JButton refresh = new JButton("Refresh");
        JButton open = accent("Open Details");
        JButton edit = new JButton("Edit Bug");
        JButton retest = accent("Retest");
        JButton close = new JButton("Close Bug");
        JButton reopen = new JButton("Reopen Bug");
        JButton duplicate = new JButton("Mark Duplicate");
        refresh.addActionListener(e -> reload());
        open.addActionListener(e -> {
            if (selectedBugId == null) {
                JOptionPane.showMessageDialog(this, "Select a bug first.", "Bug Details",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            openBugDetails(selectedBugId);
        });
        edit.addActionListener(e -> editBug());
        retest.addActionListener(e -> addRetest());
        close.addActionListener(e -> closeBug());
        reopen.addActionListener(e -> reopenBug());
        duplicate.addActionListener(e -> markDuplicate());
        listActions.add(refresh);
        listActions.add(open);
        listActions.add(edit);
        listActions.add(retest);
        listActions.add(close);
        listActions.add(reopen);
        listActions.add(duplicate);
        hint.setForeground(AppColors.TEXT_SECONDARY);
        listActions.add(hint);

        JPanel listCard = new JPanel(new BorderLayout(0, 8));
        listCard.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        listCard.setBackground(AppColors.CONTENT_BG);
        listCard.add(listActions, BorderLayout.NORTH);
        listCard.add(new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(table), new JScrollPane(listPreview)), BorderLayout.CENTER);

        cardHost.add(listCard, CARD_LIST);
        cardHost.add(buildDetailCard(), CARD_DETAIL);
        add(cardHost, BorderLayout.CENTER);
        cards.show(cardHost, CARD_LIST);
    }

    private JPanel buildDetailCard() {
        JPanel detail = new JPanel(new BorderLayout(0, 8));
        detail.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        detail.setBackground(AppColors.CONTENT_BG);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JButton back = new JButton("← Back to Bugs");
        back.addActionListener(e -> {
            detailVisible = false;
            cards.show(cardHost, CARD_LIST);
            reload();
        });
        detailTitle.setFont(detailTitle.getFont().deriveFont(Font.BOLD, 18f));
        detailTitle.setForeground(AppColors.TEXT_PRIMARY);
        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        topActions.setOpaque(false);
        JButton edit = new JButton("Edit Bug");
        JButton retest = accent("Retest");
        JButton close = new JButton("Close Bug");
        JButton reopen = new JButton("Reopen Bug");
        JButton duplicate = new JButton("Mark Duplicate");
        edit.addActionListener(e -> editBug());
        retest.addActionListener(e -> addRetest());
        close.addActionListener(e -> closeBug());
        reopen.addActionListener(e -> reopenBug());
        duplicate.addActionListener(e -> markDuplicate());
        topActions.add(edit);
        topActions.add(retest);
        topActions.add(close);
        topActions.add(reopen);
        topActions.add(duplicate);
        top.add(back, BorderLayout.WEST);
        top.add(detailTitle, BorderLayout.CENTER);
        top.add(topActions, BorderLayout.EAST);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        body.add(sectionLabel("Overview"));
        JPanel overview = new JPanel(new GridBagLayout());
        overview.setOpaque(false);
        overview.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(2, 4, 2, 4);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 0;
        addLabeled(overview, gc, 0, "Bug ID", detailPublicId);
        addLabeled(overview, gc, 1, "Title", detailTitleField);
        detailPublicId.setEditable(false);
        detailTitleField.setEditable(false);
        detailDescription.setEditable(false);
        detailDescription.setLineWrap(true);
        detailDescription.setWrapStyleWord(true);
        gc.gridx = 0;
        gc.gridy = 2;
        gc.weightx = 0;
        overview.add(new JLabel("Description"), gc);
        gc.gridx = 1;
        gc.weightx = 1;
        overview.add(new JScrollPane(detailDescription), gc);
        JPanel meta = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        meta.setOpaque(false);
        meta.add(detailStatus);
        meta.add(detailPriority);
        meta.add(detailSeverity);
        gc.gridx = 0;
        gc.gridy = 3;
        gc.gridwidth = 2;
        overview.add(meta, gc);
        body.add(overview);
        body.add(Box.createVerticalStrut(10));

        body.add(sectionLabel("People"));
        JPanel people = new JPanel(new GridBagLayout());
        people.setOpaque(false);
        people.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
        GridBagConstraints pc = new GridBagConstraints();
        pc.insets = new Insets(2, 4, 2, 4);
        pc.anchor = GridBagConstraints.WEST;
        pc.fill = GridBagConstraints.HORIZONTAL;
        addLabeled(people, pc, 0, "Assigned Developer", developerCombo);
        addLabeled(people, pc, 1, "Assigned Tester", testerCombo);
        pc.gridx = 0;
        pc.gridy = 2;
        pc.weightx = 0;
        people.add(new JLabel("CC (multi-select)"), pc);
        pc.gridx = 1;
        pc.weightx = 1;
        ccList.setVisibleRowCount(4);
        ccList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        people.add(new JScrollPane(ccList), pc);
        JButton savePeople = accent("Save Assignments");
        savePeople.addActionListener(e -> saveAssignments());
        pc.gridx = 1;
        pc.gridy = 3;
        pc.weightx = 0;
        pc.fill = GridBagConstraints.NONE;
        people.add(savePeople, pc);
        body.add(people);
        body.add(Box.createVerticalStrut(10));

        body.add(sectionLabel("Failure & Retests"));
        detailContext.setEditable(false);
        detailContext.setLineWrap(true);
        detailContext.setWrapStyleWord(true);
        detailContext.setRows(10);
        JScrollPane contextScroll = new JScrollPane(detailContext);
        contextScroll.setPreferredSize(new Dimension(100, 180));
        contextScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));
        body.add(contextScroll);
        body.add(Box.createVerticalStrut(10));

        body.add(sectionLabel("Comments"));
        commentsPanel.setPreferredSize(new Dimension(100, 280));
        commentsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 340));
        commentsPanel.setAlignmentX(LEFT_ALIGNMENT);
        body.add(commentsPanel);
        detailHint.setForeground(AppColors.TEXT_SECONDARY);
        detailHint.setAlignmentX(LEFT_ALIGNMENT);
        body.add(Box.createVerticalStrut(4));
        body.add(detailHint);

        detail.add(top, BorderLayout.NORTH);
        detail.add(new JScrollPane(body), BorderLayout.CENTER);
        return detail;
    }

    private static void addLabeled(JPanel panel, GridBagConstraints gc, int row, String label, java.awt.Component field) {
        gc.gridx = 0;
        gc.gridy = row;
        gc.weightx = 0;
        gc.gridwidth = 1;
        panel.add(new JLabel(label), gc);
        gc.gridx = 1;
        gc.weightx = 1;
        panel.add(field, gc);
    }

    private static JLabel sectionLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 14f));
        l.setForeground(AppColors.TEXT_PRIMARY);
        l.setAlignmentX(LEFT_ALIGNMENT);
        l.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        return l;
    }

    public void bindProject(ProjectDto project) {
        this.project = project;
        this.selectedBugId = null;
        this.currentBug = null;
        hint.setText("Open a bug to see details, people, and comments.");
        detailVisible = false;
        cards.show(cardHost, CARD_LIST);
        reload();
    }

    /**
     * Opens Bug Details for navigation from Test Runs (or elsewhere).
     */
    public void showBug(long bugId) {
        this.selectedBugId = bugId;
        openBugDetails(bugId);
    }

    private void openBugDetails(long bugId) {
        detailVisible = true;
        cards.show(cardHost, CARD_DETAIL);
        detailHint.setText("Loading…");
        SwingWorker<DetailBundle, Void> worker = new SwingWorker<>() {
            @Override
            protected DetailBundle doInBackground() throws Exception {
                JsonNode bug = apiClient.getBug(bugId);
                JsonNode members = project == null
                        ? apiClient.mapper().createArrayNode()
                        : apiClient.listProjectMembers(project.getId());
                return new DetailBundle(bug, members);
            }

            @Override
            protected void done() {
                try {
                    DetailBundle bundle = get();
                    currentBug = bundle.bug();
                    selectedBugId = currentBug.path("id").asLong();
                    projectMembers = mapMembers(bundle.members());
                    populateDetail(currentBug);
                    detailHint.setText(" ");
                } catch (Exception ex) {
                    detailHint.setText("Load failed: " + ex.getMessage());
                    JOptionPane.showMessageDialog(ProjectBugsPanel.this, ex.getMessage(),
                            "Bug Details", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void populateDetail(JsonNode b) {
        String publicId = b.path("publicId").asText("");
        detailTitle.setText(publicId.isBlank() ? ("Bug #" + b.path("id").asLong()) : publicId);
        detailPublicId.setText(publicId.isBlank() ? ("#" + b.path("id").asLong()) : publicId);
        detailTitleField.setText(b.path("title").asText(""));
        detailDescription.setText(b.path("description").asText(""));
        String st = b.path("status").asText();
        String dup = b.path("duplicateOfPublicId").asText("");
        detailStatus.setText("DUPLICATE".equalsIgnoreCase(st) && !dup.isBlank()
                ? ("Status: DUPLICATE → " + dup)
                : ("Status: " + st));
        detailStatus.setForeground(AppColors.statusColor(st));
        detailPriority.setText("Priority: " + priorityLabel(b.path("priority").asText()));
        detailSeverity.setText("Severity: " + severityLabel(b.path("severity").asText()));

        fillMemberCombo(developerCombo, b.path("assignedDeveloper"));
        fillMemberCombo(testerCombo, b.path("assignedTester"));
        fillCcList(b.path("cc"));

        StringBuilder sb = new StringBuilder();
        sb.append("Linked case: ").append(b.path("caseTitle").asText()).append("\n\n");
        if (b.hasNonNull("environmentNotes") && !b.path("environmentNotes").asText("").isBlank()) {
            sb.append("Environment: ").append(b.path("environmentNotes").asText()).append("\n\n");
        }
        sb.append("Original failure (preserved)\n");
        sb.append("Steps:\n").append(b.path("steps").asText()).append("\n\n");
        sb.append("Expected:\n").append(b.path("expectedResult").asText()).append("\n\n");
        sb.append("Actual (failed):\n").append(b.path("failedActualResult").asText()).append("\n\n");
        sb.append("Retest history\n");
        for (JsonNode r : b.path("retests")) {
            sb.append("- ").append(r.path("createdAt").asText())
                    .append(" build ").append(r.path("buildVersion").asText())
                    .append(" → ").append(r.path("outcome").asText())
                    .append("\n  ").append(r.path("actualResult").asText()).append("\n");
        }
        detailContext.setText(sb.toString());
        detailContext.setCaretPosition(0);

        commentsPanel.bind(selectedBugId, true);
        commentsPanel.showFromBug(b);
        detailHint.setText(" ");
    }

    private void fillMemberCombo(JComboBox<MemberOption> combo, JsonNode assigned) {
        combo.removeAllItems();
        combo.addItem(MemberOption.none());
        Long selectedId = assigned != null && !assigned.isNull() && assigned.hasNonNull("id")
                ? assigned.path("id").asLong()
                : null;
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
        for (Long id : selected) {
            boolean present = false;
            for (MemberOption m : projectMembers) {
                if (id.equals(m.userId())) {
                    present = true;
                    break;
                }
            }
            if (!present) {
                // assigned user no longer in member list — still show selected
                for (JsonNode n : ccNode) {
                    if (n.path("id").asLong() == id) {
                        ccModel.addElement(new MemberOption(
                                id,
                                n.path("displayName").asText("User #" + id),
                                n.path("role").asText("")
                        ));
                        indices.add(ccModel.getSize() - 1);
                        break;
                    }
                }
            }
        }
        int[] sel = indices.stream().mapToInt(Integer::intValue).toArray();
        ccList.setSelectedIndices(sel);
    }

    private void saveAssignments() {
        if (selectedBugId == null) {
            return;
        }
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
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.updateBugAssignments(selectedBugId, body);
            }

            @Override
            protected void done() {
                try {
                    currentBug = get();
                    populateDetail(currentBug);
                    detailHint.setText("Assignments saved.");
                    detailHint.setForeground(AppColors.SUCCESS);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectBugsPanel.this, ex.getMessage(),
                            "Save Assignments", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void reload() {
        if (project == null) {
            return;
        }
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.listBugs(project.getId());
            }

            @Override
            protected void done() {
                try {
                    JsonNode root = get();
                    model.setRowCount(0);
                    rowBugIds.clear();
                    rowBugs.clear();
                    Long keepId = selectedBugId;
                    int selectRow = -1;
                    int i = 0;
                    for (JsonNode n : root) {
                        rowBugIds.add(n.path("id").asLong());
                        rowBugs.add(n);
                        model.addRow(new Object[]{
                                n.path("publicId").asText(""),
                                n.path("title").asText(),
                                severityLabel(n.path("severity").asText()),
                                priorityLabel(n.path("priority").asText()),
                                n.path("status").asText()
                        });
                        if (keepId != null && keepId == n.path("id").asLong()) {
                            selectRow = i;
                        }
                        i++;
                    }
                    if (model.getRowCount() == 0) {
                        selectedBugId = null;
                        listPreview.setText("No bugs yet. Fail a case in Test Runs, then Create Bug.");
                    } else if (selectRow >= 0) {
                        table.setRowSelectionInterval(selectRow, selectRow);
                    }
                } catch (Exception ex) {
                    hint.setText("Load failed: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void showListPreview(JsonNode b) {
        StringBuilder sb = new StringBuilder();
        String publicId = b.path("publicId").asText("");
        if (!publicId.isBlank()) {
            sb.append(publicId);
        } else {
            sb.append("Bug #").append(b.path("id").asLong());
        }
        sb.append(" — ").append(b.path("title").asText()).append('\n');
        sb.append("Status: ").append(b.path("status").asText())
                .append("   Severity: ").append(severityLabel(b.path("severity").asText()))
                .append("   Priority: ").append(priorityLabel(b.path("priority").asText()))
                .append("\n\n");
        sb.append("Double-click or Open Details for people, comments, and full history.");
        listPreview.setText(sb.toString());
        listPreview.setCaretPosition(0);
    }

    private void editBug() {
        if (selectedBugId == null) {
            JOptionPane.showMessageDialog(this, "Select a bug first.", "Edit Bug", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JsonNode current = resolveSelectedBug();
        if (current == null) {
            JOptionPane.showMessageDialog(this, "Could not load bug details.", "Edit Bug", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (!canEditBug(current)) {
            JOptionPane.showMessageDialog(this,
                    "Only the tester who created this bug, or a project developer, can edit it.",
                    "Edit Bug", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String publicId = current.path("publicId").asText("(assigned)");
        JTextField idField = new JTextField(publicId);
        idField.setEditable(false);
        JTextField title = new JTextField(current.path("title").asText(), 40);
        JTextArea description = new JTextArea(current.path("description").asText(""), 5, 40);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        JComboBox<String> severity = new JComboBox<>(SEVERITY_LABELS);
        JComboBox<String> priority = new JComboBox<>(PRIORITY_LABELS);
        severity.setSelectedItem(severityLabel(current.path("severity").asText("MEDIUM")));
        priority.setSelectedItem(priorityLabel(current.path("priority").asText("P3")));
        JTextField environment = new JTextField(current.path("environmentNotes").asText(""), 40);
        JTextField screenshot = new JTextField(current.path("screenshotPath").asText(""), 40);

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        form.add(new JLabel("Bug ID (read-only)"));
        form.add(idField);
        form.add(new JLabel("Title *"));
        form.add(title);
        form.add(new JLabel("Severity *"));
        form.add(severity);
        form.add(new JLabel("Priority *"));
        form.add(priority);
        form.add(new JLabel("Description"));
        form.add(new JScrollPane(description));
        form.add(new JLabel("Environment notes"));
        form.add(environment);
        form.add(new JLabel("Screenshot path"));
        form.add(screenshot);

        int ok = JOptionPane.showConfirmDialog(this, form, "Edit Bug", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        if (title.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Title is required.", "Edit Bug", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int sevIdx = severity.getSelectedIndex();
        int priIdx = priority.getSelectedIndex();
        if (sevIdx < 0 || priIdx < 0) {
            JOptionPane.showMessageDialog(this,
                    "Severity and Priority are required.", "Edit Bug", JOptionPane.WARNING_MESSAGE);
            return;
        }

        ObjectNode body = apiClient.mapper().createObjectNode();
        body.put("title", title.getText().trim());
        body.put("description", description.getText().trim());
        body.put("severity", SEVERITY_VALUES[sevIdx]);
        body.put("priority", PRIORITY_VALUES[priIdx]);
        body.put("environmentNotes", environment.getText().trim());
        body.put("screenshotPath", screenshot.getText().trim());

        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.updateBug(selectedBugId, body);
            }

            @Override
            protected void done() {
                try {
                    JsonNode updated = get();
                    currentBug = updated;
                    reload();
                    if (detailVisible) {
                        populateDetail(updated);
                    }
                    hint.setText("Updated " + updated.path("publicId").asText("") + " (Bug ID unchanged).");
                    detailHint.setText("Updated " + updated.path("publicId").asText("") + " (Bug ID unchanged).");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectBugsPanel.this, ex.getMessage(),
                            "Edit Bug", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void addRetest() {
        if (selectedBugId == null) {
            JOptionPane.showMessageDialog(this, "Select a bug first.", "Retest", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JTextField build = new JTextField(project != null && project.getBuildVersion() != null
                ? project.getBuildVersion() : "1.0.1");
        JTextArea actual = new JTextArea(5, 40);
        actual.setLineWrap(true);
        JComboBox<String> outcome = new JComboBox<>(new String[]{"PASS", "FAIL", "BLOCKED"});
        JPanel form = new JPanel(new GridLayout(0, 1));
        form.add(new JLabel("Build version under test"));
        form.add(build);
        form.add(new JLabel("Actual result"));
        form.add(new JScrollPane(actual));
        form.add(new JLabel("Outcome"));
        form.add(outcome);
        int ok = JOptionPane.showConfirmDialog(this, form, "Record Retest", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        ObjectNode body = apiClient.mapper().createObjectNode();
        body.put("buildVersion", build.getText().trim());
        body.put("actualResult", actual.getText().trim());
        body.put("outcome", String.valueOf(outcome.getSelectedItem()));
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.addBugRetest(selectedBugId, body);
            }

            @Override
            protected void done() {
                try {
                    JsonNode updated = get();
                    currentBug = updated;
                    reload();
                    if (detailVisible) {
                        populateDetail(updated);
                    }
                    if ("PASS".equals(String.valueOf(outcome.getSelectedItem()))) {
                        hint.setText("Passing retest saved. You can Close Bug now.");
                    } else {
                        hint.setText("Retest saved. Original failure remains visible.");
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectBugsPanel.this, ex.getMessage(),
                            "Retest", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void closeBug() {
        if (selectedBugId == null) {
            JOptionPane.showMessageDialog(this, "Select a bug first.", "Close Bug", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JsonNode current = resolveSelectedBug();
        if (current != null && !canEditBug(current)) {
            JOptionPane.showMessageDialog(this,
                    "Only the tester who created this bug, or a project developer, can close it.",
                    "Close Bug", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String closeComment = promptCloseComment();
        if (closeComment == null) {
            return;
        }
        long bugId = selectedBugId;
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.closeBug(bugId, closeComment);
            }

            @Override
            protected void done() {
                try {
                    JsonNode updated = get();
                    currentBug = updated;
                    reload();
                    if (detailVisible) {
                        populateDetail(updated);
                    }
                    hint.setText("Bug closed — close comment posted for the developer.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectBugsPanel.this, ex.getMessage(),
                            "Close Bug", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void reopenBug() {
        if (selectedBugId == null) {
            return;
        }
        JsonNode current = resolveSelectedBug();
        if (current != null && !canEditBug(current)) {
            JOptionPane.showMessageDialog(this,
                    "Only the creator, assigned tester, or a project developer can reopen it.",
                    "Reopen Bug", JOptionPane.WARNING_MESSAGE);
            return;
        }
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.updateBugStatus(selectedBugId, "OPEN");
            }

            @Override
            protected void done() {
                try {
                    JsonNode updated = get();
                    currentBug = updated;
                    reload();
                    if (detailVisible) {
                        populateDetail(updated);
                    }
                    hint.setText("Bug reopened.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectBugsPanel.this, ex.getMessage(),
                            "Reopen Bug", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void markDuplicate() {
        if (selectedBugId == null) {
            JOptionPane.showMessageDialog(this, "Select a bug first.", "Mark Duplicate",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        JsonNode current = resolveSelectedBug();
        if (current != null && !canEditBug(current)) {
            JOptionPane.showMessageDialog(this,
                    "Only the creator, assigned tester, or a project developer can mark Duplicate.",
                    "Mark Duplicate", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String suggested = current != null ? current.path("duplicateOfPublicId").asText("") : "";
        String originalId = JOptionPane.showInputDialog(
                this,
                "Enter the original Bug ID this ticket duplicates (e.g. BUG-000001):",
                suggested == null ? "" : suggested);
        if (originalId == null) {
            return;
        }
        String trimmed = originalId.trim();
        if (trimmed.isBlank()) {
            JOptionPane.showMessageDialog(this,
                    "Original Bug ID is required for Duplicate status.",
                    "Mark Duplicate", JOptionPane.WARNING_MESSAGE);
            return;
        }
        long bugId = selectedBugId;
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.updateBugStatus(bugId, "DUPLICATE", null, trimmed);
            }

            @Override
            protected void done() {
                try {
                    JsonNode updated = get();
                    currentBug = updated;
                    reload();
                    if (detailVisible) {
                        populateDetail(updated);
                    }
                    hint.setText("Marked Duplicate of " + trimmed + ".");
                    hint.setForeground(AppColors.SUCCESS);
                    detailHint.setText("Marked Duplicate of " + trimmed + ".");
                    detailHint.setForeground(AppColors.SUCCESS);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProjectBugsPanel.this, ex.getMessage(),
                            "Mark Duplicate", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private JsonNode resolveSelectedBug() {
        if (selectedBugId == null) {
            return null;
        }
        if (currentBug != null && currentBug.path("id").asLong() == selectedBugId) {
            return currentBug;
        }
        for (int i = 0; i < rowBugIds.size(); i++) {
            if (rowBugIds.get(i).equals(selectedBugId)) {
                return rowBugs.get(i);
            }
        }
        return null;
    }

    private static boolean canEditBug(JsonNode bug) {
        if (UserSession.isDeveloper()) {
            return true;
        }
        if (isCreator(bug)) {
            return true;
        }
        if (bug == null) {
            return false;
        }
        Long me = UserSession.getUserId();
        Long assignedTesterId = bug.path("assignedTester").path("id").isMissingNode()
                ? null : bug.path("assignedTester").path("id").asLong();
        return me != null && assignedTesterId != null && me.equals(assignedTesterId);
    }

    private static boolean isCreator(JsonNode bug) {
        if (bug == null) {
            return false;
        }
        if (bug.path("editableByCurrentUser").asBoolean(false)) {
            return true;
        }
        Long me = UserSession.getUserId();
        long reporterId = bug.path("reportedBy").path("id").asLong(0L);
        if (reporterId <= 0) {
            reporterId = bug.path("createdBy").path("id").asLong(0L);
        }
        return me != null && me > 0 && reporterId == me;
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

    private static List<MemberOption> mapMembers(JsonNode root) {
        List<MemberOption> list = new ArrayList<>();
        if (root == null) {
            return list;
        }
        for (JsonNode n : root) {
            String name = n.path("fullName").asText("");
            if (name.isBlank()) {
                name = n.path("username").asText("User");
            }
            list.add(new MemberOption(n.path("userId").asLong(), name, n.path("role").asText("")));
        }
        return list;
    }

    private static String severityLabel(String apiValue) {
        if (apiValue == null) {
            return "";
        }
        return switch (apiValue.toUpperCase()) {
            case "CRITICAL" -> "Critical";
            case "HIGH" -> "High";
            case "MEDIUM" -> "Medium";
            case "LOW" -> "Low";
            default -> apiValue;
        };
    }

    private static String priorityLabel(String apiValue) {
        if (apiValue == null) {
            return "";
        }
        return switch (apiValue.toUpperCase()) {
            case "P1" -> "P1 (Urgent)";
            case "P2" -> "P2 (High)";
            case "P3" -> "P3 (Normal)";
            case "P4" -> "P4 (Low)";
            default -> apiValue;
        };
    }

    private static JButton accent(String t) {
        JButton b = new JButton(t);
        b.setBackground(AppColors.ACCENT);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setFont(b.getFont().deriveFont(Font.BOLD));
        return b;
    }

    private record DetailBundle(JsonNode bug, JsonNode members) {
    }

    private record MemberOption(Long userId, String displayName, String role) {
        static MemberOption none() {
            return new MemberOption(null, "— Unassigned —", "");
        }

        @Override
        public String toString() {
            if (userId == null) {
                return displayName;
            }
            if (role == null || role.isBlank()) {
                return displayName;
            }
            return displayName + " (" + role + ")";
        }
    }
}
