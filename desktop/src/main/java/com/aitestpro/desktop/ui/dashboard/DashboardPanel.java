package com.aitestpro.desktop.ui.dashboard;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.BackendStatus;
import com.aitestpro.desktop.api.DashboardStatsDto;
import com.aitestpro.desktop.api.HealthCheckResult;
import com.aitestpro.desktop.ui.components.AppIcons;
import com.aitestpro.desktop.ui.components.StatCard;
import com.aitestpro.desktop.ui.components.UiKit;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * Testing analytics dashboard — live MySQL counts via Spring Boot.
 */
public class DashboardPanel extends JPanel {

    private final BackendApiClient apiClient;
    private final JLabel backendStatusLabel;
    private final JLabel subtitle;
    private final JLabel recentTitle;
    private final JButton refreshHealthButton;
    private final JButton refreshStatsButton;
    private final JButton newProjectButton;
    private Runnable onNewProject;
    private Runnable onOpenProjects;
    private Runnable onOpenTestCases;
    private Runnable onOpenBugs;
    private Runnable onOpenAnalytics;

    private final StatCard projectsCard;
    private final StatCard requirementsCard;
    private final StatCard testCasesCard;
    private final StatCard passedCard;
    private final StatCard failedCard;
    private final StatCard skippedCard;
    private final StatCard defectsCard;

    private final DefaultTableModel recentModel;
    private final JPanel recentBody;
    private final CardLayout recentCards = new CardLayout();
    private final JLabel emptyRecentLabel;
    private final JTable recentTable;

