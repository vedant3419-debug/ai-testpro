package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.api.SmokeTestResultDto;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.aitestpro.desktop.ui.theme.ThemeManager;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import javax.swing.event.TableModelEvent;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.io.File;
import java.net.URI;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Professional modeless smoke-test results window:
 * summary cards + sortable/filterable JTable + PDF export.
 * Manual visual/interaction checks (SMK-Q01/Q05/Q06) can be marked Passed/Failed/Skipped.
 */
public final class SmokeTestResultWindow extends JFrame {

    private static final Set<String> MANUAL_TEST_IDS = Set.of("SMK-Q01", "SMK-Q05", "SMK-Q06");
    private static final String[] MANUAL_STATUSES = {"PASSED", "FAILED", "SKIPPED"};

    private final SmokeTestResultDto result;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JComboBox<String> statusFilter;
    private final String finishedAt;

    private JLabel overallBadge;
    private JLabel totalValue;
    private JLabel passedValue;
    private JLabel failedValue;
    private JLabel skippedValue;
    private JLabel blockedValue;
    private JTextField urlField;
    private JLabel finalUrlLabel;
    private JScrollPane tableScroll;

    private SmokeTestResultWindow(Window owner, SmokeTestResultDto result) {
        super("Smoke Test Results");
        this.result = result;
        this.finishedAt = result.getExecutedAt() == null || result.getExecutedAt().isBlank()
                ? LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                : result.getExecutedAt();

        if (owner instanceof Frame frame) {
            setIconImages(frame.getIconImages());
        }
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setResizable(true);
        setAlwaysOnTop(true);

        tableModel = new DefaultTableModel(
                new String[]{"Test ID", "Test Scenario", "Expected Result", "Actual Result", "Status", "Duration"},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                if (column != 4) {
                    return false;
                }
                Object id = getValueAt(row, 0);
                return id != null && MANUAL_TEST_IDS.contains(String.valueOf(id));
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return String.class;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(64);
        table.setFont(table.getFont().deriveFont(12f));
        applyTableThemeColors();
        JTableHeader header = table.getTableHeader();
        header.setFont(table.getFont().deriveFont(Font.BOLD, 12f));
        header.setReorderingAllowed(false);
        header.setBackground(AppColors.CARD_BG);
        header.setForeground(AppColors.TEXT_PRIMARY);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getColumnModel().getColumn(0).setMinWidth(72);
        table.getColumnModel().getColumn(0).setPreferredWidth(80);
        table.getColumnModel().getColumn(1).setMinWidth(140);
        table.getColumnModel().getColumn(1).setPreferredWidth(300);
        table.getColumnModel().getColumn(2).setMinWidth(120);
        table.getColumnModel().getColumn(2).setPreferredWidth(240);
        table.getColumnModel().getColumn(3).setMinWidth(120);
        table.getColumnModel().getColumn(3).setPreferredWidth(260);
        table.getColumnModel().getColumn(4).setMinWidth(96);
        table.getColumnModel().getColumn(4).setPreferredWidth(110);
        table.getColumnModel().getColumn(5).setMinWidth(80);
        table.getColumnModel().getColumn(5).setPreferredWidth(90);

        ThemeAwareCellRenderer plainRenderer = new ThemeAwareCellRenderer(false);
        WrappingCellRenderer wrapRenderer = new WrappingCellRenderer();
        table.getColumnModel().getColumn(0).setCellRenderer(plainRenderer);
        table.getColumnModel().getColumn(1).setCellRenderer(wrapRenderer);
        table.getColumnModel().getColumn(2).setCellRenderer(wrapRenderer);
        table.getColumnModel().getColumn(3).setCellRenderer(wrapRenderer);
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(plainRenderer);

        JComboBox<String> statusEditor = new JComboBox<>(MANUAL_STATUSES);
        statusEditor.setBackground(AppColors.CARD_BG);
        statusEditor.setForeground(AppColors.TEXT_PRIMARY);
        table.getColumnModel().getColumn(4).setCellEditor(new DefaultCellEditor(statusEditor));

        sorter = new TableRowSorter<>(tableModel);
        sorter.setComparator(5, Comparator.comparingLong(o -> parseDuration(String.valueOf(o))));
        table.setRowSorter(sorter);

        statusFilter = new JComboBox<>(new String[]{
                "All statuses", "PASSED", "FAILED", "SKIPPED", "BLOCKED"
        });
        statusFilter.addActionListener(e -> applyFilter());

        tableModel.addTableModelListener(e -> {
            if (e.getType() == TableModelEvent.UPDATE && e.getColumn() == 4) {
                int row = e.getFirstRow();
                if (row >= 0 && row < tableModel.getRowCount()) {
                    syncManualStatus(row);
                    refreshSummaryFromTable();
                }
            }
        });

        populateRows();

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(AppColors.CONTENT_BG);
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        setContentPane(root);

        root.add(buildNorth(), BorderLayout.NORTH);
        root.add(buildCenter(), BorderLayout.CENTER);
        root.add(buildActionBar(), BorderLayout.SOUTH);

        bindEscapeToClose();
        packToScreen();
        setLocationRelativeTo(owner != null ? owner : null);
    }

    public static void show(Component owner, SmokeTestResultDto result) {
        Window window = owner == null ? null : SwingUtilities.getWindowAncestor(owner);
        Runnable open = () -> {
            SmokeTestResultWindow frame = new SmokeTestResultWindow(window, result);
            frame.setVisible(true);
            frame.toFront();
            frame.requestFocus();
        };
        if (SwingUtilities.isEventDispatchThread()) {
            open.run();
        } else {
            SwingUtilities.invokeLater(open);
        }
    }

    private void populateRows() {
        tableModel.setRowCount(0);
        List<SmokeTestResultDto.Case> cases = result.getCases();
        if (cases == null || cases.isEmpty()) {
            int i = 1;
            for (SmokeTestResultDto.Step step : result.getSteps()) {
                tableModel.addRow(new Object[]{
                        step.getAction() == null ? "STEP-" + i : step.getAction(),
                        step.getDescription(),
                        "—",
                        step.getDetail(),
                        normalizeStatus(step.getStatus()),
                        step.getDurationMs() + " ms"
                });
                i++;
            }
            return;
        }
        List<SmokeTestResultDto.Case> ordered = new ArrayList<>(cases);
        ordered.sort(Comparator.comparingInt(SmokeTestResultDto.Case::getSortOrder));
        for (SmokeTestResultDto.Case c : ordered) {
            tableModel.addRow(new Object[]{
                    c.getTestId(),
                    c.getScenario(),
                    c.getExpectedResult(),
                    c.getActualResult(),
                    normalizeStatus(c.getStatus()),
                    c.getDurationMs() + " ms"
            });
        }
    }

    private JPanel buildNorth() {
        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel("Smoke Test Results");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setForeground(AppColors.TEXT_PRIMARY);
        top.add(title, BorderLayout.WEST);

        JButton closeX = new JButton("✕");
        closeX.setToolTipText("Close (Esc)");
        closeX.addActionListener(e -> dispose());
        JPanel closeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        closeWrap.setOpaque(false);
        closeWrap.add(closeX);
        top.add(closeWrap, BorderLayout.EAST);
        top.setAlignmentX(LEFT_ALIGNMENT);
        north.add(top);
        north.add(Box.createVerticalStrut(8));

        String status = normalizeStatus(result.getStatus());
        overallBadge = new JLabel("  Overall: " + status + "  ");
        overallBadge.setOpaque(true);
        overallBadge.setFont(overallBadge.getFont().deriveFont(Font.BOLD, 14f));
        overallBadge.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        applyOverallBadge(overallBadge, status);
        overallBadge.setAlignmentX(LEFT_ALIGNMENT);
        north.add(overallBadge);
        north.add(Box.createVerticalStrut(8));

        JPanel meta = new JPanel(new BorderLayout(8, 0));
        meta.setOpaque(false);
        meta.setAlignmentX(LEFT_ALIGNMENT);
        JLabel metaLabel = new JLabel(
                "Project: " + nullSafe(result.getProjectName())
                        + "   ·   Run #" + (result.getRunId() == null ? "—" : result.getRunId())
                        + "   ·   " + finishedAt
        );
        metaLabel.setForeground(AppColors.TEXT_SECONDARY);
        meta.add(metaLabel, BorderLayout.CENTER);
        north.add(meta);
        north.add(Box.createVerticalStrut(8));

        north.add(buildUrlRow());
        north.add(Box.createVerticalStrut(6));
        north.add(buildFinalUrlRow());
        north.add(Box.createVerticalStrut(10));

        north.add(buildSummaryCards());
        north.add(Box.createVerticalStrut(8));

        JLabel manualTip = new JLabel(
                "Manual checks (Q01 minimize/restore, Q05 overlap/clipping, Q06 controls): click Status → Passed / Failed / Skipped"
        );
        manualTip.setForeground(AppColors.TEXT_SECONDARY);
        manualTip.setAlignmentX(LEFT_ALIGNMENT);
        north.add(manualTip);
        north.add(Box.createVerticalStrut(6));

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterRow.setOpaque(false);
        filterRow.setAlignmentX(LEFT_ALIGNMENT);
        filterRow.add(new JLabel("Filter by status:"));
        filterRow.add(statusFilter);
        JButton clearFilter = new JButton("Show all");
        clearFilter.addActionListener(e -> {
            statusFilter.setSelectedIndex(0);
            applyFilter();
        });
        filterRow.add(clearFilter);
        north.add(filterRow);
        return north;
    }

    private JPanel buildUrlRow() {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        JLabel label = new JLabel("Website URL:");
        label.setForeground(AppColors.TEXT_SECONDARY);

        String initial = result.getWebsiteUrl() == null ? "" : result.getWebsiteUrl();
        urlField = new JTextField(initial);
        urlField.setToolTipText("Paste a website URL, then Open in browser");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.setOpaque(false);
        JButton open = new JButton("Open in browser");
        open.setToolTipText("Open the website URL in your browser");
        open.addActionListener(e -> openUrlInBrowser(urlField.getText()));
        JButton copy = new JButton("Copy");
        copy.addActionListener(e -> copyText(urlField.getText(), "URL copied."));
        buttons.add(open);
        buttons.add(copy);
        // Keep full "browser" label visible (avoid mid-word clip to "bro")
        open.setMargin(new java.awt.Insets(4, 10, 4, 10));
        Dimension openSize = open.getPreferredSize();
        open.setMinimumSize(openSize);
        open.setPreferredSize(openSize);

        JPanel left = new JPanel(new BorderLayout(8, 0));
        left.setOpaque(false);
        left.add(label, BorderLayout.WEST);
        left.add(urlField, BorderLayout.CENTER);
        row.add(left, BorderLayout.CENTER);
        row.add(buttons, BorderLayout.EAST);
        return row;
    }

    private JPanel buildFinalUrlRow() {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);

        String finalUrl = result.getFinalUrl() == null || result.getFinalUrl().isBlank()
                ? result.getWebsiteUrl()
                : result.getFinalUrl();
        JLabel caption = new JLabel("Final URL (auto-recorded after navigation):");
        caption.setForeground(AppColors.TEXT_SECONDARY);

        finalUrlLabel = new JLabel(nullSafe(finalUrl));
        finalUrlLabel.setForeground(AppColors.TEXT_PRIMARY);
        finalUrlLabel.setToolTipText(finalUrl);
        finalUrlLabel.setFont(finalUrlLabel.getFont().deriveFont(Font.BOLD, 12f));

        JButton copyFinal = new JButton("Copy final URL");
        copyFinal.addActionListener(e -> copyText(
                finalUrlLabel.getText() == null || "—".equals(finalUrlLabel.getText()) ? "" : finalUrlLabel.getText(),
                "Final URL copied."
        ));

        JPanel left = new JPanel(new BorderLayout(8, 0));
        left.setOpaque(false);
        left.add(caption, BorderLayout.WEST);
        left.add(finalUrlLabel, BorderLayout.CENTER);
        row.add(left, BorderLayout.CENTER);
        row.add(copyFinal, BorderLayout.EAST);
        return row;
    }

