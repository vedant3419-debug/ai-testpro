package com.aitestpro.desktop.ui.bugs;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.ProjectDto;
import com.aitestpro.desktop.session.ProjectContext;
import com.aitestpro.desktop.ui.components.UiKit;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.fasterxml.jackson.databind.JsonNode;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

/**
 * Sidebar Track Bugs page: project-scoped phase tracker with Bug Ticket overlay.
 */
public class SidebarTrackBugsPanel extends JPanel {

    private static final String CARD_TRACK = "track";
    private static final String CARD_TICKET = "ticket";

    private final BackendApiClient apiClient;
    private final CardLayout cards = new CardLayout();
    private final JPanel cardHost = new JPanel(cards);

    private final JComboBox<ProjectItem> projectCombo = new JComboBox<>();
    private final JButton refreshButton = UiKit.secondaryButton("Refresh");
    private final JButton retryButton = UiKit.secondaryButton("Retry");
    private final JLabel hint = new JLabel(" ");
    private final JProgressBar progress = new JProgressBar();
    private final TrackBugsPanel trackBugsPanel;
    private final BugTicketPanel ticketPanel;

    private boolean suppressProjectEvent;
    private Long restoreProjectId;
    private String visibleCard = CARD_TRACK;
    private long lastLoadedBugsChangedAtMs;
    private volatile int loadGeneration;

    public SidebarTrackBugsPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        trackBugsPanel = new TrackBugsPanel();
        trackBugsPanel.setOnOpenBug(this::showBugTicket);
        trackBugsPanel.setOnMarkDuplicate(this::markDuplicateFromList);
        ticketPanel = new BugTicketPanel(apiClient, ignored -> closeTicket());
        ticketPanel.setOnSaved(ignored -> {
            ProjectContext.markBugsChanged();
            reloadBugs();
        });

        progress.setVisible(false);
        retryButton.setVisible(false);

        projectCombo.addActionListener(e -> {
            if (!suppressProjectEvent) {
                Long id = selectedProjectId();
                ProjectContext.setLastProjectId(id);
                reloadBugs();
            }
        });
        refreshButton.addActionListener(e -> forceRefresh());
        retryButton.addActionListener(e -> forceRefresh());

        JPanel trackCard = new JPanel(new BorderLayout());
        trackCard.setOpaque(false);
        trackCard.add(buildHeader(), BorderLayout.NORTH);
        trackCard.add(buildBody(), BorderLayout.CENTER);

