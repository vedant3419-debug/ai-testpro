package com.aitestpro.desktop.ui;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.ui.aigenerator.AiGeneratorPanel;
import com.aitestpro.desktop.ui.automation.AutomationPanel;
import com.aitestpro.desktop.ui.bugs.BugsPanel;
import com.aitestpro.desktop.ui.dashboard.DashboardPanel;
import com.aitestpro.desktop.ui.datamanagement.DataManagementPanel;
import com.aitestpro.desktop.ui.navigation.AppScreen;
import com.aitestpro.desktop.ui.navigation.SidebarPanel;
import com.aitestpro.desktop.ui.projects.ProjectsPanel;
import com.aitestpro.desktop.ui.reports.ReportsPanel;
import com.aitestpro.desktop.ui.requirements.RequirementsPanel;
import com.aitestpro.desktop.ui.sessions.TestingSessionPanel;
import com.aitestpro.desktop.ui.settings.SettingsPanel;
import com.aitestpro.desktop.ui.testcases.TestCasesPanel;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.aitestpro.desktop.ui.theme.ThemeManager;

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
 */
public class MainFrame extends JFrame {

    private static final String BACKEND_URL = "http://localhost:8080";

    private final SidebarPanel sidebar;
    private final JPanel contentHost;
    private final CardLayout cardLayout = new CardLayout();
    private final Map<AppScreen, JPanel> screens = new EnumMap<>(AppScreen.class);
    private AppScreen currentScreen = AppScreen.DATA_MANAGEMENT;

    public MainFrame() {
        super("AI TestPro");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 720));
        setLocationRelativeTo(null);
        setAlwaysOnTop(true);

        BackendApiClient apiClient = new BackendApiClient(BACKEND_URL);

        sidebar = new SidebarPanel(this::showScreen);
        contentHost = new JPanel(cardLayout);
        contentHost.setBackground(AppColors.CONTENT_BG);

        screens.put(AppScreen.DASHBOARD, new DashboardPanel(apiClient));
        screens.put(AppScreen.PROJECTS, new ProjectsPanel(apiClient));
        screens.put(AppScreen.TESTING_SESSIONS, new TestingSessionPanel(apiClient));
        screens.put(AppScreen.REQUIREMENTS, new RequirementsPanel());
        screens.put(AppScreen.AI_GENERATOR, new AiGeneratorPanel());
        screens.put(AppScreen.TEST_CASES, new TestCasesPanel());
        screens.put(AppScreen.AUTOMATION, new AutomationPanel(apiClient));
        screens.put(AppScreen.BUGS, new BugsPanel());
        screens.put(AppScreen.REPORTS, new ReportsPanel());
        screens.put(AppScreen.DATA_MANAGEMENT, new DataManagementPanel(apiClient));
        screens.put(AppScreen.SETTINGS, new SettingsPanel());

        for (Map.Entry<AppScreen, JPanel> entry : screens.entrySet()) {
            contentHost.add(entry.getValue(), entry.getKey().name());
        }

        JPanel root = new JPanel(new BorderLayout());
        root.add(sidebar, BorderLayout.WEST);
        root.add(contentHost, BorderLayout.CENTER);
        setContentPane(root);

        ThemeManager.addListener(mode -> {
            contentHost.setBackground(AppColors.CONTENT_BG);
            sidebar.setBackground(AppColors.SIDEBAR_BG);
            sidebar.highlight(currentScreen);
            repaint();
        });

        showScreen(AppScreen.DATA_MANAGEMENT);
        pack();
        setExtendedState(getExtendedState() | JFrame.MAXIMIZED_BOTH);
    }

    private void showScreen(AppScreen screen) {
        currentScreen = screen;
        sidebar.highlight(screen);
        cardLayout.show(contentHost, screen.name());
    }
}
