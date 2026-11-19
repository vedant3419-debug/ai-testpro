package com.aitestpro.backend.dto.project;

import com.aitestpro.backend.domain.ProjectMember;
import com.aitestpro.backend.domain.enums.UserRole;

import java.time.Instant;

public class ProjectMemberResponse {

    private final Long id;
    private final Long projectId;
    private final Long userId;
    private final String username;
    private final String fullName;
    private final UserRole role;
    private final Instant assignedAt;

    private ProjectMemberResponse(
            Long id,
            Long projectId,
            Long userId,
            String username,
            String fullName,
            UserRole role,
            Instant assignedAt
    ) {
        this.id = id;
        this.projectId = projectId;
        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.assignedAt = assignedAt;
    }

    public static ProjectMemberResponse from(ProjectMember member) {
        return new ProjectMemberResponse(
                member.getId(),
                member.getProject().getId(),
                member.getUser().getId(),
                member.getUser().getUsername(),
                member.getUser().getFullName(),
                member.getUser().getRole(),
                member.getAssignedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public UserRole getRole() {
        return role;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }
}
