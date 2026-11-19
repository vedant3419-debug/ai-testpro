package com.aitestpro.desktop.ui.aigenerator;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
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
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Test Case Generator screen — interactive demo UI.
 * Live AI API wiring comes later after you approve this layout.
 */
public class AiGeneratorPanel extends JPanel {

    private static final Map<String, String> DEMO_REQUIREMENTS = new LinkedHashMap<>();

    static {
        DEMO_REQUIREMENTS.put(
                "REQ-001 · User login with valid credentials",
                "The system shall allow registered users to authenticate with username and password.\n"
                        + "Invalid credentials must be rejected. After 5 failed attempts, lock the account."
        );
        DEMO_REQUIREMENTS.put(
                "REQ-002 · Transfer funds between accounts",
                "Users can transfer money between their own accounts.\n"
                        + "Amount must be positive and not exceed available balance."
        );
        DEMO_REQUIREMENTS.put(
                "REQ-003 · Employee leave balance",
                "Employees can view remaining leave balance for the current year."
        );
    }

    private final JComboBox<String> projectCombo;
    private final JComboBox<String> requirementCombo;
    private final JTextArea requirementPreview;
    private final JTextArea analysisArea;
    private final JCheckBox positiveBox;
    private final JCheckBox negativeBox;
    private final JCheckBox boundaryBox;
    private final JCheckBox edgeBox;
    private final JCheckBox securityBox;
    private final JProgressBar progressBar;
    private final JButton analyzeButton;
    private final JButton generateButton;
    private final DefaultTableModel resultsModel;
    private final JLabel statusLabel;

