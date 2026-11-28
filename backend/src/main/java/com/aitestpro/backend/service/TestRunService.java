package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.Requirement;
import com.aitestpro.backend.domain.TestCase;
import com.aitestpro.backend.domain.TestRun;
import com.aitestpro.backend.domain.TestRunResult;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.ResultStatus;
import com.aitestpro.backend.domain.enums.TestRunStatus;
import com.aitestpro.backend.dto.testrun.CreateTestRunRequest;
import com.aitestpro.backend.dto.testrun.RecordResultRequest;
import com.aitestpro.backend.dto.testrun.RunCoverageSummary;
import com.aitestpro.backend.dto.testrun.TestRunResponse;
import com.aitestpro.backend.dto.testrun.TestRunResultResponse;
import com.aitestpro.backend.repository.BugRepository;
import com.aitestpro.backend.repository.RequirementRepository;
import com.aitestpro.backend.repository.TestCaseRepository;
import com.aitestpro.backend.repository.TestRunRepository;
import com.aitestpro.backend.repository.TestRunResultRepository;
import com.aitestpro.backend.service.report.RunReportDocument;
import com.aitestpro.backend.service.report.RunReportTotals;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
public class TestRunService {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final TestRunRepository testRunRepository;
    private final TestRunResultRepository testRunResultRepository;
    private final TestCaseRepository testCaseRepository;
    private final RequirementRepository requirementRepository;
    private final BugRepository bugRepository;
    private final ProjectAccessService projectAccessService;
    private final BugService bugService;

    public TestRunService(
            TestRunRepository testRunRepository,
            TestRunResultRepository testRunResultRepository,
            TestCaseRepository testCaseRepository,
            RequirementRepository requirementRepository,
            BugRepository bugRepository,
            ProjectAccessService projectAccessService,
            @Lazy BugService bugService
    ) {
        this.testRunRepository = testRunRepository;
        this.testRunResultRepository = testRunResultRepository;
        this.testCaseRepository = testCaseRepository;
        this.requirementRepository = requirementRepository;
        this.bugRepository = bugRepository;
        this.projectAccessService = projectAccessService;
        this.bugService = bugService;
    }

    public TestRunResponse create(CreateTestRunRequest request) {
        Project project = projectAccessService.requireOwnedProject(request.getProjectId());
        User user = projectAccessService.requireCurrentUser();
        LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>(request.getTestCaseIds());
        if (uniqueIds.isEmpty()) {
            throw new BusinessException("Select at least one test case for the run.");
        }
        TestRun run = testRunRepository.save(new TestRun(
                project,
                request.getName().trim(),
                blankToNull(request.getBuildVersion()),
                user
        ));
        int order = 0;
        for (Long caseId : uniqueIds) {
            TestCase testCase = testCaseRepository.findById(caseId)
                    .orElseThrow(() -> new ResourceNotFoundException("Test case not found: " + caseId));
            if (!testCase.getProject().getId().equals(project.getId())) {
                throw new BusinessException("Test case " + caseId + " does not belong to this project.");
            }
            testRunResultRepository.save(new TestRunResult(run, testCase, order++));
        }
        return getDetailed(run.getId());
    }

