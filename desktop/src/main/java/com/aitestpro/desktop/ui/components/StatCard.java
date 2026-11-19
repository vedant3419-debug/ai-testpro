package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * Small metric card used on the dashboard.
 */
public class StatCard extends JPanel {

    public StatCard(String title, String value, String footnote, Color accent) {
        setLayout(new BorderLayout(0, 8));
        setBackground(AppColors.CARD_BG);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                new EmptyBorder(18, 18, 18, 18)
        ));
        setPreferredSize(new Dimension(200, 120));

        JLabel titleLabel = new JLabel(title.toUpperCase());
        titleLabel.setForeground(AppColors.TEXT_SECONDARY);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 11f));

        JLabel valueLabel = new JLabel(value);
        valueLabel.setForeground(AppColors.TEXT_PRIMARY);
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 28f));

        JLabel footLabel = new JLabel(footnote);
        footLabel.setForeground(accent);
        footLabel.setFont(footLabel.getFont().deriveFont(Font.PLAIN, 12f));

        JPanel text = new JPanel(new GridLayout(3, 1, 0, 4));
        text.setOpaque(false);
        text.add(titleLabel);
        text.add(valueLabel);
        text.add(footLabel);
        add(text, BorderLayout.CENTER);
    }
}
