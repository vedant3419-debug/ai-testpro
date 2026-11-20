package com.aitestpro.backend.service;

import com.aitestpro.backend.automation.AllowlistedActionType;
import com.aitestpro.backend.automation.SmokeTestEngine;
import com.aitestpro.backend.automation.SmokeTestStep;
import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.SmokeTestRun;
import com.aitestpro.backend.domain.SmokeTestRunCase;
import com.aitestpro.backend.domain.enums.SmokeCaseStatus;
import com.aitestpro.backend.dto.automation.SmokeTestCaseResult;
import com.aitestpro.backend.dto.automation.SmokeTestResponse;
import com.aitestpro.backend.dto.automation.SmokeTestStepResult;
import com.aitestpro.backend.repository.SmokeTestRunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds a generic allowlisted smoke pack for a project website, runs it, and persists results.
 */
@Service
public class SmokeTestService {

    private final ProjectService projectService;
    private final SmokeTestEngine smokeTestEngine;
    private final SmokeTestRunRepository smokeTestRunRepository;

    public SmokeTestService(
            ProjectService projectService,
            SmokeTestEngine smokeTestEngine,
            SmokeTestRunRepository smokeTestRunRepository
    ) {
        this.projectService = projectService;
        this.smokeTestEngine = smokeTestEngine;
        this.smokeTestRunRepository = smokeTestRunRepository;
    }

    @Transactional
    public SmokeTestResponse runForProject(Long projectId) {
        Project project = projectService.findProject(projectId);
        String websiteUrl = project.getWebsiteUrl();
        if (websiteUrl == null || websiteUrl.isBlank()) {
            throw new BusinessException("Project has no website URL. Save a website URL first.");
        }
        validateHttpUrl(websiteUrl);

        List<SmokeTestStep> pack = buildGenericSmokePack(websiteUrl);
        SmokeTestEngine.EngineResult result = smokeTestEngine.run(websiteUrl, pack);

        SmokeTestRun run = new SmokeTestRun(project, websiteUrl);
        run.setOverallStatus(result.overallStatus());
        run.setTotalTests(result.totalTests());
        run.setPassedCount(result.passedCount());
        run.setFailedCount(result.failedCount());
        run.setSkippedCount(result.skippedCount());
        run.setBlockedCount(result.blockedCount());
        run.setDurationMs(result.durationMs());
        run.setScreenshotPath(result.screenshotPath());
        run.setExecutedAt(Instant.now());
        run.setMessage(buildMessage(result, websiteUrl));

        for (SmokeTestCaseResult c : result.cases()) {
            run.addCase(new SmokeTestRunCase(
                    c.getTestId(),
                    c.getScenario(),
                    c.getExpectedResult(),
                    truncate(c.getActualResult(), 2000),
                    SmokeCaseStatus.valueOf(c.getStatus()),
                    c.getDurationMs(),
                    c.getSortOrder(),
                    truncate(c.getErrorMessage(), 2000)
            ));
        }

        SmokeTestRun saved = smokeTestRunRepository.save(run);
        return toResponse(saved, project.getName());
    }

    @Transactional(readOnly = true)
    public SmokeTestResponse getRun(Long runId) {
        SmokeTestRun run = smokeTestRunRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Smoke run not found: " + runId));
        // Force load cases
        run.getCases().size();
        return toResponse(run, run.getProject().getName());
    }

    private List<SmokeTestStep> buildGenericSmokePack(String websiteUrl) {
        return List.of(
                new SmokeTestStep(
                        "SMK-001",
                        "Website loads successfully",
                        "Target URL opens without driver/page-load failure",
                        AllowlistedActionType.OPEN,
                        websiteUrl,
                        true
                ),
                new SmokeTestStep(
                        "SMK-002",
                        "Document ready state is complete",
                        "document.readyState becomes complete within timeout",
                        AllowlistedActionType.WAIT_READY,
                        null,
                        true
                ),
                new SmokeTestStep(
                        "SMK-003",
                        "Page title is available",
                        "Non-empty HTML document title",
                        AllowlistedActionType.ASSERT_TITLE_NOT_EMPTY,
                        null,
                        true
                ),
                new SmokeTestStep(
                        "SMK-004",
                        "Main content is visible",
                        "Visible body element with page content",
                        AllowlistedActionType.ASSERT_BODY_VISIBLE,
                        null,
                        true
                ),
                new SmokeTestStep(
                        "SMK-005",
                        "Navigation elements are present",
                        "nav / header links / role=navigation detected when present",
                        AllowlistedActionType.ASSERT_NAV_PRESENT,
                        null,
                        false
                ),
                new SmokeTestStep(
                        "SMK-006",
                        "Important forms are visible",
                        "At least one form landmark is visible when the site uses forms",
                        AllowlistedActionType.ASSERT_FORM_PRESENT,
                        null,
                        false
                ),
                new SmokeTestStep(
                        "SMK-007",
                        "Required input fields are available",
                        "Visible text/search inputs when the page exposes them",
                        AllowlistedActionType.ASSERT_INPUT_PRESENT,
                        null,
                        false
                ),
                new SmokeTestStep(
                        "SMK-008",
                        "Primary action buttons are visible and enabled",
                        "Enabled button/submit/role=button control is present",
                        AllowlistedActionType.ASSERT_BUTTON_ENABLED,
                        null,
                        false
                ),
                new SmokeTestStep(
                        "SMK-009",
                        "Basic authorized same-host navigation works",
                        "Clicking a same-host link stays on the authorized host",
                        AllowlistedActionType.SAFE_SAME_HOST_NAV,
                        websiteUrl,
                        false
                )
        );
    }

    private SmokeTestResponse toResponse(SmokeTestRun run, String projectName) {
        List<SmokeTestCaseResult> cases = new ArrayList<>();
        List<SmokeTestStepResult> legacySteps = new ArrayList<>();
        for (SmokeTestRunCase c : run.getCases()) {
            cases.add(new SmokeTestCaseResult(
                    c.getTestId(),
                    c.getScenario(),
                    c.getExpectedResult(),
                    c.getActualResult(),
                    c.getStatus().name(),
                    c.getDurationMs(),
                    c.getErrorMessage(),
                    c.getSortOrder()
            ));
            legacySteps.add(new SmokeTestStepResult(
                    c.getTestId(),
                    c.getScenario(),
                    c.getStatus().name(),
                    c.getActualResult(),
                    c.getDurationMs()
            ));
        }
        return new SmokeTestResponse(
                run.getId(),
                run.getProject().getId(),
                projectName,
                run.getWebsiteUrl(),
                run.getOverallStatus().name(),
                run.getDurationMs(),
                run.getScreenshotPath(),
                run.getMessage(),
                run.getExecutedAt(),
                run.getTotalTests(),
                run.getPassedCount(),
                run.getFailedCount(),
                run.getSkippedCount(),
                run.getBlockedCount(),
                cases,
                legacySteps
        );
    }

    private String buildMessage(SmokeTestEngine.EngineResult result, String websiteUrl) {
        return switch (result.overallStatus()) {
            case PASSED -> "Smoke test PASSED for " + websiteUrl
                    + " (" + result.passedCount() + " passed, "
                    + result.skippedCount() + " skipped — skipped not counted as passed)";
            case FAILED -> "Smoke test FAILED for " + websiteUrl
                    + " (" + result.failedCount() + " failed)";
            case INCOMPLETE -> "Smoke test INCOMPLETE for " + websiteUrl
                    + " (blocked=" + result.blockedCount() + ", skipped=" + result.skippedCount() + ")";
        };
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max - 1) + "…";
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
