package com.aitestpro.backend.service;

import com.aitestpro.backend.domain.SmokeTestRun;
import com.aitestpro.backend.dto.dashboard.DashboardStatsResponse;
import com.aitestpro.backend.dto.dashboard.DashboardStatsResponse.RecentExecutionDto;
import com.aitestpro.backend.repository.ProjectRepository;
import com.aitestpro.backend.repository.RequirementRepository;
import com.aitestpro.backend.repository.SmokeTestRunRepository;
import com.aitestpro.backend.security.AuthSupport;
import com.aitestpro.backend.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Live dashboard metrics from MySQL (active / non-soft-deleted workspace only).
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final DateTimeFormatter WHEN_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final ProjectRepository projectRepository;
    private final RequirementRepository requirementRepository;
    private final SmokeTestRunRepository smokeTestRunRepository;

    public DashboardService(
            ProjectRepository projectRepository,
            RequirementRepository requirementRepository,
            SmokeTestRunRepository smokeTestRunRepository
    ) {
        this.projectRepository = projectRepository;
        this.requirementRepository = requirementRepository;
        this.smokeTestRunRepository = smokeTestRunRepository;
    }

    public DashboardStatsResponse stats() {
        UserPrincipal principal = AuthSupport.currentPrincipalOrNull();
        long projects = principal == null
                ? projectRepository.countByDeletedAtIsNull()
                : projectRepository.countByCreatedByIdAndDeletedAtIsNull(principal.getId());
        long requirements = requirementRepository.countForActiveProjects();

        List<SmokeTestRun> runs = smokeTestRunRepository.findRecentForActiveProjects();
        if (principal != null) {
            Long userId = principal.getId();
            runs = runs.stream()
                    .filter(run -> run.getProject() != null
                            && run.getProject().getCreatedBy() != null
                            && userId.equals(run.getProject().getCreatedBy().getId()))
                    .toList();
        }
        long passed = 0;
        long failed = 0;
        long skipped = 0;
        long totalTests = 0;
        long testCases = 0;

        for (SmokeTestRun run : runs) {
            passed += run.getPassedCount();
            failed += run.getFailedCount();
            skipped += run.getSkippedCount();
            totalTests += run.getTotalTests();
            if (run.getCases() != null) {
                testCases += run.getCases().size();
            }
        }

        int automationPercent = totalTests <= 0 ? 0 : (int) Math.round((passed * 100.0) / totalTests);

        // No bugs table yet — always 0 until defect tracking is persisted in MySQL.
        long openDefects = 0;

        List<RecentExecutionDto> recent = new ArrayList<>();
        int limit = Math.min(10, runs.size());
        for (int i = 0; i < limit; i++) {
            SmokeTestRun run = runs.get(i);
            recent.add(new RecentExecutionDto(
                    "RUN-" + run.getId(),
                    run.getProject().getName(),
                    "Smoke test",
                    run.getOverallStatus().name(),
                    formatDuration(run.getDurationMs()),
                    WHEN_FMT.format(run.getExecutedAt())
            ));
        }

        return new DashboardStatsResponse(
                projects,
                requirements,
                testCases,
                automationPercent,
                passed,
                failed,
                skipped,
                openDefects,
                recent
        );
    }

    private String formatDuration(long durationMs) {
        if (durationMs <= 0) {
            return "—";
        }
        Duration d = Duration.ofMillis(durationMs);
        long minutes = d.toMinutes();
        long seconds = d.minusMinutes(minutes).toSeconds();
        if (minutes > 0) {
            return minutes + "m " + seconds + "s";
        }
        return seconds + "s";
    }
}
