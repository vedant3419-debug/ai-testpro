package com.aitestpro.desktop.ui.theme;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicComboPopup;
import java.awt.Color;
import java.awt.Component;

/**
 * Dropdown rows read the active theme at paint time.
 * The popup list otherwise keeps the previous theme's text color after a switch.
 */
public class ThemeComboBoxRenderer extends DefaultListCellRenderer {

    public static void install(JComboBox<?> combo) {
        if (combo == null) {
            return;
        }
        ListCellRenderer<?> renderer = combo.getRenderer();
        if (renderer instanceof ThemeComboBoxRenderer) {
            syncPopup(combo);
            return;
        }
        if (renderer != null && !(renderer instanceof DefaultListCellRenderer)) {
            syncPopup(combo);
            return;
        }
        combo.setRenderer(new ThemeComboBoxRenderer());
        syncPopup(combo);
    }

    static void syncPopup(JComboBox<?> combo) {
        if (combo.getAccessibleContext().getAccessibleChild(0) instanceof BasicComboPopup popup) {
            JList<?> list = popup.getList();
            Color popupBg = color("ComboBox.popupBackground", "List.background");
            Color popupFg = color("ComboBox.foreground", "List.foreground");
            list.setBackground(popupBg);
            list.setForeground(popupFg);
            list.setSelectionBackground(color("ComboBox.selectionBackground", "List.selectionBackground"));
            list.setSelectionForeground(color("ComboBox.selectionForeground", "List.selectionForeground"));
            popup.setBackground(popupBg);
        }
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                  boolean isSelected, boolean cellHasFocus) {
        super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
        boolean inPopup = index >= 0;
        boolean highlighted = inPopup && (isSelected || cellHasFocus);
        Color background;
        Color foreground;
        if (!list.isEnabled()) {
            background = color("ComboBox.disabledBackground", "ComboBox.background");
            foreground = color("ComboBox.disabledForeground", "ComboBox.foreground");
        } else if (highlighted) {
            background = color("ComboBox.selectionBackground", "List.selectionBackground");
            foreground = color("ComboBox.selectionForeground", "List.selectionForeground");
        } else if (inPopup) {
            background = color("ComboBox.popupBackground", "List.background");
            foreground = color("ComboBox.foreground", "List.foreground");
        } else {
            background = color("ComboBox.background", "List.background");
            foreground = color("ComboBox.foreground", "List.foreground");
        }
        if (background != null) {
            setBackground(background);
        }
        if (foreground != null) {
            setForeground(foreground);
        }
        setOpaque(true);
        return this;
    }

    private static Color color(String key, String fallback) {
        Color color = UIManager.getColor(key);
        return color != null ? color : UIManager.getColor(fallback);
    }
}
