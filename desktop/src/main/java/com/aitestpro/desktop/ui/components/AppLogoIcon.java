package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Simple original mark: checkmark inside a rounded square (app primary/accent color).
 */
public final class AppLogoIcon implements Icon {

    private final int size;

    public AppLogoIcon(int size) {
        this.size = Math.max(24, size);
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            Color fill = AppColors.ACCENT;
            float arc = size * 0.28f;
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Float(x, y, size, size, arc, arc));

            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(Math.max(3f, size * 0.11f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int left = x + Math.round(size * 0.22f);
            int midX = x + Math.round(size * 0.42f);
            int midY = y + Math.round(size * 0.58f);
            int right = x + Math.round(size * 0.78f);
            int top = y + Math.round(size * 0.32f);
            g2.drawLine(left, midY - Math.round(size * 0.06f), midX, y + Math.round(size * 0.72f));
            g2.drawLine(midX, y + Math.round(size * 0.72f), right, top);
        } finally {
            g2.dispose();
        }
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
