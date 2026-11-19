package com.aitestpro.desktop.ui.navigation;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionListener;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Left navigation rail for AI TestPro.
 */
public class SidebarPanel extends JPanel {

    private final Map<AppScreen, JButton> buttons = new EnumMap<>(AppScreen.class);
    private AppScreen active = AppScreen.DASHBOARD;

    public SidebarPanel(Consumer<AppScreen> onNavigate) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(AppColors.SIDEBAR_BG);
        setPreferredSize(new Dimension(240, 0));
        setBorder(BorderFactory.createEmptyBorder(24, 16, 24, 16));

        JLabel brand = new JLabel("AI TestPro");
        brand.setForeground(Color.WHITE);
        brand.setFont(brand.getFont().deriveFont(Font.BOLD, 22f));
        brand.setAlignmentX(LEFT_ALIGNMENT);
        add(brand);

        JLabel tagline = new JLabel("QA Automation Platform");
        tagline.setForeground(AppColors.SIDEBAR_MUTED);
        tagline.setFont(tagline.getFont().deriveFont(Font.PLAIN, 12f));
        tagline.setBorder(BorderFactory.createEmptyBorder(4, 0, 28, 0));
        tagline.setAlignmentX(LEFT_ALIGNMENT);
        add(tagline);

        for (AppScreen screen : AppScreen.values()) {
            JButton button = createNavButton(screen, e -> onNavigate.accept(screen));
            buttons.put(screen, button);
            add(button);
            add(Box.createVerticalStrut(6));
        }

        add(Box.createVerticalGlue());

        JLabel hint = new JLabel("<html>Demo UI — approve each<br>screen before we continue</html>");
        hint.setForeground(AppColors.SIDEBAR_MUTED);
        hint.setFont(hint.getFont().deriveFont(11f));
        hint.setAlignmentX(LEFT_ALIGNMENT);
        add(hint);

        highlight(AppScreen.DASHBOARD);
    }

    private JButton createNavButton(AppScreen screen, ActionListener listener) {
        JButton button = new JButton(screen.getLabel());
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setHorizontalAlignment(JButton.LEFT);
        button.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        button.setFont(button.getFont().deriveFont(Font.PLAIN, 14f));
        button.addActionListener(listener);

        if (!screen.isImplemented()) {
            button.setToolTipText("Coming next — after you approve the current screen");
        }
        return button;
    }

    public void highlight(AppScreen screen) {
        this.active = screen;
        for (Map.Entry<AppScreen, JButton> entry : buttons.entrySet()) {
            boolean selected = entry.getKey() == active;
            JButton button = entry.getValue();
            if (selected) {
                button.setBackground(AppColors.SIDEBAR_ACTIVE);
                button.setForeground(Color.WHITE);
            } else {
                button.setBackground(AppColors.SIDEBAR_BG);
                button.setForeground(AppColors.SIDEBAR_TEXT);
            }
            button.setOpaque(true);
            button.setBorderPainted(false);
        }
        repaint();
    }
}
