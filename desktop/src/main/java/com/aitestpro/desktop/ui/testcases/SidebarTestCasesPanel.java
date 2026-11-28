package com.aitestpro.desktop.ui.testcases;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.GenerateBatchResult;
import com.aitestpro.desktop.api.GeneratedTestCaseDto;
import com.aitestpro.desktop.ui.components.UiKit;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sidebar Test Case Ideas: situation → Positive / Negative / Boundary batches → Need More?
 */
public class SidebarTestCasesPanel extends JPanel {

    private static final String POSITIVE = "POSITIVE";
    private static final String NEGATIVE = "NEGATIVE";
    private static final String BOUNDARY = "BOUNDARY";

    private final BackendApiClient apiClient;
    private final JTextArea situationArea = multi(6);
    private final JButton positiveButton = typeChip("Positive", AppColors.SUCCESS);
    private final JButton negativeButton = typeChip("Negative", AppColors.DANGER);
    private final JButton boundaryButton = typeChip("Boundary", AppColors.WARNING);
    private final JButton needMoreButton = UiKit.primaryButton("Need More?");
    private final JProgressBar progress = new JProgressBar();
    private final JLabel statusLabel = new JLabel("Describe a situation, then choose Positive, Negative, or Boundary.");
    private final JLabel batchLabel = new JLabel("No batch yet");
    private final JLabel batchBadge = UiKit.badge("Ready", AppColors.TEAL);
    private final DefaultTableModel model;
    private final JTable table;
    private final JTextArea detailArea = multi(14);

    /** Cached drafts keyed by TYPE|situation. */
    private final Map<String, List<GeneratedTestCaseDto>> batches = new HashMap<>();
    private String activeType = POSITIVE;
    private String activeSituationKey = "";

    public SidebarTestCasesPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        model = new DefaultTableModel(new String[]{"#", "Idea title"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        UiKit.styleTableDefaults(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(56);
        table.getColumnModel().getColumn(0).setPreferredWidth(48);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedDetail();
            }
        });

