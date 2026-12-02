package com.aitestpro.desktop.ui;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.ui.auth.LoginFrame;
import com.aitestpro.desktop.ui.admin.AdminUsersPanel;
import com.aitestpro.desktop.ui.dashboard.DashboardPanel;
import com.aitestpro.desktop.ui.datamanagement.DataManagementPanel;
import com.aitestpro.desktop.ui.navigation.AppScreen;
import com.aitestpro.desktop.ui.navigation.SidebarPanel;
import com.aitestpro.desktop.ui.project.ProjectWorkspacePanel;
import com.aitestpro.desktop.ui.projects.ProjectsPanel;
import com.aitestpro.desktop.ui.settings.SettingsPanel;
import com.aitestpro.desktop.ui.bugs.SidebarTrackBugsPanel;
import com.aitestpro.desktop.ui.connect.ConnectPanel;
import com.aitestpro.desktop.ui.dailyreports.DailyReportsPanel;
import com.aitestpro.desktop.ui.learn.LearnPanel;
import com.aitestpro.desktop.ui.reports.ReportsAnalyticsPanel;
import com.aitestpro.desktop.ui.testcases.SidebarSavedTestCasesPanel;
import com.aitestpro.desktop.ui.testcases.SidebarTestCasesPanel;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.aitestpro.desktop.ui.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.EnumMap;
import java.util.Map;

/**
 * Main shell after login. Sidebar: Dashboard, Projects, Test Case Ideas, Test Cases, Track Bugs,
 * Reports & Analytics, Learn, Reports, Connect, Settings. Opening a project shows the project workspace card.
 */
public class MainFrame extends JFrame {

    private final BackendApiClient apiClient;
    private final SidebarPanel sidebar;
    private final JPanel contentHost;
    private final CardLayout cardLayout = new CardLayout();
    private final Map<AppScreen, java.awt.Container> screens = new EnumMap<>(AppScreen.class);
    private final ProjectWorkspacePanel workspacePanel;
    private final ProjectsPanel projectsPanel;
    private final SidebarTestCasesPanel testCasesPanel;
    private final SidebarSavedTestCasesPanel savedTestCasesPanel;
    private final SidebarTrackBugsPanel trackBugsPanel;
    private final ReportsAnalyticsPanel reportsAnalyticsPanel;
    private final LearnPanel learnPanel;
    private final DailyReportsPanel dailyReportsPanel;
    private final ConnectPanel connectPanel;
    private final JLabel topBarTitle = new JLabel("Projects");
    private final JLabel topBarMeta = new JLabel(" ");
    private AppScreen currentScreen = AppScreen.PROJECTS;

    public MainFrame(BackendApiClient apiClient) {
        this(apiClient, AppScreen.PROJECTS);
    }

