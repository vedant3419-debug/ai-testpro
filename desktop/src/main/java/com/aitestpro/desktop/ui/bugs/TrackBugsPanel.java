package com.aitestpro.desktop.ui.bugs;

import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.ui.components.UiKit;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.fasterxml.jackson.databind.JsonNode;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.LongConsumer;

/**
 * Tester-facing bug phase tracker for the selected project.
 * Phase labels are derived from {@code BugStatus} (source of truth).
 */
public class TrackBugsPanel extends JPanel {

    private static final String[] PHASE_FILTERS = {
            "All", "Review", "Fix", "Ready for retest", "Closed", "Duplicate"
    };
    private static final DateTimeFormatter UPDATED_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final DefaultTableModel model;
    private final JTable table;
    private final JComboBox<String> phaseFilter = new JComboBox<>(PHASE_FILTERS);
    private final JLabel hint = new JLabel(" ");
    private final JButton openButton = UiKit.primaryButton("Open Ticket");
    private final JButton duplicateButton = UiKit.secondaryButton("Mark Duplicate");
    private final List<TrackBugRow> allRows = new ArrayList<>();
    private final List<TrackBugRow> visibleRows = new ArrayList<>();

    private LongConsumer onOpenBug = id -> { };
    private LongConsumer onMarkDuplicate = id -> { };
    private long lastOpenAtMs;

    public TrackBugsPanel() {
        setLayout(new BorderLayout(0, 8));
        setOpaque(true);
        setBackground(AppColors.CARD_BG);
        setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        model = new DefaultTableModel(
                new String[]{"Bug ID", "Title", "Linked test case", "Phase", "Assigned developer", "Updated"},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model) {
            @Override
            public String getToolTipText(MouseEvent event) {
                int col = columnAtPoint(event.getPoint());
                int row = rowAtPoint(event.getPoint());
                if (row >= 0 && col == 0) {
                    return "Click Bug ID to open ticket";
                }
                if (row >= 0) {
                    return "Double-click row or use Open Ticket";
                }
                return null;
            }
        };
        UiKit.styleTableDefaults(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getColumnModel().getColumn(0).setPreferredWidth(100);
        table.getColumnModel().getColumn(0).setMaxWidth(140);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        table.getColumnModel().getColumn(3).setMaxWidth(160);
        table.getColumnModel().getColumn(5).setPreferredWidth(130);
        table.getColumnModel().getColumn(5).setMaxWidth(160);

        table.getColumnModel().getColumn(0).setCellRenderer(new BugIdRenderer());
        table.getColumnModel().getColumn(3).setCellRenderer(new PhaseBadgeRenderer());
        table.setDefaultRenderer(Object.class, new MineAwareRenderer());
        table.setFocusable(true);
        table.setEnabled(true);
        table.setRowSelectionAllowed(true);
        table.setColumnSelectionAllowed(false);
        table.setCellSelectionEnabled(false);
        // Avoid FlatLaf / HTML editor kit stealing clicks on link-looking cells.
        table.putClientProperty("html.disable", Boolean.TRUE);

        MouseAdapter openTicketMouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handleOpenGesture(e, true);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                // Fallback when pressed was eaten by focus transfer / LAF.
                handleOpenGesture(e, false);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                handleOpenGesture(e, false);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                updateHandCursor(e.getPoint());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                updateHandCursor(e.getPoint());
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                updateHandCursor(e.getPoint());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                table.setCursor(Cursor.getDefaultCursor());
            }
        };
        table.addMouseListener(openTicketMouse);
        table.addMouseMotionListener(openTicketMouse);

        phaseFilter.addActionListener(e -> applyFilter());
        openButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        openButton.addActionListener(e -> openSelected());

        JScrollPane scroll = new JScrollPane(table);
        scroll.setWheelScrollingEnabled(true);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(AppColors.CARD_BG);
        scroll.setBackground(AppColors.CARD_BG);
        scroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        table.setRowHeight(36);
        table.setFillsViewportHeight(true);
        add(buildHeader(), BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
    }

