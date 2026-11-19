package com.aitestpro.backend.service;

import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.Requirement;
import com.aitestpro.backend.domain.RequirementHistory;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.dto.requirement.CreateRequirementRequest;
import com.aitestpro.backend.dto.requirement.RequirementHistoryResponse;
import com.aitestpro.backend.dto.requirement.RequirementResponse;
import com.aitestpro.backend.dto.requirement.UpdateRequirementRequest;
import com.aitestpro.backend.repository.RequirementHistoryRepository;
import com.aitestpro.backend.repository.RequirementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class RequirementService {

    private final RequirementRepository requirementRepository;
    private final RequirementHistoryRepository requirementHistoryRepository;
    private final ProjectService projectService;
    private final UserService userService;

    public RequirementService(
            RequirementRepository requirementRepository,
            RequirementHistoryRepository requirementHistoryRepository,
            ProjectService projectService,
            UserService userService
    ) {
        this.requirementRepository = requirementRepository;
        this.requirementHistoryRepository = requirementHistoryRepository;
        this.projectService = projectService;
        this.userService = userService;
    }

    public RequirementResponse create(CreateRequirementRequest request) {
        Project project = projectService.findProject(request.getProjectId());
        User creator = userService.findUser(request.getCreatedByUserId());

        Requirement requirement = new Requirement(
                project,
                request.getTitle().trim(),
                request.getDescription().trim(),
                request.getPriority(),
                creator
        );
        Requirement saved = requirementRepository.save(requirement);

        requirementHistoryRepository.save(new RequirementHistory(
                saved,
                creator,
                "Requirement created"
        ));
        return RequirementResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public RequirementResponse getById(Long id) {
        return RequirementResponse.from(findRequirement(id));
    }

    @Transactional(readOnly = true)
    public List<RequirementResponse> listByProject(Long projectId) {
        projectService.findProject(projectId);
        return requirementRepository.findByProjectIdOrderByCreatedAtDesc(projectId)
                .stream()
                .map(RequirementResponse::from)
                .toList();
    }

    public RequirementResponse update(Long id, UpdateRequirementRequest request) {
        Requirement requirement = findRequirement(id);
        User changedBy = userService.findUser(request.getChangedByUserId());

        requirement.setTitle(request.getTitle().trim());
        requirement.setDescription(request.getDescription().trim());
        requirement.setPriority(request.getPriority());
        requirement.setStatus(request.getStatus());
        requirement.incrementVersion();

        String summary = request.getChangeSummary() == null || request.getChangeSummary().isBlank()
                ? "Requirement updated"
                : request.getChangeSummary().trim();

        requirementHistoryRepository.save(new RequirementHistory(requirement, changedBy, summary));
        return RequirementResponse.from(requirement);
    }

    public void delete(Long id) {
        Requirement requirement = findRequirement(id);
        requirementRepository.delete(requirement);
    }

    @Transactional(readOnly = true)
    public List<RequirementHistoryResponse> listHistory(Long requirementId) {
        findRequirement(requirementId);
        return requirementHistoryRepository.findByRequirementIdOrderByVersionNoDesc(requirementId)
                .stream()
                .map(RequirementHistoryResponse::from)
                .toList();
    }

    private Requirement findRequirement(Long id) {
        return requirementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Requirement not found: " + id));
    }
}
