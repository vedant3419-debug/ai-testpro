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

        String finalUrl = result.finalUrl() == null || result.finalUrl().isBlank() ? websiteUrl : result.finalUrl();
        for (SmokeTestCaseResult c : result.cases()) {
            String actual = c.getActualResult();
            if ("SMK-Q03".equals(c.getTestId()) && "PASSED".equalsIgnoreCase(c.getStatus())) {
                actual = "Started=" + websiteUrl + " | Final URL=" + finalUrl
                        + (websiteUrl.equalsIgnoreCase(finalUrl) ? " (no redirect)" : " (redirected)");
            }
            run.addCase(new SmokeTestRunCase(
                    c.getTestId(),
                    c.getScenario(),
                    c.getExpectedResult(),
                    truncate(actual, 2000),
                    SmokeCaseStatus.valueOf(c.getStatus()),
                    c.getDurationMs(),
                    c.getSortOrder(),
                    truncate(c.getErrorMessage(), 2000)
            ));
        }

        SmokeTestRun saved = smokeTestRunRepository.save(run);
        return toResponse(saved, project.getName(), finalUrl);
    }

    @Transactional(readOnly = true)
    public SmokeTestResponse getRun(Long runId) {
        SmokeTestRun run = smokeTestRunRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Smoke run not found: " + runId));
        // Force load cases
        run.getCases().size();
        String finalUrl = extractFinalUrl(run.getCases(), run.getWebsiteUrl());
        return toResponse(run, run.getProject().getName(), finalUrl);
    }

    private String extractFinalUrl(List<SmokeTestRunCase> cases, String fallback) {
        for (SmokeTestRunCase c : cases) {
            String actual = c.getActualResult();
            if (actual != null && actual.contains("Final URL=")) {
                int idx = actual.indexOf("Final URL=");
                String rest = actual.substring(idx + "Final URL=".length()).trim();
                int cut = rest.indexOf(" | ");
                if (cut > 0) {
                    rest = rest.substring(0, cut);
                }
                int paren = rest.indexOf(" (");
                if (paren > 0) {
                    rest = rest.substring(0, paren);
                }
                if (!rest.isBlank()) {
                    return rest.trim();
                }
            }
        }
        return fallback;
    }

    private List<SmokeTestStep> buildGenericSmokePack(String websiteUrl) {
        return List.of(
                new SmokeTestStep(
                        "SMK-Q01",
                        "Can I minimize and restore the results window without losing the current results?",
                        "Results remain visible after minimize/restore of this window",
                        AllowlistedActionType.MANUAL_REVIEW,
                        null,
                        false
                ),
                new SmokeTestStep(
                        "SMK-Q02",
                        "Can I paste a website URL and open it in the browser?",
                        "Target URL opens successfully in the browser",
                        AllowlistedActionType.OPEN,
                        websiteUrl,
                        true
                ),
                new SmokeTestStep(
                        "SMK-Q03",
                        "If the URL redirects, does it reach the expected page?",
                        "Final URL after redirects is recorded and page is reachable",
                        AllowlistedActionType.WAIT_READY,
                        null,
                        true
                ),
                new SmokeTestStep(
                        "SMK-Q04",
                        "Is the text visible and readable?",
                        "Page body/text is visible and readable",
                        AllowlistedActionType.ASSERT_BODY_VISIBLE,
                        null,
                        true
                ),
                new SmokeTestStep(
                        "SMK-Q05",
                        "Are the text and controls free from overlap or clipping?",
                        "No obvious overlap/clipping of text or controls (manual visual check)",
                        AllowlistedActionType.MANUAL_REVIEW,
                        null,
                        false
                ),
                new SmokeTestStep(
                        "SMK-Q06",
                        "Do the main controls work when clicked?",
                        "Primary controls respond when clicked (manual interaction check)",
                        AllowlistedActionType.MANUAL_REVIEW,
                        null,
                        false
                )
        );
    }

    private SmokeTestResponse toResponse(SmokeTestRun run, String projectName, String finalUrl) {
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
                legacySteps,
                finalUrl == null || finalUrl.isBlank() ? run.getWebsiteUrl() : finalUrl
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
