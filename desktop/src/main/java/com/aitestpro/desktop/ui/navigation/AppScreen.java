package com.aitestpro.desktop.ui.navigation;

/**
 * Top-level sidebar destinations. Project details open in PROJECT_WORKSPACE.
 */
public enum AppScreen {
    DASHBOARD("Dashboard", true, true),
    PROJECTS("Projects", true, true),
    TEST_CASES("Test Case Ideas", true, true),
    SAVED_TEST_CASES("Test Cases", true, true),
    TRACK_BUGS("Track Bugs", true, true),
    REPORTS_ANALYTICS("Reports & Analytics", true, true),
    LEARN("Learn", true, true),
    REPORTS("Reports", true, true),
    CONNECT("Connect", true, true),
    USER_LOGINS("User Logins", true, true),
    /**
     * Former sidebar Test Runs page — kept for safe redirects only (not shown in nav).
     * MySQL test-run data is preserved; open a project’s Test Runs tab if needed.
     */
    TEST_RUNS("Test Runs", true, false),
    SETTINGS("Settings", true, true),
    /** Opened via Open Project — not shown in the main sidebar. */
    PROJECT_WORKSPACE("Project", true, false);

    private final String label;
    private final boolean implemented;
    private final boolean inSidebar;

    AppScreen(String label, boolean implemented, boolean inSidebar) {
        this.label = label;
        this.implemented = implemented;
        this.inSidebar = inSidebar;
    }

    public String getLabel() {
        return label;
    }

    public boolean isImplemented() {
        return implemented;
    }

    public boolean isInSidebar() {
        return inSidebar;
    }
}
