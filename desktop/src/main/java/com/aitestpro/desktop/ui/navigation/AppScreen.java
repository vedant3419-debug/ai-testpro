package com.aitestpro.desktop.ui.navigation;

/**
 * Sidebar destinations. Implemented screens can be opened fully;
 * others show a Coming Soon panel until approved next.
 */
public enum AppScreen {
    DASHBOARD("Dashboard", true),
    PROJECTS("Projects", true),
    REQUIREMENTS("Requirements", false),
    AI_GENERATOR("AI Test Generator", false),
    TEST_CASES("Test Cases", false),
    AUTOMATION("Automation", false),
    BUGS("Bug Tracking", false),
    REPORTS("Reports", false),
    SETTINGS("Settings", false);

    private final String label;
    private final boolean implemented;

    AppScreen(String label, boolean implemented) {
        this.label = label;
        this.implemented = implemented;
    }

    public String getLabel() {
        return label;
    }

    public boolean isImplemented() {
        return implemented;
    }
}
