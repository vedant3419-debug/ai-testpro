package com.aitestpro.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "daily_report_test_cases")
public class DailyReportTestCase extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "report_id", nullable = false)
    private DailyReport report;

    @Column(name = "result_status", nullable = false, length = 20)
    private String resultStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "test_case_id")
    private TestCase testCase;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bug_id")
    private Bug bug;

    @Column(name = "snapshot_bug_public_id", length = 20)
    private String snapshotBugPublicId;

    @Column(name = "snapshot_tc_code", length = 40)
    private String snapshotTcCode;

    @Column(name = "snapshot_title", nullable = false, length = 250)
    private String snapshotTitle;

    @Column(name = "snapshot_description", columnDefinition = "TEXT")
    private String snapshotDescription;

    @Column(name = "snapshot_steps", columnDefinition = "TEXT")
    private String snapshotSteps;

    @Column(name = "snapshot_expected", columnDefinition = "TEXT")
    private String snapshotExpected;

    @Column(name = "snapshot_actual", columnDefinition = "TEXT")
    private String snapshotActual;

    @Column(name = "snapshot_severity", length = 20)
    private String snapshotSeverity;

    @Column(name = "snapshot_priority", length = 20)
    private String snapshotPriority;

    @Column(name = "snapshot_bug_status", length = 30)
    private String snapshotBugStatus;

    @Column(name = "snapshot_assigned_dev", length = 120)
    private String snapshotAssignedDev;

    @Column(name = "snapshot_reported_by", length = 120)
    private String snapshotReportedBy;

    @Column(name = "snapshot_executed_by", length = 120)
    private String snapshotExecutedBy;

    @Column(name = "snapshot_execution_date")
    private LocalDate snapshotExecutionDate;

    @Column(name = "skip_reason", length = 500)
    private String skipReason;

    protected DailyReportTestCase() {
    }

    public DailyReportTestCase(DailyReport report, String resultStatus, String snapshotTitle) {
        this.report = report;
        this.resultStatus = resultStatus;
        this.snapshotTitle = snapshotTitle;
    }

    public DailyReport getReport() {
        return report;
    }

    public String getResultStatus() {
        return resultStatus;
    }

    public void setResultStatus(String resultStatus) {
        this.resultStatus = resultStatus;
    }

    public TestCase getTestCase() {
        return testCase;
    }

    public void setTestCase(TestCase testCase) {
        this.testCase = testCase;
    }

    public Bug getBug() {
        return bug;
    }

    public void setBug(Bug bug) {
        this.bug = bug;
    }

    public String getSnapshotBugPublicId() {
        return snapshotBugPublicId;
    }

    public void setSnapshotBugPublicId(String snapshotBugPublicId) {
        this.snapshotBugPublicId = snapshotBugPublicId;
    }

    public String getSnapshotTcCode() {
        return snapshotTcCode;
    }

    public void setSnapshotTcCode(String snapshotTcCode) {
        this.snapshotTcCode = snapshotTcCode;
    }

    public String getSnapshotTitle() {
        return snapshotTitle;
    }

    public void setSnapshotTitle(String snapshotTitle) {
        this.snapshotTitle = snapshotTitle;
    }

    public String getSnapshotDescription() {
        return snapshotDescription;
    }

    public void setSnapshotDescription(String snapshotDescription) {
        this.snapshotDescription = snapshotDescription;
    }

    public String getSnapshotSteps() {
        return snapshotSteps;
    }

    public void setSnapshotSteps(String snapshotSteps) {
        this.snapshotSteps = snapshotSteps;
    }

    public String getSnapshotExpected() {
        return snapshotExpected;
    }

    public void setSnapshotExpected(String snapshotExpected) {
        this.snapshotExpected = snapshotExpected;
    }

    public String getSnapshotActual() {
        return snapshotActual;
    }

    public void setSnapshotActual(String snapshotActual) {
        this.snapshotActual = snapshotActual;
    }

    public String getSnapshotSeverity() {
        return snapshotSeverity;
    }

    public void setSnapshotSeverity(String snapshotSeverity) {
        this.snapshotSeverity = snapshotSeverity;
    }

    public String getSnapshotPriority() {
        return snapshotPriority;
    }

    public void setSnapshotPriority(String snapshotPriority) {
        this.snapshotPriority = snapshotPriority;
    }

    public String getSnapshotBugStatus() {
        return snapshotBugStatus;
    }

    public void setSnapshotBugStatus(String snapshotBugStatus) {
        this.snapshotBugStatus = snapshotBugStatus;
    }

    public String getSnapshotAssignedDev() {
        return snapshotAssignedDev;
    }

    public void setSnapshotAssignedDev(String snapshotAssignedDev) {
        this.snapshotAssignedDev = snapshotAssignedDev;
    }

    public String getSnapshotReportedBy() {
        return snapshotReportedBy;
    }

    public void setSnapshotReportedBy(String snapshotReportedBy) {
        this.snapshotReportedBy = snapshotReportedBy;
    }

    public String getSnapshotExecutedBy() {
        return snapshotExecutedBy;
    }

    public void setSnapshotExecutedBy(String snapshotExecutedBy) {
        this.snapshotExecutedBy = snapshotExecutedBy;
    }

    public LocalDate getSnapshotExecutionDate() {
        return snapshotExecutionDate;
    }

    public void setSnapshotExecutionDate(LocalDate snapshotExecutionDate) {
        this.snapshotExecutionDate = snapshotExecutionDate;
    }

    public String getSkipReason() {
        return skipReason;
    }

    public void setSkipReason(String skipReason) {
        this.skipReason = skipReason;
    }
}
