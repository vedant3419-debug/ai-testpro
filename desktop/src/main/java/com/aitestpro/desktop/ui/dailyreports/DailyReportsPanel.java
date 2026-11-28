package com.aitestpro.desktop.ui.dailyreports;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.ui.components.DatePickerField;
import com.aitestpro.desktop.ui.components.NestedScrollFix;
import com.aitestpro.desktop.ui.components.StatCard;
import com.aitestpro.desktop.ui.components.UiKit;
import com.aitestpro.desktop.ui.reports.DonutChartPanel;
import com.aitestpro.desktop.ui.reports.LineChartPanel;
import com.aitestpro.desktop.ui.reports.SimpleBarChartPanel;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Locale;
import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Daily test execution reports hub: list, create, history, compare, and analytics.
 */
public class DailyReportsPanel extends JPanel {

    private static final String TAB_LIST = "Daily Reports";
    private static final String TAB_CREATE = "Create Report";
    private static final String TAB_HISTORY = "Report History";
    private static final String TAB_COMPARE = "Compare Reports";
    private static final String TAB_ANALYTICS = "Analytics Dashboard";

    private final BackendApiClient apiClient;
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel statusLabel = new JLabel(" ");

    private final DefaultTableModel recentModel = historyTableModel();
    private final JTable recentTable = new JTable(recentModel);
    private final JTextField recentSearchField = new JTextField(18);

    private final DailyReportFormPanel formPanel;

    private final DefaultTableModel historyModel = historyTableModel();
    private final JTable historyTable = new JTable(historyModel);
    private final JComboBox<ProjectItem> historyProject = new JComboBox<>();
    private final JComboBox<String> historyStatus = new JComboBox<>(new String[]{
            "", "DRAFT", "SUBMITTED"
    });
    private final DatePickerField historyFrom = new DatePickerField();
    private final DatePickerField historyTo = new DatePickerField();
    private final JTextField historySearch = new JTextField(14);

