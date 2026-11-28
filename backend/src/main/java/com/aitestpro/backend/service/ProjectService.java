package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.ProjectMember;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.DataOperationType;
import com.aitestpro.backend.domain.enums.ProjectStatus;
import com.aitestpro.backend.domain.enums.ProjectType;
import com.aitestpro.backend.domain.enums.UserRole;
import com.aitestpro.backend.dto.project.AssignMemberRequest;
import com.aitestpro.backend.dto.project.CreateProjectRequest;
import com.aitestpro.backend.dto.project.PermanentDeleteProjectRequest;
import com.aitestpro.backend.dto.project.ProjectMemberResponse;
import com.aitestpro.backend.dto.project.ProjectResponse;
import com.aitestpro.backend.dto.project.ProjectVerifyResponse;
import com.aitestpro.backend.dto.project.SoftDeleteProjectRequest;
import com.aitestpro.backend.dto.project.UpdateProjectRequest;
import com.aitestpro.backend.repository.ProjectMemberRepository;
import com.aitestpro.backend.repository.ProjectRepository;
import com.aitestpro.backend.repository.RequirementRepository;
import com.aitestpro.backend.repository.SmokeTestRunRepository;
import com.aitestpro.backend.repository.TestingSessionRepository;
import com.aitestpro.backend.security.AuthSupport;
import com.aitestpro.backend.security.UserPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class ProjectService {

    public static final String RECORD_TYPE = "PROJECT";

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final RequirementRepository requirementRepository;
    private final TestingSessionRepository testingSessionRepository;
    private final SmokeTestRunRepository smokeTestRunRepository;
    private final UserService userService;
    private final DataOperationLogService dataOperationLogService;

    @Value("${spring.datasource.url:}")
    private String datasourceUrl;

    public ProjectService(
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            RequirementRepository requirementRepository,
            TestingSessionRepository testingSessionRepository,
            SmokeTestRunRepository smokeTestRunRepository,
            UserService userService,
            DataOperationLogService dataOperationLogService
    ) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.requirementRepository = requirementRepository;
        this.testingSessionRepository = testingSessionRepository;
        this.smokeTestRunRepository = smokeTestRunRepository;
        this.userService = userService;
        this.dataOperationLogService = dataOperationLogService;
    }

    public ProjectResponse create(CreateProjectRequest request) {
        User creator = resolveCreator(request.getCreatedByUserId());
        ProjectType type = request.getProjectType() == null ? ProjectType.WEBSITE : request.getProjectType();
        validateTypeFields(type, request.getWebsiteUrl(), request.getBuildVersion());

        if (projectRepository.existsByNameIgnoreCaseAndCreatedByIdAndDeletedAtIsNull(
                request.getName(), creator.getId())) {
            throw new BusinessException("You already have a project named: " + request.getName());
        }
        Project project = new Project(
                request.getName().trim(),
                request.getDescription(),
                type,
                normalizeUrlForType(type, request.getWebsiteUrl()),
                blankToNull(request.getBuildVersion()),
                blankToNull(request.getPlatformNotes()),
                creator
        );
        Project saved = projectRepository.save(project);
        projectMemberRepository.save(new ProjectMember(saved, creator));
        shareWithDevelopersIfRealTesterProject(saved, creator);
        dataOperationLogService.record(
                RECORD_TYPE,
                saved.getId(),
                saved.getName(),
                DataOperationType.CREATE,
                creator,
                "Created " + type + " project"
        );
        return ProjectResponse.from(saved);
    }

    @Transactional
    public ProjectResponse getById(Long id) {
        Long userId = currentUserIdOrNull();
        if (userId != null) {
            syncDeveloperProjectShares(userService.findUser(userId));
        }
        return ProjectResponse.from(requireOwnedActiveProject(id));
    }

    @Transactional
    public List<ProjectResponse> listAll() {
        Long userId = currentUserIdOrNull();
        if (userId != null) {
            syncDeveloperProjectShares(userService.findUser(userId));
        }
        return listVisibleProjects(null).stream().map(ProjectResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listDeleted() {
        Long userId = currentUserIdOrNull();
        List<Project> projects = userId == null
                ? projectRepository.findByDeletedAtIsNotNullOrderByDeletedAtDesc()
                : projectRepository.findByCreatedByIdAndDeletedAtIsNotNullOrderByDeletedAtDesc(userId);
        return projects.stream().map(ProjectResponse::from).toList();
    }

    @Transactional
    public List<ProjectResponse> listByStatus(ProjectStatus status) {
        Long userId = currentUserIdOrNull();
        if (userId != null) {
            syncDeveloperProjectShares(userService.findUser(userId));
        }
        return listVisibleProjects(status).stream().map(ProjectResponse::from).toList();
    }

    /**
     * Both Tester and Developer see owned + member projects (same shared set).
     */
    private List<Project> listVisibleProjects(ProjectStatus status) {
        Long userId = currentUserIdOrNull();
        if (userId == null) {
            if (status == null) {
                return projectRepository.findByDeletedAtIsNullOrderByCreatedAtDesc();
            }
            return projectRepository.findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(status);
        }
        java.util.LinkedHashSet<Long> ids = new java.util.LinkedHashSet<>(
                projectMemberRepository.findAccessibleProjectIds(userId));
        for (Project owned : projectRepository.findByCreatedByIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId)) {
            ids.add(owned.getId());
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        return projectRepository.findAllById(ids).stream()
                .filter(p -> p.getDeletedAt() == null)
                .filter(p -> status == null || p.getStatus() == status)
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .toList();
    }

    /**
     * Share real tester-owned projects with all developers so both portals show the same details.
     * Skips fixture/smoke accounts so demo junk does not appear for developers.
     */
    private void syncDeveloperProjectShares(User viewer) {
        if (viewer == null || viewer.getRole() != UserRole.DEVELOPER) {
            return;
        }
        for (Project project : projectRepository.findByDeletedAtIsNullOrderByCreatedAtDesc()) {
            User owner = project.getCreatedBy();
            if (!isRealTesterOwner(owner)) {
                continue;
            }
            ensureMember(project, viewer);
        }
    }

    private void shareWithDevelopersIfRealTesterProject(Project project, User creator) {
        if (!isRealTesterOwner(creator)) {
            return;
        }
        for (User developer : userService.listActiveByRole(UserRole.DEVELOPER)) {
            ensureMember(project, developer);
        }
    }

    private void ensureMember(Project project, User user) {
        if (user == null || project == null) {
            return;
        }
        if (project.getCreatedBy().getId().equals(user.getId())) {
            return;
        }
        if (projectMemberRepository.existsByProjectIdAndUserId(project.getId(), user.getId())) {
            return;
        }
        projectMemberRepository.save(new ProjectMember(project, user));
    }

    private static boolean isRealTesterOwner(User owner) {
        if (owner == null || owner.getRole() != UserRole.QA_TESTER || !owner.isActive()) {
            return false;
        }
        String email = owner.getEmail() == null ? "" : owner.getEmail().toLowerCase(java.util.Locale.ROOT);
        if (email.endsWith("@example.com")) {
            return false;
        }
        String username = owner.getUsername() == null ? "" : owner.getUsername().toLowerCase(java.util.Locale.ROOT);
        if (username.isBlank()) {
            return false;
        }
        return !(username.startsWith("demo")
                || username.startsWith("draft")
                || username.startsWith("empty")
                || username.startsWith("flow")
                || username.startsWith("ui")
                || username.startsWith("cases")
                || username.startsWith("resume")
                || username.startsWith("trun")
                || username.startsWith("web_")
                || username.startsWith("crud_")
                || username.contains("smoke")
                || username.matches(".*\\d{5,}.*"));
    }

    public ProjectResponse update(Long id, UpdateProjectRequest request) {
        User actor = resolveCreator(null);
        Project project = requireOwnedActiveProject(id);
        ProjectType type = request.getProjectType() == null ? ProjectType.WEBSITE : request.getProjectType();
        validateTypeFields(type, request.getWebsiteUrl(), request.getBuildVersion());
        if (!project.getName().equalsIgnoreCase(request.getName())
                && projectRepository.existsByNameIgnoreCaseAndCreatedByIdAndDeletedAtIsNullAndIdNot(
                request.getName(), project.getCreatedBy().getId(), id)) {
            throw new BusinessException("You already have a project named: " + request.getName());
        }
        project.setName(request.getName().trim());
        project.setDescription(request.getDescription());
        project.setProjectType(type);
        project.setWebsiteUrl(normalizeUrlForType(type, request.getWebsiteUrl()));
        project.setBuildVersion(blankToNull(request.getBuildVersion()));
        project.setPlatformNotes(blankToNull(request.getPlatformNotes()));
        project.setLastUpdatedBy(actor);
        String note = actor.getRole() == com.aitestpro.backend.domain.enums.UserRole.DEVELOPER
                ? "Updated project fields (by Developer)"
                : "Updated project fields";
        dataOperationLogService.record(
                RECORD_TYPE,
                project.getId(),
                project.getName(),
                DataOperationType.UPDATE,
                actor,
                note
        );
        return ProjectResponse.from(project);
    }

    private void validateTypeFields(ProjectType type, String websiteUrl, String buildVersion) {
        if (type == ProjectType.WEBSITE) {
            if (websiteUrl == null || websiteUrl.isBlank()) {
                throw new BusinessException("Website projects need a URL (starting with http:// or https://).");
            }
        } else if (type == ProjectType.MOBILE_APP || type == ProjectType.DESKTOP_APP) {
            if (buildVersion == null || buildVersion.isBlank()) {
                throw new BusinessException(type == ProjectType.MOBILE_APP
                        ? "Mobile App projects need a build version (e.g. 1.0.0)."
                        : "Desktop App projects need a build version (e.g. 1.0.0).");
            }
        }
    }

    private String normalizeUrlForType(ProjectType type, String websiteUrl) {
        if (type != ProjectType.WEBSITE) {
            return blankToNull(websiteUrl);
        }
        return normalizeUrl(websiteUrl);
    }

    private String normalizeUrl(String websiteUrl) {
        if (websiteUrl == null) {
            return null;
        }
        String trimmed = websiteUrl.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String lower = trimmed.toLowerCase();
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            throw new BusinessException("Website URL must start with http:// or https://");
        }
        return trimmed;
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private User resolveCreator(Long createdByUserId) {
        UserPrincipal principal = AuthSupport.currentPrincipalOrNull();
        if (principal != null) {
            return userService.findUser(principal.getId());
        }
        if (createdByUserId == null) {
            throw new BusinessException("Please sign in to create a project.");
        }
        return userService.findUser(createdByUserId);
    }

    private Long currentUserIdOrNull() {
        UserPrincipal principal = AuthSupport.currentPrincipalOrNull();
        return principal == null ? null : principal.getId();
    }

    private Project requireOwnedActiveProject(Long id) {
        Project project = findActiveProject(id);
        assertCanAccess(project);
        return project;
    }

    private void assertCanAccess(Project project) {
        UserPrincipal principal = AuthSupport.currentPrincipalOrNull();
        if (principal == null) {
            return;
        }
        Long userId = principal.getId();
        if (project.getCreatedBy().getId().equals(userId)) {
            return;
        }
        if (projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId)) {
            return;
        }
        User user = userService.findUser(userId);
        if (user.getRole() == UserRole.ADMIN) {
            return;
        }
        throw new BusinessException("You do not have access to this project.");
    }

    public ProjectResponse archive(Long id) {
        Project project = findActiveProject(id);
        project.archive();
        return ProjectResponse.from(project);
    }

    /**
     * Soft-delete: hide from active lists; keep MySQL row for recycle bin.
     * Idempotent: if already soft-deleted, returns current state (no 404).
     */
    public ProjectResponse softDelete(Long id, SoftDeleteProjectRequest request) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + id));
        assertCanAccess(project);
        User actor = resolveActor(request.getDeletedByUserId(), project);
        if (project.isDeleted()) {
            return ProjectResponse.from(project);
        }
        project.softDelete(actor);
        dataOperationLogService.record(
                RECORD_TYPE,
                project.getId(),
                project.getName(),
                DataOperationType.SOFT_DELETE,
                actor,
                "Moved to recycle bin"
        );
        return ProjectResponse.from(project);
    }

    public ProjectResponse restore(Long id) {
        Project project = findDeletedProject(id);
        assertCanAccess(project);
        if (projectRepository.existsByNameIgnoreCaseAndCreatedByIdAndDeletedAtIsNull(
                project.getName(), project.getCreatedBy().getId())) {
            throw new BusinessException(
                    "Cannot restore: you already have an active project named \"" + project.getName() + "\""
            );
        }
        project.restore();
        dataOperationLogService.record(
                RECORD_TYPE,
                project.getId(),
                project.getName(),
                DataOperationType.RESTORE,
                project.getCreatedBy(),
                "Restored from recycle bin"
        );
        return ProjectResponse.from(project);
    }

    /**
     * Physically removes the project (active or soft-deleted).
     * Related rows cascade via FK (members, requirements, sessions, smoke runs).
     * Idempotent: if the row is already gone, returns without error.
     *
     * @return true if a row was deleted; false if it was already absent
     */
    public boolean permanentDelete(Long id, PermanentDeleteProjectRequest request) {
        var existing = projectRepository.findById(id);
        if (existing.isEmpty()) {
            return false;
        }
        Project project = existing.get();
        assertCanAccess(project);
        User actor = resolveActor(request.getConfirmedByUserId(), project);
        if (!project.getName().equals(request.getConfirmName())) {
            throw new BusinessException(
                    "Confirmation name does not match. Type the exact project name to permanently delete."
            );
        }
        Map<String, Long> related = relatedCounts(id);
        long relatedTotal = related.values().stream().mapToLong(Long::longValue).sum();
        if (relatedTotal > 0 && !request.isConfirmCascade()) {
            throw new BusinessException(
                    "This project has related records that will also be permanently deleted: "
                            + related
                            + ". Set confirmCascade=true after reviewing."
            );
        }
        String name = project.getName();
        Long projectId = project.getId();
        projectRepository.delete(project);
        dataOperationLogService.record(
                RECORD_TYPE,
                projectId,
                name,
                DataOperationType.PERMANENT_DELETE,
                actor,
                "Permanently deleted. Related removed: " + related
        );
        return true;
    }

    /**
     * @deprecated Prefer softDelete. Kept temporarily for callers that still hit DELETE without body.
     */
    @Deprecated
    public void delete(Long id) {
        SoftDeleteProjectRequest request = new SoftDeleteProjectRequest();
        // Fallback actor: project creator
        Project project = findActiveProject(id);
        request.setDeletedByUserId(project.getCreatedBy().getId());
        softDelete(id, request);
    }

    public ProjectVerifyResponse verifyInDatabase(Long id) {
        Instant verifiedAt = Instant.now();
        String databaseName = extractDatabaseName(datasourceUrl);
        return projectRepository.findById(id)
                .map(project -> {
                    Map<String, Long> related = relatedCounts(id);
                    String status = project.isDeleted() ? "SOFT_DELETED" : "ACTIVE";
                    dataOperationLogService.record(
                            RECORD_TYPE,
                            project.getId(),
                            project.getName(),
                            DataOperationType.VERIFY,
                            project.getCreatedBy(),
                            "Verified in MySQL as " + status
                    );
                    return new ProjectVerifyResponse(
                            id,
                            true,
                            status,
                            databaseName,
                            "projects",
                            ProjectResponse.from(project),
                            related,
                            verifiedAt
                    );
                })
                .orElseGet(() -> new ProjectVerifyResponse(
                        id,
                        false,
                        "ABSENT",
                        databaseName,
                        "projects",
                        null,
                        Map.of(),
                        verifiedAt
                ));
    }

    @Transactional(readOnly = true)
    public Map<String, Long> relatedCounts(Long projectId) {
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("project_members", projectMemberRepository.countByProjectId(projectId));
        counts.put("requirements", requirementRepository.countByProjectId(projectId));
        counts.put("testing_sessions", testingSessionRepository.countByProjectId(projectId));
        counts.put("smoke_test_runs", smokeTestRunRepository.countByProjectId(projectId));
        return counts;
    }

    public ProjectMemberResponse assignMember(Long projectId, AssignMemberRequest request) {
        Project project = findActiveProject(projectId);
        User user = userService.findUser(request.getUserId());
        if (projectMemberRepository.existsByProjectIdAndUserId(projectId, user.getId())) {
            throw new BusinessException("User is already a member of this project");
        }
        ProjectMember member = projectMemberRepository.save(new ProjectMember(project, user));
        return ProjectMemberResponse.from(member);
    }

    public void removeMember(Long projectId, Long userId) {
        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Project member not found for project " + projectId + " and user " + userId
                ));
        projectMemberRepository.delete(member);
    }

    @Transactional(readOnly = true)
    public List<ProjectMemberResponse> listMembers(Long projectId) {
        findActiveProject(projectId);
        return projectMemberRepository.findByProjectIdOrderByAssignedAtAsc(projectId)
                .stream()
                .map(ProjectMemberResponse::from)
                .toList();
    }

    /**
     * Active projects only (not in recycle bin). Used by smoke tests and sessions.
     */
    public Project findProject(Long id) {
        return findActiveProject(id);
    }

    public Project findActiveProject(Long id) {
        return projectRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + id));
    }

    public Project findDeletedProject(Long id) {
        return projectRepository.findByIdAndDeletedAtIsNotNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Deleted project not found in recycle bin: " + id
                ));
    }

    public Project findAnyProject(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + id));
        assertCanAccess(project);
        return project;
    }

    private User resolveActor(Long requestedId, Project project) {
        UserPrincipal principal = AuthSupport.currentPrincipalOrNull();
        if (principal != null) {
            return userService.findUser(principal.getId());
        }
        if (requestedId != null) {
            return userService.findUser(requestedId);
        }
        return project.getCreatedBy();
    }

    private String extractDatabaseName(String url) {
        if (url == null || url.isBlank()) {
            return "unknown";
        }
        int start = url.lastIndexOf('/');
        if (start < 0 || start + 1 >= url.length()) {
            return "unknown";
        }
        String rest = url.substring(start + 1);
        int q = rest.indexOf('?');
        return q >= 0 ? rest.substring(0, q) : rest;
    }
}
