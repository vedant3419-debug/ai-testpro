package com.aitestpro.desktop.ui.dashboard;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.BackendStatus;
import com.aitestpro.desktop.api.HealthCheckResult;
import com.aitestpro.desktop.ui.components.StatCard;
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
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * First visual screen: testing analytics dashboard with clearly marked demo data.
 */
public class DashboardPanel extends JPanel {

    private final BackendApiClient apiClient;
    private final JLabel backendStatusLabel;
    private final JButton refreshHealthButton;

    public DashboardPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout(0, 0));
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Dashboard");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Overview of testing activity  ·  DEMO DATA");
        subtitle.setFont(subtitle.getFont().deriveFont(14f));
        subtitle.setForeground(AppColors.TEXT_SECONDARY);
        subtitle.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        JPanel healthBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        healthBox.setOpaque(false);
        backendStatusLabel = new JLabel("Backend: checking...");
        backendStatusLabel.setFont(backendStatusLabel.getFont().deriveFont(Font.BOLD, 13f));
        refreshHealthButton = new JButton("Refresh health");
        refreshHealthButton.addActionListener(e -> checkBackendHealth());
        healthBox.add(backendStatusLabel);
        healthBox.add(refreshHealthButton);
        header.add(healthBox, BorderLayout.EAST);

        JPanel stats = new JPanel(new GridLayout(2, 4, 14, 14));
        stats.setOpaque(false);
        stats.setBorder(BorderFactory.createEmptyBorder(24, 0, 24, 0));
        stats.add(new StatCard("Projects", "4", "Demo sample", AppColors.ACCENT));
        stats.add(new StatCard("Requirements", "28", "Demo sample", AppColors.ACCENT));
        stats.add(new StatCard("Test Cases", "146", "Demo sample", AppColors.ACCENT));
        stats.add(new StatCard("Automation", "62%", "Coverage demo", new Color(8, 145, 178)));
        stats.add(new StatCard("Passed", "118", "Last 7 days demo", AppColors.SUCCESS));
        stats.add(new StatCard("Failed", "17", "Last 7 days demo", AppColors.DANGER));
        stats.add(new StatCard("Skipped", "11", "Last 7 days demo", AppColors.WARNING));
        stats.add(new StatCard("Open Defects", "9", "Demo sample", AppColors.DANGER));

        JPanel recentCard = new JPanel(new BorderLayout(0, 12));
        recentCard.setBackground(AppColors.CARD_BG);
        recentCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)
        ));

        JLabel recentTitle = new JLabel("Recent test executions  ·  DEMO DATA");
        recentTitle.setFont(recentTitle.getFont().deriveFont(Font.BOLD, 15f));
        recentTitle.setForeground(AppColors.TEXT_PRIMARY);

        String[] columns = {"Run ID", "Project", "Suite", "Result", "Duration", "When"};
        Object[][] rows = {
                {"TR-1042", "Demo Banking App", "Login Suite", "PASSED", "1m 12s", "Today 09:14"},
                {"TR-1041", "Demo Banking App", "Payments API", "FAILED", "48s", "Today 08:51"},
                {"TR-1040", "HR Portal", "Smoke Pack", "PASSED", "2m 03s", "Yesterday"},
                {"TR-1039", "Inventory API", "Regression", "SKIPPED", "—", "Yesterday"},
                {"TR-1038", "Demo Banking App", "Security Checks", "FAILED", "1m 40s", "2 days ago"}
        };
        DefaultTableModel model = new DefaultTableModel(rows, columns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(model);
        table.setRowHeight(32);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setPreferredSize(new Dimension(100, 220));
        tableScroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));

        recentCard.add(recentTitle, BorderLayout.NORTH);
        recentCard.add(tableScroll, BorderLayout.CENTER);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        header.setAlignmentX(LEFT_ALIGNMENT);
        stats.setAlignmentX(LEFT_ALIGNMENT);
        recentCard.setAlignmentX(LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 280));
        recentCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));

        center.add(header);
        center.add(stats);
        center.add(recentCard);
        center.add(Box.createVerticalGlue());

        add(center, BorderLayout.CENTER);
        checkBackendHealth();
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
                        backendStatusLabel.setText("Backend: UP  ·  DB UP");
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
}
