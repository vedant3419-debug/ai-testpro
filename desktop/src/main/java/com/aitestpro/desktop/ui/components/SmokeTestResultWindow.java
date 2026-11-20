package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.api.SmokeTestResultDto;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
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
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Professional modeless smoke-test results window:
 * summary cards + sortable/filterable JTable + PDF export.
 */
public final class SmokeTestResultWindow extends JFrame {

    private final SmokeTestResultDto result;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JComboBox<String> statusFilter;
    private final String finishedAt;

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
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return String.class;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(30);
        table.setFont(table.getFont().deriveFont(12f));
        table.getTableHeader().setFont(table.getFont().deriveFont(Font.BOLD, 12f));
        table.getTableHeader().setReorderingAllowed(false);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getColumnModel().getColumn(0).setPreferredWidth(80);
        table.getColumnModel().getColumn(1).setPreferredWidth(220);
        table.getColumnModel().getColumn(2).setPreferredWidth(220);
        table.getColumnModel().getColumn(3).setPreferredWidth(260);
        table.getColumnModel().getColumn(4).setPreferredWidth(90);
        table.getColumnModel().getColumn(5).setPreferredWidth(90);
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());

        DefaultTableCellRenderer wrapHint = new DefaultTableCellRenderer();
        wrapHint.setVerticalAlignment(SwingConstants.TOP);
        table.getColumnModel().getColumn(1).setCellRenderer(wrapHint);
        table.getColumnModel().getColumn(2).setCellRenderer(wrapHint);
        table.getColumnModel().getColumn(3).setCellRenderer(wrapHint);

        sorter = new TableRowSorter<>(tableModel);
        sorter.setComparator(5, Comparator.comparingLong(o -> parseDuration(String.valueOf(o))));
        table.setRowSorter(sorter);

        statusFilter = new JComboBox<>(new String[]{
                "All statuses", "PASSED", "FAILED", "SKIPPED", "BLOCKED"
        });
        statusFilter.addActionListener(e -> applyFilter());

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
            // Fallback from legacy steps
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
        JLabel badge = new JLabel("  Overall: " + status + "  ");
        badge.setOpaque(true);
        badge.setFont(badge.getFont().deriveFont(Font.BOLD, 14f));
        badge.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        applyOverallBadge(badge, status);
        badge.setAlignmentX(LEFT_ALIGNMENT);
        north.add(badge);
        north.add(Box.createVerticalStrut(8));

        String fullUrl = result.getWebsiteUrl() == null ? "" : result.getWebsiteUrl();
        JPanel meta = new JPanel(new BorderLayout(8, 0));
        meta.setOpaque(false);
        meta.setAlignmentX(LEFT_ALIGNMENT);
        JLabel metaLabel = new JLabel(
                "Project: " + nullSafe(result.getProjectName())
                        + "   ·   Run #" + (result.getRunId() == null ? "—" : result.getRunId())
                        + "   ·   " + UrlDisplayHelper.shorten(fullUrl, 64)
                        + "   ·   " + finishedAt
        );
        metaLabel.setForeground(AppColors.TEXT_SECONDARY);
        metaLabel.setToolTipText(fullUrl);
        JButton copyUrl = new JButton("Copy full URL");
        copyUrl.addActionListener(e -> copyText(fullUrl, "Full URL copied."));
        meta.add(metaLabel, BorderLayout.CENTER);
        meta.add(copyUrl, BorderLayout.EAST);
        north.add(meta);
        north.add(Box.createVerticalStrut(10));

        north.add(buildSummaryCards());
        north.add(Box.createVerticalStrut(8));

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

    private JPanel buildSummaryCards() {
        JPanel grid = new JPanel(new GridLayout(1, 6, 8, 0));
        grid.setOpaque(false);
        grid.setAlignmentX(LEFT_ALIGNMENT);
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));
        grid.add(card("Total", String.valueOf(result.getTotalTests()), AppColors.TEXT_PRIMARY));
        grid.add(card("Passed", String.valueOf(result.getPassedCount()), AppColors.SUCCESS));
        grid.add(card("Failed", String.valueOf(result.getFailedCount()), AppColors.DANGER));
        grid.add(card("Skipped", String.valueOf(result.getSkippedCount()), new Color(100, 116, 139)));
        grid.add(card("Blocked", String.valueOf(result.getBlockedCount()), AppColors.WARNING));
        grid.add(card("Duration", result.getDurationMs() + " ms", AppColors.ACCENT));
        return grid;
    }

    private JPanel card(String label, String value, Color accent) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        JLabel l = new JLabel(label);
        l.setForeground(AppColors.TEXT_SECONDARY);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 11f));
        JLabel v = new JLabel(value);
        v.setForeground(accent);
        v.setFont(v.getFont().deriveFont(Font.BOLD, 18f));
        card.add(l, BorderLayout.NORTH);
        card.add(v, BorderLayout.CENTER);
        return card;
    }

    private JScrollPane buildCenter() {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setPreferredSize(new Dimension(900, 320));
        return scroll;
    }

    private JPanel buildActionBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        JLabel tip = new JLabel("Sort columns by clicking headers · skipped/blocked never count as passed");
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
        for (SmokeTestResultDto.Case c : result.getCases()) {
            if ("FAILED".equalsIgnoreCase(c.getStatus())) {
                any = true;
                sb.append(c.getTestId()).append(" — ").append(c.getScenario()).append('\n');
                sb.append("Expected: ").append(c.getExpectedResult()).append('\n');
                sb.append("Actual  : ").append(c.getActualResult()).append('\n');
                sb.append("Error   : ").append(c.getErrorMessage() == null ? "—" : c.getErrorMessage()).append("\n\n");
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
        sb.append("URL=").append(result.getWebsiteUrl()).append('\n');
        sb.append("Totals P/F/S/B=")
                .append(result.getPassedCount()).append('/')
                .append(result.getFailedCount()).append('/')
                .append(result.getSkippedCount()).append('/')
                .append(result.getBlockedCount()).append('\n');
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            sb.append(tableModel.getValueAt(i, 0)).append('\t')
                    .append(tableModel.getValueAt(i, 1)).append('\t')
                    .append(tableModel.getValueAt(i, 4)).append('\t')
                    .append(tableModel.getValueAt(i, 5)).append('\n');
        }
        return sb.toString();
    }

    private void copyText(String text, String successMessage) {
        if (text == null || text.isBlank()) {
            JOptionPane.showMessageDialog(this, "Nothing to copy.", "Copy", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        JOptionPane.showMessageDialog(this, successMessage, "Copy", JOptionPane.INFORMATION_MESSAGE);
    }

    private void packToScreen() {
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int maxW = (int) (screen.width * 0.9);
        int maxH = (int) (screen.height * 0.88);
        setPreferredSize(new Dimension(Math.min(980, maxW), Math.min(680, maxH)));
        pack();
        Dimension size = getSize();
        setSize(Math.min(size.width, maxW), Math.min(size.height, maxH));
        setMinimumSize(new Dimension(760, 480));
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

    private static final class StatusBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column
        ) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(CENTER);
            setFont(getFont().deriveFont(Font.BOLD));
            String status = value == null ? "" : String.valueOf(value).toUpperCase();
            if (isSelected) {
                return c;
            }
            switch (status) {
                case "PASSED" -> {
                    setBackground(new Color(220, 252, 231));
                    setForeground(AppColors.SUCCESS);
                }
                case "FAILED" -> {
                    setBackground(new Color(254, 226, 226));
                    setForeground(AppColors.DANGER);
                }
                case "SKIPPED" -> {
                    setBackground(new Color(241, 245, 249));
                    setForeground(new Color(100, 116, 139));
                }
                case "BLOCKED" -> {
                    setBackground(new Color(255, 237, 213));
                    setForeground(AppColors.WARNING);
                }
                default -> {
                    setBackground(Color.WHITE);
                    setForeground(AppColors.TEXT_PRIMARY);
                }
            }
            return this;
        }
    }
}
