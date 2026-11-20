package com.aitestpro.backend.service;

import com.aitestpro.backend.automation.AllowlistedActionType;
import com.aitestpro.backend.automation.SmokeTestEngine;
import com.aitestpro.backend.automation.SmokeTestStep;
import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.dto.automation.SmokeTestResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.List;

/**
 * Builds a predefined allowlisted smoke pack for a project website and runs it.
 */
@Service
public class SmokeTestService {

    private final ProjectService projectService;
    private final SmokeTestEngine smokeTestEngine;

    public SmokeTestService(ProjectService projectService, SmokeTestEngine smokeTestEngine) {
        this.projectService = projectService;
        this.smokeTestEngine = smokeTestEngine;
    }

    @Transactional(readOnly = true)
    public SmokeTestResponse runForProject(Long projectId) {
        Project project = projectService.findProject(projectId);
        String websiteUrl = project.getWebsiteUrl();
        if (websiteUrl == null || websiteUrl.isBlank()) {
            throw new BusinessException("Project has no website URL. Save a website URL first.");
        }
        validateHttpUrl(websiteUrl);

        List<SmokeTestStep> pack = List.of(
                new SmokeTestStep(
                        AllowlistedActionType.OPEN,
                        "Open project website",
                        websiteUrl
                ),
                new SmokeTestStep(
                        AllowlistedActionType.WAIT_READY,
                        "Wait until document is ready",
                        null
                ),
                new SmokeTestStep(
                        AllowlistedActionType.ASSERT_TITLE_NOT_EMPTY,
                        "Page title must not be empty",
                        null
                ),
                new SmokeTestStep(
                        AllowlistedActionType.ASSERT_BODY_VISIBLE,
                        "Body element must be visible",
                        null
                )
        );

        SmokeTestEngine.EngineResult result = smokeTestEngine.run(websiteUrl, pack);
        String message = "PASSED".equals(result.status())
                ? "Smoke test passed for " + websiteUrl
                : "Smoke test failed: " + (result.failureMessage() == null ? "see step details" : result.failureMessage());

        return new SmokeTestResponse(
                project.getId(),
                project.getName(),
                websiteUrl,
                result.status(),
                result.durationMs(),
                result.screenshotPath(),
                message,
                result.steps()
        );
    }

    private void validateHttpUrl(String websiteUrl) {
        try {
            URI uri = URI.create(websiteUrl.trim());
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