    public DashboardPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout(0, 0));
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JPanel header = UiKit.pageHeader("Dashboard", "Overview of testing activity · live MySQL");
        subtitle = new JLabel("Overview of testing activity · live MySQL");
        subtitle.setVisible(false);

        JPanel healthBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        healthBox.setOpaque(false);
        backendStatusLabel = new JLabel("Backend: checking...");
        backendStatusLabel.setFont(backendStatusLabel.getFont().deriveFont(Font.BOLD, 12f));
        refreshHealthButton = UiKit.secondaryButton("Refresh health");
        refreshStatsButton = UiKit.secondaryButton("Refresh stats");
        newProjectButton = UiKit.primaryButton("New Project");
        refreshHealthButton.addActionListener(e -> checkBackendHealth());
        refreshStatsButton.addActionListener(e -> reloadStats());
        newProjectButton.addActionListener(e -> {
            if (onNewProject != null) {
                onNewProject.run();
            }
        });
        healthBox.add(backendStatusLabel);
        healthBox.add(refreshStatsButton);
        healthBox.add(refreshHealthButton);
        healthBox.add(newProjectButton);
        header.add(healthBox, BorderLayout.EAST);

        JPanel stats = new JPanel(new GridLayout(2, 4, 14, 14));
        stats.setOpaque(false);
        stats.setBorder(BorderFactory.createEmptyBorder(4, 0, 20, 0));

        projectsCard = new StatCard("Projects", "0", "Open projects", AppColors.ACCENT,
                AppIcons.of(AppIcons.Kind.PROJECTS, 16, AppColors.ACCENT));
        requirementsCard = new StatCard("Requirements", "0", "Linked specs", AppColors.ACCENT,
                AppIcons.of(AppIcons.Kind.REQUIREMENTS, 16, AppColors.ACCENT));
        testCasesCard = new StatCard("Test Cases", "0", "Saved cases", AppColors.ACCENT,
                AppIcons.of(AppIcons.Kind.CASES, 16, AppColors.ACCENT));
        defectsCard = new StatCard("Open Defects", "0", "Needs attention", AppColors.DANGER,
                AppIcons.of(AppIcons.Kind.DEFECTS, 16, AppColors.DANGER));
        passedCard = new StatCard("Passed", "0", "Latest PASS", AppColors.SUCCESS,
                AppIcons.of(AppIcons.Kind.PASSED, 16, AppColors.SUCCESS));
        failedCard = new StatCard("Failed", "0", "Latest FAIL", AppColors.DANGER,
                AppIcons.of(AppIcons.Kind.FAILED, 16, AppColors.DANGER));
        skippedCard = new StatCard("Skipped", "0", "Skipped / blocked", AppColors.WARNING,
                AppIcons.of(AppIcons.Kind.SKIPPED, 16, AppColors.WARNING));

        projectsCard.setOnClick(() -> run(onOpenProjects));
        requirementsCard.setOnClick(() -> run(onOpenProjects));
        testCasesCard.setOnClick(() -> run(onOpenTestCases));
        defectsCard.setOnClick(() -> run(onOpenBugs));
        passedCard.setOnClick(() -> run(onOpenAnalytics));
        failedCard.setOnClick(() -> run(onOpenAnalytics));
        skippedCard.setOnClick(() -> run(onOpenAnalytics));

        stats.add(projectsCard);
        stats.add(requirementsCard);
        stats.add(testCasesCard);
        stats.add(defectsCard);
        stats.add(passedCard);
        stats.add(failedCard);
        stats.add(skippedCard);

        JPanel recentCard = UiKit.card(null);
        recentCard.setLayout(new BorderLayout(0, 12));

        recentTitle = new JLabel("Recent test executions");
        recentTitle.setFont(recentTitle.getFont().deriveFont(Font.BOLD, 15f));
        recentTitle.setForeground(AppColors.TEXT_PRIMARY);

        String[] columns = {"Run ID", "Project", "Suite", "Result", "Duration", "When"};
        recentModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        recentTable = new JTable(recentModel);
        UiKit.styleTableDefaults(recentTable);
        recentTable.setFillsViewportHeight(true);
        recentTable.getTableHeader().setReorderingAllowed(false);
        recentTable.getColumnModel().getColumn(0).setPreferredWidth(80);
        recentTable.getColumnModel().getColumn(0).setMaxWidth(100);
        recentTable.getColumnModel().getColumn(1).setPreferredWidth(220);
        recentTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        recentTable.getColumnModel().getColumn(3).setPreferredWidth(90);
        recentTable.getColumnModel().getColumn(4).setPreferredWidth(80);
        recentTable.getColumnModel().getColumn(5).setPreferredWidth(140);
        recentTable.setDefaultRenderer(Object.class, new TooltipCellRenderer());

        JScrollPane tableScroll = UiKit.scroll(recentTable);
        tableScroll.setPreferredSize(new Dimension(100, 220));

        emptyRecentLabel = new JLabel("No testing activities yet. Click New Project to get started.");
        emptyRecentLabel.setForeground(AppColors.TEXT_SECONDARY);
        emptyRecentLabel.setFont(emptyRecentLabel.getFont().deriveFont(14f));
        emptyRecentLabel.setHorizontalAlignment(JLabel.CENTER);
        emptyRecentLabel.setBorder(BorderFactory.createEmptyBorder(40, 20, 40, 20));

        recentBody = new JPanel(recentCards);
        recentBody.setOpaque(false);
        recentBody.add(emptyRecentLabel, "empty");
        recentBody.add(tableScroll, "table");
        recentCards.show(recentBody, "empty");

        recentCard.add(recentTitle, BorderLayout.NORTH);
        recentCard.add(recentBody, BorderLayout.CENTER);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        header.setAlignmentX(LEFT_ALIGNMENT);
        stats.setAlignmentX(LEFT_ALIGNMENT);
        recentCard.setAlignmentX(LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        stats.setMinimumSize(new Dimension(0, 310));
        stats.setPreferredSize(new Dimension(100, 318));
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 340));
        recentCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        center.add(header);
        center.add(stats);
        center.add(recentCard);
        center.add(Box.createVerticalGlue());

        JScrollPane pageScroll = new JScrollPane(center);
        pageScroll.setBorder(null);
        pageScroll.getVerticalScrollBar().setUnitIncrement(20);
        pageScroll.setOpaque(false);
        pageScroll.getViewport().setOpaque(false);
        add(pageScroll, BorderLayout.CENTER);

        checkBackendHealth();
        reloadStats();
    }

    public void setOnNewProject(Runnable onNewProject) {
        this.onNewProject = onNewProject;
    }

    public void setNavigationHooks(
            Runnable openProjects,
            Runnable openTestCases,
            Runnable openBugs,
            Runnable openAnalytics
    ) {
        this.onOpenProjects = openProjects;
        this.onOpenTestCases = openTestCases;
        this.onOpenBugs = openBugs;
        this.onOpenAnalytics = openAnalytics;
    }

    public void onActivated() {
        checkBackendHealth();
        reloadStats();
    }

    private static void run(Runnable r) {
        if (r != null) {
            r.run();
        }
    }

    private void reloadStats() {
        refreshStatsButton.setEnabled(false);
        subtitle.setText("Loading stats from MySQL...");
        SwingWorker<DashboardStatsDto, Void> worker = new SwingWorker<>() {
            @Override
            protected DashboardStatsDto doInBackground() throws Exception {
                return apiClient.getDashboardStats();
            }

            @Override
            protected void done() {
                refreshStatsButton.setEnabled(true);
                try {
                    applyStats(get());
                    subtitle.setText("Overview of testing activity · live MySQL (ai_testpro)");
                } catch (Exception ex) {
                    subtitle.setText("Could not load dashboard stats");
                    Throwable t = ex;
                    while (t.getCause() != null) {
                        t = t.getCause();
                    }
                    String msg = t instanceof ApiException apiEx ? apiEx.getMessage() : String.valueOf(t.getMessage());
                    recentTitle.setText("Recent test executions · " + msg);
                    recentTitle.setForeground(AppColors.DANGER);
                }
            }
        };
        worker.execute();
    }

    private void applyStats(DashboardStatsDto stats) {
        projectsCard.setValue(String.valueOf(stats.getProjects()));
        requirementsCard.setValue(String.valueOf(stats.getRequirements()));
        testCasesCard.setValue(String.valueOf(stats.getTestCases()));
        passedCard.setValue(String.valueOf(stats.getPassed()));
        failedCard.setValue(String.valueOf(stats.getFailed()));
        skippedCard.setValue(String.valueOf(stats.getSkipped()));
        defectsCard.setValue(String.valueOf(stats.getOpenDefects()));

        recentModel.setRowCount(0);
        if (stats.getRecentExecutions().isEmpty()) {
            recentTitle.setText("Recent test executions");
            recentTitle.setForeground(AppColors.TEXT_PRIMARY);
            recentCards.show(recentBody, "empty");
        } else {
            recentTitle.setText("Recent test executions · live data");
            recentTitle.setForeground(AppColors.TEXT_PRIMARY);
            for (DashboardStatsDto.RecentExecution row : stats.getRecentExecutions()) {
                recentModel.addRow(new Object[]{
                        row.getRunId(),
                        row.getProjectName(),
                        row.getSuite(),
                        row.getResult(),
                        row.getDuration(),
                        row.getWhen()
                });
            }
            recentCards.show(recentBody, "table");
        }
        revalidate();
        repaint();
    }

    private void checkBackendHealth() {
        refreshHealthButton.setEnabled(false);
        backendStatusLabel.setText("Backend: checking...");
        backendStatusLabel.setForeground(AppColors.TEXT_SECONDARY);

        SwingWorker<HealthCheckResult, Void> worker = new SwingWorker<>() {
            @Override
            protected HealthCheckResult doInBackground() {
                return apiClient.checkHealth();
            }

            @Override
            protected void done() {
                try {
                    HealthCheckResult result = get();
                    if (result.getStatus() == BackendStatus.UP) {
                        backendStatusLabel.setText("Backend: UP · DB UP");
                        backendStatusLabel.setForeground(AppColors.SUCCESS);
                    } else if (result.getStatus() == BackendStatus.DEGRADED) {
                        backendStatusLabel.setText("Backend: DEGRADED");
                        backendStatusLabel.setForeground(AppColors.WARNING);
                    } else {
                        backendStatusLabel.setText("Backend: unreachable");
                        backendStatusLabel.setForeground(AppColors.DANGER);
                    }
                } catch (Exception ex) {
                    backendStatusLabel.setText("Backend: error");
                    backendStatusLabel.setForeground(AppColors.DANGER);
                } finally {
                    refreshHealthButton.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private static final class TooltipCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column
        ) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String text = value == null ? "" : String.valueOf(value);
            setToolTipText(text.isBlank() ? null : text);
            if (column == 3) {
                setForeground(AppColors.statusColor(text));
                setFont(getFont().deriveFont(Font.BOLD));
            } else if (!isSelected) {
                setForeground(AppColors.TEXT_PRIMARY);
            }
            return c;
        }
    }
}
