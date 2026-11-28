package com.aitestpro.desktop.api;

/**
 * Desktop-side project DTO mapped from backend JSON.
 */
public class ProjectDto {

    private Long id;
    private String name;
    private String description;
    private String projectType;
    private String websiteUrl;
    private String buildVersion;
    private String platformNotes;
    private String status;
    private Long createdByUserId;
    private String createdByUsername;
    private String createdAt;
    private String updatedAt;
    private int memberCount;
    private int requirementCount;
    private boolean deleted;
    private String deletedAt;
    private String deletedByUsername;
    private Long lastUpdatedByUserId;
    private String lastUpdatedByName;
    private String lastUpdatedByRole;
    private boolean changedByDeveloper;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getProjectType() {
        return projectType;
    }

    public void setProjectType(String projectType) {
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getCreatedByUserId() {
        return createdByUserId;
    }

    public void setCreatedByUserId(Long createdByUserId) {
        this.createdByUserId = createdByUserId;
    }

    public String getCreatedByUsername() {
        return createdByUsername;
    }

    public void setCreatedByUsername(String createdByUsername) {
        this.createdByUsername = createdByUsername;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(int memberCount) {
        this.memberCount = memberCount;
    }

    public int getRequirementCount() {
        return requirementCount;
    }

    public void setRequirementCount(int requirementCount) {
        this.requirementCount = requirementCount;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public String getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(String deletedAt) {
        this.deletedAt = deletedAt;
    }

    public String getDeletedByUsername() {
        return deletedByUsername;
    }

    public void setDeletedByUsername(String deletedByUsername) {
        this.deletedByUsername = deletedByUsername;
    }

    public Long getLastUpdatedByUserId() {
        return lastUpdatedByUserId;
    }

    public void setLastUpdatedByUserId(Long lastUpdatedByUserId) {
        this.lastUpdatedByUserId = lastUpdatedByUserId;
    }

    public String getLastUpdatedByName() {
        return lastUpdatedByName;
    }

    public void setLastUpdatedByName(String lastUpdatedByName) {
        this.lastUpdatedByName = lastUpdatedByName;
    }

    public String getLastUpdatedByRole() {
        return lastUpdatedByRole;
    }

    public void setLastUpdatedByRole(String lastUpdatedByRole) {
        this.lastUpdatedByRole = lastUpdatedByRole;
    }

    public boolean isChangedByDeveloper() {
        return changedByDeveloper;
    }

    public void setChangedByDeveloper(boolean changedByDeveloper) {
        this.changedByDeveloper = changedByDeveloper;
    }

    public String attributionLabel() {
        if (lastUpdatedByName == null || lastUpdatedByName.isBlank()) {
            return "";
        }
        String role = lastUpdatedByRole == null || lastUpdatedByRole.isBlank() ? "User" : lastUpdatedByRole;
        return role + ": " + lastUpdatedByName;
    }
}
