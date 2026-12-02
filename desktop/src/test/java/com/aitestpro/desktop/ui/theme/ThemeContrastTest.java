package com.aitestpro.desktop.ui.theme;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicComboPopup;
import java.awt.Color;
import java.awt.Component;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemeContrastTest {

    private final ThemeMode original = ThemeManager.getMode();

    @AfterEach
    void restoreTheme() throws Exception {
        SwingUtilities.invokeAndWait(() -> ThemeManager.setMode(original));
    }

    @Test
    void buttonsStayReadableInLightAndDarkThemes() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = new JFrame("button-check");
            JButton plain = new JButton("Sign Out");
            JButton accent = new JButton("Save");
            accent.setBackground(new Color(0, 82, 204));
            accent.setForeground(Color.WHITE);
            JButton washedOut = new JButton("OK");
            washedOut.setBackground(Color.WHITE);
            washedOut.setForeground(Color.WHITE);
            JPanel row = new JPanel();
            row.add(plain);
            row.add(accent);
            row.add(washedOut);
            frame.add(row);
            frame.pack();
            try {
                for (int i = 0; i < 3; i++) {
                    ThemeManager.setMode(ThemeMode.LIGHT);
                    assertButtonReadable("light", plain);
                    assertButtonReadable("light-accent", accent);
                    assertButtonReadable("light-washed", washedOut);
                    ThemeManager.setMode(ThemeMode.DARK);
                    assertButtonReadable("dark", plain);
                    assertButtonReadable("dark-accent", accent);
                    assertButtonReadable("dark-washed", washedOut);
                }
            } finally {
                frame.dispose();
            }
        });
    }

    private static void assertButtonReadable(String label, JButton button) {
        assertTrue(button.getUI() instanceof ReadableButtonUI, label + " button UI");
        ReadableButtonUI ui = (ReadableButtonUI) button.getUI();
        Color background = ui.paintedBackground(button);
        Color foreground = ui.paintedForeground(button);
        assertContrast(label + " button", background, foreground);
    }

    @Test
    void dropdownColorsStayReadableAcrossRepeatedThemeSwitches() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = new JFrame("theme-check");
            JComboBox<String> combo = new JComboBox<>(new String[]{"Open", "Duplicate", "Closed"});
            frame.add(combo);
            frame.pack();
            try {
                for (int i = 0; i < 3; i++) {
                    ThemeManager.setMode(ThemeMode.DARK);
                    assertReadable("dark", combo);
                    assertPopupOption("dark", combo, 0, false);
                    assertPopupOption("dark-highlight", combo, 1, true);
                    ThemeManager.setMode(ThemeMode.LIGHT);
                    assertReadable("light", combo);
                    assertPopupOption("light", combo, 0, false);
                    assertPopupOption("light-highlight", combo, 1, true);
                }
                JComboBox<String> createdInDark = new JComboBox<>(new String[]{"Today", "Last 7 Days"});
                frame.getContentPane().add(createdInDark);
                ThemeManager.setMode(ThemeMode.DARK);
                assertPopupOption("fresh-dark", createdInDark, 0, false);
                ThemeManager.setMode(ThemeMode.LIGHT);
                assertPopupOption("fresh-light", createdInDark, 0, false);
            } finally {
                frame.dispose();
            }
        });
    }

    private static void assertPopupOption(String label, JComboBox<?> combo, int index, boolean selected) {
        Object child = combo.getAccessibleContext().getAccessibleChild(0);
        assertTrue(child instanceof BasicComboPopup, label + " popup missing");
        JList<?> list = ((BasicComboPopup) child).getList();
        @SuppressWarnings({"unchecked", "rawtypes"})
        Component cell = ((javax.swing.ListCellRenderer) list.getCellRenderer()).getListCellRendererComponent(
                list, combo.getItemAt(index), index, selected, false);
        assertContrast(label + " option", cell.getBackground(), cell.getForeground());
        if (!selected) {
            boolean dark = ThemeManager.isDark();
            assertTrue(isLight(cell.getForeground()) == dark, label + " option text polarity fg=" + cell.getForeground());
            assertTrue(isLight(cell.getBackground()) != dark, label + " option fill polarity bg=" + cell.getBackground());
        }
    }

    private static void assertReadable(String mode, JComboBox<?> combo) {
        assertContrast(mode + " popup", UIManager.getColor("ComboBox.popupBackground"), UIManager.getColor("ComboBox.foreground"));
        assertContrast(mode + " list", UIManager.getColor("List.background"), UIManager.getColor("List.foreground"));
        assertContrast(mode + " selection", UIManager.getColor("ComboBox.selectionBackground"), UIManager.getColor("ComboBox.selectionForeground"));
        assertContrast(mode + " combo", combo.getBackground(), combo.getForeground());
        boolean dark = ThemeManager.isDark();
        assertTrue(isLight(combo.getForeground()) == dark, mode + " text should be " + (dark ? "light" : "dark"));
        assertTrue(isLight(combo.getBackground()) != dark, mode + " popup fill should be " + (dark ? "dark" : "light"));
    }

    private static void assertContrast(String label, Color background, Color foreground) {
        assertTrue(background != null && foreground != null, label + " colors missing");
        assertTrue(Math.abs(luminance(background) - luminance(foreground)) > 0.35,
                label + " contrast too low bg=" + background + " fg=" + foreground);
    }

    private static boolean isLight(Color color) {
        return luminance(color) > 0.55;
    }

    private static double luminance(Color color) {
        return (0.2126 * color.getRed() + 0.7152 * color.getGreen() + 0.0722 * color.getBlue()) / 255.0;
    }
}
