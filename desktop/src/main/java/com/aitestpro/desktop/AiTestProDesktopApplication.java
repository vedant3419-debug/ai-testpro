package com.aitestpro.desktop;

import com.aitestpro.desktop.ui.MainFrame;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point for the AI TestPro Swing desktop client.
 *
 * OOP / Swing concepts:
 * - All UI creation happens on the Event Dispatch Thread (EDT) via {@link SwingUtilities#invokeLater}.
 * - FlatLaf replaces the default Look and Feel for a modern desktop appearance.
 */
public final class AiTestProDesktopApplication {

    private AiTestProDesktopApplication() {
        // Utility/entry class — prevent instantiation
    }

    public static void main(String[] args) {
        FlatLightLaf.setup();
        UIManager.put("Component.arc", 8);
        UIManager.put("Button.arc", 8);
        UIManager.put("TextComponent.arc", 8);

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