    @Transactional(readOnly = true)
    public List<TestRunResponse> listByProject(Long projectId) {
        projectAccessService.requireOwnedProject(projectId);
        return testRunRepository.findByProjectIdOrderByStartedAtDesc(projectId).stream()
                .map(run -> TestRunResponse.summary(run, totalsFor(run.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TestRunResponse> listMine() {
        User user = projectAccessService.requireCurrentUser();
        return testRunRepository.findByProjectOwnerOrderByStartedAtDesc(user.getId()).stream()
                .map(run -> TestRunResponse.summary(run, totalsFor(run.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public TestRunResponse getDetailed(Long runId) {
        TestRun run = requireOwnedRun(runId);
        List<TestRunResult> results = testRunResultRepository.findByTestRunIdOrderBySortOrderAscIdAsc(runId);
        List<TestRunResultResponse> mapped = results.stream()
                .map(r -> TestRunResultResponse.from(r, bugRepository.findByTestRunResultId(r.getId()).orElse(null)))
                .toList();
        return TestRunResponse.detailed(run, totalsFor(runId), mapped, coverageFor(run, results));
    }

    @Transactional(readOnly = true)
    public RunCoverageSummary coverage(Long runId) {
        TestRun run = requireOwnedRun(runId);
        List<TestRunResult> results = testRunResultRepository.findByTestRunIdOrderBySortOrderAscIdAsc(runId);
        return coverageFor(run, results);
    }

    private RunCoverageSummary coverageFor(TestRun run, List<TestRunResult> results) {
        Long projectId = run.getProject().getId();
        List<Requirement> requirements = requirementRepository.findByProjectIdOrderByCreatedAtDesc(projectId);
        int noLinked = 0;
        for (Requirement requirement : requirements) {
            if (testCaseRepository.countByRequirementId(requirement.getId()) == 0) {
                noLinked++;
            }
        }
        int stillToRun = (int) results.stream()
                .filter(r -> r.getStatus() == ResultStatus.NOT_RUN)
                .filter(r -> r.getTestCase().getRequirement() != null)
                .count();
        int failures = (int) results.stream()
                .filter(r -> r.getStatus() == ResultStatus.FAIL)
                .count();
        Set<Long> included = new HashSet<>();
        for (TestRunResult result : results) {
            included.add(result.getTestCase().getId());
        }
        List<TestCase> allCases = testCaseRepository.findByProjectIdOrderByCreatedAtDesc(projectId);
        int notIncluded = (int) allCases.stream()
                .filter(c -> !included.contains(c.getId()))
                .count();
        return new RunCoverageSummary(noLinked, stillToRun, failures, notIncluded);
    }

    public TestRunResultResponse recordResult(Long resultId, RecordResultRequest request) {
        TestRunResult result = testRunResultRepository.findDetailedById(resultId)
                .orElseThrow(() -> new ResourceNotFoundException("Run result not found: " + resultId));
        projectAccessService.requireOwnedProject(result.getTestRun().getProject().getId());
        if (result.getTestRun().getStatus() != TestRunStatus.IN_PROGRESS) {
            throw new BusinessException("This run is no longer in progress.");
        }
        if ((request.getStatus() == ResultStatus.FAIL || request.getStatus() == ResultStatus.BLOCKED)
                && (request.getActualResult() == null || request.getActualResult().isBlank())) {
            throw new BusinessException("Enter a short note explaining the Fail or Blocked result.");
        }
        result.recordOutcome(request.getStatus(), blankToNull(request.getActualResult()));
        // Keep IN_PROGRESS until the tester clicks Complete Run.
        return TestRunResultResponse.from(result, bugRepository.findByTestRunResultId(result.getId()).orElse(null));
    }

    /**
     * Adds a project case to an in-progress run (idempotent if already included).
     * Results stay scoped to this run so the same case in another run keeps its own outcome.
     */
    public TestRunResponse addCaseToRun(Long runId, Long testCaseId) {
        TestRun run = requireOwnedRun(runId);
        if (run.getStatus() != TestRunStatus.IN_PROGRESS) {
            throw new BusinessException("Cases can only be added to an in-progress run.");
        }
        TestCase testCase = testCaseRepository.findById(testCaseId)
                .orElseThrow(() -> new ResourceNotFoundException("Test case not found: " + testCaseId));
        if (!testCase.getProject().getId().equals(run.getProject().getId())) {
            throw new BusinessException("Test case does not belong to this project.");
        }
        Optional<TestRunResult> existing =
                testRunResultRepository.findByTestRunIdAndTestCaseId(runId, testCaseId);
        if (existing.isEmpty()) {
            int order = (int) testRunResultRepository.countByTestRunId(runId);
            testRunResultRepository.save(new TestRunResult(run, testCase, order));
        }
        return getDetailed(runId);
    }

    public TestRunResponse complete(Long runId) {
        TestRun run = requireOwnedRun(runId);
        long remaining = testRunResultRepository.countByTestRunIdAndStatus(runId, ResultStatus.NOT_RUN);
        if (remaining > 0) {
            throw new BusinessException(
                    "Record every case before completing this run. "
                            + remaining + " case(s) are still Not Run."
            );
        }
        if (run.getStatus() == TestRunStatus.IN_PROGRESS) {
            run.markCompleted();
        }
        return getDetailed(runId);
    }

    @Transactional(readOnly = true)
    public RunReportDocument buildReport(Long runId) {
        TestRunResponse detailed = getDetailed(runId);
        TestRun run = requireOwnedRun(runId);
        List<RunReportDocument.FailedCaseLine> failed = new ArrayList<>();
        for (TestRunResultResponse r : detailed.getResults()) {
            if (r.getStatus() == ResultStatus.FAIL) {
                failed.add(new RunReportDocument.FailedCaseLine(
                        r.getCaseTitle(), r.getExpectedResult(), r.getActualResult()
                ));
            }
        }
        return new RunReportDocument(
                run.getProject().getName(),
                run.getName(),
                run.getBuildVersion(),
                FMT.format(run.getStartedAt()),
                run.getCompletedAt() == null ? null : FMT.format(run.getCompletedAt()),
                detailed.getTotals(),
                failed,
                bugService.bugLinesForRun(runId),
                bugService.retestLinesForRun(runId)
        );
    }

    public RunReportTotals totalsFor(Long runId) {
        int pass = (int) testRunResultRepository.countByTestRunIdAndStatus(runId, ResultStatus.PASS);
        int fail = (int) testRunResultRepository.countByTestRunIdAndStatus(runId, ResultStatus.FAIL);
        int blocked = (int) testRunResultRepository.countByTestRunIdAndStatus(runId, ResultStatus.BLOCKED);
        int skipped = (int) testRunResultRepository.countByTestRunIdAndStatus(runId, ResultStatus.SKIPPED);
        int notRun = (int) testRunResultRepository.countByTestRunIdAndStatus(runId, ResultStatus.NOT_RUN);
        return RunReportTotals.of(pass, fail, blocked, skipped, notRun);
    }

    public TestRun requireOwnedRun(Long runId) {
        TestRun run = testRunRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Test run not found: " + runId));
        projectAccessService.requireOwnedProject(run.getProject().getId());
        return run;
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
