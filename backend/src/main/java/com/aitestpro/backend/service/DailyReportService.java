package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ForbiddenException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.config.MailProperties;
import com.aitestpro.backend.domain.Bug;
import com.aitestpro.backend.domain.DailyReport;
import com.aitestpro.backend.domain.DailyReportAttachment;
import com.aitestpro.backend.domain.DailyReportShare;
import com.aitestpro.backend.domain.DailyReportTestCase;
import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.ReportAuditLog;
import com.aitestpro.backend.domain.TestCase;
import com.aitestpro.backend.domain.TestRunResult;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.BugStatus;
import com.aitestpro.backend.domain.enums.ExecutionStatus;
import com.aitestpro.backend.domain.enums.ResultStatus;
import com.aitestpro.backend.domain.enums.UserRole;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.AddFailedByBugRequest;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.AddPassedRequest;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.AddSkippedRequest;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.AnalyticsResponse;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.AttachmentResponse;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.BugLookupResponse;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.CompareCaseDetail;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.CompareExplanationItem;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.CompareResponse;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.HistoryItem;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.LineResponse;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.ProjectExecutionResponse;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.ProjectExecutionRow;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.ReportResponse;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.ShareRequest;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.ShareResult;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.SummaryCounts;
import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.UpsertRequest;
import com.aitestpro.backend.repository.BugRepository;
import com.aitestpro.backend.repository.DailyReportAttachmentRepository;
import com.aitestpro.backend.repository.DailyReportIdSequenceRepository;
import com.aitestpro.backend.repository.DailyReportRepository;
import com.aitestpro.backend.repository.DailyReportShareRepository;
import com.aitestpro.backend.repository.DailyReportTestCaseRepository;
import com.aitestpro.backend.repository.ReportAuditLogRepository;
import com.aitestpro.backend.repository.TestCaseRepository;
import com.aitestpro.backend.repository.TestRunResultRepository;
import com.aitestpro.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class DailyReportService {

    private static final String STATUS_SUBMITTED = "SUBMITTED";
    private static final String STATUS_DRAFT = "DRAFT";
    private static final Set<String> SKIP_STATUSES = Set.of("SKIPPED", "BLOCKED", "NOT_EXECUTED");
    private static final List<BugStatus> OPEN_BUG_STATUSES = List.of(
            BugStatus.OPEN,
            BugStatus.IN_PROGRESS,
            BugStatus.READY_FOR_RETEST,
            BugStatus.RESOLVED
    );

    private final DailyReportRepository dailyReportRepository;
    private final DailyReportTestCaseRepository dailyReportTestCaseRepository;
    private final DailyReportAttachmentRepository dailyReportAttachmentRepository;
    private final DailyReportShareRepository dailyReportShareRepository;
    private final DailyReportIdSequenceRepository dailyReportIdSequenceRepository;
    private final ReportAuditLogRepository reportAuditLogRepository;
    private final BugRepository bugRepository;
    private final TestCaseRepository testCaseRepository;
    private final TestRunResultRepository testRunResultRepository;
    private final UserRepository userRepository;
    private final ProjectAccessService projectAccessService;
    private final AppMailService appMailService;
    private final MailProperties mailProperties;
    private final DailyReportPdfService dailyReportPdfService;
    private final Path attachmentsRoot;

    public DailyReportService(
            DailyReportRepository dailyReportRepository,
            DailyReportTestCaseRepository dailyReportTestCaseRepository,
            DailyReportAttachmentRepository dailyReportAttachmentRepository,
            DailyReportShareRepository dailyReportShareRepository,
            DailyReportIdSequenceRepository dailyReportIdSequenceRepository,
            ReportAuditLogRepository reportAuditLogRepository,
            BugRepository bugRepository,
            TestCaseRepository testCaseRepository,
            TestRunResultRepository testRunResultRepository,
            UserRepository userRepository,
            ProjectAccessService projectAccessService,
            AppMailService appMailService,
            MailProperties mailProperties,
            DailyReportPdfService dailyReportPdfService,
            @Value("${aitestpro.daily-report-attachments-dir:${user.home}/.ai-testpro/daily-report-attachments}")
            String attachmentsDir
    ) {
        this.dailyReportRepository = dailyReportRepository;
        this.dailyReportTestCaseRepository = dailyReportTestCaseRepository;
        this.dailyReportAttachmentRepository = dailyReportAttachmentRepository;
        this.dailyReportShareRepository = dailyReportShareRepository;
        this.dailyReportIdSequenceRepository = dailyReportIdSequenceRepository;
        this.reportAuditLogRepository = reportAuditLogRepository;
        this.bugRepository = bugRepository;
        this.testCaseRepository = testCaseRepository;
        this.testRunResultRepository = testRunResultRepository;
        this.userRepository = userRepository;
        this.projectAccessService = projectAccessService;
        this.appMailService = appMailService;
        this.mailProperties = mailProperties;
        this.dailyReportPdfService = dailyReportPdfService;
        this.attachmentsRoot = Path.of(attachmentsDir);
    }

    public ReportResponse createDraft(UpsertRequest request) {
        User user = projectAccessService.requireTester();
        Project project = projectAccessService.requireProjectAccess(request.getProjectId());
        DailyReport report = new DailyReport(formatPublicId(dailyReportIdSequenceRepository.nextVal()), project, user);
        applyUpsert(report, request);
        report = dailyReportRepository.save(report);
        audit(report, user, "CREATE_DRAFT", "Created draft " + report.getPublicId());
        return mapToResponse(report);
    }

    public ReportResponse updateDraft(long id, UpsertRequest request) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(id, user);
        if (!report.getProject().getId().equals(request.getProjectId())) {
            projectAccessService.requireProjectAccess(request.getProjectId());
        }
        applyUpsert(report, request);
        report = dailyReportRepository.save(report);
        audit(report, user, "UPDATE_DRAFT", "Updated draft fields");
        return mapToResponse(report);
    }

    public ReportResponse submit(long id) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(id, user);
        report.setStatus(STATUS_SUBMITTED);
        report.setSubmittedAt(Instant.now());
        report = dailyReportRepository.save(report);
        audit(report, user, "SUBMIT", "Report submitted");
        return mapToResponse(report);
    }

    public void delete(long id) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = dailyReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Daily report not found: " + id));
        projectAccessService.requireProjectAccess(report.getProject().getId());
        if (STATUS_SUBMITTED.equals(report.getStatus())) {
            if (!isAdmin(user)) {
                throw new ForbiddenException("Only administrators can delete submitted reports.");
            }
        } else {
            requireOwnerOrAdmin(report, user);
        }
        audit(report, user, "DELETE", "Deleted report " + report.getPublicId());
        dailyReportRepository.delete(report);
    }

    @Transactional(readOnly = true)
    public ReportResponse get(long id) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = dailyReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Daily report not found: " + id));
        projectAccessService.requireProjectAccess(report.getProject().getId());
        return mapToResponse(report);
    }

    @Transactional(readOnly = true)
    public List<HistoryItem> history(
            Long projectId,
            Long testerId,
            String status,
            LocalDate from,
            LocalDate to,
            String q
    ) {
        User user = projectAccessService.requireCurrentUser();
        if (projectId != null) {
            projectAccessService.requireProjectAccess(projectId);
        }
        List<DailyReport> rows = dailyReportRepository.search(projectId, testerId, status, from, to);
        String needle = q == null ? null : q.trim().toLowerCase(Locale.ROOT);
        return rows.stream()
                .filter(r -> projectId != null || projectAccessAllowed(user, r.getProject().getId()))
                .filter(r -> matchesSearch(r, needle))
                .map(this::toHistoryItem)
                .toList();
    }

    public ReportResponse duplicateAsDraft(long id) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport source = dailyReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Daily report not found: " + id));
        projectAccessService.requireProjectAccess(source.getProject().getId());

        DailyReport copy = new DailyReport(formatPublicId(dailyReportIdSequenceRepository.nextVal()), source.getProject(), user);
        copy.setTitle(source.getTitle() + " (copy)");
        copy.setReportDate(source.getReportDate());
        copy.setDayName(dayName(source.getReportDate()));
        copy.setQaLead(source.getQaLead());
        copy.setEnvironment(source.getEnvironment());
        copy.setCustomEnvironment(source.getCustomEnvironment());
        copy.setBuildVersion(source.getBuildVersion());
        copy.setTestingSummary(source.getTestingSummary());
        copy.setTesterComments(source.getTesterComments());
        copy.setStatus(STATUS_DRAFT);
        copy = dailyReportRepository.save(copy);

        for (DailyReportTestCase line : dailyReportTestCaseRepository.findByReportIdOrderByIdAsc(source.getId())) {
            DailyReportTestCase cloned = cloneLine(copy, line);
            dailyReportTestCaseRepository.save(cloned);
        }
        recalculateSummary(copy);
        copy = dailyReportRepository.save(copy);
        audit(copy, user, "DUPLICATE", "Duplicated from " + source.getPublicId());
        return mapToResponse(copy);
    }

    @Transactional(readOnly = true)
    public ProjectExecutionResponse projectExecution(long projectId, LocalDate date, String mode) {
        projectAccessService.requireCurrentUser();
        Project project = projectAccessService.requireProjectAccess(projectId);
        String normalizedMode = normalizeExecutionMode(mode);
        if (date == null) {
            throw new BusinessException("date is required.");
        }
        return buildProjectExecution(project, date, normalizedMode);
    }

    public ReportResponse importProjectExecution(long reportId, String mode) {
        return importProjectExecution(reportId, mode, true);
    }

    /**
     * @param resetAll when true, replaces all lines. when false, syncs statuses for existing
     *                 lines and adds only new project cases — never restores user-removed lines.
     */
    public ReportResponse importProjectExecution(long reportId, String mode, boolean resetAll) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(reportId, user);
        String normalizedMode = normalizeExecutionMode(mode);
        LocalDate reportDate = report.getReportDate();

        ProjectExecutionResponse snapshot = buildProjectExecution(report.getProject(), reportDate, normalizedMode);
        List<DailyReportTestCase> existing =
                dailyReportTestCaseRepository.findByReportIdOrderByIdAsc(reportId);

        if (resetAll || existing.isEmpty()) {
            dailyReportTestCaseRepository.deleteAll(existing);
            if (resetAll) {
                report.setExcludedTestCaseIds(null);
            }
            for (ProjectExecutionRow row : snapshot.rows()) {
                if (!resetAll && parseExcludedIds(report.getExcludedTestCaseIds()).contains(row.testCaseId())) {
                    continue;
                }
                DailyReportTestCase line = new DailyReportTestCase(report, row.status(), row.title());
                applyProjectExecutionRow(line, row);
                dailyReportTestCaseRepository.save(line);
            }
            recalculateSummary(report);
            dailyReportRepository.save(report);
            audit(report, user, "IMPORT_PROJECT",
                    "Imported " + snapshot.rows().size() + " cases (" + normalizedMode + ", reset=" + resetAll + ")");
            return mapToResponse(report);
        }

        Set<Long> excluded = parseExcludedIds(report.getExcludedTestCaseIds());
        Map<Long, DailyReportTestCase> byTc = new LinkedHashMap<>();
        for (DailyReportTestCase line : existing) {
            if (line.getTestCase() != null) {
                byTc.put(line.getTestCase().getId(), line);
            }
        }
        int added = 0;
        int updated = 0;
        for (ProjectExecutionRow row : snapshot.rows()) {
            if (excluded.contains(row.testCaseId())) {
                continue;
            }
            DailyReportTestCase line = byTc.get(row.testCaseId());
            if (line == null) {
                line = new DailyReportTestCase(report, row.status(), row.title());
                applyProjectExecutionRow(line, row);
                dailyReportTestCaseRepository.save(line);
                added++;
                continue;
            }
            applyProjectExecutionRow(line, row);
            dailyReportTestCaseRepository.save(line);
            updated++;
        }
        if (resetAll) {
            report.setExcludedTestCaseIds(null);
        }
        recalculateSummary(report);
        dailyReportRepository.save(report);
        audit(report, user, "SYNC_PROJECT",
                "Synced updated=" + updated + " added=" + added + " excluded=" + excluded.size()
                        + " (" + normalizedMode + ")");
        return mapToResponse(report);
    }

    /** First-time load: import all. Used when draft has zero lines. */
    public ReportResponse ensureProjectLines(long reportId, String mode) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(reportId, user);
        List<DailyReportTestCase> existing =
                dailyReportTestCaseRepository.findByReportIdOrderByIdAsc(reportId);
        if (existing.isEmpty()) {
            return importProjectExecution(reportId, mode, true);
        }
        return mapToResponse(report);
    }

    /**
     * Replace report lines with project execution rows matching the given statuses only.
     * Other statuses are removed from the report (not from the project DB).
     * User-removed (excluded) test cases stay out; no duplicate TC lines.
     */
    public ReportResponse fetchByStatuses(long reportId, List<String> statuses, String mode) {
        return fetchByStatuses(reportId, statuses, mode, true);
    }

    public ReportResponse fetchByStatuses(long reportId, List<String> statuses, String mode, boolean replace) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(reportId, user);
        Set<String> wanted = normalizeFetchStatuses(statuses);
        if (wanted.isEmpty()) {
            throw new BusinessException("At least one status is required (PASSED, FAILED, SKIPPED).");
        }
        String normalizedMode = normalizeExecutionMode(mode);
        ProjectExecutionResponse snapshot =
                buildProjectExecution(report.getProject(), report.getReportDate(), normalizedMode);

        List<DailyReportTestCase> existing =
                dailyReportTestCaseRepository.findByReportIdOrderByIdAsc(reportId);
        Set<Long> excluded = parseExcludedIds(report.getExcludedTestCaseIds());

        if (replace) {
            // Drop current lines without marking exclusions — switching Fetch view is not a user remove.
            if (!existing.isEmpty()) {
                dailyReportTestCaseRepository.deleteAll(existing);
                dailyReportTestCaseRepository.flush();
            }
            existing = List.of();
        }

        Map<Long, DailyReportTestCase> byTc = new LinkedHashMap<>();
        for (DailyReportTestCase line : existing) {
            if (line.getTestCase() != null) {
                byTc.put(line.getTestCase().getId(), line);
            }
            // When not replacing, still drop lines whose status is outside the requested set.
            if (!replace && !wanted.contains(line.getResultStatus())) {
                dailyReportTestCaseRepository.delete(line);
                if (line.getTestCase() != null) {
                    byTc.remove(line.getTestCase().getId());
                }
            }
        }

        int added = 0;
        int updated = 0;
        int matched = 0;
        Set<Long> seen = new java.util.HashSet<>();
        for (ProjectExecutionRow row : snapshot.rows()) {
            if (!wanted.contains(row.status())) {
                continue;
            }
            matched++;
            if (seen.contains(row.testCaseId())) {
                continue;
            }
            seen.add(row.testCaseId());
            // Explicit Fetch for this status re-includes previously removed matching cases.
            if (excluded.contains(row.testCaseId())) {
                report.setExcludedTestCaseIds(
                        removeExcludedId(report.getExcludedTestCaseIds(), row.testCaseId()));
                excluded.remove(row.testCaseId());
            }
            DailyReportTestCase line = byTc.get(row.testCaseId());
            if (line == null) {
                line = new DailyReportTestCase(report, row.status(), row.title());
                applyProjectExecutionRow(line, row);
                dailyReportTestCaseRepository.save(line);
                byTc.put(row.testCaseId(), line);
                added++;
            } else {
                applyProjectExecutionRow(line, row);
                dailyReportTestCaseRepository.save(line);
                updated++;
            }
        }
        recalculateSummary(report);
        dailyReportRepository.save(report);
        audit(report, user, "FETCH_BY_STATUS",
                "Fetch replace=" + replace + " " + String.join(",", wanted)
                        + " matched=" + matched + " added=" + added + " updated=" + updated
                        + " (" + normalizedMode + ")");
        return mapToResponse(report);
    }

    private static Set<String> normalizeFetchStatuses(List<String> statuses) {
        Set<String> wanted = new java.util.LinkedHashSet<>();
        if (statuses == null) {
            return wanted;
        }
        for (String raw : statuses) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            for (String part : raw.split("[,\\s]+")) {
                String s = part.trim().toUpperCase(Locale.ROOT);
                if (s.isEmpty()) {
                    continue;
                }
                if ("ALL".equals(s)) {
                    wanted.add("PASSED");
                    wanted.add("FAILED");
                    wanted.add("SKIPPED");
                    continue;
                }
                if (!Set.of("PASSED", "FAILED", "SKIPPED", "BLOCKED", "NOT_EXECUTED").contains(s)) {
                    throw new BusinessException("Unsupported status for fetch: " + s);
                }
                wanted.add(s);
            }
        }
        return wanted;
    }

    @Transactional(readOnly = true)
    public ProjectExecutionRow lookupTestCaseForReport(long projectId, String testCaseRef, String preferredStatus) {
        projectAccessService.requireCurrentUser();
        Project project = projectAccessService.requireProjectAccess(projectId);
        long tcId = parseTestCaseId(testCaseRef);
        TestCase testCase = requireProjectTestCase(projectId, tcId);
        ProjectExecutionResponse snap = buildProjectExecution(project, LocalDate.now(), "OVERALL");
        for (ProjectExecutionRow row : snap.rows()) {
            if (row.testCaseId() == tcId) {
                if (preferredStatus != null && !preferredStatus.isBlank()
                        && !"NOT_EXECUTED".equals(row.status())
                        && !preferredStatus.equalsIgnoreCase(row.status())) {
                    // Still return row but message via status stay as actual
                }
                return row;
            }
        }
        ResolvedExecution resolved = resolveFromTestCaseExecution(testCase);
        if (preferredStatus != null && !preferredStatus.isBlank()) {
            resolved = new ResolvedExecution(
                    preferredStatus.trim().toUpperCase(Locale.ROOT),
                    resolved.executedBy(),
                    resolved.executionDate(),
                    resolved.actual()
            );
        }
        Bug bug = pickPreferredBugs(List.of(tcId)).get(tcId);
        return toProjectExecutionRow(testCase, resolved, bug);
    }

    @Transactional(readOnly = true)
    public BugLookupResponse lookupByBug(String bugPublicId) {
        return lookupByBug(bugPublicId, null);
    }

    @Transactional(readOnly = true)
    public BugLookupResponse lookupByBug(String bugPublicId, Long projectId) {
        projectAccessService.requireCurrentUser();
        Bug bug = requireBugFlexible(bugPublicId);
        projectAccessService.requireProjectAccess(bug.getProject().getId());
        if (projectId != null && projectId > 0 && !bug.getProject().getId().equals(projectId)) {
            throw new BusinessException("Bug " + bug.getPublicId()
                    + " does not belong to the selected project.");
        }

        TestCase linked = resolveBugTestCase(bug);
        if (linked == null) {
            return new BugLookupResponse(
                    bug.getPublicId(),
                    bug.getId(),
                    null,
                    null,
                    bug.getTitle(),
                    bug.getDescription(),
                    bug.getExpectedResult(),
                    bug.getActualResult(),
                    enumName(bug.getSeverity()),
                    enumName(bug.getPriority()),
                    devName(bug),
                    bug.getReportedBy().getFullName(),
                    enumName(bug.getStatus()),
                    LocalDate.now(),
                    bug.getScreenshotPath(),
                    false,
                    "This bug is not linked to a test case. Provide linkTestCaseId when adding to the report."
            );
        }
        return new BugLookupResponse(
                bug.getPublicId(),
                bug.getId(),
                linked.getId(),
                formatTcCode(linked.getId()),
                bug.getTitle(),
                bug.getDescription(),
                bug.getExpectedResult(),
                bug.getActualResult(),
                enumName(bug.getSeverity()),
                enumName(bug.getPriority()),
                devName(bug),
                bug.getReportedBy().getFullName(),
                enumName(bug.getStatus()),
                LocalDate.now(),
                bug.getScreenshotPath(),
                true,
                null
        );
    }

    public ReportResponse addFailedByBug(long reportId, AddFailedByBugRequest request) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(reportId, user);
        Bug bug = requireBugFlexible(request.getBugPublicId());
        String bugPublicId = bug.getPublicId();
        if (!bug.getProject().getId().equals(report.getProject().getId())) {
            throw new BusinessException("Bug belongs to a different project.");
        }

        TestCase testCase = resolveBugTestCase(bug);
        if (testCase == null) {
            if (request.getLinkTestCaseId() == null) {
                throw new BusinessException("linkTestCaseId is required when the bug has no linked test case.");
            }
            testCase = requireProjectTestCase(report.getProject().getId(), request.getLinkTestCaseId());
        }

        Optional<DailyReportTestCase> byTc =
                dailyReportTestCaseRepository.findByReportIdAndTestCaseId(reportId, testCase.getId());
        Optional<DailyReportTestCase> byBug = dailyReportTestCaseRepository.findByReportIdOrderByIdAsc(reportId)
                .stream()
                .filter(l -> l.getBug() != null && l.getBug().getId().equals(bug.getId()))
                .findFirst();

        DailyReportTestCase line = byTc.or(() -> byBug).orElseGet(() ->
                new DailyReportTestCase(report, "FAILED", bug.getTitle()));
        report.setExcludedTestCaseIds(removeExcludedId(report.getExcludedTestCaseIds(), testCase.getId()));
        applyBugSnapshot(line, bug, testCase, user, report.getReportDate());
        dailyReportTestCaseRepository.save(line);
        recalculateSummary(report);
        dailyReportRepository.save(report);
        audit(report, user, "ADD_FAILED", "Bug " + bug.getPublicId() + " on TC " + formatTcCode(testCase.getId()));
        return mapToResponse(report);
    }

    public ReportResponse addPassed(long reportId, AddPassedRequest request) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(reportId, user);
        TestCase testCase = requireProjectTestCase(report.getProject().getId(), request.getTestCaseId());

        DailyReportTestCase line = dailyReportTestCaseRepository
                .findByReportIdAndTestCaseId(reportId, testCase.getId())
                .orElseGet(() -> new DailyReportTestCase(report, "PASSED", testCase.getTitle()));
        report.setExcludedTestCaseIds(removeExcludedId(report.getExcludedTestCaseIds(), testCase.getId()));
        applyTestCaseSnapshot(line, testCase, user, report.getReportDate(), "PASSED", null);
        dailyReportTestCaseRepository.save(line);
        recalculateSummary(report);
        dailyReportRepository.save(report);
        audit(report, user, "ADD_PASSED", "TC " + formatTcCode(testCase.getId()));
        return mapToResponse(report);
    }

    public ReportResponse addSkipped(long reportId, AddSkippedRequest request) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(reportId, user);
        String status = request.getResultStatus().trim().toUpperCase(Locale.ROOT);
        if (!SKIP_STATUSES.contains(status)) {
            throw new BusinessException("resultStatus must be SKIPPED, BLOCKED, or NOT_EXECUTED.");
        }
        TestCase testCase = requireProjectTestCase(report.getProject().getId(), request.getTestCaseId());

        DailyReportTestCase line = dailyReportTestCaseRepository
                .findByReportIdAndTestCaseId(reportId, testCase.getId())
                .orElseGet(() -> new DailyReportTestCase(report, status, testCase.getTitle()));
        report.setExcludedTestCaseIds(removeExcludedId(report.getExcludedTestCaseIds(), testCase.getId()));
        applyTestCaseSnapshot(line, testCase, user, report.getReportDate(), status, request.getReason());
        dailyReportTestCaseRepository.save(line);
        recalculateSummary(report);
        dailyReportRepository.save(report);
        audit(report, user, "ADD_SKIPPED", status + " TC " + formatTcCode(testCase.getId()));
        return mapToResponse(report);
    }

    public ReportResponse removeLine(long reportId, long lineId) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(reportId, user);
        DailyReportTestCase line = dailyReportTestCaseRepository.findById(lineId)
                .orElseThrow(() -> new ResourceNotFoundException("Report line not found: " + lineId));
        if (!line.getReport().getId().equals(reportId)) {
            throw new ResourceNotFoundException("Report line not found: " + lineId);
        }
        if (line.getTestCase() != null) {
            report.setExcludedTestCaseIds(addExcludedId(report.getExcludedTestCaseIds(), line.getTestCase().getId()));
        }
        dailyReportTestCaseRepository.delete(line);
        recalculateSummary(report);
        dailyReportRepository.save(report);
        audit(report, user, "REMOVE_LINE", "Removed line " + lineId);
        return mapToResponse(report);
    }

    public ReportResponse removeLines(long reportId, List<Long> lineIds) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(reportId, user);
        if (lineIds == null || lineIds.isEmpty()) {
            throw new BusinessException("No lines selected.");
        }
        for (Long lineId : lineIds) {
            DailyReportTestCase line = dailyReportTestCaseRepository.findById(lineId)
                    .orElse(null);
            if (line == null || !line.getReport().getId().equals(reportId)) {
                continue;
            }
            if (line.getTestCase() != null) {
                report.setExcludedTestCaseIds(
                        addExcludedId(report.getExcludedTestCaseIds(), line.getTestCase().getId()));
            }
            dailyReportTestCaseRepository.delete(line);
        }
        recalculateSummary(report);
        dailyReportRepository.save(report);
        audit(report, user, "REMOVE_LINES", "Removed " + lineIds.size() + " lines");
        return mapToResponse(report);
    }

    private static Set<Long> parseExcludedIds(String raw) {
        Set<Long> out = new java.util.LinkedHashSet<>();
        if (raw == null || raw.isBlank()) {
            return out;
        }
        for (String part : raw.split(",")) {
            String t = part.trim();
            if (t.isEmpty()) {
                continue;
            }
            try {
                out.add(Long.parseLong(t));
            } catch (NumberFormatException ignored) {
                // skip
            }
        }
        return out;
    }

    private static String addExcludedId(String raw, long testCaseId) {
        Set<Long> ids = parseExcludedIds(raw);
        ids.add(testCaseId);
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private static String removeExcludedId(String raw, long testCaseId) {
        Set<Long> ids = parseExcludedIds(raw);
        ids.remove(testCaseId);
        if (ids.isEmpty()) {
            return null;
        }
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    public ReportResponse uploadAttachment(long reportId, MultipartFile file) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(reportId, user);
        if (file == null || file.isEmpty()) {
            throw new BusinessException("File is required.");
        }
        String original = file.getOriginalFilename() == null ? "attachment" : file.getOriginalFilename();
        String safeName = original.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path dir = attachmentsRoot.resolve(String.valueOf(reportId));
        try {
            Files.createDirectories(dir);
            String stored = UUID.randomUUID() + "_" + safeName;
            Path target = dir.resolve(stored);
            file.transferTo(target);
            DailyReportAttachment attachment = new DailyReportAttachment(
                    report,
                    original,
                    file.getContentType(),
                    file.getSize(),
                    target.toString(),
                    user
            );
            dailyReportAttachmentRepository.save(attachment);
            audit(report, user, "UPLOAD_ATTACHMENT", original);
            return mapToResponse(report);
        } catch (IOException ex) {
            throw new BusinessException("Failed to store attachment: " + ex.getMessage());
        }
    }

    public void deleteAttachment(long reportId, long attachmentId) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(reportId, user);
        DailyReportAttachment attachment = dailyReportAttachmentRepository.findByIdAndReportId(attachmentId, reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found: " + attachmentId));
        try {
            Files.deleteIfExists(Path.of(attachment.getStoragePath()));
        } catch (IOException ignored) {
            // best effort
        }
        dailyReportAttachmentRepository.delete(attachment);
        audit(report, user, "DELETE_ATTACHMENT", attachment.getFileName());
    }

    @Transactional(readOnly = true)
    public AttachmentFile getAttachmentFile(long reportId, long attachmentId) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = dailyReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Daily report not found: " + reportId));
        projectAccessService.requireProjectAccess(report.getProject().getId());
        DailyReportAttachment attachment = dailyReportAttachmentRepository.findByIdAndReportId(attachmentId, reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found: " + attachmentId));
        Path path = Path.of(attachment.getStoragePath());
        if (!Files.isRegularFile(path)) {
            throw new ResourceNotFoundException("Attachment file missing on disk.");
        }
        try {
            return new AttachmentFile(
                    Files.readAllBytes(path),
                    attachment.getFileName(),
                    attachment.getContentType() == null ? "application/octet-stream" : attachment.getContentType()
            );
        } catch (IOException ex) {
            throw new BusinessException("Failed to read attachment: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public CompareResponse compare(long projectId, LocalDate fromDate, LocalDate toDate) {
        projectAccessService.requireCurrentUser();
        projectAccessService.requireProjectAccess(projectId);
        if (fromDate == null || toDate == null) {
            throw new BusinessException("Both from and to dates are required.");
        }
        LocalDate leftDate = fromDate;
        LocalDate rightDate = toDate;
        if (leftDate.isAfter(rightDate)) {
            LocalDate swap = leftDate;
            leftDate = rightDate;
            rightDate = swap;
        }

        Optional<DailyReport> leftOpt = resolveReportForCompare(projectId, leftDate);
        Optional<DailyReport> rightOpt = resolveReportForCompare(projectId, rightDate);

        SummaryCounts leftSummary = leftOpt.map(this::summaryFromEntity).orElse(DailyReportDtos.emptySummary());
        SummaryCounts rightSummary = rightOpt.map(this::summaryFromEntity).orElse(DailyReportDtos.emptySummary());

        Map<String, CaseSnapshot> leftCases = tcCaseMap(leftOpt);
        Map<String, CaseSnapshot> rightCases = tcCaseMap(rightOpt);

        List<String> newlyPassing = new ArrayList<>();
        List<String> newlyFailing = new ArrayList<>();
        List<String> stillFailing = new ArrayList<>();
        List<String> newlyAdded = new ArrayList<>();
        List<String> skippedOrBlocked = new ArrayList<>();
        List<CompareCaseDetail> newlyPassingDetails = new ArrayList<>();
        List<CompareCaseDetail> newlyFailingDetails = new ArrayList<>();
        List<CompareCaseDetail> stillFailingDetails = new ArrayList<>();
        List<CompareCaseDetail> newlyAddedDetails = new ArrayList<>();
        List<CompareCaseDetail> skippedOrBlockedDetails = new ArrayList<>();

        for (Map.Entry<String, CaseSnapshot> e : rightCases.entrySet()) {
            String code = e.getKey();
            CaseSnapshot right = e.getValue();
            CaseSnapshot left = leftCases.get(code);
            if (left == null) {
                newlyAdded.add(code);
                newlyAddedDetails.add(detail(code, right.title(), "—", friendlyStatus(right.status())));
                if (isSkipLike(right.status())) {
                    skippedOrBlocked.add(code);
                    skippedOrBlockedDetails.add(detail(code, right.title(), "—", friendlyStatus(right.status())));
                }
                continue;
            }
            if (isPass(right.status()) && !isPass(left.status())) {
                newlyPassing.add(code);
                newlyPassingDetails.add(detail(code, right.title(),
                        friendlyStatus(left.status()), friendlyStatus(right.status())));
            }
            if ("FAILED".equals(right.status()) && !"FAILED".equals(left.status())) {
                newlyFailing.add(code);
                newlyFailingDetails.add(detail(code, right.title(),
                        friendlyStatus(left.status()), friendlyStatus(right.status())));
            }
            if ("FAILED".equals(right.status()) && "FAILED".equals(left.status())) {
                stillFailing.add(code);
                stillFailingDetails.add(detail(code, right.title(),
                        friendlyStatus(left.status()), friendlyStatus(right.status())));
            }
            if (isSkipLike(right.status()) && !isSkipLike(left.status())) {
                skippedOrBlocked.add(code);
                skippedOrBlockedDetails.add(detail(code, right.title(),
                        friendlyStatus(left.status()), friendlyStatus(right.status())));
            }
        }

        Map<String, Integer> deltas = new LinkedHashMap<>();
        deltas.put("total", rightSummary.total() - leftSummary.total());
        deltas.put("passed", rightSummary.passed() - leftSummary.passed());
        deltas.put("failed", rightSummary.failed() - leftSummary.failed());
        deltas.put("skipped", rightSummary.skipped() - leftSummary.skipped());
        deltas.put("blocked", rightSummary.blocked() - leftSummary.blocked());
        deltas.put("notExecuted", rightSummary.notExecuted() - leftSummary.notExecuted());

        List<CompareExplanationItem> items = new ArrayList<>();
        List<String> explanations = new ArrayList<>();

        if (!leftOpt.isPresent()) {
            addExpl(items, explanations, "missing-from",
                    "No saved report was found for " + leftDate + ". Save a daily report for that date first.",
                    "CAUTION", List.of());
        }
        if (!rightOpt.isPresent()) {
            addExpl(items, explanations, "missing-to",
                    "No saved report was found for " + rightDate + ". Save a daily report for that date first.",
                    "CAUTION", List.of());
        }

        addCountExpl(items, explanations, "total",
                "Total test cases", leftSummary.total(), rightSummary.total(), true);
        addCountExpl(items, explanations, "passed",
                "Passed test cases", leftSummary.passed(), rightSummary.passed(), true);
        addCountExpl(items, explanations, "failed",
                "Failed test cases", leftSummary.failed(), rightSummary.failed(), false);
        addCountExpl(items, explanations, "skipped",
                "Skipped test cases", leftSummary.skipped(), rightSummary.skipped(), false);
        if (leftSummary.blocked() > 0 || rightSummary.blocked() > 0
                || deltas.getOrDefault("blocked", 0) != 0) {
            addCountExpl(items, explanations, "blocked",
                    "Blocked test cases", leftSummary.blocked(), rightSummary.blocked(), false);
        }

        BigDecimal leftPass = nullToZero(leftSummary.passRate());
        BigDecimal rightPass = nullToZero(rightSummary.passRate());
        int passCmp = rightPass.compareTo(leftPass);
        String passTone = passCmp > 0 ? "POSITIVE" : (passCmp < 0 ? "NEGATIVE" : "NEUTRAL");
        String passText = passCmp == 0
                ? String.format(Locale.US, "Pass rate remained unchanged at %s%%.",
                formatRate(rightPass))
                : String.format(Locale.US, "Pass rate %s from %s%% to %s%%.",
                passCmp > 0 ? "increased" : "decreased",
                formatRate(leftPass), formatRate(rightPass));
        addExpl(items, explanations, "pass-rate", passText, passTone, List.of());

        if (!stillFailing.isEmpty()) {
            addExpl(items, explanations, "still-failing",
                    stillFailing.size() == 1
                            ? "1 previously failed test case is still failing."
                            : stillFailing.size() + " previously failed test cases are still failing.",
                    "NEGATIVE", stillFailingDetails);
        }
        if (!newlyPassing.isEmpty()) {
            addExpl(items, explanations, "newly-passing",
                    newlyPassing.size() == 1
                            ? "1 test case improved and is now passing."
                            : newlyPassing.size() + " test cases improved and are now passing.",
                    "POSITIVE", newlyPassingDetails);
        }
        if (!newlyFailing.isEmpty()) {
            addExpl(items, explanations, "newly-failing",
                    newlyFailing.size() == 1
                            ? "1 test case started failing in the latest report."
                            : newlyFailing.size() + " test cases started failing in the latest report.",
                    "NEGATIVE", newlyFailingDetails);
        }
        if (!newlyAdded.isEmpty()) {
            addExpl(items, explanations, "newly-added",
                    newlyAdded.size() == 1
                            ? "1 additional test case appears in the latest report."
                            : newlyAdded.size() + " additional test cases appear in the latest report.",
                    "NEUTRAL", newlyAddedDetails);
        }
        if (!skippedOrBlocked.isEmpty()) {
            addExpl(items, explanations, "skipped-blocked",
                    skippedOrBlocked.size() == 1
                            ? "1 test case is skipped or blocked in the latest report."
                            : skippedOrBlocked.size() + " test cases are skipped or blocked in the latest report.",
                    "CAUTION", skippedOrBlockedDetails);
        }

        if (items.isEmpty()) {
            addExpl(items, explanations, "empty",
                    "No comparison details are available for these dates.",
                    "NEUTRAL", List.of());
        }

        String conclusion = buildCompareConclusion(
                leftOpt.isPresent() && rightOpt.isPresent(),
                leftSummary, rightSummary,
                newlyPassing.size(), newlyFailing.size(), stillFailing.size(), newlyAdded.size());

        return new CompareResponse(
                leftDate,
                rightDate,
                leftOpt.map(DailyReport::getPublicId).orElse(null),
                leftOpt.map(DailyReport::getTitle).orElse(null),
                leftOpt.map(DailyReport::getStatus).orElse(null),
                rightOpt.map(DailyReport::getPublicId).orElse(null),
                rightOpt.map(DailyReport::getTitle).orElse(null),
                rightOpt.map(DailyReport::getStatus).orElse(null),
                leftSummary,
                rightSummary,
                deltas,
                explanations,
                items,
                conclusion,
                newlyPassing,
                newlyFailing,
                stillFailing,
                newlyAdded,
                skippedOrBlocked
        );
    }

    /**
     * Pick the best report for a project/date: newest SUBMITTED if any, otherwise newest draft.
     * Avoids NonUniqueResultException when several reports share the same date.
     */
    private Optional<DailyReport> resolveReportForCompare(long projectId, LocalDate reportDate) {
        List<DailyReport> rows =
                dailyReportRepository.findByProjectIdAndReportDateOrderByIdDesc(projectId, reportDate);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        Optional<DailyReport> submitted = rows.stream()
                .filter(r -> STATUS_SUBMITTED.equals(r.getStatus()))
                .findFirst();
        if (submitted.isPresent()) {
            return submitted;
        }
        return Optional.of(rows.get(0));
    }

    @Transactional(readOnly = true)
    public AnalyticsResponse analytics(long projectId, LocalDate from, LocalDate to) {
        projectAccessService.requireCurrentUser();
        projectAccessService.requireProjectAccess(projectId);
        List<DailyReport> reports = dailyReportRepository.search(projectId, null, STATUS_SUBMITTED, from, to);

        int total = 0;
        int passed = 0;
        int failed = 0;
        int skipped = 0;
        int blocked = 0;
        int notExecuted = 0;
        for (DailyReport r : reports) {
            total += r.getTotalCount();
            passed += r.getPassedCount();
            failed += r.getFailedCount();
            skipped += r.getSkippedCount();
            blocked += r.getBlockedCount();
            notExecuted += r.getNotExecutedCount();
        }
        SummaryCounts overall = buildSummary(total, passed, failed, skipped, blocked, notExecuted);

        List<Map<String, Object>> executionPie = List.of(
                pieSlice("Passed", passed),
                pieSlice("Failed", failed),
                pieSlice("Skipped", skipped),
                pieSlice("Blocked", blocked),
                pieSlice("Not executed", notExecuted)
        );

        Map<LocalDate, int[]> byDay = new LinkedHashMap<>();
        for (DailyReport r : reports) {
            byDay.computeIfAbsent(r.getReportDate(), d -> new int[3])[0] += r.getPassedCount();
            byDay.get(r.getReportDate())[1] += r.getFailedCount();
            byDay.get(r.getReportDate())[2] += r.getTotalCount();
        }
        List<Map<String, Object>> dailyBars = new ArrayList<>();
        List<Map<String, Object>> passFailTrend = new ArrayList<>();
        for (Map.Entry<LocalDate, int[]> e : byDay.entrySet()) {
            int[] v = e.getValue();
            dailyBars.add(Map.of(
                    "date", e.getKey().toString(),
                    "passed", v[0],
                    "failed", v[1],
                    "total", v[2]
            ));
            BigDecimal rate = v[2] == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(v[0] * 100.0 / v[2]).setScale(2, RoundingMode.HALF_UP);
            passFailTrend.add(Map.of("date", e.getKey().toString(), "passRate", rate));
        }

        Map<String, Long> severityCounts = new LinkedHashMap<>();
        bugRepository.findByProjectIdOrderByCreatedAtDesc(projectId).stream()
                .filter(b -> OPEN_BUG_STATUSES.contains(b.getStatus()))
                .forEach(b -> severityCounts.merge(enumName(b.getSeverity()), 1L, Long::sum));
        List<Map<String, Object>> bugSeverity = severityCounts.entrySet().stream()
                .map(e -> Map.<String, Object>of("severity", e.getKey(), "count", e.getValue()))
                .toList();

        Map<String, Object> progress = Map.of(
                "submittedReports", reports.size(),
                "totalExecutions", total,
                "passRate", overall.passRate()
        );

        List<HistoryItem> recent = dailyReportRepository
                .findTop10ByStatusOrderBySubmittedAtDesc(STATUS_SUBMITTED).stream()
                .filter(r -> r.getProject().getId().equals(projectId))
                .map(this::toHistoryItem)
                .toList();

        return new AnalyticsResponse(
                overall,
                executionPie,
                dailyBars,
                passFailTrend,
                bugSeverity,
                progress,
                recent
        );
    }

    public ShareResult share(long reportId, ShareRequest request) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = dailyReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Daily report not found: " + reportId));
        projectAccessService.requireProjectAccess(report.getProject().getId());
        if (!STATUS_SUBMITTED.equals(report.getStatus())) {
            throw new BusinessException("Only submitted reports can be shared.");
        }

        hydrateForPdf(report);
        byte[] pdf = dailyReportPdfService.exportPdf(report);
        String pdfNote = String.format(
                Locale.US,
                "[%d-byte PDF of %s attached]",
                pdf.length,
                report.getPublicId()
        );
        String body = (request.getMessage() == null ? "" : request.getMessage().trim()) + "\n\n" + pdfNote;

        DailyReportShare share = new DailyReportShare(
                report,
                request.getClientName().trim(),
                request.getClientEmail().trim(),
                request.getSubject().trim(),
                body,
                user
        );

        if (mailProperties.isLocalMode()) {
            share.setDeliveryStatus("LOCAL_OUTBOX");
            dailyReportShareRepository.save(share);
            audit(report, user, "SHARE", "Local outbox to " + request.getClientEmail());
            String draft = "To: " + request.getClientEmail() + "\nSubject: " + request.getSubject() + "\n\n" + body;
            return new ShareResult(share.getId(), "LOCAL_OUTBOX", "Saved to local mail outbox (PDF noted in body).", draft);
        }

        appMailService.send(request.getClientEmail(), request.getSubject(), body);
        share.setDeliveryStatus("SENT");
        dailyReportShareRepository.save(share);
        audit(report, user, "SHARE", "Emailed to " + request.getClientEmail());
        return new ShareResult(share.getId(), "SENT", "Report shared via email.", null);
    }

    @Transactional(readOnly = true)
    public byte[] exportPdf(long reportId) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = dailyReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Daily report not found: " + reportId));
        projectAccessService.requireProjectAccess(report.getProject().getId());
        hydrateForPdf(report);
        return dailyReportPdfService.exportPdf(report);
    }

    @Transactional(readOnly = true)
    public byte[] exportComparePdf(long projectId, LocalDate fromDate, LocalDate toDate) {
        projectAccessService.requireCurrentUser();
        Project project = projectAccessService.requireProjectAccess(projectId);
        CompareResponse compare = compare(projectId, fromDate, toDate);
        return dailyReportPdfService.exportComparePdf(project.getName(), compare);
    }

    public static String formatPublicId(long value) {
        return String.format(Locale.US, "RPT-%03d", value);
    }

    public static String formatTcCode(long testCaseId) {
        return String.format(Locale.US, "TC-%06d", testCaseId);
    }

    public record AttachmentFile(byte[] bytes, String fileName, String contentType) {
    }

    private void applyUpsert(DailyReport report, UpsertRequest request) {
        Project project = projectAccessService.requireProjectAccess(request.getProjectId());
        report.setProject(project);
        report.setTitle(request.getTitle().trim());
        report.setReportDate(request.getReportDate());
        report.setDayName(dayName(request.getReportDate()));
        if (request.getQaLeadUserId() != null) {
            User qaLead = userRepository.findById(request.getQaLeadUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("QA lead user not found: " + request.getQaLeadUserId()));
            report.setQaLead(qaLead);
        } else {
            report.setQaLead(null);
        }
        report.setEnvironment(request.getEnvironment().trim());
        report.setCustomEnvironment(trimToNull(request.getCustomEnvironment()));
        report.setBuildVersion(trimToNull(request.getBuildVersion()));
        report.setTestingSummary(trimToNull(request.getTestingSummary()));
        report.setTesterComments(trimToNull(request.getTesterComments()));
    }

    private DailyReport loadForWrite(long id, User user) {
        if (!projectAccessService.isTester(user) && !isAdmin(user)) {
            throw new ForbiddenException(
                    "Only testers can edit daily reports. Use Connect to ask a tester for changes.");
        }
        DailyReport report = dailyReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Daily report not found: " + id));
        projectAccessService.requireProjectAccess(report.getProject().getId());
        if (!report.isDraft()) {
            throw new BusinessException("Only draft reports can be modified.");
        }
        requireOwnerOrAdmin(report, user);
        return report;
    }

    private void requireOwnerOrAdmin(DailyReport report, User user) {
        if (!isAdmin(user) && !report.getTester().getId().equals(user.getId())) {
            throw new ForbiddenException("You can only edit your own draft reports.");
        }
    }

    private boolean isAdmin(User user) {
        return user.getRole() == UserRole.ADMIN;
    }

    private void recalculateSummary(DailyReport report) {
        List<DailyReportTestCase> lines =
                dailyReportTestCaseRepository.findByReportIdOrderByIdAsc(report.getId());
        int passed = 0;
        int failed = 0;
        int skipped = 0;
        int blocked = 0;
        int notExecuted = 0;
        for (DailyReportTestCase line : lines) {
            switch (line.getResultStatus()) {
                case "PASSED" -> passed++;
                case "FAILED" -> failed++;
                case "SKIPPED" -> skipped++;
                case "BLOCKED" -> blocked++;
                case "NOT_EXECUTED" -> notExecuted++;
                default -> { }
            }
        }
        int total = passed + failed + skipped + blocked + notExecuted;
        SummaryCounts counts = buildSummary(total, passed, failed, skipped, blocked, notExecuted);
        report.setTotalCount(counts.total());
        report.setPassedCount(counts.passed());
        report.setFailedCount(counts.failed());
        report.setSkippedCount(counts.skipped());
        report.setBlockedCount(counts.blocked());
        report.setNotExecutedCount(counts.notExecuted());
        report.setPassRate(counts.passRate());
        report.setFailRate(counts.failRate());
    }

    private SummaryCounts buildSummary(int total, int passed, int failed, int skipped, int blocked, int notExecuted) {
        BigDecimal passRate = total == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(passed * 100.0 / total).setScale(2, RoundingMode.HALF_UP);
        BigDecimal failRate = total == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(failed * 100.0 / total).setScale(2, RoundingMode.HALF_UP);
        return new SummaryCounts(total, passed, failed, skipped, blocked, notExecuted, passRate, failRate);
    }

    private SummaryCounts summaryFromEntity(DailyReport report) {
        return new SummaryCounts(
                report.getTotalCount(),
                report.getPassedCount(),
                report.getFailedCount(),
                report.getSkippedCount(),
                report.getBlockedCount(),
                report.getNotExecutedCount(),
                report.getPassRate(),
                report.getFailRate()
        );
    }

    private Map<String, String> tcStatusMap(Optional<DailyReport> reportOpt) {
        Map<String, String> map = new LinkedHashMap<>();
        for (Map.Entry<String, CaseSnapshot> e : tcCaseMap(reportOpt).entrySet()) {
            map.put(e.getKey(), e.getValue().status());
        }
        return map;
    }

    private Map<String, CaseSnapshot> tcCaseMap(Optional<DailyReport> reportOpt) {
        if (reportOpt.isEmpty()) {
            return Map.of();
        }
        Map<String, CaseSnapshot> map = new LinkedHashMap<>();
        for (DailyReportTestCase line : dailyReportTestCaseRepository
                .findByReportIdOrderByIdAsc(reportOpt.get().getId())) {
            if (line.getSnapshotTcCode() == null || line.getSnapshotTcCode().isBlank()) {
                continue;
            }
            String title = line.getSnapshotTitle();
            if (title == null || title.isBlank()) {
                title = line.getSnapshotTcCode();
            }
            map.put(line.getSnapshotTcCode(), new CaseSnapshot(line.getResultStatus(), title));
        }
        return map;
    }

    private static void addExpl(
            List<CompareExplanationItem> items,
            List<String> explanations,
            String key,
            String text,
            String tone,
            List<CompareCaseDetail> details
    ) {
        items.add(new CompareExplanationItem(key, text, tone, details));
        explanations.add(text);
    }

    private static void addCountExpl(
            List<CompareExplanationItem> items,
            List<String> explanations,
            String key,
            String label,
            int from,
            int to,
            boolean higherIsBetter
    ) {
        int delta = to - from;
        String text;
        String tone;
        if (delta == 0) {
            text = label + " remained unchanged at " + to + ".";
            tone = "NEUTRAL";
        } else if (delta > 0) {
            text = label + " increased from " + from + " to " + to + ".";
            tone = higherIsBetter ? "POSITIVE" : "NEGATIVE";
            if ("skipped".equals(key) || "blocked".equals(key)) {
                tone = "CAUTION";
            }
        } else {
            text = label + " decreased from " + from + " to " + to + ".";
            tone = higherIsBetter ? "NEGATIVE" : "POSITIVE";
            if ("skipped".equals(key) || "blocked".equals(key)) {
                tone = "POSITIVE";
            }
        }
        addExpl(items, explanations, key, text, tone, List.of());
    }

    private static CompareCaseDetail detail(
            String code, String title, String previousStatus, String currentStatus
    ) {
        return new CompareCaseDetail(code, title, previousStatus, currentStatus);
    }

    private static String friendlyStatus(String status) {
        if (status == null || status.isBlank()) {
            return "Unknown";
        }
        return switch (status.toUpperCase(Locale.ROOT)) {
            case "PASSED", "PASS" -> "Passed";
            case "FAILED", "FAIL" -> "Failed";
            case "SKIPPED" -> "Skipped";
            case "BLOCKED" -> "Blocked";
            case "NOT_EXECUTED" -> "Not executed";
            default -> status.charAt(0) + status.substring(1).toLowerCase(Locale.ROOT).replace('_', ' ');
        };
    }

    private static BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String formatRate(BigDecimal rate) {
        return nullToZero(rate).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String buildCompareConclusion(
            boolean bothPresent,
            SummaryCounts left,
            SummaryCounts right,
            int newlyPassing,
            int newlyFailing,
            int stillFailing,
            int newlyAdded
    ) {
        if (!bothPresent) {
            return "Overall conclusion: comparison is incomplete until both selected dates have saved reports.";
        }
        int score = 0;
        score += newlyPassing * 2;
        score -= newlyFailing * 2;
        score -= stillFailing;
        BigDecimal leftPass = nullToZero(left.passRate());
        BigDecimal rightPass = nullToZero(right.passRate());
        int passCmp = rightPass.compareTo(leftPass);
        if (passCmp > 0) {
            score += 2;
        } else if (passCmp < 0) {
            score -= 2;
        }
        int failedDelta = right.failed() - left.failed();
        if (failedDelta < 0) {
            score += 1;
        } else if (failedDelta > 0) {
            score -= 1;
        }
        int passedDelta = right.passed() - left.passed();
        if (passedDelta > 0) {
            score += 1;
        } else if (passedDelta < 0) {
            score -= 1;
        }
        // Coverage growth alone is neutral-positive only when quality didn't worsen.
        if (newlyAdded > 0 && newlyFailing == 0 && failedDelta <= 0) {
            score += 1;
        }

        if (score >= 2) {
            return "Overall conclusion: testing results have improved between the two reports"
                    + " (more passes and/or a better pass rate, with fewer new failures).";
        }
        if (score <= -2) {
            return "Overall conclusion: testing results have declined between the two reports"
                    + " (more failures and/or a lower pass rate).";
        }
        return "Overall conclusion: testing results are largely unchanged between the two reports"
                + " — count and status shifts are small or cancel each other out.";
    }

    private record CaseSnapshot(String status, String title) {
    }

    private void applyBugSnapshot(
            DailyReportTestCase line,
            Bug bug,
            TestCase testCase,
            User user,
            LocalDate executionDate
    ) {
        line.setResultStatus("FAILED");
        line.setTestCase(testCase);
        line.setBug(bug);
        line.setSnapshotBugPublicId(bug.getPublicId());
        line.setSnapshotTcCode(formatTcCode(testCase.getId()));
        line.setSnapshotTitle(bug.getTitle());
        line.setSnapshotDescription(bug.getDescription());
        line.setSnapshotSteps(bug.getStepsToReproduce() != null ? bug.getStepsToReproduce() : testCase.getSteps());
        line.setSnapshotExpected(bug.getExpectedResult() != null ? bug.getExpectedResult() : testCase.getExpectedResult());
        line.setSnapshotActual(bug.getActualResult() != null ? bug.getActualResult() : testCase.getActualResult());
        line.setSnapshotSeverity(enumName(bug.getSeverity()));
        line.setSnapshotPriority(enumName(bug.getPriority()));
        line.setSnapshotBugStatus(enumName(bug.getStatus()));
        line.setSnapshotAssignedDev(devName(bug));
        line.setSnapshotReportedBy(bug.getReportedBy().getFullName());
        line.setSnapshotExecutedBy(user.getFullName());
        line.setSnapshotExecutionDate(executionDate);
        line.setSkipReason(null);
    }

    private void applyTestCaseSnapshot(
            DailyReportTestCase line,
            TestCase testCase,
            User user,
            LocalDate executionDate,
            String status,
            String skipReason
    ) {
        line.setResultStatus(status);
        line.setTestCase(testCase);
        line.setBug(null);
        line.setSnapshotBugPublicId(null);
        line.setSnapshotTcCode(formatTcCode(testCase.getId()));
        line.setSnapshotTitle(testCase.getTitle());
        line.setSnapshotDescription(testCase.getPreconditions());
        line.setSnapshotSteps(testCase.getSteps());
        line.setSnapshotExpected(testCase.getExpectedResult());
        line.setSnapshotActual(testCase.getActualResult());
        line.setSnapshotSeverity(null);
        line.setSnapshotPriority(null);
        line.setSnapshotBugStatus(null);
        line.setSnapshotAssignedDev(null);
        line.setSnapshotReportedBy(null);
        line.setSnapshotExecutedBy(user.getFullName());
        line.setSnapshotExecutionDate(executionDate);
        line.setSkipReason(trimToNull(skipReason));
    }

    private DailyReportTestCase cloneLine(DailyReport report, DailyReportTestCase source) {
        DailyReportTestCase line = new DailyReportTestCase(report, source.getResultStatus(), source.getSnapshotTitle());
        line.setTestCase(source.getTestCase());
        line.setBug(source.getBug());
        line.setSnapshotBugPublicId(source.getSnapshotBugPublicId());
        line.setSnapshotTcCode(source.getSnapshotTcCode());
        line.setSnapshotTitle(source.getSnapshotTitle());
        line.setSnapshotDescription(source.getSnapshotDescription());
        line.setSnapshotSteps(source.getSnapshotSteps());
        line.setSnapshotExpected(source.getSnapshotExpected());
        line.setSnapshotActual(source.getSnapshotActual());
        line.setSnapshotSeverity(source.getSnapshotSeverity());
        line.setSnapshotPriority(source.getSnapshotPriority());
        line.setSnapshotBugStatus(source.getSnapshotBugStatus());
        line.setSnapshotAssignedDev(source.getSnapshotAssignedDev());
        line.setSnapshotReportedBy(source.getSnapshotReportedBy());
        line.setSnapshotExecutedBy(source.getSnapshotExecutedBy());
        line.setSnapshotExecutionDate(source.getSnapshotExecutionDate());
        line.setSkipReason(source.getSkipReason());
        return line;
    }

    private TestCase requireProjectTestCase(long projectId, long testCaseId) {
        TestCase testCase = testCaseRepository.findById(testCaseId)
                .orElseThrow(() -> new ResourceNotFoundException("Test case not found: " + testCaseId));
        if (!testCase.getProject().getId().equals(projectId)) {
            throw new BusinessException("Test case does not belong to this project.");
        }
        return testCase;
    }

    private TestCase resolveBugTestCase(Bug bug) {
        if (bug.getTestCase() != null) {
            return bug.getTestCase();
        }
        if (bug.getTestRunResult() != null && bug.getTestRunResult().getTestCase() != null) {
            return bug.getTestRunResult().getTestCase();
        }
        return null;
    }

    private ReportResponse mapToResponse(DailyReport report) {
        List<LineResponse> lines = dailyReportTestCaseRepository.findByReportIdOrderByIdAsc(report.getId()).stream()
                .map(this::toLineResponse)
                .toList();
        List<AttachmentResponse> attachments =
                dailyReportAttachmentRepository.findByReportIdOrderByIdAsc(report.getId()).stream()
                        .map(a -> new AttachmentResponse(
                                a.getId(),
                                a.getFileName(),
                                a.getContentType(),
                                a.getFileSize(),
                                a.getUploadedBy().getFullName(),
                                a.getCreatedAt()
                        ))
                        .toList();
        User qaLead = report.getQaLead();
        return new ReportResponse(
                report.getId(),
                report.getPublicId(),
                report.getProject().getId(),
                report.getProject().getName(),
                report.getTitle(),
                report.getReportDate(),
                report.getDayName(),
                report.getSubmittedAt(),
                report.getCreatedAt(),
                report.getTester().getId(),
                report.getTester().getFullName(),
                qaLead == null ? null : qaLead.getId(),
                qaLead == null ? null : qaLead.getFullName(),
                report.getEnvironment(),
                report.getCustomEnvironment(),
                report.getBuildVersion(),
                report.getTestingSummary(),
                report.getTesterComments(),
                report.getStatus(),
                summaryFromEntity(report),
                lines,
                attachments
        );
    }

    private LineResponse toLineResponse(DailyReportTestCase line) {
        return new LineResponse(
                line.getId(),
                line.getResultStatus(),
                line.getTestCase() == null ? null : line.getTestCase().getId(),
                line.getBug() == null ? null : line.getBug().getId(),
                line.getSnapshotBugPublicId(),
                line.getSnapshotTcCode(),
                line.getSnapshotTitle(),
                line.getSnapshotDescription(),
                line.getSnapshotSteps(),
                line.getSnapshotExpected(),
                line.getSnapshotActual(),
                line.getSnapshotSeverity(),
                line.getSnapshotPriority(),
                line.getSnapshotBugStatus(),
                line.getSnapshotAssignedDev(),
                line.getSnapshotReportedBy(),
                line.getSnapshotExecutedBy(),
                line.getSnapshotExecutionDate(),
                line.getSkipReason()
        );
    }

    private HistoryItem toHistoryItem(DailyReport report) {
        return new HistoryItem(
                report.getId(),
                report.getPublicId(),
                report.getProject().getName(),
                report.getReportDate(),
                report.getTester().getFullName(),
                report.getStatus(),
                summaryFromEntity(report)
        );
    }

    private void hydrateForPdf(DailyReport report) {
        List<DailyReportTestCase> lines = dailyReportTestCaseRepository.findByReportIdOrderByIdAsc(report.getId());
        List<DailyReportAttachment> attachments =
                dailyReportAttachmentRepository.findByReportIdOrderByIdAsc(report.getId());
        report.getTestCases().clear();
        report.getTestCases().addAll(lines);
        report.getAttachments().clear();
        report.getAttachments().addAll(attachments);
    }

    private void audit(DailyReport report, User actor, String action, String details) {
        reportAuditLogRepository.save(new ReportAuditLog(report, actor, action, details));
    }

    private boolean matchesSearch(DailyReport report, String needle) {
        if (needle == null || needle.isBlank()) {
            return true;
        }
        return report.getTitle().toLowerCase(Locale.ROOT).contains(needle)
                || report.getPublicId().toLowerCase(Locale.ROOT).contains(needle)
                || report.getProject().getName().toLowerCase(Locale.ROOT).contains(needle);
    }

    private boolean projectAccessAllowed(User user, long projectId) {
        try {
            projectAccessService.requireProjectAccess(projectId);
            return true;
        } catch (ForbiddenException ex) {
            return false;
        }
    }

    private static String dayName(LocalDate date) {
        return date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    private static String normalizeBugPublicId(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException("bugPublicId is required.");
        }
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    private Bug requireBugFlexible(String raw) {
        String normalized = normalizeBugPublicId(raw);
        Optional<Bug> exact = bugRepository.findByPublicId(normalized);
        if (exact.isPresent()) {
            return exact.get();
        }
        Long num = extractTrailingNumber(normalized);
        if (num != null) {
            Optional<Bug> byNum = bugRepository.findByPublicIdNumber(num);
            if (byNum.isPresent()) {
                return byNum.get();
            }
            // Common paddings used historically
            for (String candidate : List.of(
                    String.format(Locale.US, "BUG-%06d", num),
                    String.format(Locale.US, "BUG-%04d", num),
                    String.format(Locale.US, "BUG-%d", num)
            )) {
                Optional<Bug> padded = bugRepository.findByPublicId(candidate);
                if (padded.isPresent()) {
                    return padded.get();
                }
            }
        }
        throw new ResourceNotFoundException("Bug not found: " + normalized
                + ". Try the exact ID (e.g. BUG-000002).");
    }

    private static Long extractTrailingNumber(String raw) {
        if (raw == null) {
            return null;
        }
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(digits);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /** Accepts 20, TC-20, TC-000020. */
    public static long parseTestCaseId(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException("Test case ID is required.");
        }
        String t = raw.trim().toUpperCase(Locale.ROOT);
        Long num = extractTrailingNumber(t);
        if (num == null || num <= 0) {
            throw new BusinessException("Invalid test case ID: " + raw + ". Use TC-000020 or 20.");
        }
        return num;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }

    private static String enumName(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private static String devName(Bug bug) {
        return bug.getAssignedDeveloper() == null ? null : bug.getAssignedDeveloper().getFullName();
    }

    private static boolean isPass(String status) {
        return "PASSED".equals(status);
    }

    private static boolean isSkipLike(String status) {
        return "SKIPPED".equals(status) || "BLOCKED".equals(status) || "NOT_EXECUTED".equals(status);
    }

    private static Map<String, Object> pieSlice(String label, int count) {
        Map<String, Object> m = new HashMap<>();
        m.put("label", label);
        m.put("count", count);
        return m;
    }

    private ProjectExecutionResponse buildProjectExecution(Project project, LocalDate date, String mode) {
        long projectId = project.getId();
        List<TestCase> testCases = testCaseRepository.findByProjectIdOrderByCreatedAtDesc(projectId);
        List<TestRunResult> runResults = testRunResultRepository.findAllForProjectOrdered(projectId);

        ZoneId zone = ZoneId.systemDefault();
        // Latest non-NOT_RUN run result per test case (ordered query is newest-first).
        Map<Long, TestRunResult> meaningfulLatestByTc = new LinkedHashMap<>();
        Map<Long, TestRunResult> onDateByTc = new LinkedHashMap<>();
        for (TestRunResult result : runResults) {
            Long tcId = result.getTestCase().getId();
            if (result.getStatus() != null && result.getStatus() != ResultStatus.NOT_RUN) {
                meaningfulLatestByTc.putIfAbsent(tcId, result);
            }
            Instant executedAt = result.getExecutedAt();
            if (executedAt != null && result.getStatus() != null && result.getStatus() != ResultStatus.NOT_RUN) {
                LocalDate execDate = executedAt.atZone(zone).toLocalDate();
                if (execDate.equals(date)) {
                    onDateByTc.putIfAbsent(tcId, result);
                }
            }
        }

        List<Long> tcIds = testCases.stream().map(TestCase::getId).toList();
        Map<Long, Bug> bugByTc = pickPreferredBugs(tcIds);

        List<ProjectExecutionRow> rows = new ArrayList<>();
        int passed = 0;
        int failed = 0;
        int skipped = 0;
        int blocked = 0;
        int notExecuted = 0;
        int executedOnDate = 0;

        boolean daily = "DAILY".equals(mode);
        for (TestCase testCase : testCases) {
            Long tcId = testCase.getId();
            TestRunResult meaningfulLatest = meaningfulLatestByTc.get(tcId);
            TestRunResult onDate = onDateByTc.get(tcId);
            Bug bug = bugByTc.get(tcId);

            ResolvedExecution resolved;
            if (daily) {
                resolved = resolveDaily(testCase, onDate, date, zone);
                if (!"NOT_EXECUTED".equals(resolved.status())) {
                    executedOnDate++;
                }
            } else {
                resolved = resolveOverall(testCase, meaningfulLatest, zone);
            }

            ProjectExecutionRow row = toProjectExecutionRow(testCase, resolved, bug);
            rows.add(row);
            switch (row.status()) {
                case "PASSED" -> passed++;
                case "FAILED" -> failed++;
                case "SKIPPED" -> skipped++;
                case "BLOCKED" -> blocked++;
                case "NOT_EXECUTED" -> notExecuted++;
                default -> { }
            }
        }

        int total = testCases.size();
        SummaryCounts summary = buildSummary(total, passed, failed, skipped, blocked, notExecuted);
        return new ProjectExecutionResponse(
                projectId,
                project.getName(),
                mode,
                date,
                total,
                executedOnDate,
                summary,
                rows
        );
    }

    /**
     * Daily: prefer Test Run outcomes recorded on the report date.
     * Also accept Test Case module status updates from that same calendar day
     * (testers often mark Pass/Fail on Test Cases without a same-day run row).
     */
    private ResolvedExecution resolveDaily(
            TestCase testCase,
            TestRunResult onDate,
            LocalDate date,
            ZoneId zone
    ) {
        if (onDate != null) {
            return resolveFromRunResult(onDate, zone);
        }
        if (testCase.getExecutionStatus() != null
                && testCase.getExecutionStatus() != ExecutionStatus.NOT_RUN
                && testCase.getUpdatedAt() != null
                && testCase.getUpdatedAt().atZone(zone).toLocalDate().equals(date)) {
            return resolveFromTestCaseExecution(testCase);
        }
        return new ResolvedExecution("NOT_EXECUTED", null, null, testCase.getActualResult());
    }

    /**
     * Overall: latest meaningful Test Run result, else Test Case.executionStatus.
     * If both exist, pick the more recently updated source so Reports matches the UI.
     */
    private ResolvedExecution resolveOverall(TestCase testCase, TestRunResult meaningfulLatest, ZoneId zone) {
        ResolvedExecution fromCase = resolveFromTestCaseExecution(testCase);
        if (meaningfulLatest == null) {
            return fromCase;
        }
        ResolvedExecution fromRun = resolveFromRunResult(meaningfulLatest, zone);
        if ("NOT_EXECUTED".equals(fromCase.status())) {
            return fromRun;
        }
        Instant caseUpdated = testCase.getUpdatedAt();
        Instant runAt = meaningfulLatest.getExecutedAt() != null
                ? meaningfulLatest.getExecutedAt()
                : meaningfulLatest.getUpdatedAt();
        if (caseUpdated != null && runAt != null && caseUpdated.isAfter(runAt)) {
            return fromCase;
        }
        return fromRun;
    }

    private Map<Long, Bug> pickPreferredBugs(List<Long> testCaseIds) {
        if (testCaseIds.isEmpty()) {
            return Map.of();
        }
        List<Bug> bugs = bugRepository.findByTestCaseIdInOrderByCreatedAtDesc(testCaseIds);
        Map<Long, List<Bug>> grouped = new LinkedHashMap<>();
        for (Bug bug : bugs) {
            if (bug.getTestCase() == null) {
                continue;
            }
            grouped.computeIfAbsent(bug.getTestCase().getId(), k -> new ArrayList<>()).add(bug);
        }
        Map<Long, Bug> chosen = new LinkedHashMap<>();
        for (Map.Entry<Long, List<Bug>> entry : grouped.entrySet()) {
            Bug pick = entry.getValue().stream()
                    .filter(b -> b.getStatus() != BugStatus.CLOSED)
                    .findFirst()
                    .orElse(entry.getValue().get(0));
            chosen.put(entry.getKey(), pick);
        }
        return chosen;
    }

    private ProjectExecutionRow toProjectExecutionRow(TestCase testCase, ResolvedExecution resolved, Bug bug) {
        Long bugId = null;
        String bugPublicId = null;
        String severity = null;
        String priority = null;
        String bugStatus = null;
        String assignedDev = null;
        if (bug != null) {
            bugId = bug.getId();
            bugPublicId = bug.getPublicId();
            severity = enumName(bug.getSeverity());
            priority = enumName(bug.getPriority());
            bugStatus = enumName(bug.getStatus());
            assignedDev = devName(bug);
        }
        String actual = resolved.actual() != null ? resolved.actual() : testCase.getActualResult();
        return new ProjectExecutionRow(
                testCase.getId(),
                formatTcCode(testCase.getId()),
                testCase.getTitle(),
                resolved.status(),
                bugId,
                bugPublicId,
                severity,
                priority,
                bugStatus,
                assignedDev,
                resolved.executedBy(),
                resolved.executionDate(),
                testCase.getSteps(),
                testCase.getExpectedResult(),
                actual,
                testCase.getPreconditions()
        );
    }

    private ResolvedExecution resolveFromRunResult(TestRunResult result, ZoneId zone) {
        String status = mapResultStatus(result.getStatus());
        String executedBy = result.getTestRun().getCreatedBy() == null
                ? null
                : result.getTestRun().getCreatedBy().getFullName();
        LocalDate executionDate = null;
        if (result.getExecutedAt() != null) {
            executionDate = result.getExecutedAt().atZone(zone).toLocalDate();
        }
        return new ResolvedExecution(status, executedBy, executionDate, result.getActualResult());
    }

    private ResolvedExecution resolveFromTestCaseExecution(TestCase testCase) {
        String status = mapExecutionStatus(testCase.getExecutionStatus());
        return new ResolvedExecution(status, null, null, testCase.getActualResult());
    }

    private static String mapResultStatus(ResultStatus status) {
        if (status == null) {
            return "NOT_EXECUTED";
        }
        return switch (status) {
            case PASS -> "PASSED";
            case FAIL -> "FAILED";
            case SKIPPED -> "SKIPPED";
            case BLOCKED -> "BLOCKED";
            case NOT_RUN -> "NOT_EXECUTED";
        };
    }

    private static String mapExecutionStatus(ExecutionStatus status) {
        if (status == null) {
            return "NOT_EXECUTED";
        }
        return switch (status) {
            case PASS -> "PASSED";
            case FAIL -> "FAILED";
            case SKIPPED -> "SKIPPED";
            case NOT_RUN -> "NOT_EXECUTED";
        };
    }

    private static String normalizeExecutionMode(String mode) {
        if (mode == null || mode.isBlank()) {
            return "DAILY";
        }
        String upper = mode.trim().toUpperCase(Locale.ROOT);
        if ("OVERALL".equals(upper) || "DAILY".equals(upper)) {
            return upper;
        }
        throw new BusinessException("mode must be DAILY or OVERALL.");
    }

    private void applyProjectExecutionRow(DailyReportTestCase line, ProjectExecutionRow row) {
        TestCase testCase = testCaseRepository.findById(row.testCaseId())
                .orElseThrow(() -> new ResourceNotFoundException("Test case not found: " + row.testCaseId()));
        line.setResultStatus(row.status());
        line.setTestCase(testCase);
        line.setSnapshotTcCode(row.tcCode());
        line.setSnapshotTitle(row.title());
        line.setSnapshotDescription(row.description());
        line.setSnapshotSteps(row.steps());
        line.setSnapshotExpected(row.expected());
        line.setSnapshotActual(row.actual());
        line.setSnapshotExecutedBy(row.executedBy());
        line.setSnapshotExecutionDate(row.executionDate());

        if (row.bugId() != null) {
            Bug bug = bugRepository.findById(row.bugId())
                    .orElse(null);
            line.setBug(bug);
            line.setSnapshotBugPublicId(row.bugPublicId());
            line.setSnapshotSeverity(row.severity());
            line.setSnapshotPriority(row.priority());
            line.setSnapshotBugStatus(row.bugStatus());
            line.setSnapshotAssignedDev(row.assignedDev());
            if (bug != null) {
                line.setSnapshotReportedBy(bug.getReportedBy().getFullName());
            }
        } else {
            line.setBug(null);
            line.setSnapshotBugPublicId(null);
            line.setSnapshotSeverity(null);
            line.setSnapshotPriority(null);
            line.setSnapshotBugStatus(null);
            line.setSnapshotAssignedDev(null);
            line.setSnapshotReportedBy(null);
        }
        if ("SKIPPED".equals(row.status()) || "BLOCKED".equals(row.status())) {
            line.setSkipReason(trimToNull(row.actual()));
        } else {
            line.setSkipReason(null);
        }
    }

    private record ResolvedExecution(
            String status,
            String executedBy,
            LocalDate executionDate,
            String actual
    ) {
    }
}
