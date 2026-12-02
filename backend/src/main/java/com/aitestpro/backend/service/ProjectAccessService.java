package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ForbiddenException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.UserRole;
import com.aitestpro.backend.repository.ProjectMemberRepository;
import com.aitestpro.backend.repository.ProjectRepository;
import com.aitestpro.backend.security.AuthSupport;
import com.aitestpro.backend.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared ownership / membership checks for project-scoped resources.
 */
@Service
@Transactional(readOnly = true)
public class ProjectAccessService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserService userService;

    public ProjectAccessService(
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserService userService
    ) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userService = userService;
    }

    public User requireCurrentUser() {
        UserPrincipal principal = AuthSupport.currentPrincipalOrNull();
        if (principal == null) {
            throw new BusinessException("Please sign in to continue.");
        }
        return userService.findUser(principal.getId());
    }

    public boolean isDeveloper(User user) {
        return user != null && user.getRole() == UserRole.DEVELOPER;
    }

    public boolean isTester(User user) {
        return user != null && (user.getRole() == UserRole.QA_TESTER || user.getRole() == UserRole.ADMIN);
    }

    /**
     * Test-case mutations and tester-owned workflows (bugs create/edit/close, daily reports).
     */
    public User requireTester() {
        User user = requireCurrentUser();
        if (!isTester(user)) {
            throw new ForbiddenException(
                    "Only testers can change test cases or bug tickets. "
                            + "Use Connect to ask a tester to make the change.");
        }
        return user;
    }

    /**
     * Project access for nested resources (same rules as {@link #requireProjectAccess}).
     */
    public Project requireOwnedProject(Long projectId) {
        return requireProjectAccess(projectId);
    }

    /**
     * Owner or project member may access project details and related data.
     * Developers see the same shared projects as members (synced from real tester projects).
     */
    /**
     * Same rules as {@link #requireProjectAccess}, but a denied project does not abort the caller's transaction.
     */
    public boolean canAccessProject(Long projectId) {
        try {
            requireProjectAccess(projectId);
            return true;
        } catch (ForbiddenException | ResourceNotFoundException ex) {
            return false;
        }
    }

    public Project requireProjectAccess(Long projectId) {
        Project project = projectRepository.findByIdAndDeletedAtIsNull(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + projectId));
        UserPrincipal principal = AuthSupport.currentPrincipalOrNull();
        if (principal == null) {
            return project;
        }
        Long userId = principal.getId();
        boolean isOwner = project.getCreatedBy().getId().equals(userId);
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(projectId, userId);
        if (isOwner || isMember) {
            return project;
        }
        User user = userService.findUser(userId);
        if (user.getRole() == UserRole.ADMIN) {
            return project;
        }
        throw new ForbiddenException("You do not have access to this project.");
    }
}
