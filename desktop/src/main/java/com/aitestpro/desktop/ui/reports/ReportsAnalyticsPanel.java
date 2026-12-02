package com.aitestpro.desktop.ui.reports;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.ui.bugs.BugTicketPanel;
import com.aitestpro.desktop.ui.components.DatePickerField;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reports and analytics screen. */
public class ReportsAnalyticsPanel extends JPanel {

    private static final String CARD_MAIN = "main";
    private static final String CARD_DETAIL = "detail";
    private static final String CARD_TICKET = "ticket";

    /** Curated report keys per section (never show all catalog at once). */
    private static final Map<String, List<ReportDef>> SECTION_REPORTS = buildSectionReports();

    private final BackendApiClient apiClient;
    private final CardLayout cards = new CardLayout();
    private final JPanel cardHost = new JPanel(cards);

    private final JLabel statusLabel = new JLabel(" ");
    private final JProgressBar progress = new JProgressBar();

    private final JPanel sectionTabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    private String activeSection = "OVERVIEW";

    private final CardLayout sectionCards = new CardLayout();
    private final JPanel sectionHost = new JPanel(sectionCards);
    private final JPanel overviewPanel = new JPanel(new BorderLayout(0, 12));
    private final JPanel sectionListPanel = new JPanel(new BorderLayout(0, 12));
    private final JPanel sectionCardsGrid = new JPanel();
    private final JLabel sectionTitle = new JLabel(" ");
    private final JLabel sectionHint = new JLabel(" ");

    private final JPanel kpiRow = new JPanel(new GridLayout(1, 6, 10, 0));
    private final DonutChartPanel donutChart = new DonutChartPanel();
    private final SimpleBarChartPanel bugBarChart = new SimpleBarChartPanel();
    private final LineChartPanel trendChart = new LineChartPanel();
    private final JLabel execChartDesc = mutedDesc(" ");
    private final JLabel bugChartDesc = mutedDesc(" ");
    private final JLabel trendChartDesc = mutedDesc(" ");
    private final JLabel overviewEmpty = new JLabel(" ", SwingConstants.CENTER);

    private final JComboBox<ProjectItem> overviewProject = new JComboBox<>();
    private final DatePickerField overviewFromField = new DatePickerField();
    private final DatePickerField overviewToField = new DatePickerField();
    private final JComboBox<String> overviewQuickDate = new JComboBox<>(new String[]{
            "Custom Range", "Today", "Last 7 Days", "Last 30 Days", "This Month"
    });
    private boolean suppressOverviewQuickDate;
    private boolean suppressProjectEvent;
    /** Applied Overview date range — chart/KPIs update only after Search. */
    private String appliedOverviewFrom;
    private String appliedOverviewTo;

