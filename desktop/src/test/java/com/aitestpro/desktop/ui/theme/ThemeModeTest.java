package com.aitestpro.desktop.ui.theme;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThemeModeTest {

    @Test
    void parsesSavedPreferenceValues() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromPrefs("LIGHT"));
        assertEquals(ThemeMode.DARK, ThemeMode.fromPrefs("dark"));
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromPrefs("SYSTEM"));
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromPrefs("nope"));
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromPrefs(null));
    }
}
