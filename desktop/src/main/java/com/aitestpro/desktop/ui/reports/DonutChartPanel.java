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
import java.awt.geom.Arc2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Interactive donut chart for Reports Overview (Test Execution Status).
 */
public class DonutChartPanel extends JPanel {

    private final List<String> labels = new ArrayList<>();
    private final List<Long> values = new ArrayList<>();
    private final List<String> tooltips = new ArrayList<>();
    private Consumer<String> onSliceClick;

    private static final Color[] PALETTE = {
            AppColors.SUCCESS,
            AppColors.DANGER,
            AppColors.WARNING,
            new Color(148, 163, 184),
            AppColors.ACCENT,
            new Color(14, 165, 233)
    };

    public DonutChartPanel() {
        setOpaque(true);
        setBackground(AppColors.CARD_BG);
        setPreferredSize(new Dimension(320, 240));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        ToolTipManager.sharedInstance().registerComponent(this);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onSliceClick == null || values.isEmpty()) {
                    return;
                }
                int idx = hitSlice(e.getX(), e.getY());
                if (idx >= 0 && idx < labels.size()) {
                    onSliceClick.accept(labels.get(idx));
                } else {
                    onSliceClick.accept(null);
                }
            }
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                setToolTipText(tooltipAt(e.getX(), e.getY()));
            }
        });
    }

    public void setOnSliceClick(Consumer<String> onSliceClick) {
        this.onSliceClick = onSliceClick;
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

    private String tooltipAt(int mx, int my) {
        int idx = hitSlice(mx, my);
        if (idx >= 0 && idx < tooltips.size()) {
            return tooltips.get(idx);
        }
        return "Hover a slice for count and percentage";
    }

    private int hitSlice(int mx, int my) {
        int size = Math.min(getWidth() - 140, getHeight() - 24);
        if (size < 40) {
            return -1;
        }
        int cx = 16 + size / 2;
        int cy = getHeight() / 2;
        double dx = mx - cx;
        double dy = my - cy;
        double dist = Math.sqrt(dx * dx + dy * dy);
        double outer = size / 2.0;
        double inner = outer * 0.55;
        if (dist < inner || dist > outer) {
            return -1;
        }
        double angle = Math.toDegrees(Math.atan2(dy, dx));
        double paintAngle = (450 - angle) % 360;
        long total = values.stream().mapToLong(Long::longValue).sum();
        if (total <= 0) {
            return -1;
        }
        double start = 90;
        for (int i = 0; i < values.size(); i++) {
            double extent = values.get(i) * 360.0 / total;
            double end = start + extent;
            double a = paintAngle;
            if (a < start) {
                a += 360;
            }
            double s = start;
            double e = end;
            if (e < s) {
                e += 360;
            }
            if (a >= s && a <= e) {
                return i;
            }
            start = end;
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

        int size = Math.min(getWidth() - 140, getHeight() - 24);
        size = Math.max(80, size);
        int x = 16;
        int y = (getHeight() - size) / 2;

        long total = values.stream().mapToLong(Long::longValue).sum();
        if (values.isEmpty() || total <= 0) {
            g2.setColor(AppColors.TEXT_SECONDARY);
            g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
            g2.drawString("No execution data yet", 24, getHeight() / 2);
            g2.dispose();
            return;
        }

        double start = 90;
        for (int i = 0; i < values.size(); i++) {
            double extent = values.get(i) * 360.0 / total;
            g2.setColor(PALETTE[i % PALETTE.length]);
            g2.fill(new Arc2D.Double(x, y, size, size, start, -extent, Arc2D.PIE));
            start -= extent;
        }
        int hole = (int) (size * 0.55);
        int hx = x + (size - hole) / 2;
        int hy = y + (size - hole) / 2;
        g2.setColor(AppColors.CARD_BG);
        g2.fillOval(hx, hy, hole, hole);

        g2.setColor(AppColors.TEXT_PRIMARY);
        g2.setFont(getFont().deriveFont(Font.BOLD, 16f));
        String center = String.valueOf(total);
        int cw = g2.getFontMetrics().stringWidth(center);
        g2.drawString(center, x + (size - cw) / 2, y + size / 2 - 2);
        g2.setFont(getFont().deriveFont(Font.PLAIN, 11f));
        g2.setColor(AppColors.TEXT_SECONDARY);
        String sub = "cases";
        int sw = g2.getFontMetrics().stringWidth(sub);
        g2.drawString(sub, x + (size - sw) / 2, y + size / 2 + 14);

        int lx = x + size + 20;
        int ly = Math.max(20, y);
        g2.setFont(getFont().deriveFont(Font.PLAIN, 11f));
        for (int i = 0; i < labels.size(); i++) {
            g2.setColor(PALETTE[i % PALETTE.length]);
            g2.fillRoundRect(lx, ly + i * 22, 10, 10, 3, 3);
            g2.setColor(AppColors.TEXT_PRIMARY);
            long v = i < values.size() ? values.get(i) : 0;
            double pct = Math.round(v * 1000.0 / total) / 10.0;
            String text = labels.get(i) + " " + v + " (" + pct + "%)";
            g2.drawString(text, lx + 16, ly + i * 22 + 10);
        }
        g2.dispose();
    }
}
