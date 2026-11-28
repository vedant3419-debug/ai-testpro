package com.aitestpro.backend.dto.dashboard;

import java.util.List;

public class DashboardStatsResponse {

    private final long projects;
    private final long requirements;
    private final long testCases;
    private final int automationPercent;
    private final long passed;
    private final long failed;
    private final long skipped;
    private final long openDefects;
    private final List<RecentExecutionDto> recentExecutions;

    public DashboardStatsResponse(
            long projects,
            long requirements,
            long testCases,
            int automationPercent,
            long passed,
            long failed,
            long skipped,
            long openDefects,
            List<RecentExecutionDto> recentExecutions
    ) {
        this.projects = projects;
        this.requirements = requirements;
        this.testCases = testCases;
        this.automationPercent = automationPercent;
        this.passed = passed;
        this.failed = failed;
        this.skipped = skipped;
        this.openDefects = openDefects;
        this.recentExecutions = recentExecutions;
    }

    public long getProjects() {
        return projects;
    }

    public long getRequirements() {
        return requirements;
    }

    public long getTestCases() {
        return testCases;
    }

    public int getAutomationPercent() {
        return automationPercent;
    }

    public long getPassed() {
        return passed;
    }

    public long getFailed() {
        return failed;
    }

    public long getSkipped() {
        return skipped;
    }

    public long getOpenDefects() {
        return openDefects;
    }

    public List<RecentExecutionDto> getRecentExecutions() {
        return recentExecutions;
    }

    public static class RecentExecutionDto {
        private final String runId;
        private final String projectName;
        private final String suite;
        private final String result;
        private final String duration;
        private final String when;

        public RecentExecutionDto(
                String runId,
                String projectName,
                String suite,
                String result,
                String duration,
                String when
        ) {
            this.runId = runId;
            this.projectName = projectName;
            this.suite = suite;
            this.result = result;
            this.duration = duration;
            this.when = when;
        }

        public String getRunId() {
            return runId;
        }

        public String getProjectName() {
            return projectName;
        }

        public String getSuite() {
            return suite;
        }

        public String getResult() {
            return result;
        }

        public String getDuration() {
            return duration;
        }

        public String getWhen() {
            return when;
        }
    }
}
