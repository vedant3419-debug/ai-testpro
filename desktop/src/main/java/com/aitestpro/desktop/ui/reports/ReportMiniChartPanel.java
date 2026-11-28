package com.aitestpro.desktop.ui.reports;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.GeneralPath;

/**
 * Decorative mini-chart graphic for report catalog cards (not live data).
 * Drawn inside a light framed box so cards share a consistent visual height.
 */
public class ReportMiniChartPanel extends JPanel {

    public enum Style {
        BARS, LINE, AREA, PIE, STACKED
    }

    private static final int CHART_HEIGHT = 112;
    private static final Color FRAME_BG = new Color(248, 250, 252);

    private final Style style;
    private final Color primary;
    private final ChartCanvas canvas;

    public ReportMiniChartPanel(Style style, Color primary) {
        this.style = style == null ? Style.BARS : style;
        this.primary = primary == null ? AppColors.ACCENT : primary;
        setOpaque(false);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        setBackground(FRAME_BG);

        canvas = new ChartCanvas();
        canvas.setOpaque(false);
        canvas.setPreferredSize(new Dimension(160, CHART_HEIGHT - 16));
        canvas.setMinimumSize(new Dimension(80, 64));
        add(canvas, BorderLayout.CENTER);

        setPreferredSize(new Dimension(220, CHART_HEIGHT));
        setMinimumSize(new Dimension(140, CHART_HEIGHT));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, CHART_HEIGHT));
    }

    public static Style styleForKey(String key) {
        if (key == null) {
            return Style.BARS;
        }
        String k = key.toLowerCase();
        if (k.contains("status") || k.contains("distribution") || k.contains("priority") || k.contains("severity")) {
            return Style.PIE;
        }
        if (k.contains("aging") || k.contains("trend") || k.contains("activity") || k.contains("history")) {
            return Style.LINE;
        }
        if (k.contains("coverage") || k.contains("density") || k.contains("health") || k.contains("gate")) {
            return Style.AREA;
        }
        if (k.contains("workload") || k.contains("assignment") || k.contains("resource") || k.contains("overview")) {
            return Style.STACKED;
        }
        return Style.BARS;
    }

    public static Color accentForCategory(String code) {
        return switch (code == null ? "" : code) {
            case "A" -> AppColors.ACCENT;
            case "B" -> AppColors.DANGER;
            case "C" -> AppColors.WARNING;
            case "D" -> AppColors.SUCCESS;
            case "E" -> new Color(14, 165, 233);
            default -> AppColors.ACCENT;
        };
    }

    @Override
    protected void paintComponent(Graphics g) {
        g.setColor(FRAME_BG);
        g.fillRect(0, 0, getWidth(), getHeight());
        super.paintComponent(g);
    }

    private final class ChartCanvas extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int pad = 4;
            int cw = Math.max(1, w - pad * 2);
            int ch = Math.max(1, h - pad * 2);

            switch (style) {
                case PIE -> paintPie(g2, pad, pad, cw, ch);
                case LINE -> paintLine(g2, pad, pad, cw, ch);
                case AREA -> paintArea(g2, pad, pad, cw, ch);
                case STACKED -> paintStacked(g2, pad, pad, cw, ch);
                default -> paintBars(g2, pad, pad, cw, ch);
            }
            g2.dispose();
        }
    }

    private void paintBars(Graphics2D g2, int x, int y, int w, int h) {
        double[] vals = {0.45, 0.72, 0.38, 0.88, 0.55, 0.65};
        int n = vals.length;
        int gap = 4;
        int barW = Math.max(6, (w - gap * (n + 1)) / n);
        Color[] palette = {
                primary,
                AppColors.SUCCESS,
                AppColors.WARNING,
                AppColors.DANGER,
                new Color(14, 165, 233),
                primary.brighter()
        };
        for (int i = 0; i < n; i++) {
            int barH = (int) Math.round(vals[i] * (h - 4));
            int bx = x + gap + i * (barW + gap);
            int by = y + h - barH;
            g2.setColor(palette[i % palette.length]);
            g2.fillRoundRect(bx, by, barW, Math.max(barH, 2), 4, 4);
        }
    }

    private void paintLine(Graphics2D g2, int x, int y, int w, int h) {
        double[] vals = {0.35, 0.55, 0.42, 0.7, 0.58, 0.82, 0.65};
        GeneralPath path = new GeneralPath();
        for (int i = 0; i < vals.length; i++) {
            float px = x + (float) i / (vals.length - 1) * w;
            float py = y + h - (float) (vals[i] * (h - 4));
            if (i == 0) {
                path.moveTo(px, py);
            } else {
                path.lineTo(px, py);
            }
        }
        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 40));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawLine(x, y + h, x + w, y + h);
        g2.setColor(primary);
        g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);
        for (int i = 0; i < vals.length; i++) {
            float px = x + (float) i / (vals.length - 1) * w;
            float py = y + h - (float) (vals[i] * (h - 4));
            g2.fillOval(Math.round(px) - 3, Math.round(py) - 3, 6, 6);
        }
    }

    private void paintArea(Graphics2D g2, int x, int y, int w, int h) {
        double[] vals = {0.25, 0.4, 0.55, 0.5, 0.72, 0.68, 0.9};
        GeneralPath fill = new GeneralPath();
        fill.moveTo(x, y + h);
        for (int i = 0; i < vals.length; i++) {
            float px = x + (float) i / (vals.length - 1) * w;
            float py = y + h - (float) (vals[i] * (h - 2));
            fill.lineTo(px, py);
        }
        fill.lineTo(x + w, y + h);
        fill.closePath();
        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 55));
        g2.fill(fill);
        g2.setColor(primary);
        g2.setStroke(new BasicStroke(2f));
        GeneralPath line = new GeneralPath();
        for (int i = 0; i < vals.length; i++) {
            float px = x + (float) i / (vals.length - 1) * w;
            float py = y + h - (float) (vals[i] * (h - 2));
            if (i == 0) {
                line.moveTo(px, py);
            } else {
                line.lineTo(px, py);
            }
        }
        g2.draw(line);
    }

    private void paintPie(Graphics2D g2, int x, int y, int w, int h) {
        int size = Math.min(w, h);
        int cx = x + (w - size) / 2;
        int cy = y + (h - size) / 2;
        double[] slices = {0.32, 0.22, 0.18, 0.15, 0.13};
        Color[] palette = {
                primary,
                AppColors.SUCCESS,
                AppColors.WARNING,
                AppColors.DANGER,
                new Color(148, 163, 184)
        };
        double start = 90;
        for (int i = 0; i < slices.length; i++) {
            double extent = -slices[i] * 360;
            g2.setColor(palette[i % palette.length]);
            g2.fill(new Arc2D.Double(cx, cy, size, size, start, extent, Arc2D.PIE));
            start += extent;
        }
        int hole = Math.max(10, size / 3);
        g2.setColor(FRAME_BG);
        g2.fillOval(cx + (size - hole) / 2, cy + (size - hole) / 2, hole, hole);
    }

    private void paintStacked(Graphics2D g2, int x, int y, int w, int h) {
        double[][] stacks = {
                {0.35, 0.25, 0.2},
                {0.45, 0.2, 0.15},
                {0.3, 0.35, 0.1},
                {0.5, 0.15, 0.2},
                {0.28, 0.3, 0.22}
        };
        Color[] palette = {primary, AppColors.SUCCESS, AppColors.WARNING};
        int n = stacks.length;
        int gap = 5;
        int barW = Math.max(8, (w - gap * (n + 1)) / n);
        for (int i = 0; i < n; i++) {
            int bx = x + gap + i * (barW + gap);
            int by = y + h;
            for (int s = 0; s < stacks[i].length; s++) {
                int seg = (int) Math.round(stacks[i][s] * (h - 2));
                by -= seg;
                g2.setColor(palette[s % palette.length]);
                g2.fillRect(bx, by, barW, Math.max(seg, 1));
            }
        }
    }
}