    private final JLabel detailTitle = new JLabel("Report");
    private final JLabel detailInfo = new JLabel("ⓘ");
    private final JComboBox<ProjectItem> projectFilter = new JComboBox<>();
    private final DatePickerField fromField = new DatePickerField();
    private final DatePickerField toField = new DatePickerField();
    private final JComboBox<String> quickDateFilter = new JComboBox<>(new String[]{
            "Custom Range", "Today", "Last 7 Days", "Last 30 Days", "This Month"
    });
    private boolean suppressQuickDateEvent;
    /** Applied detail date range — chart/table update only after Search. */
    private String appliedFrom;
    private String appliedTo;
    private final JComboBox<String> priorityFilter = new JComboBox<>(new String[]{
            "", "LOW", "MEDIUM", "HIGH", "CRITICAL", "P1", "P2", "P3", "P4"
    });
    private final JComboBox<String> severityFilter = new JComboBox<>(new String[]{
            "", "LOW", "MEDIUM", "HIGH", "CRITICAL"
    });
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{
            "", "NOT_RUN", "PASS", "FAIL", "SKIPPED",
            "OPEN", "IN_PROGRESS", "READY_FOR_RETEST", "RESOLVED", "CLOSED", "DUPLICATE"
    });
    private final JTextField searchField = new JTextField(14);
    private final JComboBox<SavedFilterItem> savedFilterCombo = new JComboBox<>();
    private final SimpleBarChartPanel detailChart = new SimpleBarChartPanel();
    private final DefaultTableModel detailModel = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable detailTable = new JTable(detailModel);
    private final JLabel detailEmpty = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel pageLabel = new JLabel("Page 1");
    private int detailPage;
    private long detailTotalRows;
    private String currentReportKey;
    private String currentReportName;
    private String currentReportTip;
    private String pendingStatusFilter;

    private final BugTicketPanel ticketPanel;

    public ReportsAnalyticsPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        ticketPanel = new BugTicketPanel(apiClient, ignored -> {
            if (currentReportKey != null) {
                cards.show(cardHost, CARD_DETAIL);
            } else {
                showMain();
            }
        });
        ticketPanel.setOnSaved(ignored -> {
            if (currentReportKey != null) {
                loadReport();
            }
        });

        progress.setVisible(false);
        progress.setIndeterminate(true);

        cardHost.add(buildMain(), CARD_MAIN);
        cardHost.add(buildDetail(), CARD_DETAIL);
        cardHost.add(ticketPanel, CARD_TICKET);
        add(cardHost, BorderLayout.CENTER);

        detailTable.setRowHeight(28);
        detailTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        detailTable.setAutoCreateRowSorter(true);
        detailTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() >= 1) {
                    openBugFromDetail();
                }
            }
        });

        wireOverviewCharts();
    }

    public void onActivated() {
        showMain();
        selectSection("OVERVIEW");
        reloadOverview();
        loadProjects();
    }

    // ── Main shell (tabs + section content) ───────────────────────────────

    private JPanel buildMain() {
        JPanel main = new JPanel(new BorderLayout(0, 12));
        main.setOpaque(false);

        JPanel top = new JPanel(new BorderLayout(12, 8));
        top.setOpaque(false);

        JPanel titleBlock = com.aitestpro.desktop.ui.components.UiKit.pageHeader(
                "Reports & Analytics",
                "Understand testing progress in seconds — powered by your MySQL data.");

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        overviewProject.setPrototypeDisplayValue(new ProjectItem(null, "All projects"));
        overviewProject.addActionListener(e -> {
            if (!suppressProjectEvent && "OVERVIEW".equals(activeSection)) {
                reloadOverview();
            }
        });
        overviewQuickDate.addActionListener(e -> {
            if (!suppressOverviewQuickDate) {
                fillQuickDate(overviewQuickDate, overviewFromField, overviewToField);
            }
        });
        overviewFromField.setPreferredSize(new Dimension(120, 28));
        overviewToField.setPreferredSize(new Dimension(120, 28));
        JButton overviewSearch = searchButton();
        overviewSearch.setToolTipText("Apply From/To dates to Overview charts and summary cards");
        overviewSearch.addActionListener(e -> searchOverviewDates());
        JButton overviewReset = new JButton("Reset");
        overviewReset.setToolTipText("Clear date filters and restore the default Overview");
        overviewReset.addActionListener(e -> resetOverviewDates());
        JButton refresh = accent("Refresh");
        refresh.addActionListener(e -> {
            if ("OVERVIEW".equals(activeSection)) {
                reloadOverview();
            } else {
                renderSectionCards();
            }
        });
        actions.add(new JLabel("Project"));
        actions.add(overviewProject);
        actions.add(new JLabel("Quick date"));
        actions.add(overviewQuickDate);
        actions.add(new JLabel("From"));
        actions.add(overviewFromField);
        actions.add(new JLabel("To"));
        actions.add(overviewToField);
        actions.add(overviewSearch);
        actions.add(overviewReset);
        actions.add(refresh);

        top.add(titleBlock, BorderLayout.NORTH);
        JPanel actionsWrap = new JPanel(new BorderLayout());
        actionsWrap.setOpaque(false);
        actionsWrap.add(actions, BorderLayout.EAST);
        top.add(actionsWrap, BorderLayout.SOUTH);

        buildSectionTabs();
        JPanel tabBar = new JPanel(new BorderLayout());
        tabBar.setOpaque(false);
        tabBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(4, 0, 8, 0)
        ));
        tabBar.add(sectionTabs, BorderLayout.WEST);

        overviewPanel.setOpaque(false);
        overviewPanel.add(buildOverviewBody(), BorderLayout.CENTER);

        sectionListPanel.setOpaque(false);
        sectionTitle.setFont(sectionTitle.getFont().deriveFont(Font.BOLD, 20f));
        sectionTitle.setForeground(AppColors.TEXT_PRIMARY);
        sectionHint.setForeground(AppColors.TEXT_SECONDARY);
        JPanel sectionHeader = new JPanel();
        sectionHeader.setOpaque(false);
        sectionHeader.setLayout(new BoxLayout(sectionHeader, BoxLayout.Y_AXIS));
        sectionHeader.add(sectionTitle);
        sectionHeader.add(Box.createVerticalStrut(4));
        sectionHeader.add(sectionHint);

        sectionCardsGrid.setOpaque(false);
        sectionCardsGrid.setLayout(new BoxLayout(sectionCardsGrid, BoxLayout.Y_AXIS));
        JScrollPane sectionScroll = new JScrollPane(sectionCardsGrid);
        sectionScroll.setBorder(BorderFactory.createEmptyBorder());
        sectionScroll.getViewport().setBackground(AppColors.CONTENT_BG);
        sectionScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sectionScroll.getVerticalScrollBar().setUnitIncrement(16);

        sectionListPanel.add(sectionHeader, BorderLayout.NORTH);
        sectionListPanel.add(sectionScroll, BorderLayout.CENTER);

        sectionHost.setOpaque(false);
        sectionHost.add(overviewPanel, "OVERVIEW");
        sectionHost.add(sectionListPanel, "SECTION");

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        south.add(statusLabel, BorderLayout.WEST);
        south.add(progress, BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout(0, 8));
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        north.add(tabBar, BorderLayout.SOUTH);

        main.add(north, BorderLayout.NORTH);
        main.add(sectionHost, BorderLayout.CENTER);
        main.add(south, BorderLayout.SOUTH);
        return main;
    }

    private void buildSectionTabs() {
        sectionTabs.removeAll();
        sectionTabs.setOpaque(false);
        String[][] tabs = {
                {"OVERVIEW", "Overview"},
                {"A", "Test Case Reports"},
                {"B", "Bug Reports"},
                {"C", "Team Performance"},
                {"D", "Agile & Project"}
        };
        for (String[] t : tabs) {
            JButton btn = new JButton(t[1]);
            btn.putClientProperty("section", t[0]);
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.addActionListener(e -> selectSection(t[0]));
            sectionTabs.add(btn);
        }
        highlightTabs();
    }

    private void selectSection(String code) {
        activeSection = code == null ? "OVERVIEW" : code;
        highlightTabs();
        if ("OVERVIEW".equals(activeSection)) {
            sectionCards.show(sectionHost, "OVERVIEW");
            reloadOverview();
        } else {
            sectionCards.show(sectionHost, "SECTION");
            renderSectionCards();
        }
    }

    private void highlightTabs() {
        for (java.awt.Component c : sectionTabs.getComponents()) {
            if (!(c instanceof JButton btn)) {
                continue;
            }
            String code = String.valueOf(btn.getClientProperty("section"));
            boolean on = activeSection.equals(code);
            btn.setBackground(on ? AppColors.ACCENT : AppColors.CARD_BG);
            btn.setForeground(on ? Color.WHITE : AppColors.TEXT_PRIMARY);
            btn.setOpaque(true);
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(on ? AppColors.ACCENT : AppColors.CARD_BORDER),
                    BorderFactory.createEmptyBorder(8, 14, 8, 14)
            ));
        }
    }

    private JPanel buildOverviewBody() {
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);

        kpiRow.setOpaque(false);
        for (int i = 0; i < 6; i++) {
            kpiRow.add(placeholderKpi("…", "—", "Loading"));
        }

        bugBarChart.setYAxisLabel("Bugs");
        JPanel charts = new JPanel(new GridLayout(1, 3, 12, 0));
        charts.setOpaque(false);
        charts.add(chartCard("Test Execution Status",
                "Hover for count & %. Click a slice to open matching cases.",
                donutChart, execChartDesc));
        charts.add(chartCard("Bug Status Distribution",
                "Hover for count & %. Click a bar to open bugs in that status.",
                bugBarChart, bugChartDesc));
        charts.add(chartCard("Test Execution Trend",
                "Hover a point for that day's executions. Click to open results.",
                trendChart, trendChartDesc));

        overviewEmpty.setForeground(AppColors.TEXT_SECONDARY);
        overviewEmpty.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        JLabel kpiHdr = new JLabel("Summary");
        kpiHdr.setFont(kpiHdr.getFont().deriveFont(Font.BOLD, 15f));
        kpiHdr.setForeground(AppColors.TEXT_PRIMARY);
        kpiHdr.setAlignmentX(LEFT_ALIGNMENT);
        kpiRow.setAlignmentX(LEFT_ALIGNMENT);
        kpiRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        charts.setAlignmentX(LEFT_ALIGNMENT);
        overviewEmpty.setAlignmentX(LEFT_ALIGNMENT);
        north.add(kpiHdr);
        north.add(Box.createVerticalStrut(8));
        north.add(kpiRow);
        north.add(Box.createVerticalStrut(16));
        north.add(charts);
        north.add(overviewEmpty);

        JScrollPane scroll = new JScrollPane(north);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(AppColors.CONTENT_BG);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        body.add(scroll, BorderLayout.CENTER);
        return body;
    }

    private JPanel chartCard(String title, String tip, JPanel chart, JLabel description) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)
        ));
        JLabel t = new JLabel(title);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 13f));
        t.setForeground(AppColors.TEXT_PRIMARY);
        t.setToolTipText(tip);
        chart.setPreferredSize(new Dimension(280, 220));
        description.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        card.add(t, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        card.add(description, BorderLayout.SOUTH);
        return card;
    }

    private static JLabel mutedDesc(String text) {
        JLabel l = new JLabel("<html><body style='width:240px'>" + text + "</body></html>");
        l.setForeground(AppColors.TEXT_SECONDARY);
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 11f));
        return l;
    }

    private void wireOverviewCharts() {
        donutChart.setOnSliceClick(label -> {
            String status = mapExecutionLabelToStatus(label);
            pendingStatusFilter = status;
            if ("FAIL".equals(status) || "PASS".equals(status) || "BLOCKED".equals(status)) {
                openReport("tc-execution-results",
                        "Failed".equalsIgnoreCase(label) ? "Failed Test Cases" : label + " Test Cases",
                        "Latest execution status per case with ID, title, project, and tester.");
            } else if ("NOT_RUN".equals(status)) {
                openReport("tc-not-run", "Unexecuted Test Cases",
                        "Test cases that have not been run yet — your pending backlog.");
            } else {
                openReport("tc-execution-results", "Test Execution Results",
                        "Shows how many test cases have been executed and their results.");
            }
        });
        bugBarChart.setOnBarClick(label -> {
            pendingStatusFilter = mapBugLabelToStatus(label);
            if ("OPEN".equals(pendingStatusFilter)) {
                openReport("bug-open-aging", "Open Bugs",
                        "Open defects with age in days since reported.");
            } else {
                openReport("bug-by-status", "Bugs by Status",
                        "How many bugs are Open, In Progress, Ready for Retest, Resolved, or Closed.");
            }
        });
        trendChart.setOnClick(() -> openReport("tc-execution-results", "Test Execution Results",
                "Shows how many test cases have been executed and their results."));
    }

    private static String mapExecutionLabelToStatus(String label) {
        if (label == null) {
            return null;
        }
        return switch (label.toLowerCase()) {
            case "passed" -> "PASS";
            case "failed" -> "FAIL";
            case "blocked", "skipped" -> "BLOCKED";
            case "not run" -> "NOT_RUN";
            default -> null;
        };
    }

    private static String mapBugLabelToStatus(String label) {
        if (label == null) {
            return null;
        }
        return switch (label.toLowerCase()) {
            case "open" -> "OPEN";
            case "in progress" -> "IN_PROGRESS";
            case "ready for retest" -> "READY_FOR_RETEST";
            case "resolved" -> "RESOLVED";
            case "closed" -> "CLOSED";
            case "duplicate" -> "DUPLICATE";
            default -> null;
        };
    }

    private void renderSectionCards() {
        List<ReportDef> defs = SECTION_REPORTS.getOrDefault(activeSection, List.of());
        String[] meta = sectionMeta(activeSection);
        sectionTitle.setText(meta[0]);
        sectionHint.setText(meta[1]);

        sectionCardsGrid.removeAll();
        if (defs.isEmpty()) {
            JLabel empty = new JLabel("No reports in this section.");
            empty.setForeground(AppColors.TEXT_SECONDARY);
            sectionCardsGrid.add(empty);
        } else {
            JPanel grid = new JPanel(new GridLayout(0, 2, 12, 12));
            grid.setOpaque(false);
            for (ReportDef def : defs) {
                grid.add(buildReportCard(def));
            }
            grid.setAlignmentX(LEFT_ALIGNMENT);
            sectionCardsGrid.add(grid);
            sectionCardsGrid.add(Box.createVerticalStrut(24));
        }
        sectionCardsGrid.revalidate();
        sectionCardsGrid.repaint();
    }

    private JPanel buildReportCard(ReportDef def) {
        JPanel card = new JPanel(new BorderLayout(8, 6));
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel name = new JLabel(def.title);
        name.setFont(name.getFont().deriveFont(Font.BOLD, 15f));
        name.setForeground(AppColors.TEXT_PRIMARY);

        JLabel tip = new JLabel("<html><body style='width:280px'>" + def.tip + "</body></html>");
        tip.setForeground(AppColors.TEXT_SECONDARY);

        JLabel open = new JLabel("Open report →");
        open.setForeground(AppColors.ACCENT);
        open.setFont(open.getFont().deriveFont(Font.BOLD, 12f));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(name);
        text.add(Box.createVerticalStrut(6));
        text.add(tip);
        text.add(Box.createVerticalStrut(10));
        text.add(open);
        card.add(text, BorderLayout.CENTER);

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                openReport(def.key, def.title, def.tip);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                card.setBackground(new Color(
                        Math.max(0, AppColors.CARD_BG.getRed() - 6),
                        Math.max(0, AppColors.CARD_BG.getGreen() - 6),
                        Math.max(0, AppColors.CARD_BG.getBlue() - 4)
                ));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                card.setBackground(AppColors.CARD_BG);
            }
        });
        return card;
    }

    private static String[] sectionMeta(String code) {
        return switch (code) {
            case "A" -> new String[]{"Test Case Reports", "Status, execution results, pass vs fail, and unexecuted cases."};
            case "B" -> new String[]{"Bug Reports", "Status, severity, priority, open vs resolved, and bug aging."};
            case "C" -> new String[]{"Team Performance", "Tester and developer workload and bug ownership."};
            case "D" -> new String[]{"Agile & Project Reports", "Sprint progress, project progress, burndown-style health, and team activity."};
            default -> new String[]{"Reports", " "};
        };
    }

    // ── Detail view ───────────────────────────────────────────────────────

    private JPanel buildDetail() {
        JPanel detail = new JPanel(new BorderLayout(0, 10));
        detail.setOpaque(false);

        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        JButton back = new JButton("← Back");
        back.addActionListener(e -> {
            currentReportKey = null;
            showMain();
        });
        detailTitle.setFont(detailTitle.getFont().deriveFont(Font.BOLD, 20f));
        detailTitle.setForeground(AppColors.TEXT_PRIMARY);
        detailInfo.setFont(detailInfo.getFont().deriveFont(Font.BOLD, 16f));
        detailInfo.setForeground(AppColors.ACCENT);
        detailInfo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleRow.setOpaque(false);
        titleRow.add(detailTitle);
        titleRow.add(detailInfo);
        header.add(back, BorderLayout.WEST);
        header.add(titleRow, BorderLayout.CENTER);

        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filters.setOpaque(false);
        filters.add(new JLabel("Project"));
        filters.add(projectFilter);
        filters.add(new JLabel("Quick date"));
        quickDateFilter.addActionListener(e -> {
            if (!suppressQuickDateEvent) {
                // Only fills From/To — chart/table stay unchanged until Search.
                fillQuickDate(quickDateFilter, fromField, toField);
            }
        });
        filters.add(quickDateFilter);
        filters.add(new JLabel("From"));
        fromField.setPreferredSize(new Dimension(130, 28));
        filters.add(fromField);
        filters.add(new JLabel("To"));
        toField.setPreferredSize(new Dimension(130, 28));
        filters.add(toField);
        JButton dateSearch = searchButton();
        dateSearch.setToolTipText("Apply the From/To date range to the chart and table");
        dateSearch.addActionListener(e -> searchDetailDates());
        JButton dateReset = new JButton("Reset");
        dateReset.setToolTipText("Clear date filters and restore the default report view");
        dateReset.addActionListener(e -> resetDetailDates());
        filters.add(dateSearch);
        filters.add(dateReset);
        filters.add(new JLabel("Priority"));
        filters.add(priorityFilter);
        filters.add(new JLabel("Severity"));
        filters.add(severityFilter);
        filters.add(new JLabel("Status"));
        filters.add(statusFilter);
        filters.add(new JLabel("Text"));
        filters.add(searchField);

        JButton apply = accent("Apply Filters");
        apply.setToolTipText("Apply project/priority/severity/status/text using the last searched date range");
        apply.addActionListener(e -> {
            detailPage = 0;
            loadReport();
        });
        JButton reset = new JButton("Reset Filters");
        reset.addActionListener(e -> resetFilters());
        filters.add(apply);
        filters.add(reset);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        rightActions.setOpaque(false);
        savedFilterCombo.setPrototypeDisplayValue(new SavedFilterItem(0, "Saved filters…", "{}"));
        savedFilterCombo.addActionListener(e -> applySavedFilterSelection());
        JButton saveFilter = new JButton("Save Filter");
        saveFilter.addActionListener(e -> saveCurrentFilter());
        JButton exportBtn = accent("Export Report ▾");
        exportBtn.addActionListener(e -> showExportMenu(exportBtn));
        JButton refreshDetail = new JButton("Refresh");
        refreshDetail.addActionListener(e -> loadReport());
        rightActions.add(savedFilterCombo);
        rightActions.add(saveFilter);
        rightActions.add(exportBtn);
        rightActions.add(refreshDetail);

        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(rightActions, BorderLayout.EAST);

        detailChart.setPreferredSize(new Dimension(640, 200));
        detailChart.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));

        JPanel tableHeader = new JPanel(new BorderLayout());
        tableHeader.setOpaque(false);
        detailEmpty.setForeground(AppColors.TEXT_SECONDARY);
        JPanel pager = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pager.setOpaque(false);
        JButton prev = new JButton("← Prev");
        JButton next = new JButton("Next →");
        prev.addActionListener(e -> {
            if (detailPage > 0) {
                detailPage--;
                loadReport();
            }
        });
        next.addActionListener(e -> {
            if ((detailPage + 1L) * 50 < detailTotalRows) {
                detailPage++;
                loadReport();
            }
        });
        pager.add(pageLabel);
        pager.add(prev);
        pager.add(next);
        tableHeader.add(detailEmpty, BorderLayout.WEST);
        tableHeader.add(pager, BorderLayout.EAST);

        JScrollPane tableScroll = new JScrollPane(detailTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));

        JPanel tableBlock = new JPanel(new BorderLayout(0, 6));
        tableBlock.setOpaque(false);
        tableBlock.add(tableHeader, BorderLayout.NORTH);
        tableBlock.add(tableScroll, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.add(detailChart, BorderLayout.NORTH);
        center.add(tableBlock, BorderLayout.CENTER);

        JPanel north = new JPanel(new BorderLayout(0, 8));
        north.setOpaque(false);
        north.add(header, BorderLayout.NORTH);
        north.add(toolbar, BorderLayout.SOUTH);

        detail.add(north, BorderLayout.NORTH);
        detail.add(center, BorderLayout.CENTER);
        return detail;
    }

    private void showExportMenu(JButton anchor) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem csv = new JMenuItem("Export as CSV");
        JMenuItem xlsx = new JMenuItem("Export as Excel");
        JMenuItem pdf = new JMenuItem("Export as PDF");
        csv.addActionListener(e -> exportReport("CSV"));
        xlsx.addActionListener(e -> exportReport("XLSX"));
        pdf.addActionListener(e -> exportReport("PDF"));
        menu.add(csv);
        menu.add(xlsx);
        menu.add(pdf);
        menu.show(anchor, 0, anchor.getHeight());
    }

    // ── Data loading ──────────────────────────────────────────────────────

    private void showMain() {
        cards.show(cardHost, CARD_MAIN);
    }

    private void loadProjects() {
        SwingWorker<List<ProjectDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<ProjectDto> doInBackground() throws Exception {
                return apiClient.listProjects();
            }

            @Override
            protected void done() {
                try {
                    List<ProjectDto> projects = get();
                    suppressProjectEvent = true;
                    fillProjectCombo(overviewProject, projects);
                    fillProjectCombo(projectFilter, projects);
                    suppressProjectEvent = false;
                } catch (Exception ex) {
                    statusLabel.setText(root(ex));
                    statusLabel.setForeground(AppColors.DANGER);
                }
            }
        };
        worker.execute();
    }

    private void fillProjectCombo(JComboBox<ProjectItem> combo, List<ProjectDto> projects) {
        Object selected = combo.getSelectedItem();
        Long keepId = selected instanceof ProjectItem pi ? pi.id : null;
        combo.removeAllItems();
        combo.addItem(new ProjectItem(null, "All projects"));
        for (ProjectDto p : projects) {
            combo.addItem(new ProjectItem(p.getId(), p.getName()));
        }
        if (keepId != null) {
            for (int i = 0; i < combo.getItemCount(); i++) {
                ProjectItem item = combo.getItemAt(i);
                if (keepId.equals(item.id)) {
                    combo.setSelectedIndex(i);
                    return;
                }
            }
        }
        combo.setSelectedIndex(0);
    }

    private void searchOverviewDates() {
        if (!validateDateFields(overviewFromField, overviewToField, true)) {
            return;
        }
        appliedOverviewFrom = overviewFromField.getApiDate();
        appliedOverviewTo = overviewToField.getApiDate();
        reloadOverview();
    }

    private void resetOverviewDates() {
        suppressOverviewQuickDate = true;
        overviewQuickDate.setSelectedIndex(0);
        suppressOverviewQuickDate = false;
        overviewFromField.clear();
        overviewToField.clear();
        appliedOverviewFrom = null;
        appliedOverviewTo = null;
        reloadOverview();
    }

    private void reloadOverview() {
        setBusy(true);
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        statusLabel.setText("Searching overview…");
        Long projectId = selectedProjectId(overviewProject);
        String from = appliedOverviewFrom;
        String to = appliedOverviewTo;
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.getReportOverview(projectId, from, to);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    renderOverview(get());
                    statusLabel.setText(from != null || to != null
                            ? "Overview filtered by date range from MySQL"
                            : "Overview updated from MySQL");
                } catch (Exception ex) {
                    overviewEmpty.setText(root(ex));
                    overviewEmpty.setForeground(AppColors.DANGER);
                    statusLabel.setText(root(ex));
                    statusLabel.setForeground(AppColors.DANGER);
                }
            }
        };
        worker.execute();
    }

    private void renderOverview(JsonNode root) {
        JsonNode kpis = root.path("kpis");
        long total = kpis.path("totalTestCases").asLong(0);
        long passed = kpis.path("passed").asLong(0);
        long failed = kpis.path("failed").asLong(0);
        long blocked = kpis.path("blocked").asLong(0);
        long notRun = kpis.path("notRun").asLong(0);
        long openBugs = kpis.path("openBugs").asLong(0);
        long resolvedBugs = kpis.path("resolvedBugs").asLong(0);

        kpiRow.removeAll();
        kpiRow.add(clickableKpi("Total Test Cases", total,
                "All accessible cases · latest status basis", AppColors.ACCENT,
                () -> openReport("tc-execution-results", "Test Execution Results",
                        "Latest execution status per case with ID, title, project, and tester.")));
        kpiRow.add(clickableKpi("Passed", passed,
                shareFoot(passed, total, "Latest status = PASS"), AppColors.SUCCESS,
                () -> {
                    pendingStatusFilter = "PASS";
                    openReport("tc-execution-results", "Passed Test Cases",
                            "Cases whose latest execution is PASS.");
                }));
        kpiRow.add(clickableKpi("Failed", failed,
                shareFoot(failed, total, "Latest status = FAIL · click for list"), AppColors.DANGER,
                () -> {
                    pendingStatusFilter = "FAIL";
                    openReport("tc-execution-results", "Failed Test Cases",
                            "Failed cases with ID, title, project, and tester.");
                }));
        kpiRow.add(clickableKpi("Blocked", blocked,
                shareFoot(blocked, total, "BLOCKED + SKIPPED"), AppColors.WARNING,
                () -> {
                    pendingStatusFilter = "BLOCKED";
                    openReport("tc-execution-results", "Blocked Test Cases",
                            "Cases whose latest execution is BLOCKED or SKIPPED.");
                }));
        kpiRow.add(clickableKpi("Open Bugs", openBugs,
                "OPEN + IN_PROGRESS + READY_FOR_RETEST", AppColors.DANGER,
                () -> openReport("bug-open-aging", "Open Bugs",
                        "Open defects with age in days since reported.")));
        kpiRow.add(clickableKpi("Resolved Bugs", resolvedBugs,
                "RESOLVED + CLOSED only", AppColors.SUCCESS,
                () -> openReport("bug-resolved-vs-open", "Open vs Resolved Bugs",
                        "Compares open bugs with ones already fixed or closed.")));
        kpiRow.revalidate();
        kpiRow.repaint();

        donutChart.setData(
                chartLabels(root.path("executionStatus")),
                chartValues(root.path("executionStatus")),
                chartTooltips(root.path("executionStatus")));
        bugBarChart.setData(
                chartLabels(root.path("bugStatus")),
                chartValues(root.path("bugStatus")),
                chartTooltips(root.path("bugStatus")));
        trendChart.setData(
                chartLabels(root.path("executionTrend")),
                chartValues(root.path("executionTrend")),
                chartTooltips(root.path("executionTrend")));

        setHtmlDesc(execChartDesc, root.path("executionStatusDescription").asText(
                "Passed + Failed + Blocked + Not Run must equal total test cases (" + total
                        + "). Not Run = " + notRun + "."));
        setHtmlDesc(bugChartDesc, root.path("bugStatusDescription").asText(
                "Bug counts by MySQL status. Open card = " + openBugs + ", Resolved card = " + resolvedBugs + "."));
        setHtmlDesc(trendChartDesc, root.path("executionTrendDescription").asText(
                "Daily executions from test_run_results.executed_at (no invented dates)."));

        if (root.path("empty").asBoolean(false)) {
            overviewEmpty.setForeground(AppColors.TEXT_SECONDARY);
            overviewEmpty.setText(root.path("emptyMessage").asText("No data yet."));
        } else {
            overviewEmpty.setForeground(AppColors.TEXT_SECONDARY);
            overviewEmpty.setText("Tip: click any card or chart to open the underlying MySQL records. "
                    + "Chart totals match the summary cards.");
        }
    }

    private static String shareFoot(long value, long total, String meaning) {
        double pct = total <= 0 ? 0 : Math.round(value * 1000.0 / total) / 10.0;
        return meaning + " · " + pct + "%";
    }

    private static void setHtmlDesc(JLabel label, String text) {
        String safe = text == null ? "" : text.replace("<", "&lt;");
        label.setText("<html><body style='width:240px'>" + safe + "</body></html>");
    }

    private List<String> chartLabels(JsonNode arr) {
        List<String> out = new ArrayList<>();
        for (JsonNode n : arr) {
            out.add(n.path("label").asText());
        }
        return out;
    }

    private List<Long> chartValues(JsonNode arr) {
        List<Long> out = new ArrayList<>();
        for (JsonNode n : arr) {
            out.add(n.path("value").asLong(0));
        }
        return out;
    }

    private List<String> chartTooltips(JsonNode arr) {
        List<String> out = new ArrayList<>();
        for (JsonNode n : arr) {
            String tip = n.path("tooltip").asText(null);
            if (tip == null || tip.isBlank()) {
                String label = n.path("label").asText();
                long value = n.path("value").asLong(0);
                Double pct = n.path("percent").isMissingNode() || n.path("percent").isNull()
                        ? null : n.path("percent").asDouble();
                tip = pct == null ? label + ": " + value : label + ": " + value + " (" + pct + "%)";
            }
            out.add(tip);
        }
        return out;
    }

    private void openReport(String key, String name, String tip) {
        currentReportKey = key;
        currentReportName = name;
        currentReportTip = tip;
        detailTitle.setText(name);
        detailInfo.setToolTipText(tip);
        detailPage = 0;
        syncProjectFromOverview();
        // Carry applied Overview dates into the detail report as the starting applied range.
        appliedFrom = appliedOverviewFrom;
        appliedTo = appliedOverviewTo;
        if (appliedFrom != null) {
            fromField.setDate(LocalDate.parse(appliedFrom));
        } else {
            fromField.clear();
        }
        if (appliedTo != null) {
            toField.setDate(LocalDate.parse(appliedTo));
        } else {
            toField.clear();
        }
        if (pendingStatusFilter != null) {
            statusFilter.setSelectedItem(pendingStatusFilter);
            pendingStatusFilter = null;
        }
        loadSavedFilters();
        cards.show(cardHost, CARD_DETAIL);
        loadReport();
    }

    private void syncProjectFromOverview() {
        ProjectItem ov = (ProjectItem) overviewProject.getSelectedItem();
        if (ov == null) {
            return;
        }
        for (int i = 0; i < projectFilter.getItemCount(); i++) {
            ProjectItem item = projectFilter.getItemAt(i);
            if ((ov.id == null && item.id == null) || (ov.id != null && ov.id.equals(item.id))) {
                projectFilter.setSelectedIndex(i);
                return;
            }
        }
    }

    private void searchDetailDates() {
        if (!validateDateFields(fromField, toField, true)) {
            return;
        }
        appliedFrom = fromField.getApiDate();
        appliedTo = toField.getApiDate();
        detailPage = 0;
        loadReport();
    }

    private void resetDetailDates() {
        suppressQuickDateEvent = true;
        quickDateFilter.setSelectedIndex(0);
        suppressQuickDateEvent = false;
        fromField.clear();
        toField.clear();
        appliedFrom = null;
        appliedTo = null;
        detailPage = 0;
        loadReport();
    }

    private void loadReport() {
        if (currentReportKey == null) {
            return;
        }
        setBusy(true);
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        statusLabel.setText("Searching…");
        String key = currentReportKey;
        Long projectId = selectedProjectId(projectFilter);
        String from = appliedFrom;
        String to = appliedTo;
        String priority = blankToNull((String) priorityFilter.getSelectedItem());
        String severity = blankToNull((String) severityFilter.getSelectedItem());
        String status = blankToNull((String) statusFilter.getSelectedItem());
        String search = blankToNull(searchField.getText());
        int page = detailPage;

        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.getReportData(
                        key, projectId, from, to, null, null,
                        priority, severity, status, search,
                        null, null, page, 50
                );
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    renderDetail(get());
                    statusLabel.setText(from != null || to != null
                            ? "Report filtered by date range from MySQL"
                            : "Report loaded from MySQL");
                } catch (Exception ex) {
                    detailEmpty.setText(root(ex));
                    detailEmpty.setForeground(AppColors.DANGER);
                    statusLabel.setText(root(ex));
                    statusLabel.setForeground(AppColors.DANGER);
                }
            }
        };
        worker.execute();
    }

    private void renderDetail(JsonNode data) {
        List<String> labels = new ArrayList<>();
        List<Long> values = new ArrayList<>();
        for (JsonNode slice : data.path("chart")) {
            labels.add(slice.path("label").asText());
            values.add(slice.path("value").asLong(0));
        }
        detailChart.setData(labels, values);

        List<String> columns = new ArrayList<>();
        for (JsonNode c : data.path("columns")) {
            columns.add(c.asText());
        }
        detailModel.setColumnIdentifiers(columns.toArray());
        detailModel.setRowCount(0);
        for (JsonNode row : data.path("rows")) {
            Object[] cells = new Object[columns.size()];
            for (int i = 0; i < columns.size(); i++) {
                JsonNode v = row.get(columns.get(i));
                cells[i] = v == null || v.isNull() ? "" : (v.isNumber() ? v.numberValue() : v.asText());
            }
            detailModel.addRow(cells);
        }
        detailTable.setRowSorter(new TableRowSorter<>(detailModel));

        detailTotalRows = data.path("totalRows").asLong(0);
        int page = data.path("page").asInt(0);
        int pageSize = data.path("pageSize").asInt(50);
        int fromRow = detailTotalRows == 0 ? 0 : page * pageSize + 1;
        int toRow = (int) Math.min(detailTotalRows, (long) (page + 1) * pageSize);
        pageLabel.setText("Rows " + fromRow + "–" + toRow + " of " + detailTotalRows);

        if (data.path("empty").asBoolean(false) || detailTotalRows == 0) {
            boolean dated = appliedFrom != null || appliedTo != null;
            boolean executionReport = currentReportKey != null
                    && (currentReportKey.startsWith("tc-") || "tc-execution-results".equals(currentReportKey));
            String emptyMsg = dated && executionReport
                    ? "No test executions found for the selected date range"
                    : data.path("emptyMessage").asText("No records match these filters.");
            detailEmpty.setText(emptyMsg);
            detailEmpty.setForeground(AppColors.TEXT_SECONDARY);
        } else {
            detailEmpty.setText(detailTotalRows + " matching row(s) · click a bug ID to open the ticket");
            detailEmpty.setForeground(AppColors.TEXT_SECONDARY);
        }
    }

    private void resetFilters() {
        suppressQuickDateEvent = true;
        quickDateFilter.setSelectedIndex(0);
        suppressQuickDateEvent = false;
        fromField.clear();
        toField.clear();
        appliedFrom = null;
        appliedTo = null;
        priorityFilter.setSelectedIndex(0);
        severityFilter.setSelectedIndex(0);
        statusFilter.setSelectedIndex(0);
        searchField.setText("");
        if (projectFilter.getItemCount() > 0) {
            projectFilter.setSelectedIndex(0);
        }
        detailPage = 0;
        loadReport();
    }

    private void fillQuickDate(JComboBox<String> combo, DatePickerField from, DatePickerField to) {
        String sel = String.valueOf(combo.getSelectedItem());
        LocalDate today = LocalDate.now();
        LocalDate start = null;
        LocalDate end = today;
        switch (sel) {
            case "Today" -> start = today;
            case "Last 7 Days" -> start = today.minusDays(6);
            case "Last 30 Days" -> start = today.minusDays(29);
            case "This Month" -> start = today.withDayOfMonth(1);
            default -> {
                return;
            }
        }
        from.setDate(start);
        to.setDate(end);
    }

    private boolean validateDateFields(DatePickerField fromField, DatePickerField toField, boolean showDialog) {
        LocalDate from = fromField.getDate();
        LocalDate to = toField.getDate();
        if (from == null && to == null) {
            return true;
        }
        if ((from == null) != (to == null)) {
            if (showDialog) {
                JOptionPane.showMessageDialog(this,
                        "Please select both From and To dates, or clear both before searching.",
                        "Incomplete date range", JOptionPane.WARNING_MESSAGE);
            }
            return false;
        }
        if (from.isAfter(to)) {
            if (showDialog) {
                JOptionPane.showMessageDialog(this,
                        "From date cannot be later than To date.\n"
                                + "Both selected dates are included in the search.",
                        "Invalid date range", JOptionPane.WARNING_MESSAGE);
            }
            return false;
        }
        return true;
    }

    private static JButton searchButton() {
        final Color fill = new Color(37, 99, 235);
        JButton b = new JButton("🔍 Search") {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                try {
                    g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                            java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                    Color paint = fill;
                    if (getModel().isPressed()) {
                        paint = new Color(30, 64, 175);
                    } else if (getModel().isRollover()) {
                        paint = new Color(29, 78, 216);
                    }
                    g2.setColor(paint);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setOpaque(false);
        b.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private void loadSavedFilters() {
        if (currentReportKey == null) {
            return;
        }
        String key = currentReportKey;
        SwingWorker<List<JsonNode>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<JsonNode> doInBackground() throws Exception {
                return apiClient.listReportFilters(key);
            }

            @Override
            protected void done() {
                try {
                    List<JsonNode> list = get();
                    savedFilterCombo.removeAllItems();
                    savedFilterCombo.addItem(new SavedFilterItem(0, "Saved filters…", "{}"));
                    for (JsonNode n : list) {
                        savedFilterCombo.addItem(new SavedFilterItem(
                                n.path("id").asLong(0),
                                n.path("name").asText("Filter"),
                                n.path("filterJson").asText("{}")
                        ));
                    }
                } catch (Exception ignored) {
                    // non-fatal
                }
            }
        };
        worker.execute();
    }

    private void applySavedFilterSelection() {
        SavedFilterItem item = (SavedFilterItem) savedFilterCombo.getSelectedItem();
        if (item == null || item.id == 0) {
            return;
        }
        try {
            JsonNode json = apiClient.mapper().readTree(item.filterJson);
            Long projectId = json.path("projectId").isNull() || json.path("projectId").asText().isBlank()
                    ? null : json.path("projectId").asLong();
            for (int i = 0; i < projectFilter.getItemCount(); i++) {
                ProjectItem p = projectFilter.getItemAt(i);
                if ((projectId == null && p.id == null) || (projectId != null && projectId.equals(p.id))) {
                    projectFilter.setSelectedIndex(i);
                    break;
                }
            }
            String from = json.path("from").asText("");
            String to = json.path("to").asText("");
            if (!from.isBlank()) {
                fromField.setDate(LocalDate.parse(from));
                appliedFrom = from;
            } else {
                fromField.clear();
                appliedFrom = null;
            }
            if (!to.isBlank()) {
                toField.setDate(LocalDate.parse(to));
                appliedTo = to;
            } else {
                toField.clear();
                appliedTo = null;
            }
            String quick = json.path("quickDate").asText("Custom Range");
            suppressQuickDateEvent = true;
            quickDateFilter.setSelectedItem(quick);
            suppressQuickDateEvent = false;
            priorityFilter.setSelectedItem(json.path("priority").asText(""));
            severityFilter.setSelectedItem(json.path("severity").asText(""));
            statusFilter.setSelectedItem(json.path("status").asText(""));
            searchField.setText(json.path("search").asText(""));
            detailPage = 0;
            loadReport();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, root(ex), "Could not apply filter", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveCurrentFilter() {
        if (currentReportKey == null) {
            return;
        }
        if (!validateDateFields(fromField, toField, true)) {
            return;
        }
        String name = JOptionPane.showInputDialog(this, "Name this filter:",
                (currentReportName == null ? "Report" : currentReportName) + " filter");
        if (name == null || name.isBlank()) {
            return;
        }
        setBusy(true);
        String filterJson = currentFilterJson();
        String reportKey = currentReportKey;
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                ObjectNode body = apiClient.mapper().createObjectNode();
                body.put("name", name.trim());
                body.put("reportKey", reportKey);
                body.put("filterJson", filterJson);
                return apiClient.saveReportFilter(body.toString());
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    JsonNode saved = get();
                    JOptionPane.showMessageDialog(ReportsAnalyticsPanel.this,
                            "Filter \"" + saved.path("name").asText(name.trim()) + "\" saved.",
                            "Filter saved", JOptionPane.INFORMATION_MESSAGE);
                    loadSavedFilters();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ReportsAnalyticsPanel.this, root(ex),
                            "Save filter failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private String currentFilterJson() {
        String from = appliedFrom == null ? "" : appliedFrom;
        String to = appliedTo == null ? "" : appliedTo;
        Long projectId = selectedProjectId(projectFilter);
        String projectJson = projectId == null ? "null" : String.valueOf(projectId);
        return "{\"projectId\":" + projectJson
                + ",\"from\":\"" + from + "\""
                + ",\"to\":\"" + to + "\""
                + ",\"quickDate\":\"" + String.valueOf(quickDateFilter.getSelectedItem()).replace("\"", "") + "\""
                + ",\"priority\":\"" + nullToEmpty((String) priorityFilter.getSelectedItem()) + "\""
                + ",\"severity\":\"" + nullToEmpty((String) severityFilter.getSelectedItem()) + "\""
                + ",\"status\":\"" + nullToEmpty((String) statusFilter.getSelectedItem()) + "\""
                + ",\"search\":\"" + nullToEmpty(searchField.getText()).replace("\"", "\\\"") + "\"}";
    }

    private void exportReport(String format) {
        if (currentReportKey == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        String ext = switch (format) {
            case "XLSX", "EXCEL" -> "xlsx";
            case "PDF" -> "pdf";
            default -> "csv";
        };
        chooser.setSelectedFile(new java.io.File(
                (currentReportName == null ? "report" : currentReportName.replaceAll("[^a-zA-Z0-9-_]", "_"))
                        + "." + ext));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        setBusy(true);
        statusLabel.setText("Exporting " + format + "…");
        String key = currentReportKey;
        Long projectId = selectedProjectId(projectFilter);
        String from = appliedFrom;
        String to = appliedTo;
        String priority = blankToNull((String) priorityFilter.getSelectedItem());
        String severity = blankToNull((String) severityFilter.getSelectedItem());
        String status = blankToNull((String) statusFilter.getSelectedItem());
        String search = blankToNull(searchField.getText());

        SwingWorker<Path, Void> worker = new SwingWorker<>() {
            @Override
            protected Path doInBackground() throws Exception {
                byte[] bytes = apiClient.exportReport(
                        key, format, projectId, from, to, null, null,
                        priority, severity, status, search
                );
                if (bytes == null || bytes.length == 0) {
                    throw new ApiException("Export returned an empty file from the server.");
                }
                Files.write(target, bytes);
                return target;
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    Path saved = get();
                    statusLabel.setText("Export complete");
                    JOptionPane.showMessageDialog(ReportsAnalyticsPanel.this,
                            "Exported filtered report to:\n" + saved.toAbsolutePath(),
                            "Export complete", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    statusLabel.setText(root(ex));
                    statusLabel.setForeground(AppColors.DANGER);
                    JOptionPane.showMessageDialog(ReportsAnalyticsPanel.this,
                            root(ex), "Export failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void openBugFromDetail() {
        int viewRow = detailTable.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int row = detailTable.convertRowIndexToModel(viewRow);
        Long bugId = extractBugId(detailModel, row);
        if (bugId != null) {
            openBugTicket(bugId);
        }
    }

    private void openBugTicket(long bugId) {
        setBusy(true);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            ProjectDto project;
            String error;

            @Override
            protected Void doInBackground() {
                try {
                    JsonNode bug = apiClient.getBug(bugId);
                    long projectId = bug.path("projectId").asLong(0);
                    if (projectId > 0) {
                        project = apiClient.getProject(projectId);
                    }
                } catch (Exception ex) {
                    error = root(ex);
                }
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
                if (error != null) {
                    JOptionPane.showMessageDialog(ReportsAnalyticsPanel.this, error, "Bug Ticket",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }
                ticketPanel.openBug(project, bugId);
                cards.show(cardHost, CARD_TICKET);
            }
        };
        worker.execute();
    }

    private Long extractBugId(DefaultTableModel model, int row) {
        for (int c = 0; c < model.getColumnCount(); c++) {
            if ("bugId".equalsIgnoreCase(model.getColumnName(c))) {
                try {
                    return Long.valueOf(String.valueOf(model.getValueAt(row, c)));
                } catch (Exception ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    // ── Widgets / helpers ─────────────────────────────────────────────────

    private JPanel placeholderKpi(String title, String value, String foot) {
        return clickableKpi(title, 0, foot, AppColors.TEXT_SECONDARY, null);
    }

    private JPanel clickableKpi(String title, long value, String foot, Color accent, Runnable onClick) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)
        ));
        if (onClick != null) {
            card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            card.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    onClick.run();
                }
            });
        }
        JLabel t = new JLabel(title.toUpperCase());
        t.setForeground(AppColors.TEXT_SECONDARY);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 10f));
        JLabel v = new JLabel(String.valueOf(value));
        v.setForeground(AppColors.TEXT_PRIMARY);
        v.setFont(v.getFont().deriveFont(Font.BOLD, 24f));
        JLabel f = new JLabel(foot);
        f.setForeground(accent);
        f.setFont(f.getFont().deriveFont(Font.PLAIN, 11f));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(t);
        text.add(Box.createVerticalStrut(4));
        text.add(v);
        text.add(Box.createVerticalStrut(4));
        text.add(f);
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    private static JButton accent(String text) {
        return com.aitestpro.desktop.ui.components.UiKit.primaryButton(text);
    }

    private Long selectedProjectId(JComboBox<ProjectItem> combo) {
        ProjectItem item = (ProjectItem) combo.getSelectedItem();
        return item == null ? null : item.id;
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setIndeterminate(busy);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    private static String root(Exception ex) {
        Throwable t = ex;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        if (t instanceof ApiException api) {
            return api.getMessage();
        }
        return ex.getMessage() == null ? String.valueOf(ex) : ex.getMessage();
    }

    private static Map<String, List<ReportDef>> buildSectionReports() {
        Map<String, List<ReportDef>> map = new LinkedHashMap<>();
        map.put("A", List.of(
                new ReportDef("tc-status-distribution", "Test Case Status",
                        "How many test cases are Passed, Failed, Skipped, or still Not Run."),
                new ReportDef("tc-execution-results", "Test Execution Results",
                        "Shows how many test cases have been executed and their results."),
                new ReportDef("tc-pass-fail-by-project", "Pass vs Fail",
                        "Passed and failed case counts grouped by project."),
                new ReportDef("tc-not-run", "Unexecuted Test Cases",
                        "Test cases that have not been run yet — your pending backlog.")
        ));
        map.put("B", List.of(
                new ReportDef("bug-by-status", "Bugs by Status",
                        "How many bugs are Open, In Progress, Ready for Retest, Resolved, or Closed."),
                new ReportDef("bug-by-severity", "Bugs by Severity",
                        "How serious the bugs are (Low to Critical)."),
                new ReportDef("bug-by-priority", "Bugs by Priority",
                        "Which bugs should be fixed first."),
                new ReportDef("bug-resolved-vs-open", "Open vs Resolved Bugs",
                        "Compares open bugs with ones already fixed or closed."),
                new ReportDef("bug-open-aging", "Bug Aging",
                        "Shows how long bugs have remained unresolved.")
        ));
        map.put("C", List.of(
                new ReportDef("tester-workload", "Tester Workload",
                        "Shows test cases assigned to each tester and bugs they reported."),
                new ReportDef("developer-assignment-load", "Developer Workload",
                        "Bugs assigned to each developer by status."),
                new ReportDef("tester-bug-activity", "Bugs Reported by Tester",
                        "Bug reports created by each tester over time."),
                new ReportDef("bug-by-developer", "Bugs Assigned to Developer",
                        "How many bugs are assigned to each developer.")
        ));
        map.put("D", List.of(
                new ReportDef("project-test-coverage", "Sprint Progress",
                        "Share of executed vs total cases per project (sprint-style progress)."),
                new ReportDef("project-overview", "Project Progress",
                        "Per-project totals for cases, executions, and bugs."),
                new ReportDef("project-health", "Sprint Burndown",
                        "Project health from pass rate and open critical bugs."),
                new ReportDef("recent-test-activity", "Team Activity",
                        "Recently updated test cases and bug tickets.")
        ));
        return map;
    }

    private record ReportDef(String key, String title, String tip) {
    }

    private record ProjectItem(Long id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    private record SavedFilterItem(long id, String name, String filterJson) {
        @Override
        public String toString() {
            return name;
        }
    }
}
