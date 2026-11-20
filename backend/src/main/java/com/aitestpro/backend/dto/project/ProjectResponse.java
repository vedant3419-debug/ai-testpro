package com.aitestpro.backend.dto.project;

import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.enums.ProjectStatus;

import java.time.Instant;

public class ProjectResponse {

    private final Long id;
    private final String name;
    private final String description;
    private final String websiteUrl;
    private final ProjectStatus status;
    private final Long createdByUserId;
    private final String createdByUsername;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final boolean deleted;
    private final Instant deletedAt;
    private final Long deletedByUserId;
    private final String deletedByUsername;

    private ProjectResponse(
            Long id,
            String name,
            String description,
            String websiteUrl,
            ProjectStatus status,
            Long createdByUserId,
            String createdByUsername,
            Instant createdAt,
            Instant updatedAt,
            boolean deleted,
            Instant deletedAt,
            Long deletedByUserId,
            String deletedByUsername
    ) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.websiteUrl = websiteUrl;
        this.status = status;
        this.createdByUserId = createdByUserId;
        this.createdByUsername = createdByUsername;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.deleted = deleted;
        this.deletedAt = deletedAt;
        this.deletedByUserId = deletedByUserId;
        this.deletedByUsername = deletedByUsername;
    }

    public static ProjectResponse from(Project project) {
        Long deletedById = project.getDeletedBy() == null ? null : project.getDeletedBy().getId();
        String deletedByName = project.getDeletedBy() == null ? null : project.getDeletedBy().getUsername();
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getWebsiteUrl(),
                project.getStatus(),
                project.getCreatedBy().getId(),
                project.getCreatedBy().getUsername(),
                project.getCreatedAt(),
                project.getUpdatedAt(),
                project.isDeleted(),
                project.getDeletedAt(),
                deletedById,
                deletedByName
        );
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public ProjectStatus getStatus() {
        return status;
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

    public boolean isDeleted() {
        return deleted;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public Long getDeletedByUserId() {
        return deletedByUserId;
    }

    public String getDeletedByUsername() {
        return deletedByUsername;
    }
}
