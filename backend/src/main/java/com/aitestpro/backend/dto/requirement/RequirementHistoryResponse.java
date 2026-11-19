package com.aitestpro.backend.dto.requirement;

import com.aitestpro.backend.domain.RequirementHistory;
import com.aitestpro.backend.domain.enums.RequirementPriority;
import com.aitestpro.backend.domain.enums.RequirementStatus;

import java.time.Instant;

public class RequirementHistoryResponse {

    private final Long id;
    private final Long requirementId;
    private final int versionNo;
    private final String title;
    private final String description;
    private final RequirementPriority priority;
    private final RequirementStatus status;
    private final Long changedByUserId;
    private final String changedByUsername;
    private final Instant changedAt;
    private final String changeSummary;

    private RequirementHistoryResponse(
            Long id,
            Long requirementId,
            int versionNo,
            String title,
            String description,
            RequirementPriority priority,
            RequirementStatus status,
            Long changedByUserId,
            String changedByUsername,
            Instant changedAt,
            String changeSummary
    ) {
        this.id = id;
        this.requirementId = requirementId;
        this.versionNo = versionNo;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.status = status;
        this.changedByUserId = changedByUserId;
        this.changedByUsername = changedByUsername;
        this.changedAt = changedAt;
        this.changeSummary = changeSummary;
    }

    public static RequirementHistoryResponse from(RequirementHistory history) {
        return new RequirementHistoryResponse(
                history.getId(),
                history.getRequirement().getId(),
                history.getVersionNo(),
                history.getTitle(),
                history.getDescription(),
                history.getPriority(),
                history.getStatus(),
                history.getChangedBy().getId(),
                history.getChangedBy().getUsername(),
                history.getChangedAt(),
                history.getChangeSummary()
        );
    }

    public Long getId() {
        return id;
    }

    public Long getRequirementId() {
        return requirementId;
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

    public Long getChangedByUserId() {
        return changedByUserId;
    }

    public String getChangedByUsername() {
        return changedByUsername;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public String getChangeSummary() {
        return changeSummary;
    }
}
