package com.aitestpro.desktop.session;

/**
 * Shared UI context so Test Cases ↔ Track Bugs stay on the same project
 * and Track Bugs can always reload after a new bug is filed.
 */
public final class ProjectContext {

    private static volatile Long lastProjectId;
    private static volatile long bugsChangedAtMs;

    private ProjectContext() {
    }

    public static void setLastProjectId(Long projectId) {
        if (projectId != null && projectId > 0) {
            lastProjectId = projectId;
        }
    }

    public static Long getLastProjectId() {
        return lastProjectId;
    }

    public static void markBugsChanged() {
        bugsChangedAtMs = System.currentTimeMillis();
    }

    public static long getBugsChangedAtMs() {
        return bugsChangedAtMs;
    }
}
