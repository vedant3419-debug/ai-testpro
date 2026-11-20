package com.aitestpro.desktop.ui.navigation;

/**
 * Sidebar destinations. Implemented screens can be opened fully;
 * others show a Coming Soon panel until approved next.
 */
public enum AppScreen {
    DASHBOARD("Dashboard", true),
    PROJECTS("Projects", true),
    TESTING_SESSIONS("Testing Sessions", true),
    REQUIREMENTS("Requirements", true),
    AI_GENERATOR("AI Test Generator", true),
    TEST_CASES("Test Cases", true),
    AUTOMATION("Automation", true),
    BUGS("Bug Tracking", true),
    REPORTS("Reports", true),
    DATA_MANAGEMENT("Data Management", true),
    SETTINGS("Settings", true);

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