    private final JComboBox<ProjectItem> compareProject = new JComboBox<>();
    private final DatePickerField compareFrom = new DatePickerField();
    private final DatePickerField compareTo = new DatePickerField();
    private final DefaultTableModel compareModel = new DefaultTableModel(
            new String[]{"Metric", "From", "To", "Delta"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable compareTable = new JTable(compareModel);
    private final JPanel compareExplHost = new JPanel();
    private final JScrollPane compareExplScroll = new JScrollPane(compareExplHost);
    private final JLabel compareConclusion = new JLabel(" ");
    private final JButton saveCompareBtn = UiKit.primaryButton("Save Report");
    private JsonNode lastCompareResult;
    private long lastCompareProjectId;
    private String lastCompareFrom;
    private String lastCompareTo;

    private final JComboBox<ProjectItem> analyticsProject = new JComboBox<>();
    private final DatePickerField analyticsFrom = new DatePickerField();
    private final DatePickerField analyticsTo = new DatePickerField();
    private final JPanel analyticsKpiRow = new JPanel(new GridLayout(1, 4, 10, 0));
    private final DonutChartPanel executionPie = new DonutChartPanel();
    private final SimpleBarChartPanel dailyBars = new SimpleBarChartPanel();
    private final LineChartPanel passFailTrend = new LineChartPanel();
    private final SimpleBarChartPanel bugSeverity = new SimpleBarChartPanel();
    private final DefaultTableModel recentAnalyticsModel = historyTableModel();
    private final JTable recentAnalyticsTable = new JTable(recentAnalyticsModel);
    private final JCheckBox showPie = new JCheckBox("Execution pie", true);
    private final JCheckBox showBars = new JCheckBox("Daily bars", true);
    private final JCheckBox showTrend = new JCheckBox("Pass/fail trend", true);
    private final JCheckBox showSeverity = new JCheckBox("Bug severity", true);
    private final JCheckBox showRecent = new JCheckBox("Recent reports", true);

    private List<ProjectDto> projects = new ArrayList<>();

    public DailyReportsPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout(0, 8));
        setBackground(AppColors.CONTENT_BG);
        setBorder(new EmptyBorder(28, 28, 28, 28));

        formPanel = new DailyReportFormPanel(apiClient, ignored -> refreshLists(), this::refreshLists);

        JPanel header = UiKit.pageHeader(
                "Daily Test Execution Reports",
                "Create, compare, and analyze daily testing activity");
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        header.add(statusLabel, BorderLayout.EAST);

        tabs.addTab(TAB_LIST, buildRecentTab());
        tabs.addTab(TAB_CREATE, formPanel);
        tabs.addTab(TAB_HISTORY, buildHistoryTab());
        tabs.addTab(TAB_COMPARE, buildCompareTab());
        tabs.addTab(TAB_ANALYTICS, buildAnalyticsTab());

        add(header, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        wireGadgetToggles();
        initDefaultDates();
    }

    public void onActivated() {
        loadProjects();
        refreshLists();
        formPanel.startNew();
    }

    public void openInEditor(long reportId) {
        tabs.setSelectedIndex(1);
        formPanel.loadReport(reportId);
    }

    private void initDefaultDates() {
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(14);
        historyFrom.setDate(from);
        historyTo.setDate(to);
        compareFrom.setDate(from);
        compareTo.setDate(to);
        analyticsFrom.setDate(from);
        analyticsTo.setDate(to);
    }

    private JPanel buildRecentTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        JButton refresh = UiKit.secondaryButton("Refresh");
        refresh.addActionListener(e -> refreshLists());
        JButton create = UiKit.primaryButton("New report");
        create.addActionListener(e -> {
            tabs.setSelectedIndex(1);
            formPanel.startNew();
        });
        toolbar.add(refresh);
        toolbar.add(create);
        toolbar.add(new JLabel("Search"));
        toolbar.add(recentSearchField);
        JButton search = UiKit.secondaryButton("Search");
        search.addActionListener(e -> searchRecent());
        toolbar.add(search);

        UiKit.styleTableDefaults(recentTable);
        recentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        recentTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() >= 2) {
                    openSelectedRecent();
                }
            }
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton open = UiKit.secondaryButton("Open / Edit");
        open.addActionListener(e -> openSelectedRecent());
        actions.add(open);

        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(new JScrollPane(recentTable), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildHistoryTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Project"));
        filters.add(historyProject);
        filters.add(new JLabel("Status"));
        filters.add(historyStatus);
        filters.add(new JLabel("From"));
        filters.add(historyFrom);
        filters.add(new JLabel("To"));
        filters.add(historyTo);
        filters.add(new JLabel("Search"));
        filters.add(historySearch);
        JButton search = UiKit.secondaryButton("Apply");
        search.addActionListener(e -> loadHistory());
        filters.add(search);

        UiKit.styleTableDefaults(historyTable);
        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.setOpaque(false);
        actions.add(actionButton("View", this::viewHistory));
        actions.add(actionButton("Edit", this::editHistory));
        actions.add(actionButton("Duplicate", this::duplicateHistory));
        actions.add(actionButton("PDF", this::pdfHistory));
        actions.add(actionButton("Delete", this::deleteHistory));

        panel.add(filters, BorderLayout.NORTH);
        panel.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildCompareTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Project"));
        filters.add(compareProject);
        filters.add(new JLabel("From date"));
        filters.add(compareFrom);
        filters.add(new JLabel("To date"));
        filters.add(compareTo);
        JButton compare = UiKit.primaryButton("Compare");
        compare.addActionListener(e -> runCompare());
        filters.add(compare);
        saveCompareBtn.setToolTipText("Save the current comparison as a PDF report");
        saveCompareBtn.setEnabled(false);
        saveCompareBtn.addActionListener(e -> saveCompareReport());
        filters.add(saveCompareBtn);

        UiKit.styleTableDefaults(compareTable);
        compareExplHost.setLayout(new BoxLayout(compareExplHost, BoxLayout.Y_AXIS));
        compareExplHost.setOpaque(true);
        compareExplHost.setBackground(AppColors.CARD_BG);
        compareExplHost.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        compareExplScroll.setPreferredSize(new Dimension(100, 220));
        compareExplScroll.getVerticalScrollBar().setUnitIncrement(22);
        compareExplScroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));
        compareConclusion.setFont(compareConclusion.getFont().deriveFont(Font.BOLD, 13f));
        compareConclusion.setForeground(AppColors.TEXT_PRIMARY);
        compareConclusion.setBorder(BorderFactory.createEmptyBorder(8, 4, 2, 4));

        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.setOpaque(false);
        JLabel explHead = new JLabel("Explanations");
        explHead.setFont(explHead.getFont().deriveFont(Font.BOLD, 15f));
        south.add(explHead, BorderLayout.NORTH);
        south.add(compareExplScroll, BorderLayout.CENTER);
        south.add(compareConclusion, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.add(new JScrollPane(compareTable), BorderLayout.CENTER);
        center.add(south, BorderLayout.SOUTH);

        panel.add(filters, BorderLayout.NORTH);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildAnalyticsTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Project"));
        filters.add(analyticsProject);
        filters.add(new JLabel("From"));
        filters.add(analyticsFrom);
        filters.add(new JLabel("To"));
        filters.add(analyticsTo);
        JButton load = UiKit.primaryButton("Load analytics");
        load.addActionListener(e -> loadAnalytics());
        filters.add(load);
        filters.add(showPie);
        filters.add(showBars);
        filters.add(showTrend);
        filters.add(showSeverity);
        filters.add(showRecent);

        JPanel scrollBody = new JPanel();
        scrollBody.setLayout(new BoxLayout(scrollBody, BoxLayout.Y_AXIS));
        scrollBody.setOpaque(false);

        analyticsKpiRow.setOpaque(false);
        analyticsKpiRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        scrollBody.add(analyticsKpiRow);
        scrollBody.add(Box.createVerticalStrut(10));

        JPanel charts = new JPanel(new GridLayout(2, 2, 10, 10));
        charts.setOpaque(false);
        charts.setMaximumSize(new Dimension(Integer.MAX_VALUE, 520));
        charts.add(chartCard("Execution status", executionPie));
        charts.add(chartCard("Daily totals", dailyBars));
        charts.add(chartCard("Pass / fail trend", passFailTrend));
        charts.add(chartCard("Bug severity", bugSeverity));
        scrollBody.add(charts);
        scrollBody.add(Box.createVerticalStrut(10));

        JLabel recentHead = new JLabel("Recent reports in range");
        recentHead.setFont(recentHead.getFont().deriveFont(Font.BOLD, 13f));
        recentHead.setAlignmentX(LEFT_ALIGNMENT);
        scrollBody.add(recentHead);
        UiKit.styleTableDefaults(recentAnalyticsTable);
        JScrollPane recentScroll = new JScrollPane(recentAnalyticsTable);
        recentScroll.setPreferredSize(new Dimension(100, 160));
        recentScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
        recentScroll.setAlignmentX(LEFT_ALIGNMENT);
        scrollBody.add(recentScroll);

        panel.add(filters, BorderLayout.NORTH);
        JScrollPane analyticsScroll = new JScrollPane(scrollBody);
        analyticsScroll.getVerticalScrollBar().setUnitIncrement(24);
        NestedScrollFix.install(analyticsScroll);
        panel.add(analyticsScroll, BorderLayout.CENTER);
        return panel;
    }

    private static JPanel chartCard(String title, JPanel chart) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                new EmptyBorder(8, 8, 8, 8)
        ));
        JLabel lbl = new JLabel(title);
        lbl.setForeground(AppColors.TEXT_SECONDARY);
        card.add(lbl, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private void wireGadgetToggles() {
        java.awt.event.ActionListener toggle = e -> applyGadgetVisibility();
        showPie.addActionListener(toggle);
        showBars.addActionListener(toggle);
        showTrend.addActionListener(toggle);
        showSeverity.addActionListener(toggle);
        showRecent.addActionListener(toggle);
    }

    private void applyGadgetVisibility() {
        executionPie.getParent().setVisible(showPie.isSelected());
        dailyBars.getParent().setVisible(showBars.isSelected());
        passFailTrend.getParent().setVisible(showTrend.isSelected());
        bugSeverity.getParent().setVisible(showSeverity.isSelected());
        recentAnalyticsTable.getParent().getParent().setVisible(showRecent.isSelected());
        revalidate();
        repaint();
    }

    private void loadProjects() {
        statusLabel.setText("Loading projects…");
        new SwingWorker<List<ProjectDto>, Void>() {
            @Override
            protected List<ProjectDto> doInBackground() throws Exception {
                return apiClient.listProjects();
            }

            @Override
            protected void done() {
                try {
                    projects = get();
                    formPanel.setProjects(projects);
                    refillProjectCombos();
                    statusLabel.setText(" ");
                } catch (Exception ex) {
                    statusLabel.setText("Projects unavailable");
                }
            }
        }.execute();
    }

    private void refillProjectCombos() {
        for (JComboBox<ProjectItem> combo : List.of(historyProject, compareProject, analyticsProject)) {
            combo.removeAllItems();
            combo.addItem(new ProjectItem(0, "All projects"));
            for (ProjectDto p : projects) {
                combo.addItem(new ProjectItem(p.getId(), p.getName()));
            }
        }
        if (!projects.isEmpty()) {
            compareProject.setSelectedIndex(1);
            analyticsProject.setSelectedIndex(1);
        }
    }

    private void refreshLists() {
        searchRecent();
        loadHistory();
    }

    private void searchRecent() {
        Long projectId = null;
        String q = recentSearchField.getText().trim();
        runSearch(null, null, null, null, null, q, recentModel);
    }

    private void loadHistory() {
        ProjectItem proj = (ProjectItem) historyProject.getSelectedItem();
        Long projectId = proj != null && proj.id > 0 ? proj.id : null;
        String status = (String) historyStatus.getSelectedItem();
        String from = historyFrom.getApiDate();
        String to = historyTo.getApiDate();
        String q = historySearch.getText().trim();
        runSearch(projectId, null, status, from, to, q, historyModel);
    }

    private void runSearch(
            Long projectId,
            Long testerId,
            String status,
            String from,
            String to,
            String q,
            DefaultTableModel model
    ) {
        new SwingWorker<List<JsonNode>, Void>() {
            @Override
            protected List<JsonNode> doInBackground() throws Exception {
                return apiClient.searchDailyReports(projectId, testerId, blankToNull(status), from, to, blankToNull(q));
            }

            @Override
            protected void done() {
                try {
                    fillHistoryModel(model, get());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DailyReportsPanel.this, ex.getMessage(), "Search",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void fillHistoryModel(DefaultTableModel model, List<JsonNode> items) {
        model.setRowCount(0);
        for (JsonNode row : items) {
            JsonNode summary = row.path("summary");
            model.addRow(new Object[]{
                    row.path("id").asLong(),
                    row.path("publicId").asText(""),
                    row.path("projectName").asText(""),
                    row.path("reportDate").asText(""),
                    row.path("testerName").asText(""),
                    row.path("status").asText(""),
                    summary.path("passed").asInt(0),
                    summary.path("failed").asInt(0),
                    summary.path("total").asInt(0)
            });
        }
    }

    private void openSelectedRecent() {
        long id = selectedId(recentTable, recentModel);
        if (id > 0) {
            openInEditor(id);
        }
    }

    private void viewHistory() {
        long id = selectedId(historyTable, historyModel);
        if (id <= 0) {
            return;
        }
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.getDailyReport(id);
            }

            @Override
            protected void done() {
                try {
                    JsonNode report = get();
                    StringBuilder sb = new StringBuilder();
                    sb.append(report.path("title").asText()).append("\n");
                    sb.append("Status: ").append(report.path("status").asText()).append("\n");
                    sb.append("Summary: ").append(report.path("summary").path("total").asInt()).append(" cases\n");
                    sb.append(report.path("testingSummary").asText(""));
                    JOptionPane.showMessageDialog(DailyReportsPanel.this, sb.toString(), "Report details",
                            JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DailyReportsPanel.this, ex.getMessage(), "View",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void editHistory() {
        long id = selectedId(historyTable, historyModel);
        if (id > 0) {
            openInEditor(id);
        }
    }

    private void duplicateHistory() {
        long id = selectedId(historyTable, historyModel);
        if (id <= 0) {
            return;
        }
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.duplicateDailyReport(id);
            }

            @Override
            protected void done() {
                try {
                    JsonNode copy = get();
                    refreshLists();
                    openInEditor(copy.path("id").asLong());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DailyReportsPanel.this, ex.getMessage(), "Duplicate",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void pdfHistory() {
        long id = selectedId(historyTable, historyModel);
        if (id <= 0) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("daily-report-" + id + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        var target = chooser.getSelectedFile().toPath();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                Files.write(target, apiClient.downloadDailyReportPdf(id));
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(DailyReportsPanel.this, "Saved.", "PDF",
                            JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DailyReportsPanel.this, ex.getMessage(), "PDF",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void deleteHistory() {
        long id = selectedId(historyTable, historyModel);
        if (id <= 0) {
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this, "Delete this report?", "Confirm",
                JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                apiClient.deleteDailyReport(id);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    refreshLists();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DailyReportsPanel.this, ex.getMessage(), "Delete",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void runCompare() {
        ProjectItem proj = (ProjectItem) compareProject.getSelectedItem();
        if (proj == null || proj.id <= 0) {
            JOptionPane.showMessageDialog(this, "Select a project.", "Compare", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String from = compareFrom.getApiDate();
        String to = compareTo.getApiDate();
        if (from == null || to == null) {
            JOptionPane.showMessageDialog(this,
                    "Enter both From and To dates (dd/MM/yyyy), e.g. 23/11/2026 and 24/11/2026.",
                    "Compare", JOptionPane.WARNING_MESSAGE);
            return;
        }
        statusLabel.setText("Comparing " + from + " vs " + to + "…");
        saveCompareBtn.setEnabled(false);
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.compareDailyReports(proj.id, from, to);
            }

            @Override
            protected void done() {
                try {
                    JsonNode data = get();
                    lastCompareResult = data;
                    lastCompareProjectId = proj.id;
                    lastCompareFrom = from;
                    lastCompareTo = to;
                    applyCompare(data);
                    saveCompareBtn.setEnabled(true);
                    statusLabel.setText("Compare ready · " + from + " vs " + to);
                } catch (Exception ex) {
                    lastCompareResult = null;
                    saveCompareBtn.setEnabled(false);
                    statusLabel.setText("Compare failed");
                    Throwable t = ex;
                    while (t.getCause() != null) {
                        t = t.getCause();
                    }
                    JOptionPane.showMessageDialog(DailyReportsPanel.this, t.getMessage(), "Compare",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void saveCompareReport() {
        if (lastCompareResult == null || lastCompareProjectId <= 0
                || lastCompareFrom == null || lastCompareTo == null) {
            JOptionPane.showMessageDialog(this,
                    "Run Compare first, then save the comparison report.",
                    "Save Report", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        ProjectItem proj = (ProjectItem) compareProject.getSelectedItem();
        String projectName = proj == null ? "project" : proj.name.replaceAll("[^a-zA-Z0-9-_]+", "_");
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(
                "report-compare-" + projectName + "-" + lastCompareFrom + "-vs-" + lastCompareTo + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        var target = chooser.getSelectedFile().toPath();
        long projectId = lastCompareProjectId;
        String from = lastCompareFrom;
        String to = lastCompareTo;
        statusLabel.setText("Saving comparison PDF…");
        saveCompareBtn.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                Files.write(target, apiClient.downloadDailyReportComparePdf(projectId, from, to));
                return null;
            }

            @Override
            protected void done() {
                saveCompareBtn.setEnabled(lastCompareResult != null);
                try {
                    get();
                    statusLabel.setText("Comparison saved · " + target.getFileName());
                    JOptionPane.showMessageDialog(DailyReportsPanel.this,
                            "Comparison report saved to:\n" + target,
                            "Save Report", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    statusLabel.setText("Save comparison failed");
                    Throwable t = ex;
                    while (t.getCause() != null) {
                        t = t.getCause();
                    }
                    JOptionPane.showMessageDialog(DailyReportsPanel.this, t.getMessage(), "Save Report",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void applyCompare(JsonNode data) {
        compareModel.setRowCount(0);
        String leftDate = data.path("leftDate").asText("From");
        String rightDate = data.path("rightDate").asText("To");
        compareModel.setColumnIdentifiers(new String[]{
                "Metric",
                "From (" + leftDate + ")",
                "To (" + rightDate + ")",
                "Delta (To − From)"
        });
        JsonNode left = data.path("left");
        JsonNode right = data.path("right");
        JsonNode deltas = data.path("deltas");
        addCompareRow("Total", left.path("total"), right.path("total"), deltas.path("total"));
        addCompareRow("Passed", left.path("passed"), right.path("passed"), deltas.path("passed"));
        addCompareRow("Failed", left.path("failed"), right.path("failed"), deltas.path("failed"));
        addCompareRow("Skipped", left.path("skipped"), right.path("skipped"), deltas.path("skipped"));
        addCompareRow("Blocked", left.path("blocked"), right.path("blocked"), deltas.path("blocked"));
        addCompareRow("Not executed", left.path("notExecuted"), right.path("notExecuted"), deltas.path("notExecuted"));
        addCompareRow("Pass %", left.path("passRate"), right.path("passRate"),
                deltaRate(left.path("passRate"), right.path("passRate")));
        addCompareRow("Fail %", left.path("failRate"), right.path("failRate"),
                deltaRate(left.path("failRate"), right.path("failRate")));

        renderCompareExplanations(data);
    }

    private void renderCompareExplanations(JsonNode data) {
        compareExplHost.removeAll();
        JsonNode items = data.path("explanationItems");
        boolean rendered = false;
        if (items.isArray() && !items.isEmpty()) {
            for (JsonNode item : items) {
                compareExplHost.add(buildExplanationRow(item));
                compareExplHost.add(Box.createVerticalStrut(8));
                rendered = true;
            }
        } else if (data.path("explanations").isArray()) {
            for (JsonNode line : data.path("explanations")) {
                ObjectNode fallback = apiClient.mapper().createObjectNode();
                fallback.put("text", line.asText(""));
                fallback.put("tone", "NEUTRAL");
                compareExplHost.add(buildExplanationRow(fallback));
                compareExplHost.add(Box.createVerticalStrut(8));
                rendered = true;
            }
        }
        if (!rendered) {
            JLabel empty = new JLabel("No comparison details available for these dates.");
            empty.setForeground(AppColors.TEXT_SECONDARY);
            empty.setAlignmentX(LEFT_ALIGNMENT);
            compareExplHost.add(empty);
        }
        String conclusion = data.path("conclusion").asText("").trim();
        if (conclusion.isBlank()) {
            compareConclusion.setText(" ");
        } else {
            compareConclusion.setText("<html>" + escapeHtml(conclusion) + "</html>");
            String lower = conclusion.toLowerCase(Locale.ROOT);
            if (lower.contains("improved")) {
                compareConclusion.setForeground(AppColors.SUCCESS);
            } else if (lower.contains("declined")) {
                compareConclusion.setForeground(AppColors.DANGER);
            } else {
                compareConclusion.setForeground(AppColors.TEXT_PRIMARY);
            }
        }
        compareExplHost.revalidate();
        compareExplHost.repaint();
    }

    private JPanel buildExplanationRow(JsonNode item) {
        String tone = item.path("tone").asText("NEUTRAL").toUpperCase(Locale.ROOT);
        String text = item.path("text").asText("");
        Color toneColor = explanationColor(tone);
        String arrow = explanationArrow(tone, text);

        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(true);
        row.setBackground(AppColors.CARD_BG);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, toneColor),
                BorderFactory.createEmptyBorder(6, 10, 6, 8)
        ));
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));

        JLabel label = new JLabel("<html><b style='font-size:13px'>"
                + escapeHtml(arrow + " " + text) + "</b></html>");
        label.setForeground(toneColor);
        row.add(label, BorderLayout.CENTER);

        JsonNode details = item.path("details");
        if (details.isArray() && !details.isEmpty()) {
            JButton detailsBtn = UiKit.secondaryButton("View Details");
            detailsBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            detailsBtn.setFocusPainted(false);
            detailsBtn.addActionListener(e -> showExplanationDetails(
                    item.path("text").asText("Details"), details));
            row.add(detailsBtn, BorderLayout.EAST);
        }
        return row;
    }

    private void showExplanationDetails(String title, JsonNode details) {
        DefaultTableModel model = new DefaultTableModel(
                new String[]{"Test case ID", "Title", "Previous status", "Current status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (JsonNode d : details) {
            model.addRow(new Object[]{
                    d.path("tcCode").asText(""),
                    d.path("title").asText(""),
                    d.path("previousStatus").asText(""),
                    d.path("currentStatus").asText("")
            });
        }
        JTable table = new JTable(model);
        table.setRowHeight(24);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        table.getColumnModel().getColumn(0).setPreferredWidth(100);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);
        table.getColumnModel().getColumn(2).setPreferredWidth(120);
        table.getColumnModel().getColumn(3).setPreferredWidth(120);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(640, 260));
        JOptionPane.showMessageDialog(this, scroll, title, JOptionPane.PLAIN_MESSAGE);
    }

    private static Color explanationColor(String tone) {
        return switch (tone) {
            case "POSITIVE" -> AppColors.SUCCESS;
            case "NEGATIVE" -> AppColors.DANGER;
            case "CAUTION" -> AppColors.WARNING;
            default -> AppColors.TEXT_SECONDARY;
        };
    }

    private static String explanationArrow(String tone, String text) {
        String lower = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if (lower.contains("increased") || lower.contains("improved")) {
            return "↑";
        }
        if (lower.contains("decreased") || lower.contains("declined") || lower.contains("started failing")) {
            return "↓";
        }
        if (lower.contains("remained unchanged") || "NEUTRAL".equals(tone)) {
            return "→";
        }
        if ("POSITIVE".equals(tone)) {
            return "↑";
        }
        if ("NEGATIVE".equals(tone)) {
            return "↓";
        }
        if ("CAUTION".equals(tone)) {
            return "!";
        }
        return "•";
    }

    private static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String deltaRate(JsonNode fromVal, JsonNode toVal) {
        try {
            double from = Double.parseDouble(fromVal.asText("0"));
            double to = Double.parseDouble(toVal.asText("0"));
            return String.format(java.util.Locale.US, "%+.2f", to - from);
        } catch (Exception ex) {
            return "0";
        }
    }

    private void addCompareRow(String metric, JsonNode fromVal, JsonNode toVal, JsonNode delta) {
        compareModel.addRow(new Object[]{
                metric,
                fromVal.isMissingNode() || fromVal.isNull() ? "0" : fromVal.asText("0"),
                toVal.isMissingNode() || toVal.isNull() ? "0" : toVal.asText("0"),
                delta == null || delta.isMissingNode() || delta.isNull() ? "0" : delta.asText("0")
        });
    }

    private void addCompareRow(String metric, JsonNode fromVal, JsonNode toVal, String deltaText) {
        compareModel.addRow(new Object[]{
                metric,
                fromVal.isMissingNode() || fromVal.isNull() ? "0" : fromVal.asText("0"),
                toVal.isMissingNode() || toVal.isNull() ? "0" : toVal.asText("0"),
                deltaText
        });
    }

    private void loadAnalytics() {
        ProjectItem proj = (ProjectItem) analyticsProject.getSelectedItem();
        if (proj == null || proj.id <= 0) {
            JOptionPane.showMessageDialog(this, "Select a project.", "Analytics", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String from = analyticsFrom.getApiDate();
        String to = analyticsTo.getApiDate();
        if (from == null || to == null) {
            JOptionPane.showMessageDialog(this, "Enter from and to dates.", "Analytics", JOptionPane.WARNING_MESSAGE);
            return;
        }
        statusLabel.setText("Loading analytics…");
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.dailyReportAnalytics(proj.id, from, to);
            }

            @Override
            protected void done() {
                statusLabel.setText(" ");
                try {
                    applyAnalytics(get());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DailyReportsPanel.this, ex.getMessage(), "Analytics",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void applyAnalytics(JsonNode data) {
        analyticsKpiRow.removeAll();
        JsonNode overall = data.path("overall");
        analyticsKpiRow.add(new StatCard("Total", String.valueOf(overall.path("total").asInt(0)), "executed",
                AppColors.ACCENT));
        analyticsKpiRow.add(new StatCard("Passed", String.valueOf(overall.path("passed").asInt(0)), "cases",
                AppColors.SUCCESS));
        analyticsKpiRow.add(new StatCard("Failed", String.valueOf(overall.path("failed").asInt(0)), "cases",
                AppColors.DANGER));
        String passRate = overall.path("passRate").asText("0");
        analyticsKpiRow.add(new StatCard("Pass rate", passRate + "%", "overall", AppColors.ACCENT));

        executionPie.setData(chartLabels(data.path("executionPie"), "label"), chartValues(data.path("executionPie")));
        dailyBars.setData(chartLabels(data.path("dailyBars"), "day"), chartValues(data.path("dailyBars")));
        passFailTrend.setData(chartLabels(data.path("passFailTrend"), "day"), chartValues(data.path("passFailTrend")));
        bugSeverity.setData(chartLabels(data.path("bugSeverity"), "severity"), chartValues(data.path("bugSeverity")));

        recentAnalyticsModel.setRowCount(0);
        if (data.path("recentReports").isArray()) {
            List<JsonNode> list = new ArrayList<>();
            data.path("recentReports").forEach(list::add);
            fillHistoryModel(recentAnalyticsModel, list);
        }
        analyticsKpiRow.revalidate();
        analyticsKpiRow.repaint();
    }

    private static List<String> chartLabels(JsonNode array, String field) {
        List<String> labels = new ArrayList<>();
        if (array != null && array.isArray()) {
            for (JsonNode n : array) {
                labels.add(n.path(field).asText(""));
            }
        }
        return labels;
    }

    private static List<Long> chartValues(JsonNode array) {
        List<Long> values = new ArrayList<>();
        if (array != null && array.isArray()) {
            for (JsonNode n : array) {
                values.add(n.path("count").asLong(n.path("value").asLong(0)));
            }
        }
        return values;
    }

    private static DefaultTableModel historyTableModel() {
        return new DefaultTableModel(
                new String[]{"ID", "Report", "Project", "Date", "Tester", "Status", "Pass", "Fail", "Total"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static long selectedId(JTable table, DefaultTableModel model) {
        int row = table.getSelectedRow();
        if (row < 0) {
            return -1;
        }
        int modelRow = table.convertRowIndexToModel(row);
        return (long) model.getValueAt(modelRow, 0);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static JButton actionButton(String text, Runnable action) {
        JButton b = UiKit.secondaryButton(text);
        b.addActionListener(e -> action.run());
        return b;
    }

    record ProjectItem(long id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }
}
