package com.aitestpro.backend.domain;

import com.aitestpro.backend.domain.enums.SmokeOverallStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "smoke_test_runs")
public class SmokeTestRun extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(name = "testing_session_id")
    private Long testingSessionId;

    @Column(name = "website_url", nullable = false, length = 2048)
    private String websiteUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "overall_status", nullable = false, length = 30)
    private SmokeOverallStatus overallStatus;

    @Column(name = "total_tests", nullable = false)
    private int totalTests;

    @Column(name = "passed_count", nullable = false)
    private int passedCount;

    @Column(name = "failed_count", nullable = false)
    private int failedCount;

    @Column(name = "skipped_count", nullable = false)
    private int skippedCount;

    @Column(name = "blocked_count", nullable = false)
    private int blockedCount;

    @Column(name = "duration_ms", nullable = false)
    private long durationMs;

    @Column(name = "screenshot_path", length = 1000)
    private String screenshotPath;

    @Column(length = 2000)
    private String message;

    @Column(name = "executed_at", nullable = false)
    private Instant executedAt = Instant.now();

    @OneToMany(mappedBy = "run", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private List<SmokeTestRunCase> cases = new ArrayList<>();

    protected SmokeTestRun() {
    }

    public SmokeTestRun(Project project, String websiteUrl) {
        this.project = project;
        this.websiteUrl = websiteUrl;
    }

    public void addCase(SmokeTestRunCase runCase) {
        runCase.setRun(this);
        cases.add(runCase);
    }

    public Project getProject() {
        return project;
    }

    public Long getTestingSessionId() {
        return testingSessionId;
    }

    public void setTestingSessionId(Long testingSessionId) {
        this.testingSessionId = testingSessionId;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public SmokeOverallStatus getOverallStatus() {
        return overallStatus;
    }

    public void setOverallStatus(SmokeOverallStatus overallStatus) {
        this.overallStatus = overallStatus;
    }

    public int getTotalTests() {
        return totalTests;
    }

    public void setTotalTests(int totalTests) {
        this.totalTests = totalTests;
    }

    public int getPassedCount() {
        return passedCount;
    }

    public void setPassedCount(int passedCount) {
        this.passedCount = passedCount;
    }

    public int getFailedCount() {
        return failedCount;
    }

    public void setFailedCount(int failedCount) {
        this.failedCount = failedCount;
    }

    public int getSkippedCount() {
        return skippedCount;
    }

    public void setSkippedCount(int skippedCount) {
        this.skippedCount = skippedCount;
    }

    public int getBlockedCount() {
        return blockedCount;
    }

    public void setBlockedCount(int blockedCount) {
        this.blockedCount = blockedCount;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }

    public String getScreenshotPath() {
        return screenshotPath;
    }

    public void setScreenshotPath(String screenshotPath) {
        this.screenshotPath = screenshotPath;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Instant getExecutedAt() {
        return executedAt;
    }

    public void setExecutedAt(Instant executedAt) {
        this.executedAt = executedAt;
    }

    public List<SmokeTestRunCase> getCases() {
        return cases;
    }
}
