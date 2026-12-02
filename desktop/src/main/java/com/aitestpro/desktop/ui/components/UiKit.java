package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;

/** Shared Swing UI helpers. */
public final class UiKit {

    private UiKit() {
    }

    public static JButton primaryButton(String text) {
        JButton b = styledButton(text, AppColors.ACCENT, Color.WHITE, true);
        return b;
    }

    public static JButton secondaryButton(String text) {
        JButton b = styledButton(text, AppColors.CARD_BG, AppColors.TEXT_PRIMARY, false);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        return b;
    }

    /** Sidebar and accent buttons. Colors are reapplied after every theme change. */
    public static void applyButtonColors(JButton button, Color background, Color foreground) {
        Color bg = background == null ? AppColors.ACCENT : background;
        Color fg = foreground == null ? AppColors.TEXT_PRIMARY : foreground;
        button.putClientProperty("FlatLaf.style", null);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBackground(bg);
        button.setForeground(fg);
    }

    private static JButton styledButton(String text, Color background, Color foreground, boolean bold) {
        JButton b = new JButton(text);
        applyButtonColors(b, background, foreground);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        b.setFont(b.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, 13f));
        return b;
    }

    public static JButton dangerButton(String text) {
        return styledButton(text, AppColors.DANGER, Color.WHITE, true);
    }

    public static JButton softButton(String text, Color accent) {
        Color c = accent == null ? AppColors.ACCENT : accent;
        JButton b = new JButton(text);
        b.setBackground(AppColors.softTint(c));
        b.setForeground(c);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        b.setFont(b.getFont().deriveFont(Font.BOLD, 12.5f));
        b.setOpaque(true);
        return b;
    }

    public static JButton accentButton(String text, Color accent) {
        return styledButton(text, accent == null ? AppColors.ACCENT : accent, Color.WHITE, true);
    }

    public static JPanel pageHeader(String title, String subtitle) {
        return pageHeader(title, subtitle, AppColors.ACCENT);
    }

    public static JPanel pageHeader(String title, String subtitle, Color ignoredAccent) {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, AppColors.ACCENT),
                BorderFactory.createEmptyBorder(0, 0, 14, 0)
        ));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel eyebrow = new JLabel("AI TESTPRO");
        eyebrow.setFont(eyebrow.getFont().deriveFont(Font.BOLD, 10f));
        eyebrow.setForeground(AppColors.ACCENT);
        eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(eyebrow);

        JLabel titleLabel = new JLabel(title == null ? "" : title);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 28f));
        titleLabel.setForeground(AppColors.TEXT_PRIMARY);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(titleLabel);

        if (subtitle != null && !subtitle.isBlank()) {
            JLabel sub = new JLabel(subtitle);
            sub.setFont(sub.getFont().deriveFont(Font.PLAIN, 13.5f));
            sub.setForeground(AppColors.TEXT_SECONDARY);
            sub.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
            sub.setAlignmentX(Component.LEFT_ALIGNMENT);
            titles.add(sub);
        }
        header.add(titles, BorderLayout.WEST);
        return header;
    }

    public static JPanel card(Component body) {
        JPanel card = new JPanel(new BorderLayout());
        card.setOpaque(true);
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                new EmptyBorder(16, 16, 16, 16)
        ));
        if (body != null) {
            card.add(body, BorderLayout.CENTER);
        }
        return card;
    }

    public static JLabel badge(String text, Color accent) {
        Color c = accent == null ? AppColors.ACCENT : accent;
        JLabel badge = new JLabel("  " + (text == null ? "" : text) + "  ");
        badge.setOpaque(true);
        badge.setBackground(AppColors.softTint(c));
        badge.setForeground(c);
        badge.setFont(badge.getFont().deriveFont(Font.BOLD, 11f));
        badge.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        return badge;
    }

    public static JLabel statusChip(String status) {
        Color c = AppColors.statusColor(status);
        return badge(status == null ? "—" : status, c);
    }

    public static void styleTableDefaults(JTable table) {
        if (table == null) {
            return;
        }
        table.setRowHeight(34);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(AppColors.CARD_BORDER);
        table.setSelectionBackground(AppColors.ACCENT_SOFT);
        table.setSelectionForeground(AppColors.TEXT_PRIMARY);
        table.setBackground(AppColors.CARD_BG);
        table.setForeground(AppColors.TEXT_PRIMARY);
        if (table.getTableHeader() != null) {
            table.getTableHeader().setBackground(AppColors.CONTENT_BG);
            table.getTableHeader().setForeground(AppColors.TEXT_SECONDARY);
            table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD, 12f));
        }
    }

    public static JScrollPane scroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        sp.getVerticalScrollBar().setUnitIncrement(20);
        sp.getHorizontalScrollBar().setUnitIncrement(20);
        return sp;
    }

    public static JPanel spacer(int height) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(1, height));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return p;
    }

    public static Component verticalGap(int height) {
        return Box.createVerticalStrut(height);
    }
}
