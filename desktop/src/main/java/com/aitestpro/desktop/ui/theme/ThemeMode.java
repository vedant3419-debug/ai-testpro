package com.aitestpro.desktop.ui.theme;

/**
 * User-selectable application theme modes.
 */
public enum ThemeMode {
    LIGHT("Light Mode"),
    DARK("Dark Mode"),
    SYSTEM("System Default");

    private final String label;

    ThemeMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static ThemeMode fromPrefs(String value) {
        if (value == null || value.isBlank()) {
            return LIGHT;
        }
        try {
            return ThemeMode.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return LIGHT;
        }
    }
}
