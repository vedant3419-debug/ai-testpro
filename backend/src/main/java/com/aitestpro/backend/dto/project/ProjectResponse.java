package com.aitestpro.backend.dto.project;

import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.ProjectStatus;
import com.aitestpro.backend.domain.enums.ProjectType;
import com.aitestpro.backend.domain.enums.UserRole;

import java.time.Instant;

public class ProjectResponse {

    private final Long id;
    private final String name;
    private final String description;
    private final ProjectType projectType;
    private final String websiteUrl;
    private final String buildVersion;
    private final String platformNotes;
    private final ProjectStatus status;
    private final Long createdByUserId;
    private final String createdByUsername;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final boolean deleted;
    private final Instant deletedAt;
    private final Long deletedByUserId;
    private final String deletedByUsername;
    private final Long lastUpdatedByUserId;
    private final String lastUpdatedByName;
    private final String lastUpdatedByRole;
    private final boolean changedByDeveloper;

    private ProjectResponse(
            Long id,
            String name,
            String description,
            ProjectType projectType,
            String websiteUrl,
            String buildVersion,
            String platformNotes,
            ProjectStatus status,
            Long createdByUserId,
            String createdByUsername,
            Instant createdAt,
            Instant updatedAt,
            boolean deleted,
            Instant deletedAt,
            Long deletedByUserId,
            String deletedByUsername,
            Long lastUpdatedByUserId,
            String lastUpdatedByName,
            String lastUpdatedByRole,
            boolean changedByDeveloper
    ) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.projectType = projectType;
        this.websiteUrl = websiteUrl;
        this.buildVersion = buildVersion;
        this.platformNotes = platformNotes;
        this.status = status;
        this.createdByUserId = createdByUserId;
        this.createdByUsername = createdByUsername;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.deleted = deleted;
        this.deletedAt = deletedAt;
        this.deletedByUserId = deletedByUserId;
        this.deletedByUsername = deletedByUsername;
        this.lastUpdatedByUserId = lastUpdatedByUserId;
        this.lastUpdatedByName = lastUpdatedByName;
        this.lastUpdatedByRole = lastUpdatedByRole;
        this.changedByDeveloper = changedByDeveloper;
    }

    public static ProjectResponse from(Project project) {
        Long deletedById = project.getDeletedBy() == null ? null : project.getDeletedBy().getId();
        String deletedByName = project.getDeletedBy() == null ? null : project.getDeletedBy().getUsername();
        User updated = project.getLastUpdatedBy() != null ? project.getLastUpdatedBy() : project.getCreatedBy();
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getProjectType() == null ? ProjectType.WEBSITE : project.getProjectType(),
                project.getWebsiteUrl(),
                project.getBuildVersion(),
                project.getPlatformNotes(),
                project.getStatus(),
                project.getCreatedBy().getId(),
                project.getCreatedBy().getUsername(),
                project.getCreatedAt(),
                project.getUpdatedAt(),
                project.isDeleted(),
                project.getDeletedAt(),
                deletedById,
                deletedByName,
                updated == null ? null : updated.getId(),
                personName(updated),
                roleLabel(updated),
                updated != null && updated.getRole() == UserRole.DEVELOPER
        );
    }

    private static String personName(User user) {
        if (user == null) {
            return null;
        }
        if (user.getFullName() != null && !user.getFullName().isBlank()) {
            return user.getFullName();
        }
        return user.getUsername();
    }

    private static String roleLabel(User user) {
        if (user == null || user.getRole() == null) {
            return null;
        }
        return switch (user.getRole()) {
            case DEVELOPER -> "Developer";
            case ADMIN -> "Admin";
            case QA_TESTER -> "Tester";
        };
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

    public ProjectType getProjectType() {
        return projectType;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public String getBuildVersion() {
        return buildVersion;
    }

    public String getPlatformNotes() {
        return platformNotes;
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

    public Long getLastUpdatedByUserId() {
        return lastUpdatedByUserId;
    }

    public String getLastUpdatedByName() {
        return lastUpdatedByName;
    }

    public String getLastUpdatedByRole() {
        return lastUpdatedByRole;
    }

    public boolean isChangedByDeveloper() {
        return changedByDeveloper;
    }
}
