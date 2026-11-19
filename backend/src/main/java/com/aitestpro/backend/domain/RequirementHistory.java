package com.aitestpro.backend.domain;

import com.aitestpro.backend.domain.enums.RequirementPriority;
import com.aitestpro.backend.domain.enums.RequirementStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "requirement_history")
public class RequirementHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requirement_id", nullable = false)
    private Requirement requirement;

    @Column(name = "version_no", nullable = false)
    private int versionNo;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequirementPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RequirementStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "changed_by_id", nullable = false)
    private User changedBy;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    @Column(name = "change_summary", length = 500)
    private String changeSummary;

    protected RequirementHistory() {
    }

    public RequirementHistory(
            Requirement requirement,
            User changedBy,
            String changeSummary
    ) {
        this.requirement = requirement;
        this.versionNo = requirement.getVersionNo();
        this.title = requirement.getTitle();
        this.description = requirement.getDescription();
        this.priority = requirement.getPriority();
        this.status = requirement.getStatus();
        this.changedBy = changedBy;
        this.changeSummary = changeSummary;
    }

    @PrePersist
    protected void onCreate() {
        this.changedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Requirement getRequirement() {
        return requirement;
    }

    public int getVersionNo() {
        return versionNo;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public RequirementPriority getPriority() {
        return priority;
    }

    public RequirementStatus getStatus() {
        return status;
    }

    public User getChangedBy() {
        return changedBy;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public String getChangeSummary() {
        return changeSummary;
    }
}
