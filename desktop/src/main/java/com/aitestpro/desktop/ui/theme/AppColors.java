package com.aitestpro.desktop.ui.theme;

import java.awt.Color;

/**
 * Shared color palette for the desktop UI.
 * Values are updated by {@link ThemeManager} when the theme changes.
 * Semantic status colors stay constant for accessibility.
 */
public final class AppColors {

    public static Color SIDEBAR_BG = new Color(15, 23, 42);
    public static Color SIDEBAR_HOVER = new Color(30, 41, 59);
    public static Color SIDEBAR_ACTIVE = new Color(30, 64, 175);
    public static Color SIDEBAR_TEXT = new Color(226, 232, 240);
    public static Color SIDEBAR_MUTED = new Color(148, 163, 184);

    public static Color CONTENT_BG = new Color(241, 245, 249);
    public static Color CARD_BG = Color.WHITE;
    public static Color CARD_BORDER = new Color(226, 232, 240);

    public static Color TEXT_PRIMARY = new Color(15, 23, 42);
    public static Color TEXT_SECONDARY = new Color(71, 85, 105);

    public static Color ACCENT = new Color(37, 99, 235);

    /** Semantic — do not remap with accent themes. */
    public static final Color SUCCESS = new Color(22, 163, 74);
    public static final Color WARNING = new Color(217, 119, 6);
    public static final Color DANGER = new Color(220, 38, 38);

    private AppColors() {
    }

    static void applyLightPalette() {
        SIDEBAR_BG = new Color(15, 23, 42);
        SIDEBAR_HOVER = new Color(30, 41, 59);
        SIDEBAR_ACTIVE = new Color(30, 64, 175);
        SIDEBAR_TEXT = new Color(226, 232, 240);
        SIDEBAR_MUTED = new Color(148, 163, 184);

        CONTENT_BG = new Color(241, 245, 249);
        CARD_BG = Color.WHITE;
        CARD_BORDER = new Color(226, 232, 240);

        TEXT_PRIMARY = new Color(15, 23, 42);
        TEXT_SECONDARY = new Color(71, 85, 105);
        ACCENT = new Color(37, 99, 235);
    }

    static void applyDarkPalette() {
        SIDEBAR_BG = new Color(9, 12, 20);
        SIDEBAR_HOVER = new Color(24, 32, 48);
        SIDEBAR_ACTIVE = new Color(37, 99, 235);
        SIDEBAR_TEXT = new Color(226, 232, 240);
        SIDEBAR_MUTED = new Color(148, 163, 184);

        CONTENT_BG = new Color(15, 23, 42);
        CARD_BG = new Color(30, 41, 59);
        CARD_BORDER = new Color(51, 65, 85);

        TEXT_PRIMARY = new Color(241, 245, 249);
        TEXT_SECONDARY = new Color(148, 163, 184);
        ACCENT = new Color(59, 130, 246);
    }
}
