package com.aitestpro.desktop.ui.project;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.ui.bugs.ProjectBugsPanel;
import com.aitestpro.desktop.ui.requirements.RequirementsPanel;
import com.aitestpro.desktop.ui.testcases.GenerateDraftsPanel;
import com.aitestpro.desktop.ui.testcases.ProjectTestCasesPanel;
import com.aitestpro.desktop.ui.testruns.ProjectTestRunsPanel;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.function.Consumer;

/**
 * Inside-project workspace: Requirements, Test Cases, Test Runs, Bugs, Reports.
 */
public class ProjectWorkspacePanel extends JPanel {

    private final BackendApiClient apiClient;
    private final Consumer<Void> onBackToProjects;
    private final JLabel titleLabel = new JLabel("Project");
    private final JLabel metaLabel = new JLabel(" ");
    private final JTabbedPane tabs = new JTabbedPane();

    private final ProjectTestCasesPanel testCasesPanel;
    private final ProjectTestRunsPanel testRunsPanel;
    private final ProjectBugsPanel bugsPanel;
    private final RequirementsPanel requirementsPanel;
    private final GenerateDraftsPanel generateDraftsPanel;

    private Long projectId;
    private ProjectDto project;

    public ProjectWorkspacePanel(BackendApiClient apiClient, Consumer<Void> onBackToProjects) {
        this.apiClient = apiClient;
        this.onBackToProjects = onBackToProjects;
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        requirementsPanel = new RequirementsPanel(apiClient);
        testCasesPanel = new ProjectTestCasesPanel(apiClient);
        generateDraftsPanel = new GenerateDraftsPanel(apiClient);
        generateDraftsPanel.setOnSaved(testCasesPanel::reloadFromOutside);
        testRunsPanel = new ProjectTestRunsPanel(apiClient);
        bugsPanel = new ProjectBugsPanel(apiClient);
        testRunsPanel.setOnOpenBug(this::showBug);

        JPanel testCasesHost = new JPanel(new BorderLayout());
        if (UserSession.isDeveloper()) {
            JLabel attrHint = new JLabel("<html>Developers see <b>all test case data</b> and may edit. "
                    + "Edits are marked as <b>changed by Developer</b> for testers.</html>");
            attrHint.setForeground(AppColors.TEXT_SECONDARY);
            attrHint.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
            JTabbedPane caseTabs = new JTabbedPane();
            caseTabs.addTab("Manual Cases", testCasesPanel);
            caseTabs.addTab("Generate Drafts", generateDraftsPanel);
            testCasesHost.add(attrHint, BorderLayout.NORTH);
            testCasesHost.add(caseTabs, BorderLayout.CENTER);
        } else {
            JTabbedPane caseTabs = new JTabbedPane();
            caseTabs.addTab("Manual Cases", testCasesPanel);
            caseTabs.addTab("Generate Drafts", generateDraftsPanel);
            testCasesHost.add(caseTabs, BorderLayout.CENTER);
        }

        JPanel reportsHint = new JPanel(new BorderLayout());
        reportsHint.setBackground(AppColors.CONTENT_BG);
        reportsHint.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JLabel reportsLabel = new JLabel("<html><b>Reports</b><br><br>"
                + "Open the <b>Test Runs</b> tab, select a saved run, then use<br>"
                + "<b>Preview Report</b> or <b>Download PDF</b>.<br><br>"
                + "Totals come from saved MySQL results. Retests appear separately<br>"
                + "so the original failure stays visible after a passing retest.</html>");
        reportsLabel.setForeground(AppColors.TEXT_PRIMARY);
        reportsHint.add(reportsLabel, BorderLayout.NORTH);

        tabs.addTab("Requirements", requirementsPanel);
        tabs.addTab("Test Cases", testCasesHost);
        tabs.addTab("Test Runs", testRunsPanel);
        tabs.addTab("Bugs", bugsPanel);
        tabs.addTab("Reports", reportsHint);

        add(buildHeader(), BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        JPanel titles = new JPanel(new BorderLayout());
        titles.setOpaque(false);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 28f));
        titleLabel.setForeground(AppColors.TEXT_PRIMARY);
        metaLabel.setForeground(AppColors.TEXT_SECONDARY);
        metaLabel.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        titles.add(titleLabel, BorderLayout.NORTH);
        titles.add(metaLabel, BorderLayout.SOUTH);

        JButton back = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("← All Projects");
        back.addActionListener(e -> onBackToProjects.accept(null));
        JButton next = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Next tip");
        next.addActionListener(e -> showNextTip());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(next);
        actions.add(back);

        header.add(titles, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    public void openProject(long id) {
        this.projectId = id;
        titleLabel.setText("Loading project…");
        SwingWorker<ProjectDto, Void> worker = new SwingWorker<>() {
            @Override
            protected ProjectDto doInBackground() throws Exception {
                return apiClient.getProject(id);
            }

            @Override
            protected void done() {
                try {
                    project = get();
                    titleLabel.setText(project.getName());
                    metaLabel.setText(displayType(project.getProjectType())
                            + "  ·  "
                            + (project.getWebsiteUrl() != null && !project.getWebsiteUrl().isBlank()
                            ? project.getWebsiteUrl()
                            : (project.getBuildVersion() == null ? "" : "Build " + project.getBuildVersion()))
                            + (UserSession.isDeveloper()
                            ? "  ·  Developer · full test case data"
                            + (project.isChangedByDeveloper()
                            ? " · last project change by " + project.attributionLabel()
                            : "")
                            : "  ·  Next: add a test case, then start a run")
                            + (!UserSession.isDeveloper() && project.isChangedByDeveloper()
                            ? "  ·  Last project change by Developer: " + project.getLastUpdatedByName()
                            : ""));
                    testCasesPanel.bindProject(project);
                    generateDraftsPanel.bindProject(project);
                    testRunsPanel.bindProject(project);
                    bugsPanel.bindProject(project);
                    requirementsPanel.onActivated();
                    tabs.setSelectedIndex(1);
                } catch (Exception ex) {
                    titleLabel.setText("Could not open project");
                    metaLabel.setText(String.valueOf(ex.getMessage()));
                }
            }
        };
        worker.execute();
    }

    /**
     * Switches to the Bugs tab and opens Bug Details for the given id.
     */
    public void showBug(long bugId) {
        tabs.setSelectedComponent(bugsPanel);
        bugsPanel.showBug(bugId);
    }

    private void showNextTip() {
        int idx = tabs.getSelectedIndex();
        String tip = switch (idx) {
            case 0 -> "Add a short requirement, then open Test Cases.";
            case 1 -> UserSession.isDeveloper()
                    ? "Edit any case — saves show as changed by Developer."
                    : "Add Test Case manually, or Generate Drafts and save selected ones.";
            case 2 -> "Start Run with saved cases. Resume unfinished runs from the list.";
            case 3 -> UserSession.isDeveloper()
                    ? "View and comment on bugs. Testers own create/edit/close."
                    : "Create Bug from a failed result, then Retest and Close.";
            default -> "Preview Report / Download PDF from a completed run.";
        };
        metaLabel.setText(tip);
    }

    private String displayType(String apiType) {
        if (apiType == null) {
            return "Website";
        }
        return switch (apiType) {
            case "MOBILE_APP" -> "Mobile App";
            case "DESKTOP_APP" -> "Desktop App";
            default -> "Website";
        };
    }
}
