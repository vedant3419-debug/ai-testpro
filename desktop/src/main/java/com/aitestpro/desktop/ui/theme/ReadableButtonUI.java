package com.aitestpro.desktop.ui.theme;

import com.formdev.flatlaf.ui.FlatButtonUI;

import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import java.awt.Color;

/**
 * FlatLaf button UI that keeps the label readable in Light, Dark, and System theme.
 * Hover, focus, and pressed colors are checked as well as the resting colors.
 */
public class ReadableButtonUI extends FlatButtonUI {

    public ReadableButtonUI() {
        super(false);
    }

    public static ComponentUI createUI(JComponent c) {
        return new ReadableButtonUI();
    }

    @Override
    protected Color getForeground(JComponent c) {
        Color foreground = super.getForeground(c);
        if (c instanceof AbstractButton button && !button.isContentAreaFilled()) {
            return foreground;
        }
        Color background = super.getBackground(c);
        if (foreground == null || background == null || contrasts(background, foreground)) {
            return foreground;
        }
        return readable(background);
    }

    /** True when text and fill are far enough apart to read. */
    public static boolean contrasts(Color background, Color foreground) {
        if (background == null || foreground == null) {
            return false;
        }
        return Math.abs(luminance(background) - luminance(foreground)) > 0.35;
    }

    /** Dark navy on a light fill, white on a dark fill. */
    public static Color readable(Color background) {
        return luminance(background) > 0.55 ? new Color(23, 43, 77) : Color.WHITE;
    }

    Color paintedBackground(JComponent c) {
        return getBackground(c);
    }

    Color paintedForeground(JComponent c) {
        return getForeground(c);
    }

    static void repair(AbstractButton button) {
        if (button == null) {
            return;
        }
        Color background = button.getBackground();
        Color foreground = button.getForeground();
        if (!button.isContentAreaFilled()) {
            return;
        }
        if (background == null || foreground == null || contrasts(background, foreground)) {
            return;
        }
        button.setForeground(readable(background));
    }

    private static double luminance(Color color) {
        return (0.2126 * color.getRed() + 0.7152 * color.getGreen() + 0.0722 * color.getBlue()) / 255.0;
    }
}
