package com.aitestpro.desktop.ui.reports;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.JPanel;
import javax.swing.ToolTipManager;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Lightweight Swing bar chart for report previews (no external chart library).
 */
public class SimpleBarChartPanel extends JPanel {

    private final List<String> labels = new ArrayList<>();
    private final List<Long> values = new ArrayList<>();
    private final List<String> tooltips = new ArrayList<>();
    private Consumer<String> onBarClick;
    private String yAxisLabel = "Count";

    public SimpleBarChartPanel() {
        setOpaque(true);
        setBackground(AppColors.CARD_BG);
        setPreferredSize(new Dimension(480, 220));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        ToolTipManager.sharedInstance().registerComponent(this);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onBarClick == null || values.isEmpty()) {
                    return;
                }
                int idx = hitBar(e.getX());
                if (idx >= 0 && idx < labels.size()) {
                    onBarClick.accept(labels.get(idx));
                } else {
                    onBarClick.accept(null);
                }
            }
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int idx = hitBar(e.getX());
                if (idx >= 0 && idx < tooltips.size()) {
                    setToolTipText(tooltips.get(idx));
                } else {
                    setToolTipText("Hover a bar for count and percentage");
                }
            }
        });
    }

    public void setOnBarClick(Consumer<String> onBarClick) {
        this.onBarClick = onBarClick;
    }

    public void setYAxisLabel(String yAxisLabel) {
        this.yAxisLabel = yAxisLabel == null ? "Count" : yAxisLabel;
    }

    public void setData(List<String> labels, List<Long> values) {
        setData(labels, values, null);
    }

    public void setData(List<String> labels, List<Long> values, List<String> tooltips) {
        this.labels.clear();
        this.values.clear();
        this.tooltips.clear();
        if (labels != null) {
            this.labels.addAll(labels);
        }
        if (values != null) {
            this.values.addAll(values);
        }
        if (tooltips != null) {
            this.tooltips.addAll(tooltips);
        } else {
            long total = this.values.stream().mapToLong(Long::longValue).sum();
            for (int i = 0; i < this.labels.size(); i++) {
                long v = i < this.values.size() ? this.values.get(i) : 0;
                double pct = total <= 0 ? 0 : Math.round(v * 1000.0 / total) / 10.0;
                this.tooltips.add(this.labels.get(i) + ": " + v + " (" + pct + "%)");
            }
        }
        repaint();
    }

    private int hitBar(int mx) {
        int w = getWidth();
        int padL = 48;
        int padR = 16;
        int chartW = Math.max(1, w - padL - padR);
        int n = values.size();
        if (n == 0) {
            return -1;
        }
        int gap = 8;
        int barW = Math.max(12, (chartW - gap * (n + 1)) / n);
        for (int i = 0; i < n; i++) {
            int x = padL + gap + i * (barW + gap);
            if (mx >= x && mx <= x + barW) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public Point getToolTipLocation(MouseEvent event) {
        return new Point(event.getX() + 12, event.getY() + 12);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int padL = 48;
        int padR = 16;
        int padT = 16;
        int padB = 40;
        int chartW = Math.max(1, w - padL - padR);
        int chartH = Math.max(1, h - padT - padB);

        g2.setColor(AppColors.CARD_BORDER);
        g2.drawLine(padL, padT, padL, padT + chartH);
        g2.drawLine(padL, padT + chartH, padL + chartW, padT + chartH);

        g2.setColor(AppColors.TEXT_SECONDARY);
        g2.setFont(getFont().deriveFont(Font.PLAIN, 10f));
        g2.drawString(yAxisLabel, 4, padT + 10);

        if (values.isEmpty()) {
            g2.setColor(AppColors.TEXT_SECONDARY);
            g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
            g2.drawString("No chart data (zeros / empty)", padL + 12, padT + chartH / 2);
            g2.dispose();
            return;
        }

        long max = values.stream().mapToLong(Long::longValue).max().orElse(1);
        if (max <= 0) {
            max = 1;
        }
        int n = values.size();
        int gap = 8;
        int barW = Math.max(12, (chartW - gap * (n + 1)) / n);
        Color[] palette = {
                AppColors.ACCENT,
                AppColors.SUCCESS,
                AppColors.DANGER,
                AppColors.WARNING,
                new Color(99, 102, 241),
                new Color(14, 165, 233)
        };

        for (int i = 0; i < n; i++) {
            long v = values.get(i);
            int barH = (int) Math.round((v * 1.0 / max) * (chartH - 4));
            int x = padL + gap + i * (barW + gap);
            int y = padT + chartH - barH;
            g2.setColor(palette[i % palette.length]);
            g2.fillRoundRect(x, y, barW, Math.max(barH, 1), 6, 6);

            g2.setColor(AppColors.TEXT_PRIMARY);
            g2.setFont(getFont().deriveFont(Font.BOLD, 11f));
            String num = String.valueOf(v);
            int nw = g2.getFontMetrics().stringWidth(num);
            g2.drawString(num, x + (barW - nw) / 2, Math.max(padT + 12, y - 4));

            g2.setColor(AppColors.TEXT_SECONDARY);
            g2.setFont(getFont().deriveFont(Font.PLAIN, 10f));
            String label = i < labels.size() ? labels.get(i) : "";
            if (label.length() > 12) {
                label = label.substring(0, 11) + "…";
            }
            int lw = g2.getFontMetrics().stringWidth(label);
            g2.drawString(label, x + (barW - lw) / 2, padT + chartH + 16);
        }
        g2.dispose();
    }
}
