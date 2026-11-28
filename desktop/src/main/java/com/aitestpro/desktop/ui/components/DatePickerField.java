package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Compact From/To date field: DD/MM/YYYY display + calendar popup.
 */
public class DatePickerField extends JPanel {

    public static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter API = DateTimeFormatter.ISO_LOCAL_DATE;

    private final JTextField field = new JTextField(10);
    private final JButton calendarBtn = new JButton("Cal");
    private final JPopupMenu popup = new JPopupMenu();
    private YearMonth visibleMonth = YearMonth.now();
    private LocalDate selected;
    private final List<Consumer<LocalDate>> listeners = new ArrayList<>();
    private boolean suppressEvents;

    public DatePickerField() {
        setOpaque(false);
        setLayout(new BorderLayout(0, 0));

        field.setToolTipText("Date (DD/MM/YYYY) — click calendar or press Alt+Down");
        field.setMargin(new Insets(4, 6, 4, 6));
        calendarBtn.setMargin(new Insets(2, 6, 2, 6));
        calendarBtn.setFocusable(true);
        calendarBtn.setToolTipText("Open calendar");
        calendarBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 1, AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(2, 6, 2, 6)
        ));
        calendarBtn.setBackground(AppColors.CARD_BG);
        calendarBtn.setOpaque(true);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(true);
        wrap.setBackground(AppColors.CARD_BG);
        wrap.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        field.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 4));
        wrap.add(field, BorderLayout.CENTER);
        wrap.add(calendarBtn, BorderLayout.EAST);
        add(wrap, BorderLayout.CENTER);

        calendarBtn.addActionListener(e -> togglePopup());
        field.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!popup.isVisible() && field.isEditable()) {
                    showPopup();
                }
            }
        });
        field.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DOWN && e.isAltDown()) {
                    showPopup();
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE && popup.isVisible()) {
                    popup.setVisible(false);
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    commitTypedDate();
                }
            }
        });
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                if (!e.isTemporary()) {
                    commitTypedDate();
                }
            }
        });
        popup.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        popup.setLightWeightPopupEnabled(false);
    }

    public void addDateChangeListener(Consumer<LocalDate> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public LocalDate getDate() {
        return selected;
    }

    /** ISO yyyy-MM-dd for API, or null. Commits any typed text first. */
    public String getApiDate() {
        commitTypedDate();
        return selected == null ? null : selected.format(API);
    }

    public String getDisplayText() {
        return field.getText() == null ? "" : field.getText().trim();
    }

    public void setDate(LocalDate date) {
        suppressEvents = true;
        try {
            selected = date;
            if (date != null) {
                visibleMonth = YearMonth.from(date);
                field.setText(date.format(DISPLAY));
            } else {
                field.setText("");
            }
        } finally {
            suppressEvents = false;
        }
        fireChanged();
    }

    public void clear() {
        setDate(null);
    }

    public void setEditable(boolean editable) {
        field.setEditable(editable);
        calendarBtn.setEnabled(editable);
    }

    private void commitTypedDate() {
        if (suppressEvents) {
            return;
        }
        String text = field.getText() == null ? "" : field.getText().trim();
        if (text.isEmpty()) {
            if (selected != null) {
                selected = null;
                fireChanged();
            }
            return;
        }
        LocalDate parsed = parseFlexible(text);
        if (parsed == null) {
            // restore previous display
            field.setText(selected == null ? "" : selected.format(DISPLAY));
            return;
        }
        if (!parsed.equals(selected)) {
            selected = parsed;
            visibleMonth = YearMonth.from(parsed);
            field.setText(parsed.format(DISPLAY));
            fireChanged();
        } else {
            field.setText(parsed.format(DISPLAY));
        }
    }

    private static LocalDate parseFlexible(String text) {
        try {
            return LocalDate.parse(text, DISPLAY);
        } catch (DateTimeParseException ignored) {
        }
        try {
            return LocalDate.parse(text, API);
        } catch (DateTimeParseException ignored) {
        }
        return null;
    }

    private void togglePopup() {
        if (popup.isVisible()) {
            popup.setVisible(false);
        } else {
            showPopup();
        }
    }

    private void showPopup() {
        commitTypedDate();
        if (selected != null) {
            visibleMonth = YearMonth.from(selected);
        } else if (visibleMonth == null) {
            visibleMonth = YearMonth.now();
        }
        rebuildCalendar();
        popup.show(this, 0, getHeight());
        // Prefer showing below; if clipped by window, Swing may still show
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w != null) {
            popup.setInvoker(this);
        }
    }

    private void rebuildCalendar() {
        popup.removeAll();
        JPanel root = new JPanel(new BorderLayout(0, 6));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        root.setBackground(AppColors.CARD_BG);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JButton prev = new JButton("‹");
        JButton next = new JButton("›");
        styleNav(prev);
        styleNav(next);
        prev.addActionListener(e -> {
            visibleMonth = visibleMonth.minusMonths(1);
            rebuildCalendar();
            popup.pack();
        });
        next.addActionListener(e -> {
            visibleMonth = visibleMonth.plusMonths(1);
            rebuildCalendar();
            popup.pack();
        });
        JLabel monthLabel = new JLabel(visibleMonth.getMonth().name().substring(0, 1)
                + visibleMonth.getMonth().name().substring(1).toLowerCase()
                + " " + visibleMonth.getYear(), SwingConstants.CENTER);
        monthLabel.setFont(monthLabel.getFont().deriveFont(Font.BOLD, 13f));
        monthLabel.setForeground(AppColors.TEXT_PRIMARY);
        header.add(prev, BorderLayout.WEST);
        header.add(monthLabel, BorderLayout.CENTER);
        header.add(next, BorderLayout.EAST);

        JPanel grid = new JPanel(new GridLayout(0, 7, 2, 2));
        grid.setOpaque(false);
        String[] days = {"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"};
        for (String d : days) {
            JLabel h = new JLabel(d, SwingConstants.CENTER);
            h.setForeground(AppColors.TEXT_SECONDARY);
            h.setFont(h.getFont().deriveFont(Font.PLAIN, 11f));
            grid.add(h);
        }

        LocalDate first = visibleMonth.atDay(1);
        int lead = first.getDayOfWeek().getValue() - 1; // Monday=0
        for (int i = 0; i < lead; i++) {
            grid.add(new JLabel(""));
        }
        LocalDate today = LocalDate.now();
        int daysInMonth = visibleMonth.lengthOfMonth();
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = visibleMonth.atDay(day);
            JButton cell = new JButton(String.valueOf(day));
            cell.setMargin(new Insets(4, 4, 4, 4));
            cell.setFocusPainted(false);
            cell.setPreferredSize(new Dimension(32, 28));
            boolean isSelected = date.equals(selected);
            boolean isToday = date.equals(today);
            if (isSelected) {
                cell.setBackground(AppColors.ACCENT);
                cell.setForeground(Color.WHITE);
                cell.setOpaque(true);
            } else if (isToday) {
                cell.setBackground(new Color(AppColors.ACCENT.getRed(), AppColors.ACCENT.getGreen(),
                        AppColors.ACCENT.getBlue(), 40));
                cell.setOpaque(true);
                cell.setForeground(AppColors.TEXT_PRIMARY);
            } else {
                cell.setBackground(AppColors.CARD_BG);
                cell.setForeground(AppColors.TEXT_PRIMARY);
                cell.setOpaque(true);
            }
            cell.setBorder(BorderFactory.createEmptyBorder());
            cell.addActionListener(e -> {
                selected = date;
                field.setText(date.format(DISPLAY));
                popup.setVisible(false);
                fireChanged();
                field.requestFocusInWindow();
            });
            grid.add(cell);
        }

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        footer.setOpaque(false);
        JButton todayBtn = new JButton("Today");
        JButton clearBtn = new JButton("Clear");
        todayBtn.setMargin(new Insets(2, 8, 2, 8));
        clearBtn.setMargin(new Insets(2, 8, 2, 8));
        todayBtn.addActionListener(e -> {
            selected = LocalDate.now();
            visibleMonth = YearMonth.from(selected);
            field.setText(selected.format(DISPLAY));
            popup.setVisible(false);
            fireChanged();
        });
        clearBtn.addActionListener(e -> {
            selected = null;
            field.setText("");
            popup.setVisible(false);
            fireChanged();
        });
        footer.add(todayBtn);
        footer.add(clearBtn);

        root.add(header, BorderLayout.NORTH);
        root.add(grid, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        popup.add(root);
        popup.revalidate();
        popup.repaint();
        if (popup.isVisible()) {
            popup.pack();
        }
    }

    private void styleNav(JButton b) {
        b.setMargin(new Insets(2, 8, 2, 8));
        b.setFocusPainted(false);
    }

    private void fireChanged() {
        for (Consumer<LocalDate> listener : listeners) {
            listener.accept(selected);
        }
    }
}
