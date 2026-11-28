package com.aitestpro.backend.domain;

import com.aitestpro.backend.domain.enums.ResultStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "bug_retests")
public class BugRetest extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bug_id", nullable = false)
    private Bug bug;

    @Column(name = "build_version", nullable = false, length = 80)
    private String buildVersion;

    @Column(name = "actual_result", nullable = false, columnDefinition = "TEXT")
    private String actualResult;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResultStatus outcome;

    @Column(length = 1000)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    protected BugRetest() {
    }

    public BugRetest(
            Bug bug,
            String buildVersion,
            String actualResult,
            ResultStatus outcome,
            String notes,
            User createdBy
    ) {
        this.bug = bug;
        this.buildVersion = buildVersion;
        this.actualResult = actualResult;
        this.outcome = outcome;
        this.notes = notes;
        this.createdBy = createdBy;
    }

    public Bug getBug() {
        return bug;
    }

    public String getBuildVersion() {
        return buildVersion;
    }

    public String getActualResult() {
        return actualResult;
    }

    public ResultStatus getOutcome() {
        return outcome;
    }

    public String getNotes() {
        return notes;
    }

    public User getCreatedBy() {
        return createdBy;
    }
}
