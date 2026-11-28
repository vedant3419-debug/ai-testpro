package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.Requirement;
import com.aitestpro.backend.domain.TestCase;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.ExecutionStatus;
import com.aitestpro.backend.domain.enums.RequirementPriority;
import com.aitestpro.backend.domain.enums.TestCaseType;
import com.aitestpro.backend.dto.testcase.TestCaseRequest;
import com.aitestpro.backend.dto.testcase.TestCaseResponse;
import com.aitestpro.backend.repository.RequirementRepository;
import com.aitestpro.backend.repository.TestCaseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TestCaseService {

    private final TestCaseRepository testCaseRepository;
    private final RequirementRepository requirementRepository;
    private final ProjectAccessService projectAccessService;

    public TestCaseService(
            TestCaseRepository testCaseRepository,
            RequirementRepository requirementRepository,
            ProjectAccessService projectAccessService
    ) {
        this.testCaseRepository = testCaseRepository;
        this.requirementRepository = requirementRepository;
        this.projectAccessService = projectAccessService;
    }

    public TestCaseResponse create(TestCaseRequest request) {
        User user = projectAccessService.requireCurrentUser();
        Project project = projectAccessService.requireOwnedProject(request.getProjectId());
        Requirement requirement = resolveRequirement(project.getId(), request.getRequirementId());
        TestCase saved = testCaseRepository.save(new TestCase(
                project,
                requirement,
                request.getTitle().trim(),
                blankToNull(request.getPreconditions()),
                request.getSteps().trim(),
                request.getExpectedResult().trim(),
                request.getCaseType() == null ? TestCaseType.POSITIVE : request.getCaseType(),
                request.getPriority() == null ? RequirementPriority.MEDIUM : request.getPriority(),
                user
        ));
        saved.setLastUpdatedBy(user);
        applyExecutionFields(saved, request, true);
        return TestCaseResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<TestCaseResponse> listByProject(Long projectId) {
        projectAccessService.requireOwnedProject(projectId);
        return testCaseRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream()
                .map(TestCaseResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TestCaseResponse get(Long id) {
        return TestCaseResponse.from(requireOwnedCase(id));
    }

    public TestCaseResponse update(Long id, TestCaseRequest request) {
        User user = projectAccessService.requireCurrentUser();
        TestCase testCase = requireOwnedCase(id);
        Requirement requirement = resolveRequirement(testCase.getProject().getId(), request.getRequirementId());
        testCase.setTitle(request.getTitle().trim());
        testCase.setPreconditions(blankToNull(request.getPreconditions()));
        testCase.setSteps(request.getSteps().trim());
        testCase.setExpectedResult(request.getExpectedResult().trim());
        testCase.setCaseType(request.getCaseType() == null ? TestCaseType.POSITIVE : request.getCaseType());
        testCase.setPriority(request.getPriority() == null ? RequirementPriority.MEDIUM : request.getPriority());
        testCase.setRequirement(requirement);
        testCase.setLastUpdatedBy(user);
        applyExecutionFields(testCase, request, false);
        return TestCaseResponse.from(testCase);
    }

    private void applyExecutionFields(TestCase testCase, TestCaseRequest request, boolean creating) {
        ExecutionStatus executionStatus = request.getExecutionStatus();
        if (executionStatus == null) {
            executionStatus = creating ? ExecutionStatus.NOT_RUN : testCase.getExecutionStatus();
        }
        String actual = request.getActualResult() != null
                ? blankToNull(request.getActualResult())
                : testCase.getActualResult();
        if (executionStatus == ExecutionStatus.FAIL && (actual == null || actual.isBlank())) {
            throw new BusinessException("Enter a short note in Actual Result before marking Failed.");
        }
        testCase.setExecutionStatus(executionStatus);
        if (request.getActualResult() != null || creating) {
            testCase.setActualResult(blankToNull(request.getActualResult()));
        }
    }

    public void delete(Long id) {
        projectAccessService.requireCurrentUser();
        TestCase testCase = requireOwnedCase(id);
        testCaseRepository.delete(testCase);
    }

    public TestCase requireOwnedCase(Long id) {
        TestCase testCase = testCaseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Test case not found: " + id));
        projectAccessService.requireOwnedProject(testCase.getProject().getId());
        return testCase;
    }

    private Requirement resolveRequirement(Long projectId, Long requirementId) {
        if (requirementId == null) {
            return null;
        }
        Requirement requirement = requirementRepository.findById(requirementId)
                .orElseThrow(() -> new ResourceNotFoundException("Requirement not found: " + requirementId));
        if (!requirement.getProject().getId().equals(projectId)) {
            throw new ResourceNotFoundException("Requirement does not belong to this project.");
        }
        return requirement;
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