        cardHost.setOpaque(false);
        cardHost.add(trackCard, CARD_TRACK);
        cardHost.add(ticketPanel, CARD_TICKET);
        add(cardHost, BorderLayout.CENTER);
        showCard(CARD_TRACK);
        setProjectActionsEnabled(false);
    }

    public void onActivated() {
        // Keep an open ticket visible, but still refresh the list underneath when bugs change.
        if (CARD_TICKET.equals(visibleCard)) {
            if (ProjectContext.getBugsChangedAtMs() != lastLoadedBugsChangedAtMs) {
                reloadBugs();
            }
            return;
        }
        Long preferred = ProjectContext.getLastProjectId();
        if (preferred == null) {
            preferred = selectedProjectId();
        }
        reloadAllPreserving(preferred);
    }

    /** Always reload from MySQL — used by Refresh and Retry. */
    private void forceRefresh() {
        trackBugsPanel.resetPhaseFilter();
        Long preferred = ProjectContext.getLastProjectId();
        if (preferred == null) {
            preferred = selectedProjectId();
        }
        hint.setText("Refreshing bugs from server…");
        hint.setForeground(AppColors.TEXT_SECONDARY);
        showCard(CARD_TRACK);
        reloadAllPreserving(preferred);
    }

    private void showCard(String card) {
        visibleCard = card;
        cards.show(cardHost, card);
    }

    private JPanel buildHeader() {
        return UiKit.pageHeader(
                "Track Bugs",
                "See which phase each bug is in — Review, Fix, Ready for retest, or Closed");
    }

    private JPanel buildBody() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setOpaque(true);
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        top.setOpaque(false);
        JLabel projectLabel = new JLabel("Project");
        projectLabel.setForeground(AppColors.TEXT_SECONDARY);
        projectLabel.setFont(projectLabel.getFont().deriveFont(Font.BOLD, 12f));
        top.add(projectLabel);
        projectCombo.setPreferredSize(new Dimension(240, 28));
        top.add(projectCombo);
        top.add(refreshButton);
        top.add(retryButton);
        top.add(hint);

        // TrackBugsPanel already paints its own card; nest without double chrome.
        trackBugsPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        trackBugsPanel.setBackground(AppColors.CARD_BG);

        card.add(top, BorderLayout.NORTH);
        card.add(trackBugsPanel, BorderLayout.CENTER);
        card.add(progress, BorderLayout.SOUTH);
        return card;
    }

    private void showBugTicket(long bugId) {
        ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
        if (item == null) {
            return;
        }
        restoreProjectId = item.project().getId();
        ProjectContext.setLastProjectId(restoreProjectId);
        showCard(CARD_TICKET);
        ticketPanel.openBug(item.project(), bugId);
    }

    private void markDuplicateFromList(long bugId) {
        String currentPublic = trackBugsPanel.selectedBugPublicId();
        String originalId = JOptionPane.showInputDialog(
                this,
                "Enter the original Bug ID this ticket duplicates (e.g. BUG-000001):\n"
                        + (currentPublic == null ? "" : ("Selected: " + currentPublic)),
                "");
        if (originalId == null) {
            return;
        }
        String trimmed = originalId.trim();
        if (trimmed.isBlank()) {
            JOptionPane.showMessageDialog(this,
                    "Original Bug ID is required for Duplicate status.",
                    "Mark Duplicate", JOptionPane.WARNING_MESSAGE);
            return;
        }
        setBusy(true, "Marking Duplicate…");
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.updateBugStatus(bugId, "DUPLICATE", null, trimmed);
            }

            @Override
            protected void done() {
                try {
                    get();
                    ProjectContext.markBugsChanged();
                    hint.setText("Marked Duplicate of " + trimmed + ".");
                    hint.setForeground(AppColors.SUCCESS);
                    reloadBugs();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(SidebarTrackBugsPanel.this, root(ex),
                            "Mark Duplicate", JOptionPane.ERROR_MESSAGE);
                    setBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    private void closeTicket() {
        showCard(CARD_TRACK);
        Long projectId = restoreProjectId != null ? restoreProjectId : ProjectContext.getLastProjectId();
        reloadAllPreserving(projectId);
    }

    private void reloadAllPreserving(Long projectId) {
        final int gen = ++loadGeneration;
        setBusy(true, "Loading projects…");
        SwingWorker<List<ProjectDto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<ProjectDto> doInBackground() throws Exception {
                return apiClient.listProjects();
            }

            @Override
            protected void done() {
                if (gen != loadGeneration) {
                    return;
                }
                try {
                    List<ProjectDto> projects = get();
                    suppressProjectEvent = true;
                    projectCombo.removeAllItems();
                    ProjectItem select = null;
                    for (ProjectDto p : projects) {
                        ProjectItem pi = new ProjectItem(p);
                        projectCombo.addItem(pi);
                        if (projectId != null && projectId.equals(p.getId())) {
                            select = pi;
                        }
                    }
                    if (select != null) {
                        projectCombo.setSelectedItem(select);
                    } else if (projectCombo.getItemCount() > 0) {
                        projectCombo.setSelectedIndex(0);
                    }
                    suppressProjectEvent = false;
                    if (projects.isEmpty()) {
                        setProjectActionsEnabled(false);
                        trackBugsPanel.clearBugs();
                        hint.setText("Create a project first, then return to Track Bugs.");
                        hint.setForeground(AppColors.WARNING);
                        setBusy(false, "Idle");
                    } else {
                        setProjectActionsEnabled(true);
                        Long selected = selectedProjectId();
                        ProjectContext.setLastProjectId(selected);
                        reloadBugs();
                    }
                } catch (Exception ex) {
                    suppressProjectEvent = false;
                    hint.setText("Could not load projects: " + root(ex));
                    hint.setForeground(AppColors.DANGER);
                    retryButton.setVisible(true);
                    setBusy(false, "Idle");
                }
            }
        };
        worker.execute();
    }

    private void reloadBugs() {
        ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
        if (item == null) {
            trackBugsPanel.clearBugs();
            return;
        }
        retryButton.setVisible(false);
        final int gen = ++loadGeneration;
        setBusy(true, "Loading bugs…");
        long projectId = item.project().getId();
        ProjectContext.setLastProjectId(projectId);
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.listBugs(projectId);
            }

            @Override
            protected void done() {
                if (gen != loadGeneration) {
                    return;
                }
                try {
                    JsonNode bugs = get();
                    trackBugsPanel.showBugs(bugs);
                    lastLoadedBugsChangedAtMs = ProjectContext.getBugsChangedAtMs();
                    int count = bugs == null || !bugs.isArray() ? 0 : bugs.size();
                    hint.setText(count == 0
                            ? "No bugs for this project yet. File one from Test Cases → Bugs → Log Bug, then Refresh."
                            : count + " bug(s) loaded for " + item.project().getName()
                            + ". Click Bug ID or Open Ticket for details.");
                    hint.setForeground(AppColors.TEXT_SECONDARY);
                } catch (Exception ex) {
                    trackBugsPanel.clearBugs();
                    hint.setText("Could not load bugs: " + root(ex));
                    hint.setForeground(AppColors.DANGER);
                    retryButton.setVisible(true);
                } finally {
                    if (gen == loadGeneration) {
                        setBusy(false, "Idle");
                    }
                }
            }
        };
        worker.execute();
    }

    private Long selectedProjectId() {
        ProjectItem item = (ProjectItem) projectCombo.getSelectedItem();
        return item == null ? null : item.project().getId();
    }

    private void setProjectActionsEnabled(boolean enabled) {
        projectCombo.setEnabled(enabled);
        refreshButton.setEnabled(enabled);
    }

    private void setBusy(boolean busy, String message) {
        progress.setVisible(busy);
        progress.setIndeterminate(busy);
        progress.setStringPainted(true);
        progress.setString(message);
        // Keep the table interactive — never disable the track panel while loading
        // (disabling the panel recursively disables the JTable and eats mouse events).
        trackBugsPanel.setEnabled(true);
        // Keep project controls usable unless there are no projects.
        boolean hasProjects = projectCombo.getItemCount() > 0;
        projectCombo.setEnabled(hasProjects);
        refreshButton.setEnabled(hasProjects);
        if (busy) {
            hint.setText(message);
            hint.setForeground(AppColors.TEXT_SECONDARY);
        }
    }

    private static String root(Throwable ex) {
        Throwable t = ex;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        String msg = t.getMessage();
        return msg == null || msg.isBlank() ? t.getClass().getSimpleName() : msg;
    }

    private record ProjectItem(ProjectDto project) {
        @Override
        public String toString() {
            return project.getName();
        }
    }
}
