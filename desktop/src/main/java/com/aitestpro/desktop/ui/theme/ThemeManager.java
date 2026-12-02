package com.aitestpro.desktop.ui.theme;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.text.JTextComponent;
import java.awt.AWTEvent;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ContainerEvent;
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
    private static boolean comboHookInstalled;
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

    private static Color blend(Color base, Color toward, float amount) {
        float t = Math.max(0f, Math.min(1f, amount));
        int r = Math.round(base.getRed() + (toward.getRed() - base.getRed()) * t);
        int g = Math.round(base.getGreen() + (toward.getGreen() - base.getGreen()) * t);
        int b = Math.round(base.getBlue() + (toward.getBlue() - base.getBlue()) * t);
        return new Color(r, g, b);
    }

    private static Color darken(Color color, float amount) {
        float[] hsb = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
        return Color.getHSBColor(hsb[0], hsb[1], Math.max(0f, hsb[2] - amount));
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

        Color card = AppColors.CARD_BG;
        Color ink = AppColors.TEXT_PRIMARY;
        Color muted = AppColors.TEXT_SECONDARY;
        Color canvas = AppColors.CONTENT_BG;
        Color accent = AppColors.ACCENT;
        Color accentHover = darken(accent, 0.08f);
        Color accentPressed = darken(accent, 0.16f);

        Color hover = blend(card, ink, 0.08f);
        Color pressed = blend(card, ink, 0.14f);

        UIManager.put("Component.focusColor", accent);
        UIManager.put("Button.foreground", ink);
        UIManager.put("Button.background", card);
        UIManager.put("Button.disabledText", muted);
        UIManager.put("Button.hoverForeground", ink);
        UIManager.put("Button.focusedForeground", ink);
        UIManager.put("Button.pressedForeground", ink);
        UIManager.put("Button.hoverBackground", hover);
        UIManager.put("Button.focusedBackground", card);
        UIManager.put("Button.pressedBackground", pressed);
        // Dialog default button stays white-on-accent in both themes, including hover and focus.
        UIManager.put("Button.default.background", accent);
        UIManager.put("Button.default.foreground", Color.WHITE);
        UIManager.put("Button.default.focusedBackground", accent);
        UIManager.put("Button.default.hoverBackground", accentHover);
        UIManager.put("Button.default.pressedBackground", accentPressed);
        UIManager.put("Button.default.focusedForeground", Color.WHITE);
        UIManager.put("Button.default.hoverForeground", Color.WHITE);
        UIManager.put("Button.default.pressedForeground", Color.WHITE);
        UIManager.put("Button.default.borderColor", accentPressed);
        UIManager.put("ButtonUI", ReadableButtonUI.class.getName());

        UIManager.put("Label.foreground", ink);
        UIManager.put("Panel.background", canvas);
        UIManager.put("OptionPane.messageForeground", ink);
        UIManager.put("OptionPane.foreground", ink);
        UIManager.put("OptionPane.background", card);

        putField("TextField", card, ink, canvas, muted);
        putField("PasswordField", card, ink, canvas, muted);
        putField("TextArea", card, ink, canvas, muted);
        putField("FormattedTextField", card, ink, canvas, muted);

        UIManager.put("ComboBox.background", card);
        UIManager.put("ComboBox.foreground", ink);
        UIManager.put("ComboBox.disabledBackground", canvas);
        UIManager.put("ComboBox.disabledForeground", muted);
        UIManager.put("ComboBox.selectionBackground", accent);
        UIManager.put("ComboBox.selectionForeground", Color.WHITE);
        UIManager.put("ComboBox.popupBackground", card);
        UIManager.put("ComboBox.buttonBackground", card);
        UIManager.put("ComboBox.buttonEditableBackground", card);
        UIManager.put("ComboBox.focusedBackground", card);

        UIManager.put("List.background", card);
        UIManager.put("List.foreground", ink);
        UIManager.put("List.selectionBackground", accent);
        UIManager.put("List.selectionForeground", Color.WHITE);
        UIManager.put("List.selectionInactiveBackground", AppColors.ACCENT_SOFT);
        UIManager.put("List.selectionInactiveForeground", ink);

        UIManager.put("PopupMenu.background", card);
        UIManager.put("Menu.foreground", ink);
        UIManager.put("Menu.background", card);
        UIManager.put("Menu.selectionBackground", accent);
        UIManager.put("Menu.selectionForeground", Color.WHITE);
        UIManager.put("MenuItem.background", card);
        UIManager.put("MenuItem.foreground", ink);
        UIManager.put("MenuItem.selectionBackground", accent);
        UIManager.put("MenuItem.selectionForeground", Color.WHITE);
        UIManager.put("MenuItem.disabledForeground", muted);
        UIManager.put("RadioButton.foreground", ink);
        UIManager.put("CheckBox.foreground", ink);
        UIManager.put("CheckBoxMenuItem.foreground", ink);
        UIManager.put("CheckBoxMenuItem.background", card);
        UIManager.put("CheckBoxMenuItem.selectionForeground", Color.WHITE);
        UIManager.put("CheckBoxMenuItem.selectionBackground", accent);
        UIManager.put("RadioButtonMenuItem.foreground", ink);
        UIManager.put("RadioButtonMenuItem.background", card);
        UIManager.put("RadioButtonMenuItem.selectionForeground", Color.WHITE);
        UIManager.put("RadioButtonMenuItem.selectionBackground", accent);

        UIManager.put("Table.background", card);
        UIManager.put("Table.foreground", ink);
        UIManager.put("Table.selectionBackground", AppColors.ACCENT_SOFT);
        UIManager.put("Table.selectionForeground", ink);
        UIManager.put("Table.alternateRowColor", canvas);
        UIManager.put("TableHeader.background", canvas);
        UIManager.put("TableHeader.foreground", muted);
        UIManager.put("ProgressBar.foreground", accent);
        UIManager.put("ProgressBar.background", AppColors.ACCENT_SOFT);
        ensureComboRendererHook();
    }

    /** New combo boxes created after a theme switch still need the theme renderer. */
    private static void ensureComboRendererHook() {
        if (comboHookInstalled) {
            return;
        }
        comboHookInstalled = true;
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (event instanceof ContainerEvent added
                    && added.getID() == ContainerEvent.COMPONENT_ADDED
                    && added.getChild() instanceof JComboBox<?> combo) {
                ThemeComboBoxRenderer.install(combo);
            }
        }, AWTEvent.CONTAINER_EVENT_MASK);
    }

    private static void putField(String prefix, Color background, Color foreground, Color disabledBg, Color disabledFg) {
        UIManager.put(prefix + ".background", background);
        UIManager.put(prefix + ".foreground", foreground);
        UIManager.put(prefix + ".disabledBackground", disabledBg);
        UIManager.put(prefix + ".inactiveForeground", foreground);
        UIManager.put(prefix + ".disabledForeground", disabledFg);
    }

    private static void refreshOpenWindows(Palette previous) {
        FlatLaf.updateUI();
        for (Window window : Window.getWindows()) {
            remapCustomColors(window, previous);
            syncThemeControls(window);
            window.invalidate();
            window.validate();
            window.repaint();
        }
    }

    /**
     * Closed combo boxes and already-built popups keep an explicit background from the previous theme.
     * Foreground follows the look-and-feel, so the two no longer match. Push both from the current UIManager.
     */
    private static void syncThemeControls(Component root) {
        List<Component> all = new ArrayList<>();
        collect(root, all);
        Color comboBg = UIManager.getColor("ComboBox.background");
        Color comboFg = UIManager.getColor("ComboBox.foreground");
        Color listBg = UIManager.getColor("List.background");
        Color listFg = UIManager.getColor("List.foreground");
        Color fieldBg = UIManager.getColor("TextField.background");
        Color fieldFg = UIManager.getColor("TextField.foreground");
        Color tableBg = UIManager.getColor("Table.background");
        Color tableFg = UIManager.getColor("Table.foreground");
        for (Component c : all) {
            if (c instanceof JComponent jc && jc.getClientProperty("FlatLaf.style") != null) {
                jc.putClientProperty("FlatLaf.style", null);
            }
            if (c instanceof AbstractButton button) {
                ReadableButtonUI.repair(button);
            }
            if (c instanceof JComboBox<?> combo) {
                combo.setBackground(comboBg);
                combo.setForeground(comboFg);
                ThemeComboBoxRenderer.install(combo);
            } else if (c instanceof JList<?> list) {
                list.setBackground(listBg);
                list.setForeground(listFg);
            } else if (c instanceof JTextField || c instanceof JTextArea) {
                if (c instanceof JTextComponent text && !text.isEditable() && text.getBackground() == null) {
                    continue;
                }
                c.setBackground(fieldBg);
                c.setForeground(fieldFg);
            } else if (c instanceof JTable table) {
                table.setBackground(tableBg);
                table.setForeground(tableFg);
                if (table.getTableHeader() != null) {
                    table.getTableHeader().setBackground(UIManager.getColor("TableHeader.background"));
                    table.getTableHeader().setForeground(UIManager.getColor("TableHeader.foreground"));
                }
            } else if (c instanceof JPopupMenu popup) {
                popup.setBackground(UIManager.getColor("PopupMenu.background"));
            } else if (c instanceof JMenuItem item) {
                item.setForeground(UIManager.getColor("MenuItem.foreground"));
                item.setBackground(UIManager.getColor("MenuItem.background"));
            } else if (c instanceof JScrollPane scroll) {
                scroll.getViewport().setBackground(UIManager.getColor("Panel.background"));
            }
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
