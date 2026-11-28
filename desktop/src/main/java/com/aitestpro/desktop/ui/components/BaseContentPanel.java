package com.aitestpro.desktop.ui.components;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Font;

public abstract class BaseContentPanel extends JPanel {

    private final JLabel titleLabel = new JLabel();
    private final JLabel subtitleLabel = new JLabel();

    protected BaseContentPanel() {
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        add(buildHeader(), BorderLayout.NORTH);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 28f));
        titleLabel.setForeground(AppColors.TEXT_PRIMARY);
        titleLabel.setText(buildHeaderTitle());
        subtitleLabel.setFont(subtitleLabel.getFont().deriveFont(14f));
        subtitleLabel.setForeground(AppColors.TEXT_SECONDARY);
        subtitleLabel.setBorder(BorderFactory.createEmptyBorder(6, 0, 12, 0));
        subtitleLabel.setText(buildHeaderSubtitle());
        header.add(titleLabel);
        header.add(subtitleLabel);
        return header;
    }

    protected abstract String buildHeaderTitle();

    protected String buildHeaderSubtitle() {
        return " ";
    }

    protected void setSubtitle(String text) {
        subtitleLabel.setText(text == null ? " " : text);
    }

    public void onActivated() {
        // default no-op
    }
}
