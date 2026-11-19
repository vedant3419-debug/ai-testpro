package com.aitestpro.backend.dto.requirement;

import com.aitestpro.backend.domain.Requirement;
import com.aitestpro.backend.domain.enums.RequirementPriority;
import com.aitestpro.backend.domain.enums.RequirementStatus;

import java.time.Instant;

public class RequirementResponse {

    private final Long id;
    private final Long projectId;
    private final String title;
    private final String description;
    private final RequirementPriority priority;
    private final RequirementStatus status;
    private final int versionNo;
    private final Long createdByUserId;
    private final String createdByUsername;
    private final Instant createdAt;
    private final Instant updatedAt;

    private RequirementResponse(
            Long id,
            Long projectId,
            String title,
            String description,
            RequirementPriority priority,
            RequirementStatus status,
            int versionNo,
            Long createdByUserId,
            String createdByUsername,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.projectId = projectId;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.status = status;
        this.versionNo = versionNo;
        this.createdByUserId = createdByUserId;
        this.createdByUsername = createdByUsername;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static RequirementResponse from(Requirement requirement) {
        return new RequirementResponse(
                requirement.getId(),
                requirement.getProject().getId(),
                requirement.getTitle(),
                requirement.getDescription(),
                requirement.getPriority(),
                requirement.getStatus(),
                requirement.getVersionNo(),
                requirement.getCreatedBy().getId(),
                requirement.getCreatedBy().getUsername(),
                requirement.getCreatedAt(),
                requirement.getUpdatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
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

    public int getVersionNo() {
        return versionNo;
    }

    public Long getCreatedByUserId() {
        return createdByUserId;
    }

    public String getCreatedByUsername() {
        return createdByUsername;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
