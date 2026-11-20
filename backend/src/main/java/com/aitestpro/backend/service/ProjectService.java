package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.ProjectMember;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.DataOperationType;
import com.aitestpro.backend.domain.enums.ProjectStatus;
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
        if (projectRepository.existsByNameIgnoreCaseAndDeletedAtIsNull(request.getName())) {
            throw new BusinessException("Project name already exists: " + request.getName());
        }
        User creator = userService.findUser(request.getCreatedByUserId());
        Project project = new Project(
                request.getName().trim(),
                request.getDescription(),
                normalizeUrl(request.getWebsiteUrl()),
                creator
        );
        Project saved = projectRepository.save(project);
        projectMemberRepository.save(new ProjectMember(saved, creator));
        dataOperationLogService.record(
                RECORD_TYPE,
                saved.getId(),
                saved.getName(),
                DataOperationType.CREATE,
                creator,
                "Created project"
        );
        return ProjectResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ProjectResponse getById(Long id) {
        return ProjectResponse.from(findActiveProject(id));
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listAll() {
        return projectRepository.findByDeletedAtIsNullOrderByCreatedAtDesc()
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listDeleted() {
        return projectRepository.findByDeletedAtIsNotNullOrderByDeletedAtDesc()
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listByStatus(ProjectStatus status) {
        return projectRepository.findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(status)
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    public ProjectResponse update(Long id, UpdateProjectRequest request) {
        Project project = findActiveProject(id);
        if (!project.getName().equalsIgnoreCase(request.getName())
                && projectRepository.existsByNameIgnoreCaseAndDeletedAtIsNullAndIdNot(request.getName(), id)) {
            throw new BusinessException("Project name already exists: " + request.getName());
        }
        project.setName(request.getName().trim());
        project.setDescription(request.getDescription());
        project.setWebsiteUrl(normalizeUrl(request.getWebsiteUrl()));
        dataOperationLogService.record(
                RECORD_TYPE,
                project.getId(),
                project.getName(),
                DataOperationType.UPDATE,
                project.getCreatedBy(),
                "Updated project fields"
        );
        return ProjectResponse.from(project);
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

    public ProjectResponse archive(Long id) {
        Project project = findActiveProject(id);
        project.archive();
        return ProjectResponse.from(project);
    }

    /**
     * Soft-delete: hide from active lists; keep MySQL row for recycle bin.
     */
    public ProjectResponse softDelete(Long id, SoftDeleteProjectRequest request) {
        Project project = findActiveProject(id);
        User actor = userService.findUser(request.getDeletedByUserId());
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
        if (projectRepository.existsByNameIgnoreCaseAndDeletedAtIsNull(project.getName())) {
            throw new BusinessException(
                    "Cannot restore: an active project already uses the name \"" + project.getName() + "\""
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
     * Physically removes the project. Related rows cascade via FK (members, requirements, sessions, smoke runs).
     */
    public void permanentDelete(Long id, PermanentDeleteProjectRequest request) {
        Project project = findDeletedProject(id);
        User actor = userService.findUser(request.getConfirmedByUserId());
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
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + id));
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
