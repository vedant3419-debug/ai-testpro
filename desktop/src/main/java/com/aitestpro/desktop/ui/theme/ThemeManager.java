package com.aitestpro.desktop.ui.theme;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

/**
 * Central appearance controller for AI TestPro.
 * Phase 1: Light / Dark / System with instant preview and Preferences persistence.
 */
public final class ThemeManager {

    private static final Preferences PREFS = Preferences.userRoot().node("com/aitestpro/desktop/appearance");
    private static final String KEY_THEME = "themeMode";

    private static ThemeMode currentMode = ThemeMode.LIGHT;
    private static boolean darkActive = false;
    private static final List<Consumer<ThemeMode>> listeners = new CopyOnWriteArrayList<>();

    private ThemeManager() {
    }

    public static ThemeMode getMode() {
        return currentMode;
    }

    public static boolean isDark() {
        return darkActive;
    }

    public static void addListener(Consumer<ThemeMode> listener) {
        listeners.add(listener);
    }

    /** Install FlatLaf + saved theme before any window is created. */
    public static void installAtStartup() {
        currentMode = ThemeMode.fromPrefs(PREFS.get(KEY_THEME, ThemeMode.LIGHT.name()));
        applyLookAndFeel(resolveEffectiveDark(currentMode), false);
    }

    /** Persist and apply a theme mode immediately (EDT-safe). */
    public static void setMode(ThemeMode mode) {
        Objects.requireNonNull(mode, "mode");
        Runnable task = () -> {
            boolean nowDark = resolveEffectiveDark(mode);
            Palette previous = Palette.current();
            currentMode = mode;
            PREFS.put(KEY_THEME, mode.name());
            applyLookAndFeel(nowDark, false);
            refreshOpenWindows(previous);
            for (Consumer<ThemeMode> listener : listeners) {
                try {
                    listener.accept(mode);
                } catch (Exception ignored) {
                    // keep theme apply resilient
                }
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    private static boolean resolveEffectiveDark(ThemeMode mode) {
        return switch (mode) {
            case DARK -> true;
            case LIGHT -> false;
            case SYSTEM -> detectSystemDark();
        };
    }

    private static boolean detectSystemDark() {
        try {
            Object winDark = java.awt.Toolkit.getDefaultToolkit().getDesktopProperty("win.darkMode");
            if (winDark instanceof Boolean b) {
                return b;
            }
        } catch (Exception ignored) {
            // Windows property unavailable
        }
        try {
            // macOS / some JDKs expose apple.awt.application.appearance
            Object appearance = System.getProperty("apple.awt.application.appearance");
            if (appearance != null && appearance.toString().toLowerCase().contains("dark")) {
                return true;
            }
        } catch (Exception ignored) {
            // ignore
        }
        // Clear fallback when OS detection is unavailable: Light Mode
        return false;
    }

    private static void applyLookAndFeel(boolean dark, boolean unused) {
        try {
            if (dark) {
                FlatDarkLaf.setup();
                AppColors.applyDarkPalette();
            } else {
                FlatLightLaf.setup();
                AppColors.applyLightPalette();
            }
            darkActive = dark;
            UIManager.put("Component.arc", 10);
            UIManager.put("Button.arc", 10);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("ScrollBar.width", 12);
        } catch (Exception ex) {
            throw new IllegalStateException("Could not apply theme: " + ex.getMessage(), ex);
        }
    }

    private static void refreshOpenWindows(Palette previous) {
        for (Window window : Window.getWindows()) {
            if (!window.isDisplayable()) {
                continue;
            }
            SwingUtilities.updateComponentTreeUI(window);
            remapCustomColors(window, previous);
            window.invalidate();
            window.validate();
            window.repaint();
        }
    }

    private static void remapCustomColors(Component root, Palette previous) {
        List<Component> all = new ArrayList<>();
        collect(root, all);
        for (Component c : all) {
            Color bg = c.getBackground();
            Color fg = c.getForeground();
            if (bg != null && c instanceof JComponent) {
                Color mappedBg = previous.mapBackground(bg);
                if (mappedBg != null) {
                    c.setBackground(mappedBg);
                }
            }
            if (fg != null) {
                Color mappedFg = previous.mapForeground(fg);
                if (mappedFg != null) {
                    c.setForeground(mappedFg);
                }
            }
        }
    }

    private static void collect(Component c, List<Component> out) {
        out.add(c);
        if (c instanceof Container container) {
            for (Component child : container.getComponents()) {
                collect(child, out);
            }
        }
    }

    private record Palette(
            Color contentBg,
            Color cardBg,
            Color textPrimary,
            Color textSecondary,
            Color accent,
            Color sidebarBg,
            Color sidebarActive,
            Color sidebarText,
            Color sidebarMuted
    ) {
        static Palette current() {
            return new Palette(
                    AppColors.CONTENT_BG,
                    AppColors.CARD_BG,
                    AppColors.TEXT_PRIMARY,
                    AppColors.TEXT_SECONDARY,
                    AppColors.ACCENT,
                    AppColors.SIDEBAR_BG,
                    AppColors.SIDEBAR_ACTIVE,
                    AppColors.SIDEBAR_TEXT,
                    AppColors.SIDEBAR_MUTED
            );
        }

        Color mapBackground(Color current) {
            if (same(current, contentBg)) {
                return AppColors.CONTENT_BG;
            }
            if (same(current, cardBg)) {
                return AppColors.CARD_BG;
            }
            if (same(current, sidebarBg)) {
                return AppColors.SIDEBAR_BG;
            }
            if (same(current, sidebarActive)) {
                return AppColors.SIDEBAR_ACTIVE;
            }
            if (same(current, accent)) {
                return AppColors.ACCENT;
            }
            return null;
        }

        Color mapForeground(Color current) {
            if (same(current, textPrimary)) {
                return AppColors.TEXT_PRIMARY;
            }
            if (same(current, textSecondary) || same(current, sidebarMuted)) {
                return AppColors.TEXT_SECONDARY;
            }
            if (same(current, sidebarText)) {
                return AppColors.SIDEBAR_TEXT;
            }
            return null;
        }

        private static boolean same(Color a, Color b) {
            return a != null && b != null && a.getRGB() == b.getRGB();
        }
    }
}
