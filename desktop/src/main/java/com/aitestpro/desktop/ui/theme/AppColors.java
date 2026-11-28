package com.aitestpro.desktop.ui.theme;

import java.awt.Color;

/**
 * Professional Jira/TestRail-inspired palette.
 * Single blue accent; semantic colors only for status.
 */
public final class AppColors {

    public static Color SIDEBAR_BG = new Color(23, 43, 77);
    public static Color SIDEBAR_BG_END = new Color(23, 43, 77);
    public static Color SIDEBAR_HOVER = new Color(36, 58, 99);
    public static Color SIDEBAR_ACTIVE = new Color(0, 82, 204);
    public static Color SIDEBAR_TEXT = new Color(222, 235, 255);
    public static Color SIDEBAR_MUTED = new Color(163, 190, 226);

    public static Color CONTENT_BG = new Color(235, 237, 240);
    public static Color CONTENT_BG_END = new Color(235, 237, 240);
    public static Color CARD_BG = Color.WHITE;
    public static Color CARD_BORDER = new Color(223, 225, 230);

    public static Color TEXT_PRIMARY = new Color(23, 43, 77);
    public static Color TEXT_SECONDARY = new Color(94, 108, 132);

    public static Color ACCENT = new Color(0, 82, 204);
    public static Color ACCENT_SOFT = new Color(222, 235, 255);
    public static Color ACCENT_ALT = new Color(0, 135, 90);

    /** Kept for compatibility with existing screens; map to professional neutrals/status. */
    public static Color TEAL = new Color(0, 135, 90);
    public static Color INDIGO = new Color(82, 67, 170);
    public static Color CORAL = new Color(222, 53, 11);
    public static Color AMBER = new Color(255, 139, 0);
    public static Color VIOLET = new Color(82, 67, 170);

    public static Color SUCCESS_SOFT = new Color(227, 252, 239);
    public static Color WARNING_SOFT = new Color(255, 247, 214);
    public static Color DANGER_SOFT = new Color(255, 235, 229);
    public static Color INFO_SOFT = new Color(222, 235, 255);
    public static Color TEAL_SOFT = new Color(227, 252, 239);
    public static Color INDIGO_SOFT = new Color(234, 230, 255);

    public static final Color SUCCESS = new Color(0, 135, 90);
    public static final Color WARNING = new Color(255, 139, 0);
    public static final Color DANGER = new Color(222, 53, 11);
    public static final Color INFO = new Color(0, 82, 204);
    public static final Color NEUTRAL = new Color(107, 119, 140);

    private AppColors() {
    }

    static void applyLightPalette() {
        SIDEBAR_BG = new Color(23, 43, 77);
        SIDEBAR_BG_END = new Color(23, 43, 77);
        SIDEBAR_HOVER = new Color(36, 58, 99);
        SIDEBAR_ACTIVE = new Color(0, 82, 204);
        SIDEBAR_TEXT = new Color(222, 235, 255);
        SIDEBAR_MUTED = new Color(163, 190, 226);

        CONTENT_BG = new Color(235, 237, 240);
        CONTENT_BG_END = new Color(235, 237, 240);
        CARD_BG = Color.WHITE;
        CARD_BORDER = new Color(223, 225, 230);

        TEXT_PRIMARY = new Color(23, 43, 77);
        TEXT_SECONDARY = new Color(94, 108, 132);
        ACCENT = new Color(0, 82, 204);
        ACCENT_SOFT = new Color(222, 235, 255);
        ACCENT_ALT = new Color(0, 135, 90);

        TEAL = ACCENT_ALT;
        INDIGO = new Color(82, 67, 170);
        CORAL = DANGER;
        AMBER = WARNING;
        VIOLET = INDIGO;

        SUCCESS_SOFT = new Color(227, 252, 239);
        WARNING_SOFT = new Color(255, 247, 214);
        DANGER_SOFT = new Color(255, 235, 229);
        INFO_SOFT = new Color(222, 235, 255);
        TEAL_SOFT = SUCCESS_SOFT;
        INDIGO_SOFT = new Color(234, 230, 255);
    }

    static void applyDarkPalette() {
        SIDEBAR_BG = new Color(13, 20, 36);
        SIDEBAR_BG_END = new Color(13, 20, 36);
        SIDEBAR_HOVER = new Color(30, 41, 59);
        SIDEBAR_ACTIVE = new Color(76, 154, 255);
        SIDEBAR_TEXT = new Color(222, 235, 255);
        SIDEBAR_MUTED = new Color(148, 163, 184);

        CONTENT_BG = new Color(15, 23, 42);
        CONTENT_BG_END = new Color(15, 23, 42);
        CARD_BG = new Color(30, 41, 59);
        CARD_BORDER = new Color(51, 65, 85);

        TEXT_PRIMARY = new Color(241, 245, 249);
        TEXT_SECONDARY = new Color(148, 163, 184);
        ACCENT = new Color(76, 154, 255);
        ACCENT_SOFT = new Color(30, 58, 110);
        ACCENT_ALT = new Color(87, 217, 163);

        TEAL = ACCENT_ALT;
        INDIGO = new Color(159, 143, 239);
        CORAL = new Color(255, 140, 120);
        AMBER = new Color(255, 196, 87);
        VIOLET = INDIGO;

        SUCCESS_SOFT = new Color(6, 78, 59);
        WARNING_SOFT = new Color(120, 53, 15);
        DANGER_SOFT = new Color(127, 29, 29);
        INFO_SOFT = new Color(30, 58, 110);
        TEAL_SOFT = SUCCESS_SOFT;
        INDIGO_SOFT = new Color(49, 46, 129);
    }

    public static Color softTint(Color accent) {
        if (accent == null) {
            return ACCENT_SOFT;
        }
        if (same(accent, SUCCESS) || same(accent, ACCENT_ALT) || same(accent, TEAL)) {
            return SUCCESS_SOFT;
        }
        if (same(accent, WARNING) || same(accent, AMBER)) {
            return WARNING_SOFT;
        }
        if (same(accent, DANGER) || same(accent, CORAL)) {
            return DANGER_SOFT;
        }
        if (same(accent, INDIGO) || same(accent, VIOLET)) {
            return INDIGO_SOFT;
        }
        return ACCENT_SOFT;
    }

    public static Color statusColor(String status) {
        if (status == null) {
            return NEUTRAL;
        }
        String s = status.trim().toUpperCase();
        if (s.contains("PASS")) {
            return SUCCESS;
        }
        if (s.contains("FAIL")) {
            return DANGER;
        }
        if (s.contains("SKIP") || s.contains("BLOCK")) {
            return WARNING;
        }
        return NEUTRAL;
    }

    private static boolean same(Color a, Color b) {
        return a != null && b != null && a.getRGB() == b.getRGB();
    }
}
