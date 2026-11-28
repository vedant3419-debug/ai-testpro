package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;

/**
 * Soft diagonal gradient canvas used for modern content backgrounds.
 */
public class GradientPanel extends JPanel {

    private Color start = AppColors.CONTENT_BG;
    private Color end = AppColors.CONTENT_BG_END;
    private boolean vertical;

    public GradientPanel() {
        setOpaque(false);
    }

    public GradientPanel(Color start, Color end) {
        this();
        this.start = start;
        this.end = end;
    }

    public void setGradient(Color start, Color end) {
        this.start = start;
        this.end = end;
        repaint();
    }

    public void setVertical(boolean vertical) {
        this.vertical = vertical;
        repaint();
    }

    public void refreshThemeColors() {
        setGradient(AppColors.CONTENT_BG, AppColors.CONTENT_BG_END);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        int w = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());
        Color a = start == null ? AppColors.CONTENT_BG : start;
        Color b = end == null ? AppColors.CONTENT_BG_END : end;
        LinearGradientPaint paint = vertical
                ? new LinearGradientPaint(0, 0, 0, h, new float[]{0f, 1f}, new Color[]{a, b})
                : new LinearGradientPaint(0, 0, w, h, new float[]{0f, 1f}, new Color[]{a, b});
        g2.setPaint(paint);
        g2.fillRect(0, 0, w, h);
        g2.dispose();
        super.paintComponent(g);
    }
}