    public MainFrame(BackendApiClient apiClient, AppScreen initialScreen) {
        super(UserSession.isSignedIn()
                ? "AI TestPro — " + UserSession.getFullName()
                : "AI TestPro");
        this.apiClient = apiClient;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 720));
        setLocationRelativeTo(null);
        // Always-on-top steals focus/cursor from other windows and can make
        // in-app mouse handling feel broken when the frame overlaps the IDE.
        setAlwaysOnTop(false);
        AppScreen start = resolveScreen(initialScreen == null ? AppScreen.PROJECTS : initialScreen);

        sidebar = new SidebarPanel(this::showScreen);
        sidebar.setOnSignOut(this::signOut);
        contentHost = new JPanel(cardLayout);
        contentHost.setBackground(AppColors.CONTENT_BG);
        contentHost.setOpaque(true);

        projectsPanel = new ProjectsPanel(apiClient, this::openProject);
        workspacePanel = new ProjectWorkspacePanel(apiClient, ignored -> showScreen(AppScreen.PROJECTS));
        testCasesPanel = new SidebarTestCasesPanel(apiClient);
        savedTestCasesPanel = new SidebarSavedTestCasesPanel(apiClient);
        trackBugsPanel = new SidebarTrackBugsPanel(apiClient);
        reportsAnalyticsPanel = new ReportsAnalyticsPanel(apiClient);
        learnPanel = new LearnPanel(apiClient);
        dailyReportsPanel = new DailyReportsPanel(apiClient);
        connectPanel = new ConnectPanel(apiClient);

        DashboardPanel dashboardPanel = new DashboardPanel(apiClient);
        dashboardPanel.setOnNewProject(() -> {
            showScreen(AppScreen.PROJECTS);
            projectsPanel.focusNewProject();
        });
        dashboardPanel.setNavigationHooks(
                () -> showScreen(AppScreen.PROJECTS),
                () -> showScreen(AppScreen.SAVED_TEST_CASES),
                () -> showScreen(AppScreen.TRACK_BUGS),
                () -> showScreen(AppScreen.REPORTS_ANALYTICS)
        );

        JTabbedPane settingsTabs = new JTabbedPane();
        settingsTabs.setBackground(AppColors.CONTENT_BG);
        settingsTabs.setOpaque(true);
        settingsTabs.setFocusable(true);
        settingsTabs.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 8, 8, 8));
        settingsTabs.addTab("Preferences", new SettingsPanel(apiClient, this::signOut));
        settingsTabs.addTab("Data Management", new DataManagementPanel(apiClient));

        screens.put(AppScreen.DASHBOARD, dashboardPanel);
        screens.put(AppScreen.PROJECTS, projectsPanel);
        screens.put(AppScreen.TEST_CASES, testCasesPanel);
        screens.put(AppScreen.SAVED_TEST_CASES, savedTestCasesPanel);
        screens.put(AppScreen.TRACK_BUGS, trackBugsPanel);
        screens.put(AppScreen.REPORTS_ANALYTICS, reportsAnalyticsPanel);
        screens.put(AppScreen.LEARN, learnPanel);
        screens.put(AppScreen.REPORTS, dailyReportsPanel);
        screens.put(AppScreen.CONNECT, connectPanel);
        screens.put(AppScreen.USER_LOGINS, new AdminUsersPanel(apiClient));
        screens.put(AppScreen.SETTINGS, settingsTabs);
        screens.put(AppScreen.PROJECT_WORKSPACE, workspacePanel);
        // Former Test Runs sidebar page redirects to Dashboard (see resolveScreen).

        for (Map.Entry<AppScreen, java.awt.Container> entry : screens.entrySet()) {
            contentHost.add(entry.getValue(), entry.getKey().name());
        }

        JPanel topBar = buildTopBar();
        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(AppColors.CONTENT_BG);
        center.add(topBar, BorderLayout.NORTH);
        center.add(contentHost, BorderLayout.CENTER);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(AppColors.SIDEBAR_BG);
        root.add(sidebar, BorderLayout.WEST);
        root.add(center, BorderLayout.CENTER);
        setContentPane(root);

        ThemeManager.addListener(mode -> {
            contentHost.setBackground(AppColors.CONTENT_BG);
            center.setBackground(AppColors.CONTENT_BG);
            topBar.setBackground(AppColors.CARD_BG);
            topBarTitle.setForeground(AppColors.TEXT_PRIMARY);
            topBarMeta.setForeground(AppColors.TEXT_SECONDARY);
            sidebar.setBackground(AppColors.SIDEBAR_BG);
            sidebar.highlight(currentScreen);
            repaint();
        });

        showScreen(start);
        pack();
        setExtendedState(getExtendedState() | JFrame.MAXIMIZED_BOTH);
    }

    private JPanel buildTopBar() {
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(AppColors.CARD_BG);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(12, 24, 12, 24)
        ));
        topBar.setPreferredSize(new Dimension(100, 56));

        topBarTitle.setFont(topBarTitle.getFont().deriveFont(Font.BOLD, 16f));
        topBarTitle.setForeground(AppColors.TEXT_PRIMARY);

        topBarMeta.setFont(topBarMeta.getFont().deriveFont(Font.PLAIN, 12.5f));
        topBarMeta.setForeground(AppColors.TEXT_SECONDARY);
        refreshTopBarMeta();

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        JLabel pill = new JLabel("  WORKSPACE  ");
        pill.setOpaque(true);
        pill.setBackground(AppColors.ACCENT_SOFT);
        pill.setForeground(AppColors.ACCENT);
        pill.setFont(pill.getFont().deriveFont(Font.BOLD, 10f));
        pill.setBorder(BorderFactory.createEmptyBorder(4, 2, 4, 2));
        left.add(pill);
        left.add(topBarTitle);

        topBar.add(left, BorderLayout.WEST);
        topBar.add(topBarMeta, BorderLayout.EAST);
        return topBar;
    }

    private void refreshTopBarMeta() {
        if (UserSession.isSignedIn()) {
            topBarMeta.setText(UserSession.getFullName() + "  ·  " + UserSession.getRoleLabel());
        } else {
            topBarMeta.setText(" ");
        }
    }

    public void openProject(long projectId) {
        workspacePanel.openProject(projectId);
        showScreen(AppScreen.PROJECT_WORKSPACE);
    }

    private void showScreen(AppScreen screen) {
        AppScreen target = resolveScreen(screen);
        currentScreen = target;
        sidebar.highlight(target);
        topBarTitle.setText(target.getLabel());
        refreshTopBarMeta();
        cardLayout.show(contentHost, target.name());
        java.awt.Container panel = screens.get(target);
        if (panel instanceof ProjectsPanel projects) {
            projects.onActivated();
        }
        if (panel instanceof DashboardPanel dashboard) {
            dashboard.onActivated();
        }
        if (panel instanceof SidebarTestCasesPanel testCases) {
            testCases.onActivated();
        }
        if (panel instanceof SidebarSavedTestCasesPanel savedCases) {
            savedCases.onActivated();
        }
        if (panel instanceof SidebarTrackBugsPanel trackBugs) {
            trackBugs.onActivated();
        }
        if (panel instanceof ReportsAnalyticsPanel reports) {
            reports.onActivated();
        }
        if (panel instanceof LearnPanel learn) {
            learn.onActivated();
        }
        if (panel instanceof DailyReportsPanel dailyReports) {
            dailyReports.onActivated();
        }
        if (panel instanceof ConnectPanel connect) {
            connect.onActivated();
        }
    }

    /** Removed Test Runs sidebar page → Dashboard; keep Test Case Ideas and other screens. */
    private static AppScreen resolveScreen(AppScreen screen) {
        if (screen == null || screen == AppScreen.TEST_RUNS) {
            return AppScreen.DASHBOARD;
        }
        if (com.aitestpro.desktop.session.UserSession.isDeveloper()
                && (screen == AppScreen.TEST_CASES || screen == AppScreen.REPORTS)) {
            return AppScreen.CONNECT;
        }
        if (!screen.isInSidebar() && screen != AppScreen.PROJECT_WORKSPACE) {
            return AppScreen.DASHBOARD;
        }
        return screen;
    }

    private void signOut() {
        try {
            apiClient.logout();
        } catch (Exception ignored) {
            // Local clear still proceeds if the server revoke fails.
        }
        UserSession.clear();
        dispose();
        LoginFrame login = new LoginFrame(apiClient);
        login.setVisible(true);
    }
}
