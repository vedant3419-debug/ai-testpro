package com.aitestpro.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "daily_reports")
public class DailyReport extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, length = 20, updatable = false)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false, length = 250)
    private String title;

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "day_name", nullable = false, length = 20)
    private String dayName;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tester_user_id", nullable = false)
    private User tester;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "qa_lead_user_id")
    private User qaLead;

    @Column(nullable = false, length = 40)
    private String environment = "Staging";

    @Column(name = "custom_environment", length = 120)
    private String customEnvironment;

    @Column(name = "build_version", length = 80)
    private String buildVersion;

    @Column(name = "testing_summary", columnDefinition = "TEXT")
    private String testingSummary;

    @Column(name = "tester_comments", columnDefinition = "TEXT")
    private String testerComments;

    /** Comma-separated test case IDs removed from this report (sync must not restore them). */
    @Column(name = "excluded_test_case_ids", length = 2000)
    private String excludedTestCaseIds;

    @Column(nullable = false, length = 20)
    private String status = "DRAFT";

    @Column(name = "total_count", nullable = false)
    private int totalCount;

    @Column(name = "passed_count", nullable = false)
    private int passedCount;

    @Column(name = "failed_count", nullable = false)
    private int failedCount;

    @Column(name = "skipped_count", nullable = false)
    private int skippedCount;

    @Column(name = "blocked_count", nullable = false)
    private int blockedCount;

    @Column(name = "not_executed_count", nullable = false)
    private int notExecutedCount;

    @Column(name = "pass_rate", nullable = false, precision = 7, scale = 2)
    private BigDecimal passRate = BigDecimal.ZERO;

    @Column(name = "fail_rate", nullable = false, precision = 7, scale = 2)
    private BigDecimal failRate = BigDecimal.ZERO;

    @OneToMany(mappedBy = "report")
    @OrderBy("id ASC")
    private List<DailyReportTestCase> testCases = new ArrayList<>();

    @OneToMany(mappedBy = "report")
    @OrderBy("id ASC")
    private List<DailyReportAttachment> attachments = new ArrayList<>();

    protected DailyReport() {
    }

    public DailyReport(String publicId, Project project, User tester) {
        this.publicId = publicId;
        this.project = project;
        this.tester = tester;
    }

    public boolean isDraft() {
        return "DRAFT".equals(status);
    }

    public String getPublicId() {
        return publicId;
    }

    public Project getProject() {
        return project;
    }

    public void setProject(Project project) {
        this.project = project;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDate getReportDate() {
        return reportDate;
    }

    public void setReportDate(LocalDate reportDate) {
        this.reportDate = reportDate;
    }

    public String getDayName() {
        return dayName;
    }

    public void setDayName(String dayName) {
        this.dayName = dayName;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Instant submittedAt) {
        this.submittedAt = submittedAt;
    }

    public User getTester() {
        return tester;
    }

    public User getQaLead() {
        return qaLead;
    }

    public void setQaLead(User qaLead) {
        this.qaLead = qaLead;
    }

    public String getEnvironment() {
        return environment;
    }

    public void setEnvironment(String environment) {
        this.environment = environment;
    }

    public String getCustomEnvironment() {
        return customEnvironment;
    }

    public void setCustomEnvironment(String customEnvironment) {
        this.customEnvironment = customEnvironment;
    }

    public String getBuildVersion() {
        return buildVersion;
    }

    public void setBuildVersion(String buildVersion) {
        this.buildVersion = buildVersion;
    }

    public String getTestingSummary() {
        return testingSummary;
    }

    public void setTestingSummary(String testingSummary) {
        this.testingSummary = testingSummary;
    }

    public String getTesterComments() {
        return testerComments;
    }

    public void setTesterComments(String testerComments) {
        this.testerComments = testerComments;
    }

    public String getExcludedTestCaseIds() {
        return excludedTestCaseIds;
    }

    public void setExcludedTestCaseIds(String excludedTestCaseIds) {
        this.excludedTestCaseIds = excludedTestCaseIds;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(int totalCount) {
        this.totalCount = totalCount;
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

    public int getNotExecutedCount() {
        return notExecutedCount;
    }

    public void setNotExecutedCount(int notExecutedCount) {
        this.notExecutedCount = notExecutedCount;
    }

    public BigDecimal getPassRate() {
        return passRate;
    }

    public void setPassRate(BigDecimal passRate) {
        this.passRate = passRate;
    }

    public BigDecimal getFailRate() {
        return failRate;
    }

    public void setFailRate(BigDecimal failRate) {
        this.failRate = failRate;
    }

    public List<DailyReportTestCase> getTestCases() {
        return testCases;
    }

    public List<DailyReportAttachment> getAttachments() {
        return attachments;
    }
}
