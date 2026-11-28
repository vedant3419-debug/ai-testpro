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

/** Look-and-feel / theme controller. */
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
            applySaasUiDefaults();
        } catch (Exception ex) {
            throw new IllegalStateException("Could not apply theme: " + ex.getMessage(), ex);
        }
    }

    /** FlatLaf knobs for a professional Jira/TestRail-like desktop feel. */
    private static void applySaasUiDefaults() {
        UIManager.put("Component.arc", 8);
        UIManager.put("Button.arc", 6);
        UIManager.put("TextComponent.arc", 6);
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.trackArc", 999);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 0);
        UIManager.put("Button.innerFocusWidth", 0);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.rowHeight", 34);
        UIManager.put("Table.intercellSpacing", new java.awt.Dimension(0, 1));
        UIManager.put("TableHeader.height", 36);
        UIManager.put("TabbedPane.tabHeight", 36);
        UIManager.put("TabbedPane.tabArc", 6);
        UIManager.put("TabbedPane.selectedBackground", AppColors.ACCENT_SOFT);
        UIManager.put("TabbedPane.hoverColor", AppColors.CONTENT_BG);
        UIManager.put("Component.arrowType", "chevron");
        UIManager.put("Button.minimumWidth", 72);
        UIManager.put("defaultFont", UIManager.getFont("defaultFont") == null
                ? new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 13)
                : UIManager.getFont("defaultFont").deriveFont(13f));

        UIManager.put("Component.focusColor", AppColors.ACCENT);
        UIManager.put("Button.default.background", AppColors.ACCENT);
        UIManager.put("Button.default.foreground", Color.WHITE);
        UIManager.put("Table.selectionBackground", AppColors.ACCENT_SOFT);
        UIManager.put("Table.selectionForeground", AppColors.TEXT_PRIMARY);
        UIManager.put("Table.background", AppColors.CARD_BG);
        UIManager.put("TableHeader.background", AppColors.CONTENT_BG);
        UIManager.put("TableHeader.foreground", AppColors.TEXT_SECONDARY);
        UIManager.put("Panel.background", AppColors.CONTENT_BG);
        UIManager.put("TextField.background", AppColors.CARD_BG);
        UIManager.put("PasswordField.background", AppColors.CARD_BG);
        UIManager.put("TextArea.background", AppColors.CARD_BG);
        UIManager.put("ComboBox.background", AppColors.CARD_BG);
        UIManager.put("ProgressBar.foreground", AppColors.ACCENT);
        UIManager.put("ProgressBar.background", AppColors.ACCENT_SOFT);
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
            if (c instanceof com.aitestpro.desktop.ui.components.GradientPanel gp) {
                gp.refreshThemeColors();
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
            Color accentSoft,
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
                    AppColors.ACCENT_SOFT,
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
            if (same(current, accentSoft)) {
                return AppColors.ACCENT_SOFT;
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
