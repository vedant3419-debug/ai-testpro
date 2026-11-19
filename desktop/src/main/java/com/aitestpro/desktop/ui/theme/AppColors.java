package com.aitestpro.desktop.ui.theme;

import java.awt.Color;

/**
 * Shared color palette for the desktop UI.
 * Professional slate/navy look — not a generic purple AI theme.
 */
public final class AppColors {

    public static final Color SIDEBAR_BG = new Color(15, 23, 42);       // slate-900
    public static final Color SIDEBAR_HOVER = new Color(30, 41, 59);    // slate-800
    public static final Color SIDEBAR_ACTIVE = new Color(30, 64, 175);  // blue-800
    public static final Color SIDEBAR_TEXT = new Color(226, 232, 240);  // slate-200
    public static final Color SIDEBAR_MUTED = new Color(148, 163, 184); // slate-400

    public static final Color CONTENT_BG = new Color(241, 245, 249);    // slate-100
    public static final Color CARD_BG = Color.WHITE;
    public static final Color CARD_BORDER = new Color(226, 232, 240);

    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    public static final Color TEXT_SECONDARY = new Color(71, 85, 105);

    public static final Color ACCENT = new Color(37, 99, 235);          // blue-600
    public static final Color SUCCESS = new Color(22, 163, 74);
    public static final Color WARNING = new Color(217, 119, 6);
    public static final Color DANGER = new Color(220, 38, 38);

    private AppColors() {
    }
}
