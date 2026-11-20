package com.aitestpro.desktop;

import com.aitestpro.desktop.ui.MainFrame;
import com.aitestpro.desktop.ui.theme.ThemeManager;

import javax.swing.SwingUtilities;

/**
 * Entry point for the AI TestPro Swing desktop client.
 */
public final class AiTestProDesktopApplication {

    private AiTestProDesktopApplication() {
    }

    public static void main(String[] args) {
        // Apply saved theme before any window is created
        ThemeManager.installAtStartup();

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
