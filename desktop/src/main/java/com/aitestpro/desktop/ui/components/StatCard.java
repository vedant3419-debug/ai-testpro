package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.ui.theme.AppColors;
import com.aitestpro.desktop.ui.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Professional KPI card — readable title/value/description, optional icon + click.
 */
public class StatCard extends JPanel {

    private static final int CARD_MIN_WIDTH = 156;
    private static final int CARD_PREF_WIDTH = 200;
    private static final int CARD_HEIGHT = 156;

    private final JLabel titleLabel;
    private final JLabel valueLabel;
    private final JLabel footLabel;
    private final JLabel iconLabel;
    private final String fullTitle;
    private String fullFootnote;
    private final Color accent;
    private Runnable onClick;

    public StatCard(String title, String value, String footnote, Color accent) {
        this(title, value, footnote, accent, null);
    }

    public StatCard(String title, String value, String footnote, Color accent, Icon icon) {
        fullTitle = title == null ? "" : title;
        fullFootnote = footnote == null ? "" : footnote;
        this.accent = accent == null ? AppColors.ACCENT : accent;

        setLayout(new BorderLayout(0, 0));
        setOpaque(true);
        setBackground(AppColors.CARD_BG);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 5, 0, 0, this.accent),
                        BorderFactory.createLineBorder(AppColors.CARD_BORDER, 1)
                ),
                new EmptyBorder(18, 16, 16, 16)
        ));
        setPreferredSize(new Dimension(CARD_PREF_WIDTH, CARD_HEIGHT));
        setMinimumSize(new Dimension(CARD_MIN_WIDTH, CARD_HEIGHT));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, CARD_HEIGHT));

        iconLabel = new JLabel(icon) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.softTint(StatCard.this.accent));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        iconLabel.setPreferredSize(new Dimension(34, 34));
        iconLabel.setOpaque(false);

        titleLabel = new JLabel(fullTitle.toUpperCase());
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 11f));
        titleLabel.setToolTipText(fullTitle);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        titleLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));

        valueLabel = new JLabel(value == null ? "" : value);
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 34f));
        valueLabel.setAlignmentX(LEFT_ALIGNMENT);
        valueLabel.setVerticalAlignment(SwingConstants.CENTER);
        valueLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        footLabel = new JLabel(fullFootnote);
        footLabel.setFont(footLabel.getFont().deriveFont(Font.PLAIN, 12.5f));
        footLabel.setToolTipText(fullFootnote);
        footLabel.setAlignmentX(LEFT_ALIGNMENT);
        footLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        applyReadableColors();

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        if (icon != null) {
            top.add(iconLabel, BorderLayout.EAST);
        }
        top.add(titleLabel, BorderLayout.WEST);
        top.setAlignmentX(LEFT_ALIGNMENT);
        top.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(top);
        text.add(Box.createVerticalStrut(8));
        text.add(valueLabel);
        text.add(Box.createVerticalStrut(10));
        text.add(footLabel);
        add(text, BorderLayout.CENTER);

        ThemeManager.addListener(mode -> {
            setBackground(AppColors.CARD_BG);
            applyReadableColors();
            repaint();
        });
    }

    public void setOnClick(Runnable onClick) {
        this.onClick = onClick;
        if (onClick != null) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (StatCard.this.onClick != null) {
                        StatCard.this.onClick.run();
                    }
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    setBackground(AppColors.ACCENT_SOFT);
                    setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createCompoundBorder(
                                    BorderFactory.createMatteBorder(0, 5, 0, 0, accent),
                                    BorderFactory.createLineBorder(AppColors.ACCENT, 1)
                            ),
                            new EmptyBorder(18, 16, 16, 16)
                    ));
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    setBackground(AppColors.CARD_BG);
                    setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createCompoundBorder(
                                    BorderFactory.createMatteBorder(0, 5, 0, 0, accent),
                                    BorderFactory.createLineBorder(AppColors.CARD_BORDER, 1)
                            ),
                            new EmptyBorder(18, 16, 16, 16)
                    ));
                }
            });
        }
    }

    public void setIcon(Icon icon) {
        iconLabel.setIcon(icon);
    }

    public void setValue(String value) {
        valueLabel.setText(value == null ? "" : value);
        valueLabel.setToolTipText(value);
        revalidate();
        repaint();
    }

    public void setFootnote(String footnote) {
        fullFootnote = footnote == null ? "" : footnote;
        footLabel.setText(fullFootnote);
        footLabel.setToolTipText(fullFootnote);
        revalidate();
        repaint();
    }

    private void applyReadableColors() {
        titleLabel.setForeground(AppColors.TEXT_SECONDARY);
        valueLabel.setForeground(AppColors.TEXT_PRIMARY);
        footLabel.setForeground(AppColors.TEXT_SECONDARY);
    }

    @Override
    public void doLayout() {
        super.doLayout();
        int avail = Math.max(48, getWidth() - 48);
        titleLabel.setText(fit(fullTitle.toUpperCase(), titleLabel, avail));
        String currentValue = valueLabel.getText();
        if (currentValue != null) {
            valueLabel.setText(fit(currentValue, valueLabel, avail));
        }
        footLabel.setText(fit(fullFootnote, footLabel, avail));
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(Math.max(CARD_MIN_WIDTH, d.width), CARD_HEIGHT);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(CARD_MIN_WIDTH, CARD_HEIGHT);
    }

    private static String fit(String text, JLabel label, int maxWidth) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        var fm = label.getFontMetrics(label.getFont());
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String dots = "…";
        int end = text.length();
        while (end > 0 && fm.stringWidth(text.substring(0, end) + dots) > maxWidth) {
            end--;
        }
        return end <= 0 ? dots : text.substring(0, end) + dots;
    }
}
