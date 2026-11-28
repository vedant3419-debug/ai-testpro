package com.aitestpro.desktop.ui.splash;

import com.aitestpro.desktop.ui.components.AppLogoIcon;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;

/**
 * One-shot launch splash: centered logo only, theme-matched background.
 * Does not participate in Log In / Sign Up navigation.
 */
public class SplashFrame extends JFrame {

    private static final int DISPLAY_MS = 1000;

    public SplashFrame() {
        super();
        setUndecorated(true);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setResizable(false);
        setAlwaysOnTop(true);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(AppColors.CONTENT_BG);
        root.setPreferredSize(new Dimension(320, 320));

        JLabel logo = new JLabel(new AppLogoIcon(112));
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        logo.setOpaque(false);
        root.add(logo, BorderLayout.CENTER);

        setContentPane(root);
        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Shows this splash for about one second, then runs {@code afterSplash} on the EDT.
     * The caller is responsible for disposing this frame when opening the next screen.
     */
    public void showThen(Runnable afterSplash) {
        setVisible(true);
        Timer timer = new Timer(DISPLAY_MS, e -> {
            ((Timer) e.getSource()).stop();
            afterSplash.run();
        });
        timer.setRepeats(false);
        timer.start();
    }
}