    /** Never let parent busy-state recursively disable the table (breaks mouse). */
    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(true);
        if (table != null) {
            table.setEnabled(true);
        }
        if (openButton != null) {
            openButton.setEnabled(true);
        }
        if (duplicateButton != null) {
            duplicateButton.setEnabled(true);
        }
        if (phaseFilter != null) {
            phaseFilter.setEnabled(true);
        }
    }

    private void handleOpenGesture(MouseEvent e, boolean fromPressed) {
        if (!javax.swing.SwingUtilities.isLeftMouseButton(e) || !table.isEnabled()) {
            return;
        }
        int row = table.rowAtPoint(e.getPoint());
        int col = table.columnAtPoint(e.getPoint());
        if (row < 0 || row >= visibleRows.size()) {
            return;
        }
        table.getSelectionModel().setSelectionInterval(row, row);
        boolean openBugId = col == 0 && (fromPressed || e.getClickCount() >= 1);
        boolean openDbl = e.getClickCount() >= 2;
        if (openBugId || openDbl) {
            openBugAt(row);
        }
    }

    private void openBugAt(int row) {
        if (row < 0 || row >= visibleRows.size()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastOpenAtMs < 350) {
            return;
        }
        lastOpenAtMs = now;
        onOpenBug.accept(visibleRows.get(row).id());
    }

    private void updateHandCursor(java.awt.Point point) {
        if (point == null) {
            table.setCursor(Cursor.getDefaultCursor());
            return;
        }
        int col = table.columnAtPoint(point);
        int row = table.rowAtPoint(point);
        if (row >= 0 && col == 0) {
            table.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        } else {
            table.setCursor(Cursor.getDefaultCursor());
        }
    }

    public void setOnOpenBug(LongConsumer onOpenBug) {
        this.onOpenBug = onOpenBug == null ? id -> { } : onOpenBug;
    }

    public void setOnMarkDuplicate(LongConsumer onMarkDuplicate) {
        this.onMarkDuplicate = onMarkDuplicate == null ? id -> { } : onMarkDuplicate;
    }

    public Long selectedBugId() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= visibleRows.size()) {
            return null;
        }
        return visibleRows.get(modelRow).id();
    }

    public String selectedBugPublicId() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= visibleRows.size()) {
            return null;
        }
        return visibleRows.get(modelRow).publicId();
    }

    /** Replace rows from a {@code GET /api/bugs?projectId=} payload. */
    public void showBugs(JsonNode bugs) {
        allRows.clear();
        if (bugs != null && bugs.isArray()) {
            for (JsonNode b : bugs) {
                allRows.add(TrackBugRow.from(b));
            }
        }
        allRows.sort(Comparator
                .comparing(TrackBugRow::mine).reversed()
                .thenComparing(TrackBugRow::updatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        phaseFilter.setSelectedItem("All");
        applyFilter();
        table.clearSelection();
        if (!visibleRows.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
            table.scrollRectToVisible(table.getCellRect(0, 0, true));
        }
        table.revalidate();
        table.repaint();
    }

    public void clearBugs() {
        allRows.clear();
        applyFilter();
        hint.setText("Select a project to track bugs.");
        hint.setForeground(AppColors.TEXT_SECONDARY);
    }

    /** Reset phase filter so newly filed OPEN bugs are never hidden after Refresh. */
    public void resetPhaseFilter() {
        phaseFilter.setSelectedItem("All");
    }

    private void applyFilter() {
        String filter = (String) phaseFilter.getSelectedItem();
        visibleRows.clear();
        model.setRowCount(0);
        int mineCount = 0;
        for (TrackBugRow row : allRows) {
            if (filter != null && !"All".equals(filter) && !filter.equals(row.phase().label())) {
                continue;
            }
            visibleRows.add(row);
            if (row.mine()) {
                mineCount++;
            }
            model.addRow(new Object[]{
                    row.publicId(),
                    row.title(),
                    row.caseTitle(),
                    row.phase(),
                    row.developer(),
                    formatUpdated(row.updatedAt())
            });
        }
        if (allRows.isEmpty()) {
            hint.setText("No bugs for this project yet.");
            hint.setForeground(AppColors.TEXT_SECONDARY);
        } else {
            hint.setText(visibleRows.size() + " bug(s)"
                    + (mineCount > 0 ? " · " + mineCount + " reported by you (highlighted)" : "")
                    + " · Click Bug ID or double-click a row to open the ticket");
            hint.setForeground(AppColors.TEXT_SECONDARY);
        }
        table.repaint();
    }

    private void openSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= visibleRows.size()) {
            hint.setText("Select a bug row first.");
            hint.setForeground(AppColors.WARNING);
            return;
        }
        openBugAt(row);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Bug phases");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 15f));
        title.setForeground(AppColors.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Filter by phase, then open a ticket");
        subtitle.setForeground(AppColors.TEXT_SECONDARY);
        subtitle.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
        titles.add(title);
        titles.add(subtitle);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        JLabel phaseLabel = new JLabel("Phase");
        phaseLabel.setForeground(AppColors.TEXT_SECONDARY);
        phaseLabel.setFont(phaseLabel.getFont().deriveFont(Font.BOLD, 12f));
        filters.add(phaseLabel);
        phaseFilter.setPreferredSize(new Dimension(150, 28));
        filters.add(phaseFilter);
        filters.add(openButton);
        filters.add(duplicateButton);
        duplicateButton.addActionListener(e -> {
            Long id = selectedBugId();
            if (id == null) {
                hint.setText("Select a bug first, then Mark Duplicate.");
                hint.setForeground(AppColors.WARNING);
                return;
            }
            onMarkDuplicate.accept(id);
        });

        header.add(titles, BorderLayout.WEST);
        header.add(filters, BorderLayout.EAST);
        header.add(Box.createVerticalStrut(4), BorderLayout.SOUTH);
        return header;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        hint.setFont(hint.getFont().deriveFont(Font.PLAIN, 12f));
        footer.add(hint, BorderLayout.WEST);
        return footer;
    }

    private static String formatUpdated(Instant instant) {
        if (instant == null) {
            return "—";
        }
        return UPDATED_FMT.format(instant);
    }

    private static Instant parseInstant(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(raw);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String personName(JsonNode person) {
        if (person == null || person.isMissingNode() || person.isNull()) {
            return "—";
        }
        String display = person.path("displayName").asText("");
        if (!display.isBlank()) {
            return display;
        }
        String full = person.path("fullName").asText("");
        if (!full.isBlank()) {
            return full;
        }
        String username = person.path("username").asText("");
        return username.isBlank() ? "—" : username;
    }

    enum BugPhase {
        REVIEW("Review"),
        FIX("Fix"),
        READY_FOR_RETEST("Ready for retest"),
        CLOSED("Closed"),
        DUPLICATE("Duplicate");

        private final String label;

        BugPhase(String label) {
            this.label = label;
        }

        String label() {
            return label;
        }

        Color color() {
            return switch (this) {
                case REVIEW -> AppColors.WARNING;
                case FIX -> AppColors.ACCENT;
                case READY_FOR_RETEST -> AppColors.SUCCESS;
                case CLOSED -> AppColors.TEXT_SECONDARY;
                case DUPLICATE -> new Color(120, 128, 140);
            };
        }

        static BugPhase fromStatus(String status) {
            if (status == null) {
                return REVIEW;
            }
            return switch (status) {
                case "IN_PROGRESS" -> FIX;
                case "READY_FOR_RETEST", "RESOLVED" -> READY_FOR_RETEST;
                case "CLOSED" -> CLOSED;
                case "DUPLICATE" -> DUPLICATE;
                default -> REVIEW; // OPEN and unknown
            };
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private record TrackBugRow(
            long id,
            String publicId,
            String title,
            String caseTitle,
            BugPhase phase,
            String status,
            String developer,
            Instant updatedAt,
            boolean mine
    ) {
        static TrackBugRow from(JsonNode b) {
            String status = b.path("status").asText("OPEN");
            BugPhase phase = BugPhase.fromStatus(status);
            Instant updated = latestHistory(b.path("history"));
            if (updated == null) {
                updated = parseInstant(b.path("createdAt").asText(null));
            }
            Long me = UserSession.getUserId();
            long reporterId = b.path("reportedBy").path("id").asLong(0L);
            boolean mine = me != null && me > 0 && reporterId == me
                    || b.path("editableByCurrentUser").asBoolean(false);
            String caseTitle = b.path("caseTitle").asText("");
            if (caseTitle.isBlank() && b.hasNonNull("testCaseId")) {
                caseTitle = "Case #" + b.path("testCaseId").asLong();
            }
            if (caseTitle.isBlank()) {
                caseTitle = "—";
            }
            return new TrackBugRow(
                    b.path("id").asLong(),
                    b.path("publicId").asText("#" + b.path("id").asLong()),
                    b.path("title").asText(""),
                    caseTitle,
                    phase,
                    status,
                    personName(b.path("assignedDeveloper")),
                    updated,
                    mine
            );
        }

        private static Instant latestHistory(JsonNode history) {
            if (history == null || !history.isArray() || history.isEmpty()) {
                return null;
            }
            Instant latest = null;
            for (JsonNode h : history) {
                Instant at = parseInstant(h.path("createdAt").asText(null));
                if (at != null && (latest == null || at.isAfter(latest))) {
                    latest = at;
                }
            }
            return latest;
        }
    }

    private class MineAwareRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column
        ) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (row >= 0 && row < visibleRows.size() && !isSelected) {
                TrackBugRow bug = visibleRows.get(row);
                c.setBackground(bug.mine()
                        ? softAccent()
                        : table.getBackground());
                c.setFont(c.getFont().deriveFont(bug.mine() ? Font.BOLD : Font.PLAIN));
            } else if (!isSelected) {
                c.setBackground(table.getBackground());
            }
            if (isSelected) {
                setForeground(table.getSelectionForeground());
                c.setBackground(table.getSelectionBackground());
            } else {
                setForeground(AppColors.TEXT_PRIMARY);
            }
            return c;
        }
    }

    private class BugIdRenderer extends DefaultTableCellRenderer {
        BugIdRenderer() {
            setHorizontalAlignment(SwingConstants.LEFT);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column
        ) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setForeground(AppColors.ACCENT);
            setFont(getFont().deriveFont(Font.BOLD));
            // Plain text (not HTML <a>) — HTML links in renderers often break mouse handling on Windows.
            setText(value == null ? "" : String.valueOf(value));
            if (row >= 0 && row < visibleRows.size() && !isSelected) {
                TrackBugRow bug = visibleRows.get(row);
                c.setBackground(bug.mine() ? softAccent() : table.getBackground());
            } else if (!isSelected) {
                c.setBackground(table.getBackground());
            }
            return c;
        }
    }

    private class PhaseBadgeRenderer implements TableCellRenderer {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        private final JLabel badge = new JLabel();

        PhaseBadgeRenderer() {
            panel.setOpaque(true);
            badge.setOpaque(true);
            badge.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
            badge.setFont(badge.getFont().deriveFont(Font.BOLD, 11f));
            panel.add(badge);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column
        ) {
            BugPhase phase = value instanceof BugPhase p
                    ? p
                    : (row >= 0 && row < visibleRows.size() ? visibleRows.get(row).phase() : BugPhase.REVIEW);
            String status = row >= 0 && row < visibleRows.size() ? visibleRows.get(row).status() : "";
            badge.setText(phase.label() + (status.isBlank() ? "" : " · " + status));
            Color color = phase.color();
            badge.setBackground(blend(AppColors.CARD_BG, color, 0.14f));
            badge.setForeground(color);
            badge.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(blend(AppColors.CARD_BG, color, 0.45f)),
                    BorderFactory.createEmptyBorder(2, 8, 2, 8)
            ));
            if (isSelected) {
                panel.setBackground(table.getSelectionBackground());
            } else if (row >= 0 && row < visibleRows.size() && visibleRows.get(row).mine()) {
                panel.setBackground(softAccent());
            } else {
                panel.setBackground(table.getBackground());
            }
            return panel;
        }
    }

    private static Color softAccent() {
        return blend(AppColors.CARD_BG, AppColors.ACCENT, 0.12f);
    }

    private static Color blend(Color base, Color tint, float amount) {
        float t = Math.max(0f, Math.min(1f, amount));
        return new Color(
                Math.round(base.getRed() * (1f - t) + tint.getRed() * t),
                Math.round(base.getGreen() * (1f - t) + tint.getGreen() * t),
                Math.round(base.getBlue() * (1f - t) + tint.getBlue() * t)
        );
    }
}
