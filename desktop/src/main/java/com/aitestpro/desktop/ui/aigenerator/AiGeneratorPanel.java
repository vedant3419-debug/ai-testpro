package com.aitestpro.desktop.ui.aigenerator;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.GenerateBatchResult;
import com.aitestpro.desktop.api.GenerateGuideResult;
import com.aitestpro.desktop.api.GeneratedTestCaseDto;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.api.RequirementDto;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * AI Test Generator with two tabs: Testcase Notepad (batch of 5) and Taskcase AI Generator (guide + 10).
 * Each tab keeps its own input, results, and review state when switching.
 */
public class AiGeneratorPanel extends JPanel {

    private static final String TAB_NOTEPAD = "Testcase Notepad";
    private static final String TAB_GUIDE = "Taskcase AI Generator";
    private static final List<String> TYPE_ORDER = List.of(
            "POSITIVE", "NEGATIVE", "BOUNDARY", "EDGE", "SECURITY"
    );

    private final BackendApiClient apiClient;
    private final JLabel statusLabel;
    private final JButton refreshButton;
    private final JTabbedPane tabs;

    // —— Testcase Notepad state ——
    private final JComboBox<ProjectItem> projectCombo;
    private final JComboBox<RequirementItem> requirementCombo;
    private final JLabel requirementHint;
    private final JTextArea notepadSituation;
    private final JProgressBar notepadProgress;
    private final JButton generateButton;
    private final JButton addMoreButton;
    private final DefaultTableModel notepadModel;
    private final JTable notepadTable;
    private final List<GeneratedTestCaseDto> notepadCases = new ArrayList<>();
    private String lastNotepadSituation = "";

    // —— Taskcase AI Generator state ——
    private final JTextArea guideSituation;
    private final JTextArea stepsArea;
    private final JProgressBar guideProgress;
    private final JButton guideGenerateButton;
    private final DefaultTableModel guideModel;
    private final JTable guideTable;
    private final List<GeneratedTestCaseDto> guideCases = new ArrayList<>();

    private List<ProjectDto> projects = new ArrayList<>();
    private boolean suppressRequirementLoad;
    private boolean notepadBusy;
    private boolean guideBusy;

    public AiGeneratorPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        statusLabel = new JLabel("Ready");
        refreshButton = new JButton("Refresh");
        projectCombo = new JComboBox<>();
        requirementCombo = new JComboBox<>();
        requirementHint = new JLabel(" ");
        notepadSituation = multiLine(5);
        enableTyping(notepadSituation);
        notepadSituation.setToolTipText("Describe the situation in simple words. You can edit after choosing a saved requirement.");
        notepadProgress = progressBar();
        generateButton = accentButton("Generate Test Cases");
        addMoreButton = new JButton("Add 5 More Test Cases");
        addMoreButton.setEnabled(false);
        notepadModel = caseTableModel();
        notepadTable = caseTable(notepadModel);

        guideSituation = multiLine(5);
        enableTyping(guideSituation);
        guideProgress = progressBar();
        guideGenerateButton = accentButton("Generate Steps and Test Cases");
        stepsArea = multiLine(10);
        stepsArea.setEditable(false);
        stepsArea.setText("Steps will appear here after you generate.");
        guideModel = caseTableModel();
        guideTable = caseTable(guideModel);

        tabs = new JTabbedPane();
        tabs.setFont(tabs.getFont().deriveFont(Font.BOLD, 13f));
        tabs.addTab(TAB_NOTEPAD, buildNotepadTab());
        tabs.addTab(TAB_GUIDE, buildGuideTab());
        tabs.setSelectedIndex(0);

        add(buildHeader(), BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        projectCombo.addActionListener(e -> {
            if (!suppressRequirementLoad) {
                onProjectSelected();
            }
        });
        requirementCombo.addActionListener(e -> {
            if (!suppressRequirementLoad) {
                onRequirementSelected();
            }
        });
        generateButton.addActionListener(e -> runNotepadGenerate(false));
        addMoreButton.addActionListener(e -> runNotepadGenerate(true));
        guideGenerateButton.addActionListener(e -> runGuideGenerate());
        refreshButton.addActionListener(e -> reloadProjects());
        wireCaseClick(notepadTable, notepadCases);
        wireCaseClick(guideTable, guideCases);
    }