    public AiGeneratorPanel() {
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        statusLabel = new JLabel("Ready");
        add(buildHeader(), BorderLayout.NORTH);

        projectCombo = new JComboBox<>(new String[]{"Demo Banking App", "HR Portal", "Inventory API"});
        requirementCombo = new JComboBox<>(DEMO_REQUIREMENTS.keySet().toArray(new String[0]));
        requirementPreview = multiLine(8);
        analysisArea = multiLine(7);
        analysisArea.setText("Click “Analyze Requirement” to see a DEMO AI analysis.");

        positiveBox = new JCheckBox("Positive", true);
        negativeBox = new JCheckBox("Negative", true);
        boundaryBox = new JCheckBox("Boundary", true);
        edgeBox = new JCheckBox("Edge case", true);
        securityBox = new JCheckBox("Security", false);

        progressBar = new JProgressBar();
        progressBar.setIndeterminate(false);
        progressBar.setStringPainted(true);
        progressBar.setString("Idle");
        progressBar.setVisible(false);

        analyzeButton = new JButton("Analyze Requirement");
        generateButton = new JButton("Generate Test Cases");
        generateButton.setBackground(AppColors.ACCENT);
        generateButton.setForeground(Color.WHITE);
        generateButton.setFocusPainted(false);

        resultsModel = new DefaultTableModel(
                new String[]{"ID", "Type", "Title", "Priority", "Review"},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JSplitPane split = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                buildLeftCard(),
                buildRightCard()
        );
        split.setResizeWeight(0.44);
        split.setBorder(null);
        split.setDividerSize(10);
        add(split, BorderLayout.CENTER);

        requirementCombo.addActionListener(e -> showSelectedRequirement());
        analyzeButton.addActionListener(e -> runDemoAnalysis());
        generateButton.addActionListener(e -> runDemoGeneration());
        showSelectedRequirement();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("AI Test Generator");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Analyze requirements and generate test cases  ·  DEMO MODE (no live AI API yet)");
        subtitle.setFont(subtitle.getFont().deriveFont(14f));
        subtitle.setForeground(AppColors.TEXT_SECONDARY);
        subtitle.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 13f));
        header.add(statusLabel, BorderLayout.EAST);
        return header;
    }

    private JPanel buildLeftCard() {
        JPanel card = cardPanel();
        card.setPreferredSize(new Dimension(420, 0));

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 8, 0);

        int row = 0;
        gbc.gridy = row++;
        fields.add(sectionLabel("Project"), gbc);
        gbc.gridy = row++;
        fields.add(projectCombo, gbc);
        gbc.gridy = row++;
        fields.add(sectionLabel("Requirement"), gbc);
        gbc.gridy = row++;
        fields.add(requirementCombo, gbc);
        gbc.gridy = row++;
        fields.add(sectionLabel("Requirement text"), gbc);
        gbc.gridy = row++;
        gbc.weighty = 0.45;
        gbc.fill = GridBagConstraints.BOTH;
        fields.add(new JScrollPane(requirementPreview), gbc);
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JPanel types = new JPanel(new GridLayout(3, 2, 6, 4));
        types.setOpaque(false);
        types.add(positiveBox);
        types.add(negativeBox);
        types.add(boundaryBox);
        types.add(edgeBox);
        types.add(securityBox);

        gbc.gridy = row++;
        fields.add(sectionLabel("Generate types"), gbc);
        gbc.gridy = row++;
        fields.add(types, gbc);
        gbc.gridy = row++;
        fields.add(sectionLabel("AI analysis (demo)"), gbc);
        gbc.gridy = row++;
        gbc.weighty = 0.35;
        gbc.fill = GridBagConstraints.BOTH;
        fields.add(new JScrollPane(analysisArea), gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(analyzeButton);
        buttons.add(generateButton);

        card.add(sectionTitle("Input"), BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(progressBar, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.SOUTH);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildRightCard() {
        JPanel card = cardPanel();

        JTable table = new JTable(resultsModel);
        table.setRowHeight(34);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setFillsViewportHeight(true);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton approveButton = new JButton("Approve selected (demo)");
        JButton clearButton = new JButton("Clear results");
        approveButton.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Select a generated test case first.", "Approve", JOptionPane.WARNING_MESSAGE);
                return;
            }
            resultsModel.setValueAt("APPROVED", row, 4);
            statusLabel.setText("Demo approved: " + resultsModel.getValueAt(row, 0));
            statusLabel.setForeground(AppColors.SUCCESS);
        });
        clearButton.addActionListener(e -> {
            resultsModel.setRowCount(0);
            statusLabel.setText("Results cleared");
            statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        });
        actions.add(clearButton);
        actions.add(approveButton);

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(sectionTitle("Generated test cases  ·  DEMO OUTPUT"), BorderLayout.WEST);
        north.add(actions, BorderLayout.EAST);

        card.add(north, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);

        JLabel tip = new JLabel("Tip: Generate first, then approve rows. Real AI + save-to-DB comes after UI approval.");
        tip.setForeground(AppColors.TEXT_SECONDARY);
        tip.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        card.add(tip, BorderLayout.SOUTH);
        return card;
    }

    private void showSelectedRequirement() {
        String key = String.valueOf(requirementCombo.getSelectedItem());
        requirementPreview.setText(DEMO_REQUIREMENTS.getOrDefault(key, ""));
        requirementPreview.setCaretPosition(0);
    }

    private void runDemoAnalysis() {
        setBusy(true, "Analyzing requirement (demo)...");
        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                Thread.sleep(900);
                return """
                        DEMO AI ANALYSIS (not a live model)

                        Ambiguities:
                        • “valid credentials” is not fully defined (password policy?).
                        • Lockout duration after 5 failures is missing.

                        Missing acceptance criteria:
                        • Expected error message for invalid login
                        • Whether CAPTCHA is required after failures

                        Possible scenarios:
                        • Successful login
                        • Wrong password
                        • Locked account retry
                        • SQL injection / brute-force attempt

                        Note: AI must not invent business rules when data is incomplete.
                        """;
            }

            @Override
            protected void done() {
                try {
                    analysisArea.setText(get());
                    analysisArea.setCaretPosition(0);
                    statusLabel.setText("Demo analysis complete");
                    statusLabel.setForeground(AppColors.SUCCESS);
                } catch (Exception ex) {
                    statusLabel.setText("Analysis failed");
                    statusLabel.setForeground(AppColors.DANGER);
                } finally {
                    setBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    private void runDemoGeneration() {
        List<String> types = selectedTypes();
        if (types.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select at least one test type.", "Generate", JOptionPane.WARNING_MESSAGE);
            return;
        }

        setBusy(true, "Generating test cases (demo)...");
        SwingWorker<List<Object[]>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Object[]> doInBackground() throws Exception {
                Thread.sleep(1200);
                List<Object[]> rows = new ArrayList<>();
                int n = 1;
                for (String type : types) {
                    rows.add(new Object[]{
                            "TC-AI-" + String.format("%03d", n++),
                            type,
                            demoTitle(type),
                            priorityFor(type),
                            "PENDING_REVIEW"
                    });
                }
                return rows;
            }

            @Override
            protected void done() {
                try {
                    resultsModel.setRowCount(0);
                    for (Object[] row : get()) {
                        resultsModel.addRow(row);
                    }
                    statusLabel.setText("Generated " + resultsModel.getRowCount() + " demo test cases");
                    statusLabel.setForeground(AppColors.SUCCESS);
                } catch (Exception ex) {
                    statusLabel.setText("Generation failed");
                    statusLabel.setForeground(AppColors.DANGER);
                } finally {
                    setBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    private List<String> selectedTypes() {
        List<String> types = new ArrayList<>();
        if (positiveBox.isSelected()) {
            types.add("POSITIVE");
        }
        if (negativeBox.isSelected()) {
            types.add("NEGATIVE");
        }
        if (boundaryBox.isSelected()) {
            types.add("BOUNDARY");
        }
        if (edgeBox.isSelected()) {
            types.add("EDGE");
        }
        if (securityBox.isSelected()) {
            types.add("SECURITY");
        }
        return types;
    }

    private String demoTitle(String type) {
        return switch (type) {
            case "POSITIVE" -> "Login succeeds with valid username and password";
            case "NEGATIVE" -> "Login fails with incorrect password";
            case "BOUNDARY" -> "Account locks exactly on 5th failed attempt";
            case "EDGE" -> "Login with username containing leading/trailing spaces";
            case "SECURITY" -> "Reject SQL injection payload in username field";
            default -> "Generated demo case";
        };
    }

    private String priorityFor(String type) {
        return switch (type) {
            case "SECURITY", "BOUNDARY" -> "HIGH";
            case "NEGATIVE" -> "MEDIUM";
            default -> "MEDIUM";
        };
    }

    private void setBusy(boolean busy, String progressText) {
        analyzeButton.setEnabled(!busy);
        generateButton.setEnabled(!busy);
        progressBar.setVisible(busy);
        progressBar.setIndeterminate(busy);
        progressBar.setString(progressText);
        statusLabel.setText(progressText);
        statusLabel.setForeground(busy ? AppColors.WARNING : AppColors.TEXT_SECONDARY);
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
        JTextArea area = new JTextArea(rows, 20);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }
}
