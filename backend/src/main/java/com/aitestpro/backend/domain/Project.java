package com.aitestpro.backend.domain;

import com.aitestpro.backend.domain.enums.ProjectStatus;
import com.aitestpro.backend.domain.enums.ProjectType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "projects")
public class Project extends BaseEntity {

    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "project_type", nullable = false, length = 30)
    private ProjectType projectType = ProjectType.WEBSITE;

    @Column(name = "website_url", length = 2048)
    private String websiteUrl;

    @Column(name = "build_version", length = 80)
    private String buildVersion;

    @Column(name = "platform_notes", length = 500)
    private String platformNotes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProjectStatus status = ProjectStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "last_updated_by_id")
    private User lastUpdatedBy;

    @Column(name = "deleted_at")
    private java.time.Instant deletedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deleted_by_id")
    private User deletedBy;

    protected Project() {
    }

    public Project(
            String name,
            String description,
            ProjectType projectType,
            String websiteUrl,
            String buildVersion,
            String platformNotes,
            User createdBy
    ) {
        this.name = name;
        this.description = description;
        this.projectType = projectType == null ? ProjectType.WEBSITE : projectType;
        this.websiteUrl = websiteUrl;
        this.buildVersion = buildVersion;
        this.platformNotes = platformNotes;
        this.createdBy = createdBy;
        this.lastUpdatedBy = createdBy;
        this.status = ProjectStatus.ACTIVE;
    }

    public Project(String name, String description, String websiteUrl, User createdBy) {
        this(name, description, ProjectType.WEBSITE, websiteUrl, null, null, createdBy);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ProjectType getProjectType() {
        return projectType;
    }

    public void setProjectType(ProjectType projectType) {
        this.projectType = projectType;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public void setWebsiteUrl(String websiteUrl) {
        this.websiteUrl = websiteUrl;
    }

    public String getBuildVersion() {
        return buildVersion;
    }

    public void setBuildVersion(String buildVersion) {
        this.buildVersion = buildVersion;
    }

    public String getPlatformNotes() {
        return platformNotes;
    }

    public void setPlatformNotes(String platformNotes) {
        this.platformNotes = platformNotes;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public void setStatus(ProjectStatus status) {
        this.status = status;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public User getLastUpdatedBy() {
        return lastUpdatedBy;
    }

    public void setLastUpdatedBy(User lastUpdatedBy) {
        this.lastUpdatedBy = lastUpdatedBy;
    }

    public java.time.Instant getDeletedAt() {
        return deletedAt;
    }

    public User getDeletedBy() {
        return deletedBy;
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public void archive() {
        this.status = ProjectStatus.ARCHIVED;
    }

    public void softDelete(User deletedByUser) {
        this.deletedAt = java.time.Instant.now();
        this.deletedBy = deletedByUser;
    }

    public void restore() {
        this.deletedAt = null;
        this.deletedBy = null;
    }
}