    public void onActivated() {
        if (projects.isEmpty() || projectCombo.getItemCount() == 0
                || projectCombo.getItemAt(0) == null
                || projectCombo.getItemAt(0).project() == null) {
            reloadProjects();
        } else {
            enableTyping(notepadSituation);
            enableTyping(guideSituation);
            statusLabel.setText("Ready — " + TAB_NOTEPAD + " is open by default");
            statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        }
    }

    // ── Header ──────────────────────────────────────────────────────────────

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("AI Test Generator");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setForeground(AppColors.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Testcase Notepad for batch cases · Taskcase AI Generator for walkthrough + cases");
        subtitle.setFont(subtitle.getFont().deriveFont(14f));
        subtitle.setForeground(AppColors.TEXT_SECONDARY);
        subtitle.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        JPanel east = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        east.setOpaque(false);
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 13f));
        east.add(statusLabel);
        east.add(refreshButton);
        header.add(east, BorderLayout.EAST);
        return header;
    }

    // ── Testcase Notepad ────────────────────────────────────────────────────

    private JPanel buildNotepadTab() {
        JPanel root = new JPanel(new BorderLayout());
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        JSplitPane split = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                buildNotepadLeft(),
                buildNotepadRight()
        );
        split.setResizeWeight(0.40);
        split.setBorder(null);
        split.setDividerSize(10);
        root.add(split, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildNotepadLeft() {
        JPanel card = cardPanel();
        card.setPreferredSize(new Dimension(440, 0));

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
        fields.add(sectionLabel("Project"), gbc);
        gbc.gridy = row++;
        fields.add(projectCombo, gbc);
        gbc.gridy = row++;
        fields.add(sectionLabel("Choose a saved requirement (optional)"), gbc);
        gbc.gridy = row++;
        fields.add(requirementCombo, gbc);
        gbc.gridy = row++;
        requirementHint.setForeground(AppColors.TEXT_SECONDARY);
        fields.add(requirementHint, gbc);
        gbc.gridy = row++;
        fields.add(sectionLabel("What do you want to test?"), gbc);
        gbc.gridy = row++;
        fields.add(lockedTextScroll(notepadSituation, 5), gbc);
        gbc.gridy = row++;
        JPanel genRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        genRow.setOpaque(false);
        genRow.add(generateButton);
        fields.add(genRow, gbc);
        gbc.gridy = row++;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        fields.add(spacer, gbc);

        card.add(sectionTitle("What do you want to test?"), BorderLayout.NORTH);
        JScrollPane fieldsScroll = new JScrollPane(fields);
        fieldsScroll.setBorder(null);
        fieldsScroll.setOpaque(false);
        fieldsScroll.getViewport().setOpaque(false);
        fieldsScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        card.add(fieldsScroll, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(notepadProgress, BorderLayout.NORTH);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildNotepadRight() {
        JPanel card = cardPanel();
        JScrollPane scroll = wrapTable(notepadTable);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton approveButton = new JButton("Approve selected");
        JButton clearButton = new JButton("Clear results");
        approveButton.addActionListener(e -> approveSelected(notepadTable, notepadCases, notepadModel));
        clearButton.addActionListener(e -> {
            notepadModel.setRowCount(0);
            notepadCases.clear();
            addMoreButton.setEnabled(false);
            lastNotepadSituation = "";
            statusLabel.setText("Notepad results cleared");
            statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        });
        actions.add(clearButton);
        actions.add(approveButton);

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(sectionTitle("Generated test cases"), BorderLayout.WEST);
        north.add(actions, BorderLayout.EAST);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        JLabel tip = new JLabel("Click a row for full details. Order: Positive → Negative → Boundary → Edge Case → Security.");
        tip.setForeground(AppColors.TEXT_SECONDARY);
        JPanel moreRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        moreRow.setOpaque(false);
        moreRow.add(addMoreButton);
        south.add(tip, BorderLayout.NORTH);
        south.add(moreRow, BorderLayout.SOUTH);

        card.add(north, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    private void runNotepadGenerate(boolean addMore) {
        String text = textOf(notepadSituation);
        if (text.isBlank()) {
            JOptionPane.showMessageDialog(this, "Enter what the application should do first.",
                    "Generate", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (addMore && notepadCases.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Generate the first five test cases before adding more.",
                    "Add 5 More", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (addMore && !text.equals(lastNotepadSituation)) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "The situation text changed since the last generation.\n"
                            + "Add 5 more using the new text? (Existing cases stay as they are.)",
                    "Situation changed", JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }

        List<String> existingTitles = addMore
                ? notepadCases.stream().map(GeneratedTestCaseDto::getTitle).toList()
                : List.of();

        setNotepadBusy(true, addMore ? "Adding 5 more test cases…" : "Generating 5 test cases…");
        SwingWorker<GenerateBatchResult, Void> worker = new SwingWorker<>() {
            @Override
            protected GenerateBatchResult doInBackground() throws Exception {
                return apiClient.generateBatch(text, existingTitles, 5);
            }

            @Override
            protected void done() {
                try {
                    GenerateBatchResult result = get();
                    List<GeneratedTestCaseDto> fresh = result.getCases() == null ? List.of() : result.getCases();
                    if (!addMore) {
                        notepadCases.clear();
                    }
                    for (GeneratedTestCaseDto c : fresh) {
                        normalizeReview(c);
                        notepadCases.add(c);
                    }
                    lastNotepadSituation = text;
                    refreshCaseTable(notepadModel, notepadTable, notepadCases);
                    addMoreButton.setEnabled(!notepadCases.isEmpty());
                    applyGenerationStatus(fresh, result.getMessage(), addMore, notepadCases.size(), "Notepad");
                } catch (Exception ex) {
                    statusLabel.setText("Generation failed");
                    statusLabel.setForeground(AppColors.DANGER);
                    JOptionPane.showMessageDialog(AiGeneratorPanel.this,
                            "Could not generate test cases.\n\n" + rootMessage(ex),
                            "Generate Test Cases", JOptionPane.ERROR_MESSAGE);
                } finally {
                    setNotepadBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    // ── Taskcase AI Generator ───────────────────────────────────────────────

    private JPanel buildGuideTab() {
        JPanel root = new JPanel(new BorderLayout());
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        JSplitPane split = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                buildGuideLeft(),
                buildGuideRight()
        );
        split.setResizeWeight(0.38);
        split.setBorder(null);
        split.setDividerSize(10);
        root.add(split, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildGuideLeft() {
        JPanel card = cardPanel();
        card.setPreferredSize(new Dimension(420, 0));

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
        fields.add(sectionLabel("Describe what you want to do"), gbc);
        gbc.gridy = row++;
        fields.add(lockedTextScroll(guideSituation, 5), gbc);
        gbc.gridy = row++;
        JPanel genRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        genRow.setOpaque(false);
        genRow.add(guideGenerateButton);
        fields.add(genRow, gbc);
        gbc.gridy = row++;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        fields.add(spacer, gbc);

        card.add(sectionTitle("Your task"), BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(guideProgress, BorderLayout.NORTH);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildGuideRight() {
        JPanel card = cardPanel();

        JPanel stepsCard = new JPanel(new BorderLayout(0, 8));
        stepsCard.setOpaque(false);
        stepsCard.add(sectionTitle("Steps to Follow"), BorderLayout.NORTH);
        JScrollPane stepsScroll = lockedTextScroll(stepsArea, 8);
        stepsScroll.setPreferredSize(new Dimension(400, 180));
        stepsCard.add(stepsScroll, BorderLayout.CENTER);

        JPanel casesCard = new JPanel(new BorderLayout(0, 8));
        casesCard.setOpaque(false);
        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(sectionTitle("Related test cases"), BorderLayout.WEST);
        JButton clearGuide = new JButton("Clear results");
        clearGuide.addActionListener(e -> {
            guideModel.setRowCount(0);
            guideCases.clear();
            stepsArea.setText("Steps will appear here after you generate.");
            statusLabel.setText("Guide results cleared");
            statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(clearGuide);
        north.add(actions, BorderLayout.EAST);
        casesCard.add(north, BorderLayout.NORTH);
        casesCard.add(wrapTable(guideTable), BorderLayout.CENTER);
        JLabel tip = new JLabel("Click a row for full details. Up to 10 distinct cases in Positive → … → Security order.");
        tip.setForeground(AppColors.TEXT_SECONDARY);
        casesCard.add(tip, BorderLayout.SOUTH);

        JSplitPane vertical = new JSplitPane(JSplitPane.VERTICAL_SPLIT, stepsCard, casesCard);
        vertical.setResizeWeight(0.35);
        vertical.setBorder(null);
        vertical.setDividerSize(8);
        card.add(vertical, BorderLayout.CENTER);
        return card;
    }

    private void runGuideGenerate() {
        String text = textOf(guideSituation);
        if (text.isBlank()) {
            JOptionPane.showMessageDialog(this, "Describe what you want to do first.",
                    "Generate Steps and Test Cases", JOptionPane.WARNING_MESSAGE);
            return;
        }
        setGuideBusy(true, "Generating steps and test cases…");
        SwingWorker<GenerateGuideResult, Void> worker = new SwingWorker<>() {
            @Override
            protected GenerateGuideResult doInBackground() throws Exception {
                return apiClient.generateGuide(text);
            }

            @Override
            protected void done() {
                try {
                    GenerateGuideResult result = get();
                    String steps = result.getStepsToFollow();
                    stepsArea.setText(steps == null || steps.isBlank()
                            ? "No walkthrough was returned."
                            : steps);
                    stepsArea.setCaretPosition(0);

                    guideCases.clear();
                    List<GeneratedTestCaseDto> fresh = result.getCases() == null ? List.of() : result.getCases();
                    for (GeneratedTestCaseDto c : fresh) {
                        normalizeReview(c);
                        guideCases.add(c);
                    }
                    refreshCaseTable(guideModel, guideTable, guideCases);

                    if (fresh.isEmpty()) {
                        statusLabel.setText("No guide cases");
                        statusLabel.setForeground(AppColors.WARNING);
                        JOptionPane.showMessageDialog(AiGeneratorPanel.this,
                                result.getMessage() == null
                                        ? "Not enough detail. Add screens, cities, or fields and try again."
                                        : result.getMessage(),
                                "Generate Steps and Test Cases", JOptionPane.INFORMATION_MESSAGE);
                    } else if (result.getMessage() != null && !result.getMessage().isBlank()) {
                        statusLabel.setText("Guide: " + fresh.size() + " case(s) (fewer than 10)");
                        statusLabel.setForeground(AppColors.WARNING);
                        JOptionPane.showMessageDialog(AiGeneratorPanel.this, result.getMessage(),
                                "More detail needed", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        statusLabel.setText("Guide: steps + " + fresh.size() + " test case(s)");
                        statusLabel.setForeground(AppColors.SUCCESS);
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Guide generation failed");
                    statusLabel.setForeground(AppColors.DANGER);
                    JOptionPane.showMessageDialog(AiGeneratorPanel.this,
                            "Could not generate steps and test cases.\n\n" + rootMessage(ex),
                            "Generate Steps and Test Cases", JOptionPane.ERROR_MESSAGE);
                } finally {
                    setGuideBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    // ── Shared case helpers ─────────────────────────────────────────────────

    private void applyGenerationStatus(
            List<GeneratedTestCaseDto> fresh,
            String message,
            boolean addMore,
            int total,
            String tabLabel
    ) {
        if (fresh.isEmpty()) {
            statusLabel.setText(tabLabel + ": no new cases");
            statusLabel.setForeground(AppColors.WARNING);
            JOptionPane.showMessageDialog(this,
                    message == null
                            ? "No more distinct test cases for this situation. Add more detail and try again."
                            : message,
                    "Add 5 More", JOptionPane.INFORMATION_MESSAGE);
        } else if (message != null && !message.isBlank()) {
            statusLabel.setText(tabLabel + ": " + fresh.size() + " more (fewer than 5)");
            statusLabel.setForeground(AppColors.WARNING);
            JOptionPane.showMessageDialog(this, message, "More detail needed", JOptionPane.INFORMATION_MESSAGE);
        } else {
            statusLabel.setText(addMore
                    ? tabLabel + ": added " + fresh.size() + " · total " + total
                    : tabLabel + ": generated " + fresh.size() + " test case(s)");
            statusLabel.setForeground(AppColors.SUCCESS);
        }
    }

    private void refreshCaseTable(DefaultTableModel model, JTable table, List<GeneratedTestCaseDto> cases) {
        List<GeneratedTestCaseDto> ordered = new ArrayList<>(cases);
        ordered.sort(Comparator
                .comparingInt((GeneratedTestCaseDto c) -> {
                    int idx = TYPE_ORDER.indexOf(c.getType() == null ? "" : c.getType().toUpperCase());
                    return idx < 0 ? 99 : idx;
                })
                .thenComparing(c -> c.getId() == null ? "" : c.getId()));

        model.setRowCount(0);
        for (GeneratedTestCaseDto c : ordered) {
            String review = c.getReviewStatus();
            if (review == null || review.isBlank() || "PENDING".equalsIgnoreCase(review)) {
                review = "Needs review";
            }
            model.addRow(new Object[]{
                    c.getId(),
                    displayType(c.getType()),
                    c.getTitle(),
                    c.getPriority(),
                    review
            });
        }
        SwingUtilities.invokeLater(() -> adjustTitleRowHeights(table));
    }

    private void approveSelected(JTable table, List<GeneratedTestCaseDto> cases, DefaultTableModel model) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a generated test case first.",
                    "Approve", JOptionPane.WARNING_MESSAGE);
            return;
        }
        model.setValueAt("APPROVED", viewRow, 4);
        String id = String.valueOf(model.getValueAt(viewRow, 0));
        for (GeneratedTestCaseDto c : cases) {
            if (id.equals(c.getId())) {
                c.setReviewStatus("APPROVED");
                break;
            }
        }
        statusLabel.setText("Approved: " + id);
        statusLabel.setForeground(AppColors.SUCCESS);
    }

    private void wireCaseClick(JTable table, List<GeneratedTestCaseDto> cases) {
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                showCaseDetails(table, cases, table.getSelectedRow());
            }
        });
        table.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                adjustTitleRowHeights(table);
            }
        });
    }

    private void showCaseDetails(JTable table, List<GeneratedTestCaseDto> cases, int viewRow) {
        String id = String.valueOf(table.getValueAt(viewRow, 0));
        GeneratedTestCaseDto c = cases.stream()
                .filter(x -> id.equals(x.getId()))
                .findFirst()
                .orElse(null);
        if (c == null) {
            return;
        }
        JTextArea area = new JTextArea(
                "Title\n" + nullSafe(c.getTitle()) + "\n\n"
                        + "Type: " + nullSafe(c.getType()) + "   Priority: " + nullSafe(c.getPriority()) + "\n\n"
                        + "Steps\n" + nullSafe(c.getSteps()) + "\n\n"
                        + "Expected result\n" + nullSafe(c.getExpectedResult()),
                18, 60
        );
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, new JScrollPane(area), c.getId() + " details",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void normalizeReview(GeneratedTestCaseDto c) {
        if (c.getReviewStatus() == null || c.getReviewStatus().isBlank()
                || "PENDING".equalsIgnoreCase(c.getReviewStatus())) {
            c.setReviewStatus("Needs review");
        }
    }

    private String displayType(String type) {
        if (type == null) {
            return "";
        }
        return switch (type.toUpperCase()) {
            case "POSITIVE" -> "Positive";
            case "NEGATIVE" -> "Negative";
            case "BOUNDARY" -> "Boundary";
            case "EDGE" -> "Edge Case";
            case "SECURITY" -> "Security";
            default -> type;
        };
    }

    // ── Projects / requirements (Notepad) ────────────────────────────────────

    private void reloadProjects() {
        setNotepadBusy(true, "Loading projects…");
        SwingWorker<List<ProjectDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<ProjectDto> doInBackground() throws Exception {
                return apiClient.listProjects();
            }

            @Override
            protected void done() {
                try {
                    projects = get();
                    suppressRequirementLoad = true;
                    DefaultComboBoxModel<ProjectItem> model = new DefaultComboBoxModel<>();
                    if (projects.isEmpty()) {
                        model.addElement(new ProjectItem(null, "No projects yet"));
                        projectCombo.setModel(model);
                        projectCombo.setEnabled(false);
                        clearRequirementCombo("Create a project first, then Refresh.");
                    } else {
                        for (ProjectDto p : projects) {
                            model.addElement(new ProjectItem(p, p.getName()));
                        }
                        projectCombo.setModel(model);
                        projectCombo.setEnabled(true);
                        int prefer = indexOfProjectNameContains("QUATOR", "QATAR");
                        projectCombo.setSelectedIndex(prefer >= 0 ? prefer : 0);
                    }
                    suppressRequirementLoad = false;
                    if (!projects.isEmpty()) {
                        onProjectSelected();
                    }
                    statusLabel.setText("Ready");
                    statusLabel.setForeground(AppColors.TEXT_SECONDARY);
                } catch (Exception ex) {
                    suppressRequirementLoad = false;
                    projectCombo.setModel(new DefaultComboBoxModel<>(new ProjectItem[]{
                            new ProjectItem(null, "Could not load projects")
                    }));
                    projectCombo.setEnabled(false);
                    clearRequirementCombo("Project load failed.");
                    statusLabel.setText("Failed to load projects");
                    statusLabel.setForeground(AppColors.DANGER);
                    JOptionPane.showMessageDialog(AiGeneratorPanel.this,
                            "Could not load projects.\n\n" + rootMessage(ex) + "\n\nClick Refresh to retry.",
                            "Projects load failed", JOptionPane.ERROR_MESSAGE);
                } finally {
                    setNotepadBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    private int indexOfProjectNameContains(String... needles) {
        for (int i = 0; i < projectCombo.getItemCount(); i++) {
            ProjectItem item = projectCombo.getItemAt(i);
            if (item.project() == null) {
                continue;
            }
            String name = item.project().getName() == null ? "" : item.project().getName().toUpperCase();
            for (String n : needles) {
                if (name.contains(n.toUpperCase())) {
                    return i;
                }
            }
        }
        return -1;
    }

    private void onProjectSelected() {
        ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
        if (item == null || item.project() == null) {
            clearRequirementCombo("No project selected.");
            return;
        }
        Long projectId = item.project().getId();
        String projectName = item.project().getName();
        setNotepadBusy(true, "Loading requirements…");
        SwingWorker<List<RequirementDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<RequirementDto> doInBackground() throws Exception {
                return apiClient.listRequirements(projectId);
            }

            @Override
            protected void done() {
                try {
                    List<RequirementDto> reqs = get();
                    suppressRequirementLoad = true;
                    DefaultComboBoxModel<RequirementItem> model = new DefaultComboBoxModel<>();
                    model.addElement(new RequirementItem(null, "Type or paste manually"));
                    if (reqs.isEmpty()) {
                        requirementCombo.setModel(model);
                        requirementHint.setText("No saved requirements for “" + projectName + "”. Type below.");
                        requirementHint.setForeground(AppColors.WARNING);
                    } else {
                        for (RequirementDto r : reqs) {
                            model.addElement(new RequirementItem(r, r.getTitle()));
                        }
                        requirementCombo.setModel(model);
                        requirementHint.setText("Optional — pick one to fill the box, then edit as needed.");
                        requirementHint.setForeground(AppColors.TEXT_SECONDARY);
                        requirementCombo.setSelectedIndex(0);
                    }
                    suppressRequirementLoad = false;
                    onRequirementSelected();
                } catch (Exception ex) {
                    suppressRequirementLoad = false;
                    clearRequirementCombo("Could not load requirements for “" + projectName + "”.");
                    JOptionPane.showMessageDialog(AiGeneratorPanel.this,
                            "Could not load requirements.\n\n" + rootMessage(ex),
                            "Requirements load failed", JOptionPane.ERROR_MESSAGE);
                } finally {
                    setNotepadBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    private void onRequirementSelected() {
        RequirementItem item = (RequirementItem) requirementCombo.getSelectedItem();
        enableTyping(notepadSituation);
        if (item == null || item.requirement() == null) {
            return;
        }
        RequirementDto r = item.requirement();
        String description = r.getDescription() == null ? "" : r.getDescription();
        if (description.isBlank()) {
            description = r.getTitle() == null ? "" : r.getTitle();
        }
        notepadSituation.setText(description);
        notepadSituation.setCaretPosition(0);
        enableTyping(notepadSituation);
    }

    private void clearRequirementCombo(String hint) {
        suppressRequirementLoad = true;
        DefaultComboBoxModel<RequirementItem> model = new DefaultComboBoxModel<>();
        model.addElement(new RequirementItem(null, "Type or paste manually"));
        requirementCombo.setModel(model);
        suppressRequirementLoad = false;
        requirementHint.setText(hint);
        requirementHint.setForeground(AppColors.WARNING);
    }

    // ── Busy / UI chrome ────────────────────────────────────────────────────

    private void setNotepadBusy(boolean value, String progressText) {
        notepadBusy = value;
        generateButton.setEnabled(!notepadBusy);
        addMoreButton.setEnabled(!notepadBusy && !notepadCases.isEmpty());
        refreshButton.setEnabled(!notepadBusy && !guideBusy);
        projectCombo.setEnabled(!notepadBusy && projectCombo.getItemCount() > 0
                && projectCombo.getItemAt(0) != null
                && projectCombo.getItemAt(0).project() != null);
        requirementCombo.setEnabled(!notepadBusy);
        notepadProgress.setVisible(notepadBusy);
        notepadProgress.setIndeterminate(notepadBusy);
        notepadProgress.setString(progressText);
        if (notepadBusy) {
            statusLabel.setText(progressText);
            statusLabel.setForeground(AppColors.WARNING);
        }
        enableTyping(notepadSituation);
    }

    private void setGuideBusy(boolean value, String progressText) {
        guideBusy = value;
        guideGenerateButton.setEnabled(!guideBusy);
        refreshButton.setEnabled(!notepadBusy && !guideBusy);
        guideProgress.setVisible(guideBusy);
        guideProgress.setIndeterminate(guideBusy);
        guideProgress.setString(progressText);
        if (guideBusy) {
            statusLabel.setText(progressText);
            statusLabel.setForeground(AppColors.WARNING);
        }
        enableTyping(guideSituation);
    }

    private void enableTyping(JTextArea area) {
        if (!area.isEditable() && area == stepsArea) {
            return;
        }
        if (area == stepsArea) {
            area.setOpaque(true);
            area.setBackground(AppColors.CARD_BG);
            area.setForeground(AppColors.TEXT_PRIMARY);
            return;
        }
        area.setEditable(true);
        area.setEnabled(true);
        area.setFocusable(true);
        area.setRequestFocusEnabled(true);
        area.setOpaque(true);
        area.setBackground(AppColors.CARD_BG);
        area.setForeground(AppColors.TEXT_PRIMARY);
        area.setCaretColor(AppColors.TEXT_PRIMARY);
        area.getCaret().setVisible(true);
    }

    private JScrollPane lockedTextScroll(JTextArea area, int visibleRows) {
        int rows = Math.max(4, visibleRows);
        area.setRows(rows);
        if (area != stepsArea) {
            enableTyping(area);
            area.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    enableTyping(area);
                    area.requestFocusInWindow();
                }
            });
        } else {
            area.setBackground(AppColors.CARD_BG);
            area.setForeground(AppColors.TEXT_PRIMARY);
        }
        JScrollPane scroll = new JScrollPane(area);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        int line = Math.max(18, area.getFontMetrics(area.getFont()).getHeight());
        int height = (line * rows) + 24;
        Dimension locked = new Dimension(360, height);
        scroll.setPreferredSize(locked);
        scroll.setMinimumSize(new Dimension(200, height));
        scroll.getViewport().setBackground(AppColors.CARD_BG);
        return scroll;
    }

    private JScrollPane wrapTable(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        scroll.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                adjustTitleRowHeights(table);
            }
        });
        return scroll;
    }

    private void adjustTitleRowHeights(JTable table) {
        int titleCol = 2;
        if (table.getColumnCount() <= titleCol) {
            return;
        }
        int colWidth = Math.max(120, table.getColumnModel().getColumn(titleCol).getWidth());
        for (int row = 0; row < table.getRowCount(); row++) {
            Object value = table.getValueAt(row, titleCol);
            JTextArea probe = new JTextArea(value == null ? "" : String.valueOf(value));
            probe.setLineWrap(true);
            probe.setWrapStyleWord(true);
            probe.setFont(table.getFont());
            probe.setSize(colWidth - 12, Short.MAX_VALUE);
            int preferred = Math.max(48, probe.getPreferredSize().height + 12);
            table.setRowHeight(row, Math.min(preferred, 160));
        }
    }

    private DefaultTableModel caseTableModel() {
        return new DefaultTableModel(new String[]{"ID", "Type", "Title", "Priority", "Review"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable caseTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(52);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        table.getColumnModel().getColumn(0).setPreferredWidth(70);
        table.getColumnModel().getColumn(0).setMaxWidth(90);
        table.getColumnModel().getColumn(1).setPreferredWidth(100);
        table.getColumnModel().getColumn(1).setMaxWidth(120);
        table.getColumnModel().getColumn(2).setPreferredWidth(380);
        table.getColumnModel().getColumn(2).setMinWidth(160);
        table.getColumnModel().getColumn(3).setPreferredWidth(80);
        table.getColumnModel().getColumn(3).setMaxWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(110);
        table.getColumnModel().getColumn(4).setMaxWidth(130);
        table.getColumnModel().getColumn(2).setCellRenderer(new WrappingTitleRenderer());
        return table;
    }

    private JProgressBar progressBar() {
        JProgressBar bar = new JProgressBar();
        bar.setStringPainted(true);
        bar.setString("Idle");
        bar.setVisible(false);
        return bar;
    }

    private JButton accentButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(AppColors.ACCENT);
        button.setForeground(java.awt.Color.WHITE);
        button.setFocusPainted(false);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 14f));
        return button;
    }

    private String textOf(JTextArea area) {
        return area.getText() == null ? "" : area.getText().trim();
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

    private static String nullSafe(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private JPanel cardPanel() {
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

    private JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(AppColors.TEXT_SECONDARY);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        return label;
    }

    private JTextArea multiLine(int rows) {
        JTextArea area = new JTextArea(Math.max(4, rows), 32);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(area.getFont().deriveFont(13f));
        return area;
    }

    private static final class WrappingTitleRenderer extends JTextArea implements TableCellRenderer {
        WrappingTitleRenderer() {
            setLineWrap(true);
            setWrapStyleWord(true);
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column
        ) {
            setText(value == null ? "" : String.valueOf(value));
            setFont(table.getFont());
            setToolTipText(getText());
            if (isSelected) {
                setBackground(table.getSelectionBackground());
                setForeground(table.getSelectionForeground());
            } else {
                setBackground(AppColors.CARD_BG);
                setForeground(AppColors.TEXT_PRIMARY);
            }
            int width = Math.max(80, table.getColumnModel().getColumn(column).getWidth() - 12);
            setSize(width, Short.MAX_VALUE);
            return this;
        }
    }

    private record ProjectItem(ProjectDto project, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record RequirementItem(RequirementDto requirement, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