    private JPanel buildSummaryCards() {
        JPanel grid = new JPanel(new GridLayout(1, 6, 8, 0));
        grid.setOpaque(false);
        grid.setAlignmentX(LEFT_ALIGNMENT);
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));

        totalValue = summaryValue(String.valueOf(result.getTotalTests()), AppColors.TEXT_PRIMARY);
        passedValue = summaryValue(String.valueOf(result.getPassedCount()), AppColors.SUCCESS);
        failedValue = summaryValue(String.valueOf(result.getFailedCount()), AppColors.DANGER);
        skippedValue = summaryValue(String.valueOf(result.getSkippedCount()), new Color(100, 116, 139));
        blockedValue = summaryValue(String.valueOf(result.getBlockedCount()), AppColors.WARNING);
        JLabel durationValue = summaryValue(result.getDurationMs() + " ms", AppColors.ACCENT);

        grid.add(card("Total", totalValue));
        grid.add(card("Passed", passedValue));
        grid.add(card("Failed", failedValue));
        grid.add(card("Skipped", skippedValue));
        grid.add(card("Blocked", blockedValue));
        grid.add(card("Duration", durationValue));
        return grid;
    }

    private JLabel summaryValue(String text, Color accent) {
        JLabel v = new JLabel(text);
        v.setForeground(accent);
        v.setFont(v.getFont().deriveFont(Font.BOLD, 18f));
        return v;
    }

    private JPanel card(String label, JLabel value) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        JLabel l = new JLabel(label);
        l.setForeground(AppColors.TEXT_SECONDARY);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 11f));
        card.add(l, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JScrollPane buildCenter() {
        tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        tableScroll.getViewport().setBackground(AppColors.CARD_BG);
        tableScroll.setBackground(AppColors.CARD_BG);
        tableScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        tableScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tableScroll.setPreferredSize(new Dimension(960, 340));
        tableScroll.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                fitColumnsToViewport();
            }
        });
        SwingUtilities.invokeLater(this::fitColumnsToViewport);
        return tableScroll;
    }

    /** Keep Status + Duration visible; shrink wrap columns when the window narrows. */
    private void fitColumnsToViewport() {
        if (tableScroll == null) {
            return;
        }
        int viewport = tableScroll.getViewport().getWidth();
        if (viewport <= 0) {
            return;
        }
        int idW = 80;
        int statusW = 110;
        int durationW = 90;
        int fixed = idW + statusW + durationW;
        int flex = Math.max(360, viewport - fixed - 8);
        int scenarioW = Math.max(140, (int) (flex * 0.40));
        int expectedW = Math.max(120, (int) (flex * 0.30));
        int actualW = Math.max(120, flex - scenarioW - expectedW);

        setColumnWidth(0, idW, 72);
        setColumnWidth(1, scenarioW, 140);
        setColumnWidth(2, expectedW, 120);
        setColumnWidth(3, actualW, 120);
        setColumnWidth(4, statusW, 96);
        setColumnWidth(5, durationW, 80);
        table.revalidate();
        table.repaint();
    }

    private void setColumnWidth(int index, int preferred, int min) {
        TableColumn col = table.getColumnModel().getColumn(index);
        col.setMinWidth(min);
        col.setPreferredWidth(preferred);
        col.setWidth(preferred);
    }

    private void applyTableThemeColors() {
        table.setBackground(AppColors.CARD_BG);
        table.setForeground(AppColors.TEXT_PRIMARY);
        table.setGridColor(AppColors.CARD_BORDER);
        table.setSelectionBackground(selectionBackground());
        table.setSelectionForeground(selectionForeground());
        table.setOpaque(true);
        table.setShowGrid(true);
    }

    private static Color selectionBackground() {
        Color c = UIManager.getColor("Table.selectionBackground");
        if (c != null) {
            return c;
        }
        return ThemeManager.isDark() ? new Color(37, 99, 235) : new Color(191, 219, 254);
    }

    private static Color selectionForeground() {
        Color c = UIManager.getColor("Table.selectionForeground");
        if (c != null) {
            return c;
        }
        return ThemeManager.isDark() ? Color.WHITE : AppColors.TEXT_PRIMARY;
    }

    private static void applyCellColors(JComponent cell, JTable table, boolean isSelected) {
        if (isSelected) {
            cell.setBackground(table.getSelectionBackground());
            cell.setForeground(table.getSelectionForeground());
        } else {
            cell.setBackground(AppColors.CARD_BG);
            cell.setForeground(AppColors.TEXT_PRIMARY);
        }
        cell.setOpaque(true);
    }

    private JPanel buildActionBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        JLabel tip = new JLabel("Minimize (−) then restore to verify Q01 · Sort by column headers");
        tip.setForeground(AppColors.TEXT_SECONDARY);
        bar.add(tip, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);

        JButton pdf = new JButton("Download PDF Report");
        pdf.setBackground(AppColors.ACCENT);
        pdf.setForeground(Color.WHITE);
        pdf.setFocusPainted(false);
        pdf.addActionListener(e -> downloadPdf());

        JButton copy = new JButton("Copy Results");
        copy.addActionListener(e -> copyText(buildCopyText(), "Results copied to clipboard."));

        JButton failures = new JButton("View Failure Details");
        failures.addActionListener(e -> showFailures());

        JButton minimize = new JButton("Minimize (−)");
        minimize.setToolTipText("Minimize this window — restore from taskbar to verify Q01");
        minimize.addActionListener(e -> setState(Frame.ICONIFIED));

        JButton close = new JButton("Close");
        close.addActionListener(e -> dispose());

        buttons.add(pdf);
        buttons.add(copy);
        buttons.add(failures);
        buttons.add(minimize);
        buttons.add(close);
        bar.add(buttons, BorderLayout.EAST);
        return bar;
    }

    private void syncManualStatus(int modelRow) {
        String testId = String.valueOf(tableModel.getValueAt(modelRow, 0));
        String status = normalizeStatus(String.valueOf(tableModel.getValueAt(modelRow, 4)));
        if (result.getCases() == null) {
            return;
        }
        for (SmokeTestResultDto.Case c : result.getCases()) {
            if (testId.equals(c.getTestId())) {
                c.setStatus(status);
                if (MANUAL_TEST_IDS.contains(testId)) {
                    c.setActualResult("Manual mark: " + status);
                    tableModel.setValueAt("Manual mark: " + status, modelRow, 3);
                }
                break;
            }
        }
        recountResultTotals();
    }

    private void recountResultTotals() {
        int passed = 0;
        int failed = 0;
        int skipped = 0;
        int blocked = 0;
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String s = normalizeStatus(String.valueOf(tableModel.getValueAt(i, 4)));
            switch (s) {
                case "PASSED" -> passed++;
                case "FAILED" -> failed++;
                case "SKIPPED" -> skipped++;
                case "BLOCKED" -> blocked++;
                default -> {
                }
            }
        }
        result.setPassedCount(passed);
        result.setFailedCount(failed);
        result.setSkippedCount(skipped);
        result.setBlockedCount(blocked);
        result.setTotalTests(tableModel.getRowCount());
        if (failed > 0) {
            result.setStatus("FAILED");
        } else if (blocked > 0 || skipped > 0) {
            result.setStatus("INCOMPLETE");
        } else {
            result.setStatus("PASSED");
        }
    }

    private void refreshSummaryFromTable() {
        recountResultTotals();
        if (totalValue != null) {
            totalValue.setText(String.valueOf(result.getTotalTests()));
            passedValue.setText(String.valueOf(result.getPassedCount()));
            failedValue.setText(String.valueOf(result.getFailedCount()));
            skippedValue.setText(String.valueOf(result.getSkippedCount()));
            blockedValue.setText(String.valueOf(result.getBlockedCount()));
        }
        if (overallBadge != null) {
            String status = normalizeStatus(result.getStatus());
            overallBadge.setText("  Overall: " + status + "  ");
            applyOverallBadge(overallBadge, status);
        }
    }

    private void openUrlInBrowser(String raw) {
        String url = raw == null ? "" : raw.trim();
        if (url.isBlank()) {
            JOptionPane.showMessageDialog(this, "Paste a website URL first.", "Open URL", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!url.matches("(?i)^https?://.+")) {
            url = "https://" + url;
            urlField.setText(url);
        }
        try {
            if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                throw new UnsupportedOperationException("Desktop browse not supported on this system");
            }
            Desktop.getDesktop().browse(URI.create(url));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Could not open browser:\n" + ex.getMessage(),
                    "Open URL",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void applyFilter() {
        String selected = String.valueOf(statusFilter.getSelectedItem());
        if (selected == null || selected.startsWith("All")) {
            sorter.setRowFilter(null);
            return;
        }
        sorter.setRowFilter(RowFilter.regexFilter("^" + selected + "$", 4));
    }

    private void downloadPdf() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save Smoke Test PDF Report");
        chooser.setSelectedFile(new File("AI-TestPro-Smoke-Report-Run-"
                + (result.getRunId() == null ? "local" : result.getRunId()) + ".pdf"));
        chooser.setFileFilter(new FileNameExtensionFilter("PDF files", "pdf"));
        int choice = chooser.showSaveDialog(this);
        if (choice != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".pdf")) {
            file = new File(file.getParentFile(), file.getName() + ".pdf");
        }
        try {
            SmokeTestPdfReport.write(result, Path.of(file.getAbsolutePath()));
            JOptionPane.showMessageDialog(
                    this,
                    "PDF report saved:\n" + file.getAbsolutePath(),
                    "Download PDF Report",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Could not generate PDF:\n" + ex.getMessage(),
                    "Download PDF Report",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void showFailures() {
        StringBuilder sb = new StringBuilder();
        boolean any = false;
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String status = normalizeStatus(String.valueOf(tableModel.getValueAt(i, 4)));
            if ("FAILED".equals(status)) {
                any = true;
                sb.append(tableModel.getValueAt(i, 0)).append(" — ").append(tableModel.getValueAt(i, 1)).append('\n');
                sb.append("Expected: ").append(tableModel.getValueAt(i, 2)).append('\n');
                sb.append("Actual  : ").append(tableModel.getValueAt(i, 3)).append("\n\n");
            }
        }
        if (!any) {
            sb.append("No failed tests in this run.\n");
        }
        if (result.getScreenshotPath() != null && !result.getScreenshotPath().isBlank()) {
            sb.append("Screenshot: ").append(result.getScreenshotPath());
        }

        JTextArea area = new JTextArea(sb.toString(), 16, 70);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(area),
                "Failure Details",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private String buildCopyText() {
        StringBuilder sb = new StringBuilder();
        sb.append("Overall=").append(result.getStatus())
                .append(" runId=").append(result.getRunId())
                .append(" project=").append(result.getProjectName()).append('\n');
        sb.append("URL=").append(urlField != null ? urlField.getText() : result.getWebsiteUrl()).append('\n');
        sb.append("Final URL=").append(result.getFinalUrl() == null ? result.getWebsiteUrl() : result.getFinalUrl()).append('\n');
        sb.append("Totals P/F/S/B=")
                .append(result.getPassedCount()).append('/')
                .append(result.getFailedCount()).append('/')
                .append(result.getSkippedCount()).append('/')
                .append(result.getBlockedCount()).append('\n');
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            sb.append(tableModel.getValueAt(i, 0)).append('\t')
                    .append(tableModel.getValueAt(i, 1)).append('\t')
                    .append(tableModel.getValueAt(i, 2)).append('\t')
                    .append(tableModel.getValueAt(i, 3)).append('\t')
                    .append(tableModel.getValueAt(i, 4)).append('\t')
                    .append(tableModel.getValueAt(i, 5)).append('\n');
        }
        return sb.toString();
    }

    private void copyText(String text, String successMessage) {
        if (text == null || text.isBlank() || "—".equals(text)) {
            JOptionPane.showMessageDialog(this, "Nothing to copy.", "Copy", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        JOptionPane.showMessageDialog(this, successMessage, "Copy", JOptionPane.INFORMATION_MESSAGE);
    }

    private void packToScreen() {
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int maxW = (int) (screen.width * 0.92);
        int maxH = (int) (screen.height * 0.9);
        setPreferredSize(new Dimension(Math.min(1020, maxW), Math.min(740, maxH)));
        pack();
        Dimension size = getSize();
        setSize(Math.min(size.width, maxW), Math.min(size.height, maxH));
        setMinimumSize(new Dimension(800, 520));
    }

    private void bindEscapeToClose() {
        JComponent content = (JComponent) getContentPane();
        content.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close-result");
        content.getActionMap().put("close-result", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispatchEvent(new WindowEvent(SmokeTestResultWindow.this, WindowEvent.WINDOW_CLOSING));
                dispose();
            }
        });
    }

    private void applyOverallBadge(JLabel badge, String status) {
        switch (status) {
            case "PASSED" -> {
                badge.setBackground(new Color(220, 252, 231));
                badge.setForeground(AppColors.SUCCESS);
            }
            case "FAILED" -> {
                badge.setBackground(new Color(254, 226, 226));
                badge.setForeground(AppColors.DANGER);
            }
            case "INCOMPLETE" -> {
                badge.setBackground(new Color(254, 243, 199));
                badge.setForeground(AppColors.WARNING);
            }
            default -> {
                badge.setBackground(AppColors.CARD_BORDER);
                badge.setForeground(AppColors.TEXT_PRIMARY);
            }
        }
    }

    private static long parseDuration(String value) {
        try {
            return Long.parseLong(value.replace(" ms", "").trim());
        } catch (Exception ex) {
            return 0L;
        }
    }

    private static String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return "UNKNOWN";
        }
        return status.trim().toUpperCase();
    }

    private static String nullSafe(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private static final class ThemeAwareCellRenderer extends DefaultTableCellRenderer {
        private final boolean center;

        ThemeAwareCellRenderer(boolean center) {
            this.center = center;
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column
        ) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(center ? SwingConstants.CENTER : SwingConstants.LEFT);
            setVerticalAlignment(SwingConstants.TOP);
            String text = value == null ? "" : String.valueOf(value);
            setText(text);
            setToolTipText(text.isBlank() ? null : text);
            applyCellColors(this, table, isSelected);
            return this;
        }
    }

    /**
     * Word-wrapping cell that uses theme foreground/background (not hardcoded white).
     * JTextArea respects setForeground in both Light and Dark modes.
     */
    private static final class WrappingCellRenderer extends JTextArea implements TableCellRenderer {
        WrappingCellRenderer() {
            setLineWrap(true);
            setWrapStyleWord(true);
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            setEditable(false);
            setFocusable(false);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column
        ) {
            String text = value == null ? "" : String.valueOf(value);
            setText(text);
            setFont(table.getFont());
            setToolTipText(text.isBlank() ? null : text);
            applyCellColors(this, table, isSelected);
            int colWidth = Math.max(80, table.getColumnModel().getColumn(column).getWidth() - 16);
            setSize(new Dimension(colWidth, table.getRowHeight()));
            return this;
        }
    }

    private static final class StatusBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column
        ) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(CENTER);
            setFont(getFont().deriveFont(Font.BOLD));
            String status = value == null ? "" : String.valueOf(value).toUpperCase();
            setText(status);
            setToolTipText("Click to mark Passed / Failed / Skipped (manual checks only)");
            if (isSelected) {
                applyCellColors(this, table, true);
                return this;
            }
            boolean dark = ThemeManager.isDark();
            switch (status) {
                case "PASSED" -> {
                    setBackground(dark ? new Color(20, 83, 45) : new Color(220, 252, 231));
                    setForeground(dark ? new Color(187, 247, 208) : AppColors.SUCCESS);
                }
                case "FAILED" -> {
                    setBackground(dark ? new Color(127, 29, 29) : new Color(254, 226, 226));
                    setForeground(dark ? new Color(254, 202, 202) : AppColors.DANGER);
                }
                case "SKIPPED" -> {
                    setBackground(dark ? new Color(51, 65, 85) : new Color(241, 245, 249));
                    setForeground(dark ? new Color(203, 213, 225) : new Color(71, 85, 105));
                }
                case "BLOCKED" -> {
                    setBackground(dark ? new Color(120, 53, 15) : new Color(255, 237, 213));
                    setForeground(dark ? new Color(253, 230, 138) : AppColors.WARNING);
                }
                default -> applyCellColors(this, table, false);
            }
            return this;
        }
    }
}
