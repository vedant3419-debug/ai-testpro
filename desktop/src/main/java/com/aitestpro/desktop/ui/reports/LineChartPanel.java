package com.aitestpro.desktop.ui.reports;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.JPanel;
import javax.swing.ToolTipManager;
import java.awt.BasicStroke;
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
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Interactive line chart for Test Execution Trend on Overview.
 */
public class LineChartPanel extends JPanel {

    private final List<String> labels = new ArrayList<>();
    private final List<Long> values = new ArrayList<>();
    private final List<String> tooltips = new ArrayList<>();
    private Runnable onClick;
    private int[] pointXs = new int[0];
    private int[] pointYs = new int[0];

    public LineChartPanel() {
        setOpaque(true);
        setBackground(AppColors.CARD_BG);
        setPreferredSize(new Dimension(360, 240));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        ToolTipManager.sharedInstance().registerComponent(this);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onClick != null) {
                    onClick.run();
                }
            }
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int idx = hitPoint(e.getX(), e.getY());
                if (idx >= 0 && idx < tooltips.size()) {
                    setToolTipText(tooltips.get(idx));
                } else {
                    setToolTipText("Hover a point for that day's execution count");
                }
            }
        });
    }

    public void setOnClick(Runnable onClick) {
        this.onClick = onClick;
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
            for (int i = 0; i < this.labels.size(); i++) {
                long v = i < this.values.size() ? this.values.get(i) : 0;
                this.tooltips.add(this.labels.get(i) + ": " + v + " execution(s)");
            }
        }
        repaint();
    }

    private int hitPoint(int mx, int my) {
        for (int i = 0; i < pointXs.length; i++) {
            int dx = mx - pointXs[i];
            int dy = my - pointYs[i];
            if (dx * dx + dy * dy <= 100) {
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

        int padL = 52;
        int padR = 16;
        int padT = 20;
        int padB = 42;
        int chartW = Math.max(1, getWidth() - padL - padR);
        int chartH = Math.max(1, getHeight() - padT - padB);

        g2.setColor(AppColors.TEXT_SECONDARY);
        g2.setFont(getFont().deriveFont(Font.PLAIN, 10f));
        g2.drawString("Executions", 4, padT + 8);
        g2.drawString("Date →", padL + chartW - 40, padT + chartH + 30);

        g2.setColor(AppColors.CARD_BORDER);
        g2.drawLine(padL, padT, padL, padT + chartH);
        g2.drawLine(padL, padT + chartH, padL + chartW, padT + chartH);

        if (values.isEmpty()) {
            pointXs = new int[0];
            pointYs = new int[0];
            g2.setColor(AppColors.TEXT_SECONDARY);
            g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
            g2.drawString("No executions with timestamps yet", padL + 12, padT + chartH / 2);
            g2.dispose();
            return;
        }

        long max = values.stream().mapToLong(Long::longValue).max().orElse(1);
        if (max <= 0) {
            max = 1;
        }
        int n = values.size();
        double stepX = n <= 1 ? chartW / 2.0 : chartW / (double) (n - 1);

        pointXs = new int[n];
        pointYs = new int[n];
        for (int i = 0; i < n; i++) {
            pointXs[i] = padL + (int) Math.round(i * stepX);
            pointYs[i] = padT + chartH - (int) Math.round((values.get(i) * 1.0 / max) * (chartH - 8));
        }

        g2.setColor(new Color(AppColors.ACCENT.getRed(), AppColors.ACCENT.getGreen(), AppColors.ACCENT.getBlue(), 40));
        int[] polyX = new int[n + 2];
        int[] polyY = new int[n + 2];
        for (int i = 0; i < n; i++) {
            polyX[i] = pointXs[i];
            polyY[i] = pointYs[i];
        }
        polyX[n] = pointXs[n - 1];
        polyY[n] = padT + chartH;
        polyX[n + 1] = pointXs[0];
        polyY[n + 1] = padT + chartH;
        g2.fillPolygon(polyX, polyY, n + 2);

        g2.setStroke(new BasicStroke(2.4f));
        g2.setColor(AppColors.ACCENT);
        for (int i = 1; i < n; i++) {
            g2.drawLine(pointXs[i - 1], pointYs[i - 1], pointXs[i], pointYs[i]);
        }
        for (int i = 0; i < n; i++) {
            g2.fill(new Ellipse2D.Double(pointXs[i] - 3.5, pointYs[i] - 3.5, 7, 7));
        }

        g2.setColor(AppColors.TEXT_SECONDARY);
        g2.setFont(getFont().deriveFont(Font.PLAIN, 10f));
        g2.drawString(String.valueOf(max), 4, padT + 20);
        g2.drawString("0", 8, padT + chartH);
        int labelEvery = Math.max(1, n / 5);
        for (int i = 0; i < n; i++) {
            if (i % labelEvery != 0 && i != n - 1) {
                continue;
            }
            String label = i < labels.size() ? labels.get(i) : "";
            if (label.length() >= 10) {
                label = label.substring(5);
            }
            int lw = g2.getFontMetrics().stringWidth(label);
            g2.drawString(label, pointXs[i] - lw / 2, padT + chartH + 16);
        }
        g2.dispose();
    }
}
