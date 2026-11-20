package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.ProjectMember;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.ProjectStatus;
import com.aitestpro.backend.dto.project.AssignMemberRequest;
import com.aitestpro.backend.dto.project.CreateProjectRequest;
import com.aitestpro.backend.dto.project.ProjectMemberResponse;
import com.aitestpro.backend.dto.project.ProjectResponse;
import com.aitestpro.backend.dto.project.UpdateProjectRequest;
import com.aitestpro.backend.repository.ProjectMemberRepository;
import com.aitestpro.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserService userService;

    public ProjectService(
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserService userService
    ) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userService = userService;
    }

    public ProjectResponse create(CreateProjectRequest request) {
        if (projectRepository.existsByNameIgnoreCase(request.getName())) {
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

        // Creator is automatically a member
        projectMemberRepository.save(new ProjectMember(saved, creator));
        return ProjectResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ProjectResponse getById(Long id) {
        return ProjectResponse.from(findProject(id));
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listAll() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listByStatus(ProjectStatus status) {
        return projectRepository.findByStatusOrderByCreatedAtDesc(status)
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    public ProjectResponse update(Long id, UpdateProjectRequest request) {
        Project project = findProject(id);
        if (!project.getName().equalsIgnoreCase(request.getName())
                && projectRepository.existsByNameIgnoreCase(request.getName())) {
            throw new BusinessException("Project name already exists: " + request.getName());
        }
        project.setName(request.getName().trim());
        project.setDescription(request.getDescription());
        project.setWebsiteUrl(normalizeUrl(request.getWebsiteUrl()));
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
        Project project = findProject(id);
        project.archive();
        return ProjectResponse.from(project);
    }

    public void delete(Long id) {
        Project project = findProject(id);
        projectRepository.delete(project);
    }

    public ProjectMemberResponse assignMember(Long projectId, AssignMemberRequest request) {
        Project project = findProject(projectId);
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
        findProject(projectId);
        return projectMemberRepository.findByProjectIdOrderByAssignedAtAsc(projectId)
                .stream()
                .map(ProjectMemberResponse::from)
                .toList();
    }

    public Project findProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + id));
    }
}