        needMoreButton.setEnabled(false);
        progress.setStringPainted(true);
        progress.setString("Idle");
        progress.setVisible(false);
        progress.setForeground(AppColors.TEAL);
        progress.setBackground(AppColors.TEAL_SOFT);
        detailArea.setEditable(false);
        detailArea.setBackground(AppColors.CONTENT_BG);
        detailArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        detailArea.setText("Select a draft idea to preview its steps and expected result.");
        situationArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));
        situationArea.putClientProperty("JTextArea.placeholderText",
                "Example: searching for a toy car on a shopping website…");

        positiveButton.addActionListener(e -> showOrGenerate(POSITIVE));
        negativeButton.addActionListener(e -> showOrGenerate(NEGATIVE));
        boundaryButton.addActionListener(e -> showOrGenerate(BOUNDARY));
        needMoreButton.addActionListener(e -> generate(activeType, true));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        highlightTypeButtons();
    }

    public void onActivated() {
        List<GeneratedTestCaseDto> visible = visibleDrafts();
        statusLabel.setText(visible.isEmpty()
                ? "Describe a situation, then choose Positive, Negative, or Boundary."
                : activeType + ": " + visible.size() + " draft(s). Need More? adds more of this type.");
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
    }

    private JPanel buildHeader() {
        JPanel header = UiKit.pageHeader(
                "Test Case Ideas",
                "Write a situation once — generate Positive, Negative, and Boundary batches separately");

        JPanel tips = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tips.setOpaque(false);
        tips.add(UiKit.badge("Positive · happy path", AppColors.SUCCESS));
        tips.add(UiKit.badge("Negative · errors", AppColors.DANGER));
        tips.add(UiKit.badge("Boundary · edges", AppColors.WARNING));
        header.add(tips, BorderLayout.SOUTH);
        return header;
    }

    private JPanel buildBody() {
        JPanel left = composerCard();
        JPanel right = resultsCard();

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.36);
        split.setBorder(null);
        split.setDividerSize(12);
        split.setOpaque(false);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        body.add(split, BorderLayout.CENTER);
        return body;
    }

    private JPanel composerCard() {
        JPanel left = new JPanel(new BorderLayout(0, 12));
        left.setOpaque(true);
        left.setBackground(AppColors.CARD_BG);
        left.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)
        ));
        left.setPreferredSize(new Dimension(380, 0));

        JLabel section = new JLabel("1 · Describe the situation");
        section.setFont(section.getFont().deriveFont(Font.BOLD, 15f));
        section.setForeground(AppColors.TEXT_PRIMARY);

        JLabel prompt = new JLabel("<html>What should the tester try? Keep it plain English.</html>");
        prompt.setForeground(AppColors.TEXT_SECONDARY);

        JPanel typeHead = new JPanel(new BorderLayout());
        typeHead.setOpaque(false);
        JLabel typeLabel = new JLabel("2 · Pick a draft style");
        typeLabel.setFont(typeLabel.getFont().deriveFont(Font.BOLD, 15f));
        typeLabel.setForeground(AppColors.TEXT_PRIMARY);
        typeHead.add(typeLabel, BorderLayout.NORTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        actions.setOpaque(false);
        actions.add(positiveButton);
        actions.add(negativeButton);
        actions.add(boundaryButton);

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        section.setAlignmentX(LEFT_ALIGNMENT);
        prompt.setAlignmentX(LEFT_ALIGNMENT);
        situationArea.setAlignmentX(LEFT_ALIGNMENT);
        typeHead.setAlignmentX(LEFT_ALIGNMENT);
        actions.setAlignmentX(LEFT_ALIGNMENT);
        north.add(section);
        north.add(Box.createVerticalStrut(6));
        north.add(prompt);
        north.add(Box.createVerticalStrut(10));
        JScrollPane sitScroll = new JScrollPane(situationArea);
        sitScroll.setAlignmentX(LEFT_ALIGNMENT);
        sitScroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        sitScroll.setPreferredSize(new Dimension(100, 180));
        north.add(sitScroll);
        north.add(Box.createVerticalStrut(16));
        north.add(typeHead);
        north.add(Box.createVerticalStrut(4));
        north.add(actions);

        left.add(north, BorderLayout.NORTH);
        left.add(Box.createVerticalGlue(), BorderLayout.CENTER);
        left.add(progress, BorderLayout.SOUTH);
        return left;
    }

    private JPanel resultsCard() {
        JPanel right = new JPanel(new BorderLayout(0, 10));
        right.setOpaque(true);
        right.setBackground(AppColors.CARD_BG);
        right.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)
        ));

        JPanel head = new JPanel(new BorderLayout(8, 0));
        head.setOpaque(false);
        batchLabel.setFont(batchLabel.getFont().deriveFont(Font.BOLD, 16f));
        batchLabel.setForeground(AppColors.TEXT_PRIMARY);
        JPanel headLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        headLeft.setOpaque(false);
        headLeft.add(batchLabel);
        headLeft.add(batchBadge);
        head.add(headLeft, BorderLayout.WEST);
        head.add(needMoreButton, BorderLayout.EAST);

        JLabel listHint = new JLabel("Draft list");
        listHint.setFont(listHint.getFont().deriveFont(Font.BOLD, 12f));
        listHint.setForeground(AppColors.TEXT_SECONDARY);

        JLabel detailHint = new JLabel("Preview");
        detailHint.setFont(detailHint.getFont().deriveFont(Font.BOLD, 12f));
        detailHint.setForeground(AppColors.TEXT_SECONDARY);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));

        JPanel detailWrap = new JPanel(new BorderLayout(0, 6));
        detailWrap.setOpaque(false);
        detailWrap.add(detailHint, BorderLayout.NORTH);
        JScrollPane detailScroll = new JScrollPane(detailArea);
        detailScroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        detailWrap.add(detailScroll, BorderLayout.CENTER);

        JPanel listWrap = new JPanel(new BorderLayout(0, 6));
        listWrap.setOpaque(false);
        listWrap.add(listHint, BorderLayout.NORTH);
        listWrap.add(tableScroll, BorderLayout.CENTER);

        JSplitPane detailSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, listWrap, detailWrap);
        detailSplit.setResizeWeight(0.48);
        detailSplit.setBorder(null);
        detailSplit.setDividerSize(10);
        detailSplit.setOpaque(false);

        right.add(head, BorderLayout.NORTH);
        right.add(detailSplit, BorderLayout.CENTER);
        return right;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(true);
        footer.setBackground(AppColors.CONTENT_BG);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        footer.add(statusLabel, BorderLayout.WEST);
        return footer;
    }

    private void showOrGenerate(String type) {
        String situation = situationArea.getText().trim();
        if (situation.isBlank()) {
            JOptionPane.showMessageDialog(this,
                    "Enter what you want to test first.\nExample: searching for a toy car on a shopping website.",
                    typeLabel(type),
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        activeType = type;
        highlightTypeButtons();
        String key = batchKey(type, situation);
        List<GeneratedTestCaseDto> existing = batches.get(key);
        if (existing != null && !existing.isEmpty()) {
            activeSituationKey = situation;
            showBatch(existing);
            statusLabel.setText(type + ": showing " + existing.size()
                    + " saved draft(s) for this situation. Need More? extends this batch.");
            statusLabel.setForeground(AppColors.TEXT_SECONDARY);
            return;
        }
        generate(type, false);
    }

    private void generate(String type, boolean needMore) {
        String situation = needMore && !activeSituationKey.isBlank()
                ? activeSituationKey
                : situationArea.getText().trim();
        if (situation.isBlank()) {
            JOptionPane.showMessageDialog(this,
                    "Enter what you want to test first.",
                    needMore ? "Need More?" : typeLabel(type),
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (needMore) {
            situationArea.setText(situation);
        }
        activeType = type;
        highlightTypeButtons();

        String key = batchKey(type, situation);
        List<GeneratedTestCaseDto> current = batches.computeIfAbsent(key, k -> new ArrayList<>());
        if (needMore && current.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Generate a " + type + " batch first, then use Need More?",
                    "Need More?", JOptionPane.WARNING_MESSAGE);
            return;
        }

        List<String> existingTitles = needMore
                ? current.stream().map(GeneratedTestCaseDto::getTitle).toList()
                : List.of();

        setBusy(true, needMore
                ? "Adding up to 10 more " + type.toLowerCase() + " drafts…"
                : "Generating 10 " + type.toLowerCase() + " drafts…");

        SwingWorker<GenerateBatchResult, Void> worker = new SwingWorker<>() {
            @Override
            protected GenerateBatchResult doInBackground() throws Exception {
                return apiClient.generateBatch(situation, existingTitles, 10, type);
            }

            @Override
            protected void done() {
                try {
                    GenerateBatchResult result = get();
                    List<GeneratedTestCaseDto> fresh = result.getCases() == null
                            ? List.of() : result.getCases();
                    if (!needMore) {
                        current.clear();
                    }
                    current.addAll(fresh);
                    activeSituationKey = situation;
                    showBatch(current);
                    applyStatus(type, fresh, current.size(), result.getMessage(), needMore);
                } catch (Exception ex) {
                    statusLabel.setText("Generation failed — description and drafts were kept.");
                    statusLabel.setForeground(AppColors.DANGER);
                    JOptionPane.showMessageDialog(SidebarTestCasesPanel.this,
                            "Could not generate " + type.toLowerCase() + " drafts.\n\n" + root(ex),
                            typeLabel(type),
                            JOptionPane.ERROR_MESSAGE);
                } finally {
                    setBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    private void applyStatus(
            String type,
            List<GeneratedTestCaseDto> fresh,
            int total,
            String message,
            boolean needMore
    ) {
        if (fresh.isEmpty()) {
            statusLabel.setText(needMore
                    ? "No more distinct " + type.toLowerCase() + " ideas for this situation."
                    : "Not enough detail for " + type.toLowerCase() + " drafts.");
            statusLabel.setForeground(AppColors.WARNING);
            JOptionPane.showMessageDialog(this,
                    message == null
                            ? "Add more detail to the description and try again."
                            : message,
                    needMore ? "Need More?" : type,
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (message != null && !message.isBlank()) {
            statusLabel.setText(type + ": " + fresh.size() + " shown · total " + total
                    + " — more detail would help reach 10.");
            statusLabel.setForeground(AppColors.WARNING);
            JOptionPane.showMessageDialog(this, message, "More detail would help",
                    JOptionPane.INFORMATION_MESSAGE);
        } else {
            statusLabel.setText(type + ": " + (needMore ? "added " : "generated ")
                    + fresh.size() + " · total " + total);
            statusLabel.setForeground(AppColors.SUCCESS);
        }
    }

    private void showBatch(List<GeneratedTestCaseDto> drafts) {
        model.setRowCount(0);
        int i = 1;
        for (GeneratedTestCaseDto draft : drafts) {
            model.addRow(new Object[]{i++, draft.getTitle()});
        }
        Color accent = colorForType(activeType);
        batchLabel.setText(typeLabel(activeType) + " drafts (" + drafts.size() + ")");
        batchLabel.setForeground(accent);
        batchBadge.setText("  " + typeLabel(activeType) + "  ");
        batchBadge.setBackground(AppColors.softTint(accent));
        batchBadge.setForeground(accent);
        needMoreButton.setEnabled(!drafts.isEmpty());
        needMoreButton.setBackground(accent);
        if (!drafts.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
            showSelectedDetail();
        } else {
            detailArea.setText("No drafts in this batch yet.");
        }
    }

    private List<GeneratedTestCaseDto> visibleDrafts() {
        if (activeSituationKey.isBlank()) {
            return List.of();
        }
        return batches.getOrDefault(batchKey(activeType, activeSituationKey), List.of());
    }

    private void showSelectedDetail() {
        List<GeneratedTestCaseDto> drafts = visibleDrafts();
        int row = table.getSelectedRow();
        if (row < 0 || row >= drafts.size()) {
            return;
        }
        GeneratedTestCaseDto draft = drafts.get(row);
        detailArea.setText(
                "TITLE\n" + nullToEmpty(draft.getTitle()) + "\n\n"
                        + "TEST STEPS\n" + nullToEmpty(draft.getSteps()) + "\n\n"
                        + "EXPECTED RESULT\n" + nullToEmpty(draft.getExpectedResult())
        );
        detailArea.setCaretPosition(0);
    }

    private void highlightTypeButtons() {
        styleTypeButton(positiveButton, POSITIVE.equals(activeType), AppColors.SUCCESS);
        styleTypeButton(negativeButton, NEGATIVE.equals(activeType), AppColors.DANGER);
        styleTypeButton(boundaryButton, BOUNDARY.equals(activeType), AppColors.WARNING);
    }

    private void styleTypeButton(JButton button, boolean selected, Color accent) {
        if (selected) {
            button.setBackground(accent);
            button.setForeground(Color.WHITE);
            button.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        } else {
            button.setBackground(AppColors.softTint(accent));
            button.setForeground(accent);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(accent),
                    BorderFactory.createEmptyBorder(8, 15, 8, 15)
            ));
        }
        button.setOpaque(true);
    }

    private void setBusy(boolean busy, String message) {
        positiveButton.setEnabled(!busy);
        negativeButton.setEnabled(!busy);
        boundaryButton.setEnabled(!busy);
        needMoreButton.setEnabled(!busy && !visibleDrafts().isEmpty());
        situationArea.setEditable(!busy);
        progress.setVisible(busy);
        progress.setIndeterminate(busy);
        progress.setString(message);
        if (busy) {
            statusLabel.setText(message);
            statusLabel.setForeground(AppColors.WARNING);
            batchBadge.setText("  Generating…  ");
            batchBadge.setBackground(AppColors.WARNING_SOFT);
            batchBadge.setForeground(AppColors.WARNING);
        }
    }

    private static Color colorForType(String type) {
        return switch (type) {
            case NEGATIVE -> AppColors.DANGER;
            case BOUNDARY -> AppColors.WARNING;
            default -> AppColors.SUCCESS;
        };
    }

    private static String batchKey(String type, String situation) {
        return type + "|" + situation.trim().toLowerCase();
    }

    private static String typeLabel(String type) {
        return switch (type) {
            case NEGATIVE -> "Negative";
            case BOUNDARY -> "Boundary";
            default -> "Positive";
        };
    }

    private static JTextArea multi(int rows) {
        JTextArea area = new JTextArea(rows, 40);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(area.getFont().deriveFont(13.5f));
        return area;
    }

    private static JButton typeChip(String text, Color accent) {
        JButton b = UiKit.softButton(text, accent);
        b.setFont(b.getFont().deriveFont(Font.BOLD, 13f));
        return b;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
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
}
