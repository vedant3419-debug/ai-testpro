package com.aitestpro.desktop.ui;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.ui.components.ComingSoonPanel;
import com.aitestpro.desktop.ui.dashboard.DashboardPanel;
import com.aitestpro.desktop.ui.navigation.AppScreen;
import com.aitestpro.desktop.ui.navigation.SidebarPanel;
import com.aitestpro.desktop.ui.aigenerator.AiGeneratorPanel;
import com.aitestpro.desktop.ui.projects.ProjectsPanel;
import com.aitestpro.desktop.ui.requirements.RequirementsPanel;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.util.EnumMap;
import java.util.Map;

/**
 * Main application shell: sidebar + content area.
 * Interactive workflow: build and approve one screen at a time.
 */
public class MainFrame extends JFrame {

    private static final String BACKEND_URL = "http://localhost:8080";

    private final SidebarPanel sidebar;
    private final JPanel contentHost;
    private final CardLayout cardLayout = new CardLayout();
    private final Map<AppScreen, JPanel> screens = new EnumMap<>(AppScreen.class);

    public MainFrame() {
        super("AI TestPro");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 720));
        setLocationRelativeTo(null);
        setAlwaysOnTop(true); // keep visible above Cursor while we design together

        BackendApiClient apiClient = new BackendApiClient(BACKEND_URL);

        sidebar = new SidebarPanel(this::showScreen);
        contentHost = new JPanel(cardLayout);
        contentHost.setBackground(AppColors.CONTENT_BG);

        screens.put(AppScreen.DASHBOARD, new DashboardPanel(apiClient));
        screens.put(AppScreen.PROJECTS, new ProjectsPanel());
        screens.put(AppScreen.REQUIREMENTS, new RequirementsPanel());
        screens.put(AppScreen.AI_GENERATOR, new AiGeneratorPanel());
        for (AppScreen screen : AppScreen.values()) {
            if (screens.containsKey(screen)) {
                continue;
            }
            screens.put(screen, new ComingSoonPanel(screen));
        }
        for (Map.Entry<AppScreen, JPanel> entry : screens.entrySet()) {
            contentHost.add(entry.getValue(), entry.getKey().name());
        }

        JPanel root = new JPanel(new BorderLayout());
        root.add(sidebar, BorderLayout.WEST);
        root.add(contentHost, BorderLayout.CENTER);
        setContentPane(root);

        showScreen(AppScreen.AI_GENERATOR);
        pack();
        setExtendedState(getExtendedState() | JFrame.MAXIMIZED_BOTH);
    }

    private void showScreen(AppScreen screen) {
        sidebar.highlight(screen);
        cardLayout.show(contentHost, screen.name());
    }
}
