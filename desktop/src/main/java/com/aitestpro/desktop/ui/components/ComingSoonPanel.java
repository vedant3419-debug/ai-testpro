package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.ui.navigation.AppScreen;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;

/**
 * Placeholder shown for screens we have not built yet.
 */
public class ComingSoonPanel extends JPanel {

    public ComingSoonPanel(AppScreen screen) {
        setLayout(new GridBagLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(40, 40, 40, 40));

        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(32, 36, 32, 36)
        ));

        JLabel title = new JLabel(screen.getLabel());
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JLabel body = new JLabel("<html>This screen is next in our interactive build.<br>"
                + "Approve the Dashboard first, then we will design this page together.</html>");
        body.setFont(body.getFont().deriveFont(14f));
        body.setForeground(AppColors.TEXT_SECONDARY);

        card.add(title, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();
        add(card, gbc);
    }
}
