package com.aitestpro.backend.domain;

import com.aitestpro.backend.domain.enums.TestRunStatus;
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
@Table(name = "test_runs")
public class TestRun extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "build_version", length = 80)
    private String buildVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TestRunStatus status = TestRunStatus.IN_PROGRESS;

    @Column(length = 1000)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    @OneToMany(mappedBy = "testRun")
    @OrderBy("sortOrder ASC, id ASC")
    private List<TestRunResult> results = new ArrayList<>();

    protected TestRun() {
    }

    public TestRun(Project project, String name, String buildVersion, User createdBy) {
        this.project = project;
        this.name = name;
        this.buildVersion = buildVersion;
        this.createdBy = createdBy;
        this.status = TestRunStatus.IN_PROGRESS;
        this.startedAt = Instant.now();
    }

    public Project getProject() {
        return project;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBuildVersion() {
        return buildVersion;
    }

    public void setBuildVersion(String buildVersion) {
        this.buildVersion = buildVersion;
    }

    public TestRunStatus getStatus() {
        return status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public List<TestRunResult> getResults() {
        return results;
    }

    public void markCompleted() {
        this.status = TestRunStatus.COMPLETED;
        this.completedAt = Instant.now();
    }

    public void abandon() {
        this.status = TestRunStatus.ABANDONED;
        this.completedAt = Instant.now();
    }
}
