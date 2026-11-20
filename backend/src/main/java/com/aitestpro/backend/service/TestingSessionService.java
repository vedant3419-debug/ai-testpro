package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.TestingSession;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.ApplicationType;
import com.aitestpro.backend.domain.enums.TestingSessionStatus;
import com.aitestpro.backend.dto.session.CreateTestingSessionRequest;
import com.aitestpro.backend.dto.session.TestingSessionResponse;
import com.aitestpro.backend.dto.session.UpdateTestingSessionRequest;
import com.aitestpro.backend.repository.TestingSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.List;

@Service
@Transactional
public class TestingSessionService {

    private final TestingSessionRepository testingSessionRepository;
    private final ProjectService projectService;
    private final UserService userService;

    public TestingSessionService(
            TestingSessionRepository testingSessionRepository,
            ProjectService projectService,
            UserService userService
    ) {
        this.testingSessionRepository = testingSessionRepository;
        this.projectService = projectService;
        this.userService = userService;
    }

    public TestingSessionResponse create(CreateTestingSessionRequest request) {
        if (request.getApplicationType() != ApplicationType.WEBSITE) {
            throw new BusinessException("Phase B supports WEBSITE sessions only. Other types come later.");
        }
        String websiteUrl = normalizeUrl(request.getWebsiteUrl());
        validateHttpUrl(websiteUrl);

        Project project = projectService.findProject(request.getProjectId());
        User creator = userService.findUser(request.getCreatedByUserId());

        TestingSession session = new TestingSession(
                project,
                request.getName().trim(),
                ApplicationType.WEBSITE,
                websiteUrl,
                normalizeOptional(request.getStartPage()),
                request.getBrowser(),
                request.getInstructions().trim(),
                request.getAuthorizedScope().trim(),
                creator
        );
        return TestingSessionResponse.from(testingSessionRepository.save(session));
    }

    @Transactional(readOnly = true)
    public TestingSessionResponse getById(Long id) {
        return TestingSessionResponse.from(findSession(id));
    }

    @Transactional(readOnly = true)
    public List<TestingSessionResponse> listAll() {
        return testingSessionRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(TestingSessionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TestingSessionResponse> listByProject(Long projectId) {
        projectService.findProject(projectId);
        return testingSessionRepository.findByProjectIdOrderByCreatedAtDesc(projectId)
                .stream()
                .map(TestingSessionResponse::from)
                .toList();
    }

    public TestingSessionResponse update(Long id, UpdateTestingSessionRequest request) {
        TestingSession session = findSession(id);
        ensureEditable(session);

        String websiteUrl = normalizeUrl(request.getWebsiteUrl());
        validateHttpUrl(websiteUrl);

        session.setName(request.getName().trim());
        session.setWebsiteUrl(websiteUrl);
        session.setStartPage(normalizeOptional(request.getStartPage()));
        session.setBrowser(request.getBrowser());
        session.setInstructions(request.getInstructions().trim());
        session.setAuthorizedScope(request.getAuthorizedScope().trim());
        return TestingSessionResponse.from(session);
    }

    public TestingSessionResponse markReadyForPlan(Long id) {
        TestingSession session = findSession(id);
        if (session.getStatus() != TestingSessionStatus.DRAFT
                && session.getStatus() != TestingSessionStatus.READY_FOR_PLAN) {
            throw new BusinessException("Only DRAFT sessions can be marked ready for planning");
        }
        session.setStatus(TestingSessionStatus.READY_FOR_PLAN);
        return TestingSessionResponse.from(session);
    }

    public TestingSessionResponse cancel(Long id) {
        TestingSession session = findSession(id);
        if (session.getStatus() == TestingSessionStatus.RUNNING) {
            throw new BusinessException("Cannot cancel a RUNNING session from Phase B UI yet");
        }
        session.setStatus(TestingSessionStatus.CANCELLED);
        return TestingSessionResponse.from(session);
    }

    public void delete(Long id) {
        TestingSession session = findSession(id);
        if (session.getStatus() == TestingSessionStatus.RUNNING) {
            throw new BusinessException("Cannot delete a RUNNING session");
        }
        testingSessionRepository.delete(session);
    }

    public TestingSession findSession(Long id) {
        return testingSessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Testing session not found: " + id));
    }

    private void ensureEditable(TestingSession session) {
        TestingSessionStatus status = session.getStatus();
        if (status != TestingSessionStatus.DRAFT && status != TestingSessionStatus.READY_FOR_PLAN) {
            throw new BusinessException("Session status " + status + " is not editable");
        }
    }

    private String normalizeUrl(String websiteUrl) {
        if (websiteUrl == null) {
            return "";
        }
        return websiteUrl.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void validateHttpUrl(String websiteUrl) {
        try {
            URI uri = URI.create(websiteUrl);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase();
            if (!"http".equals(scheme) && !"https".equals(scheme)) {
                throw new BusinessException("Website URL must use http:// or https://");
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new BusinessException("Website URL is missing a host");
            }
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Invalid website URL: " + websiteUrl);
        }
    }
}
