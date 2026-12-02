package com.aitestpro.desktop.ui.navigation;

import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.ui.components.AppIcons;
import com.aitestpro.desktop.ui.components.UiKit;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

/**
 * Professional collapsible sidebar with icons and a single selection accent.
 */
public class SidebarPanel extends JPanel {

    private static final Preferences PREFS = Preferences.userRoot().node("com/aitestpro/desktop/ui");
    private static final String KEY_COLLAPSED = "sidebarCollapsed";
    private static final int EXPANDED_W = 248;
    private static final int COLLAPSED_W = 68;

    private final Map<AppScreen, JButton> buttons = new EnumMap<>(AppScreen.class);
    private AppScreen active = AppScreen.DASHBOARD;
    private Runnable onSignOut;
    private final JLabel userLabel = new JLabel("Signed in");
    private final JLabel brand = new JLabel("AI TestPro");
    private final JLabel tagline = new JLabel("Test management");
    private final JButton collapseBtn = new JButton();
    private final JButton signOut = new JButton("Sign Out");
    private final JPanel navList = new JPanel();
    private boolean collapsed = PREFS.getBoolean(KEY_COLLAPSED, false);

    public SidebarPanel(Consumer<AppScreen> onNavigate) {
        setLayout(new BorderLayout());
        setBackground(AppColors.SIDEBAR_BG);
        setOpaque(true);
        applyWidth();

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(BorderFactory.createEmptyBorder(18, 14, 10, 14));

        JPanel brandRow = new JPanel(new BorderLayout(10, 0));
        brandRow.setOpaque(false);
        brandRow.setAlignmentX(LEFT_ALIGNMENT);
        brandRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        JLabel logo = new JLabel("ATP", javax.swing.SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.ACCENT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        logo.setForeground(Color.WHITE);
        logo.setFont(logo.getFont().deriveFont(Font.BOLD, 12f));
        logo.setPreferredSize(new Dimension(36, 36));
        logo.setOpaque(false);

        brand.setForeground(Color.WHITE);
        brand.setFont(brand.getFont().deriveFont(Font.BOLD, 17f));
        tagline.setForeground(AppColors.SIDEBAR_MUTED);
        tagline.setFont(tagline.getFont().deriveFont(Font.PLAIN, 11f));

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        brandText.add(brand);
        brandText.add(tagline);

        brandRow.add(logo, BorderLayout.WEST);
        brandRow.add(brandText, BorderLayout.CENTER);

        collapseBtn.setAlignmentX(LEFT_ALIGNMENT);
        collapseBtn.setFocusPainted(false);
        collapseBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        collapseBtn.setBackground(AppColors.SIDEBAR_HOVER);
        collapseBtn.setForeground(AppColors.SIDEBAR_TEXT);
        collapseBtn.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        collapseBtn.setOpaque(true);
        collapseBtn.setBorderPainted(false);
        collapseBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        collapseBtn.addActionListener(e -> setCollapsed(!collapsed));

        header.add(brandRow);
        header.add(Box.createVerticalStrut(12));
        header.add(collapseBtn);

        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(BorderFactory.createEmptyBorder(4, 8, 8, 8));

        for (AppScreen screen : AppScreen.values()) {
            if (!screen.isInSidebar()) {
                continue;
            }
            if (UserSession.isDeveloper()
                    && (screen == AppScreen.TEST_CASES || screen == AppScreen.REPORTS)) {
                continue;
            }
            if (screen == AppScreen.USER_LOGINS && !UserSession.isAdmin()) {
                continue;
            }
            JButton button = createNavButton(screen, e -> onNavigate.accept(screen));
            buttons.put(screen, button);
            navList.add(button);
            navList.add(Box.createVerticalStrut(3));
        }

        JScrollPane navScroll = new JScrollPane(navList);
        navScroll.setBorder(null);
        navScroll.setOpaque(false);
        navScroll.getViewport().setOpaque(false);
        navScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        navScroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(255, 255, 255, 28)),
                BorderFactory.createEmptyBorder(12, 12, 16, 12)
        ));
        refreshUserLabel();
        userLabel.setAlignmentX(LEFT_ALIGNMENT);
        footer.add(userLabel);
        footer.add(Box.createVerticalStrut(8));

        signOut.setAlignmentX(LEFT_ALIGNMENT);
        signOut.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        signOut.setFocusPainted(false);
        signOut.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        signOut.setBorderPainted(false);
        signOut.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        paintChromeButton(signOut, AppColors.SIDEBAR_HOVER, Color.WHITE);
        signOut.addActionListener(e -> {
            if (onSignOut != null) {
                onSignOut.run();
            }
        });
        footer.add(signOut);

        add(header, BorderLayout.NORTH);
        add(navScroll, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        applyCollapsedChrome();
        highlight(AppScreen.PROJECTS);
    }

    public void setOnSignOut(Runnable onSignOut) {
        this.onSignOut = onSignOut;
    }

    public boolean isCollapsed() {
        return collapsed;
    }

    public void setCollapsed(boolean collapsed) {
        this.collapsed = collapsed;
        PREFS.putBoolean(KEY_COLLAPSED, collapsed);
        applyWidth();
        applyCollapsedChrome();
        highlight(active);
        revalidate();
        repaint();
    }

    private void applyWidth() {
        int w = collapsed ? COLLAPSED_W : EXPANDED_W;
        setPreferredSize(new Dimension(w, 0));
        setMinimumSize(new Dimension(w, 0));
        setMaximumSize(new Dimension(w, Integer.MAX_VALUE));
    }

    private void applyCollapsedChrome() {
        brand.setVisible(!collapsed);
        tagline.setVisible(!collapsed);
        userLabel.setVisible(!collapsed);
        signOut.setText(collapsed ? "Out" : "Sign Out");
        paintChromeButton(signOut, AppColors.SIDEBAR_HOVER, Color.WHITE);
        signOut.setToolTipText("Sign Out");
        collapseBtn.setIcon(AppIcons.of(collapsed ? AppIcons.Kind.EXPAND : AppIcons.Kind.COLLAPSE, 14, AppColors.SIDEBAR_TEXT));
        collapseBtn.setText(collapsed ? "" : " Collapse menu");
        collapseBtn.setToolTipText(collapsed ? "Expand sidebar" : "Collapse sidebar");
        for (Map.Entry<AppScreen, JButton> e : buttons.entrySet()) {
            JButton b = e.getValue();
            b.setText(collapsed ? "" : e.getKey().getLabel());
            b.setToolTipText(e.getKey().getLabel());
            b.setHorizontalAlignment(collapsed ? JButton.CENTER : JButton.LEFT);
        }
    }

    private void refreshUserLabel() {
        if (UserSession.isSignedIn()) {
            userLabel.setText("<html><div style='color:#FFFFFF;font-weight:700'>"
                    + escape(UserSession.getFullName())
                    + "</div><div style='color:#A3BEE2;margin-top:2px'>"
                    + escape(UserSession.getUsername())
                    + " · " + escape(UserSession.getRoleLabel())
                    + "</div></html>");
        } else {
            userLabel.setText("Signed in");
            userLabel.setForeground(Color.WHITE);
        }
    }

    private static String escape(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private JButton createNavButton(AppScreen screen, ActionListener listener) {
        JButton button = new JButton(screen.getLabel(), AppIcons.forScreen(screen));
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        button.setPreferredSize(new Dimension(200, 44));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setHorizontalAlignment(JButton.LEFT);
        button.setIconTextGap(12);
        button.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        button.setFont(button.getFont().deriveFont(Font.PLAIN, 13.5f));
        button.addActionListener(listener);
        return button;
    }

    public void highlight(AppScreen screen) {
        this.active = screen.isInSidebar() ? screen : AppScreen.PROJECTS;
        setBackground(AppColors.SIDEBAR_BG);
        refreshUserLabel();
        paintChromeButton(signOut, AppColors.SIDEBAR_HOVER, Color.WHITE);
        paintChromeButton(collapseBtn, AppColors.SIDEBAR_HOVER, AppColors.SIDEBAR_TEXT);
        for (Map.Entry<AppScreen, JButton> entry : buttons.entrySet()) {
            boolean selected = entry.getKey() == active;
            JButton button = entry.getValue();
            button.setIcon(selected ? AppIcons.forScreenActive(entry.getKey()) : AppIcons.forScreen(entry.getKey()));
            if (selected) {
                paintChromeButton(button, AppColors.SIDEBAR_ACTIVE, Color.WHITE);
                button.setFont(button.getFont().deriveFont(Font.BOLD, 13.5f));
                button.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 4, 0, 0, Color.WHITE),
                        BorderFactory.createEmptyBorder(10, collapsed ? 8 : 10, 10, collapsed ? 8 : 12)
                ));
            } else {
                paintChromeButton(button, AppColors.SIDEBAR_BG, AppColors.SIDEBAR_TEXT);
                button.setFont(button.getFont().deriveFont(Font.PLAIN, 13.5f));
                button.setBorder(BorderFactory.createEmptyBorder(10, collapsed ? 8 : 14, 10, collapsed ? 8 : 12));
            }
            button.setOpaque(true);
            button.setContentAreaFilled(true);
            button.setBorderPainted(true);
        }
        repaint();
    }

    /** Always a dark sidebar control with light text, in both Light and Dark Mode. */
    private static void paintChromeButton(JButton button, Color background, Color foreground) {
        UiKit.applyButtonColors(button, background, foreground);
    }
}
