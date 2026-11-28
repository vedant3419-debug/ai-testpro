package com.aitestpro.desktop.api;

import java.util.ArrayList;
import java.util.List;

public class DashboardStatsDto {

    private long projects;
    private long requirements;
    private long testCases;
    private int automationPercent;
    private long passed;
    private long failed;
    private long skipped;
    private long openDefects;
    private List<RecentExecution> recentExecutions = new ArrayList<>();

    public long getProjects() {
        return projects;
    }

    public void setProjects(long projects) {
        this.projects = projects;
    }

    public long getRequirements() {
        return requirements;
    }

    public void setRequirements(long requirements) {
        this.requirements = requirements;
    }

    public long getTestCases() {
        return testCases;
    }

    public void setTestCases(long testCases) {
        this.testCases = testCases;
    }

    public int getAutomationPercent() {
        return automationPercent;
    }

    public void setAutomationPercent(int automationPercent) {
        this.automationPercent = automationPercent;
    }

    public long getPassed() {
        return passed;
    }

    public void setPassed(long passed) {
        this.passed = passed;
    }

    public long getFailed() {
        return failed;
    }

    public void setFailed(long failed) {
        this.failed = failed;
    }

    public long getSkipped() {
        return skipped;
    }

    public void setSkipped(long skipped) {
        this.skipped = skipped;
    }

    public long getOpenDefects() {
        return openDefects;
    }

    public void setOpenDefects(long openDefects) {
        this.openDefects = openDefects;
    }

    public List<RecentExecution> getRecentExecutions() {
        return recentExecutions;
    }

    public void setRecentExecutions(List<RecentExecution> recentExecutions) {
        this.recentExecutions = recentExecutions;
    }

    public static class RecentExecution {
        private String runId;
        private String projectName;
        private String suite;
        private String result;
        private String duration;
        private String when;

        public String getRunId() {
            return runId;
        }

        public void setRunId(String runId) {
            this.runId = runId;
        }

        public String getProjectName() {
            return projectName;
        }

        public void setProjectName(String projectName) {
            this.projectName = projectName;
        }

        public String getSuite() {
            return suite;
        }

        public void setSuite(String suite) {
            this.suite = suite;
        }

        public String getResult() {
            return result;
        }

        public void setResult(String result) {
            this.result = result;
        }

        public String getDuration() {
            return duration;
        }

        public void setDuration(String duration) {
            this.duration = duration;
        }

        public String getWhen() {
            return when;
        }

        public void setWhen(String when) {
            this.when = when;
        }
    }
}
