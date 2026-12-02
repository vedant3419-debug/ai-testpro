package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.ReportExportHistory;
import com.aitestpro.backend.domain.SavedReportFilter;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.dto.report.AnalyticsKpiResponse;
import com.aitestpro.backend.dto.report.ChartSliceResponse;
import com.aitestpro.backend.dto.report.ExportHistoryResponse;
import com.aitestpro.backend.dto.report.OverviewResponse;
import com.aitestpro.backend.dto.report.ReportDataResponse;
import com.aitestpro.backend.dto.report.ReportDefinitionResponse;
import com.aitestpro.backend.dto.report.ReportSearchResponse;
import com.aitestpro.backend.dto.report.SavedFilterRequest;
import com.aitestpro.backend.dto.report.SavedFilterResponse;
import com.aitestpro.backend.repository.ProjectMemberRepository;
import com.aitestpro.backend.repository.ProjectRepository;
import com.aitestpro.backend.repository.ReportExportHistoryRepository;
import com.aitestpro.backend.repository.SavedReportFilterRepository;
import com.aitestpro.backend.service.report.ReportCatalog;
import com.aitestpro.backend.service.report.ReportExportService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final ProjectAccessService projectAccessService;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectRepository projectRepository;
    private final SavedReportFilterRepository savedReportFilterRepository;
    private final ReportExportHistoryRepository reportExportHistoryRepository;
    private final ReportExportService reportExportService;
    private final EntityManager entityManager;

    public AnalyticsService(
            ProjectAccessService projectAccessService,
            ProjectMemberRepository projectMemberRepository,
            ProjectRepository projectRepository,
            SavedReportFilterRepository savedReportFilterRepository,
            ReportExportHistoryRepository reportExportHistoryRepository,
            ReportExportService reportExportService,
            EntityManager entityManager
    ) {
        this.projectAccessService = projectAccessService;
        this.projectMemberRepository = projectMemberRepository;
        this.projectRepository = projectRepository;
        this.savedReportFilterRepository = savedReportFilterRepository;
        this.reportExportHistoryRepository = reportExportHistoryRepository;
        this.reportExportService = reportExportService;
        this.entityManager = entityManager;
    }

    public List<ReportDefinitionResponse> catalog() {
        projectAccessService.requireCurrentUser();
        return ReportCatalog.all().stream().map(ReportDefinitionResponse::new).toList();
    }

    public AnalyticsKpiResponse kpis(Long projectId) {
        User user = projectAccessService.requireCurrentUser();
        List<Long> projectIds = resolveProjectIds(user.getId(), projectId);
        if (projectIds.isEmpty()) {
            return new AnalyticsKpiResponse(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }

        long totalProjects = projectIds.size();
        CaseStatusCounts status = countLatestExecutionStatuses(projectIds);
        long totalTestCases = status.total();
        long openBugs = countBugsByStatuses(projectIds, List.of("OPEN", "IN_PROGRESS", "READY_FOR_RETEST"));
        long criticalBugs = countLong(
                "SELECT COUNT(*) FROM bugs b WHERE b.project_id IN (" + inClause(projectIds) + ") "
                        + "AND b.severity = 'CRITICAL' AND b.status IN ('OPEN','IN_PROGRESS','READY_FOR_RETEST')",
                projectIds
        );
        // Resolved = resolved/closed/duplicate (not READY_FOR_RETEST).
        long resolvedBugs = countBugsByStatuses(projectIds, List.of("RESOLVED", "CLOSED", "DUPLICATE"));
        long activeTesters = countLong(
                "SELECT COUNT(DISTINCT uid) FROM ("
                        + " SELECT tc.created_by_id AS uid FROM test_cases tc WHERE tc.project_id IN (" + inClause(projectIds) + ")"
                        + " UNION "
                        + " SELECT b.reported_by_user_id AS uid FROM bugs b WHERE b.project_id IN (" + inClause(projectIds) + ")"
                        + " UNION "
                        + " SELECT b.assigned_tester_user_id AS uid FROM bugs b WHERE b.project_id IN (" + inClause(projectIds) + ")"
                        + "   AND b.assigned_tester_user_id IS NOT NULL"
                        + ") t",
                projectIds
        );

        return new AnalyticsKpiResponse(
                totalProjects,
                totalTestCases,
                status.passed + status.failed + status.blocked,
                status.passed,
                status.failed,
                status.blocked,
                status.notRun,
                openBugs,
                criticalBugs,
                resolvedBugs,
                activeTesters
        );
    }

    /**
     * Overview dashboard payload: KPIs + three chart series from MySQL (no fake data).
     * Execution status chart values are taken from the same latest-execution counts as the KPI cards.
     */
    public OverviewResponse overview(Long projectId, LocalDate from, LocalDate to) {
        User user = projectAccessService.requireCurrentUser();
        List<Long> projectIds = resolveProjectIds(user.getId(), projectId);
        AnalyticsKpiResponse kpis = kpis(projectId);
        if (projectIds.isEmpty()) {
            return new OverviewResponse(
                    kpis, List.of(), List.of(), List.of(),
                    "No accessible projects.",
                    "No accessible projects.",
                    "No accessible projects."
            );
        }
        Instant fromTs = toInstantStart(from);
        Instant toTs = toInstantEndExclusive(to);

        // When a date range is applied, recompute status cards from the same dated dataset.
        AnalyticsKpiResponse effectiveKpis = (fromTs != null || toTs != null)
                ? kpisForRange(projectIds, fromTs, toTs)
                : kpis;
        long totalCases = effectiveKpis.getTotalTestCases();
        List<ChartSliceResponse> executionStatus = List.of(
                ChartSliceResponse.withShare("Passed", effectiveKpis.getPassed(), totalCases),
                ChartSliceResponse.withShare("Failed", effectiveKpis.getFailed(), totalCases),
                ChartSliceResponse.withShare("Blocked", effectiveKpis.getBlocked(), totalCases),
                ChartSliceResponse.withShare("Not Run", effectiveKpis.getNotRun(), totalCases)
        );

        long open = countBugs(projectIds, "b.status = 'OPEN'", fromTs, toTs);
        long inProgress = countBugs(projectIds, "b.status = 'IN_PROGRESS'", fromTs, toTs);
        long retest = countBugs(projectIds, "b.status = 'READY_FOR_RETEST'", fromTs, toTs);
        long resolved = countBugs(projectIds, "b.status = 'RESOLVED'", fromTs, toTs);
        long closed = countBugs(projectIds, "b.status = 'CLOSED'", fromTs, toTs);
        long duplicate = countBugs(projectIds, "b.status = 'DUPLICATE'", fromTs, toTs);
        long bugTotal = open + inProgress + retest + resolved + closed + duplicate;
        List<ChartSliceResponse> bugStatus = List.of(
                ChartSliceResponse.withShare("Open", open, bugTotal),
                ChartSliceResponse.withShare("In Progress", inProgress, bugTotal),
                ChartSliceResponse.withShare("Ready for Retest", retest, bugTotal),
                ChartSliceResponse.withShare("Resolved", resolved, bugTotal),
                ChartSliceResponse.withShare("Closed", closed, bugTotal),
                ChartSliceResponse.withShare("Duplicate", duplicate, bugTotal)
        );

        List<ChartSliceResponse> executionTrend = executionTrend(projectIds, fromTs, toTs);
        String execDesc = "Current outcome per test case using the latest run result "
                + "(PASS / FAIL / BLOCKED). SKIPPED counts as Blocked. Cases with no run stay Not Run. "
                + "Passed + Failed + Blocked + Not Run = " + totalCases + " total cases.";
        String bugDesc = "Live bug counts by status from MySQL. "
                + "Open pipeline = Open + In Progress + Ready for Retest ("
                + effectiveKpis.getOpenBugs() + "). Resolved card = Resolved + Closed + Duplicate ("
                + effectiveKpis.getResolvedBugs() + ").";
        String trendDesc = executionTrend.isEmpty()
                ? "No test executions with a recorded executed_at timestamp in this range."
                : "Daily count of real test_run_results rows with executed_at set (PASS/FAIL/BLOCKED/SKIPPED). "
                        + "Dates are not invented — only days with executions appear.";

        return new OverviewResponse(
                effectiveKpis, executionStatus, bugStatus, executionTrend,
                execDesc, bugDesc, trendDesc
        );
    }

    private AnalyticsKpiResponse kpisForRange(List<Long> projectIds, Instant fromTs, Instant toTs) {
        CaseStatusCounts status = countLatestExecutionStatuses(projectIds, fromTs, toTs);
        long openBugs = countBugsByStatuses(projectIds, List.of("OPEN", "IN_PROGRESS", "READY_FOR_RETEST"), fromTs, toTs);
        long criticalBugs = countBugs(projectIds,
                "b.severity = 'CRITICAL' AND b.status IN ('OPEN','IN_PROGRESS','READY_FOR_RETEST')",
                fromTs, toTs);
        long resolvedBugs = countBugsByStatuses(projectIds, List.of("RESOLVED", "CLOSED", "DUPLICATE"), fromTs, toTs);
        return new AnalyticsKpiResponse(
                projectIds.size(),
                status.total(),
                status.passed + status.failed + status.blocked,
                status.passed,
                status.failed,
                status.blocked,
                status.notRun,
                openBugs,
                criticalBugs,
                resolvedBugs,
                0
        );
    }

    /**
     * Latest execution status per test case: prefer newest test_run_results row
     * (by executed_at, then updated_at, then id); otherwise fall back to test_cases.execution_status.
     * SKIPPED is rolled into Blocked so Overview cards/charts stay aligned.
     * Optional from/to keep only cases whose latest execution timestamp falls in the inclusive date range.
     */
    private CaseStatusCounts countLatestExecutionStatuses(List<Long> projectIds) {
        return countLatestExecutionStatuses(projectIds, null, null);
    }

    private CaseStatusCounts countLatestExecutionStatuses(List<Long> projectIds, Instant from, Instant to) {
        if (projectIds.isEmpty()) {
            return CaseStatusCounts.ZERO;
        }
        StringBuilder sql = new StringBuilder(
                "SELECT effective_status, COUNT(*) FROM ("
                        + " SELECT COALESCE("
                        + "   (SELECT trr.status FROM test_run_results trr"
                        + "    WHERE trr.test_case_id = tc.id"
                        + "      AND trr.status IN ('PASS','FAIL','BLOCKED','SKIPPED')"
                        + "    ORDER BY COALESCE(trr.executed_at, trr.updated_at) DESC, trr.id DESC"
                        + "    LIMIT 1),"
                        + "   tc.execution_status"
                        + " ) AS effective_status,"
                        + " COALESCE("
                        + "   (SELECT COALESCE(trr.executed_at, trr.updated_at) FROM test_run_results trr"
                        + "    WHERE trr.test_case_id = tc.id"
                        + "      AND trr.status IN ('PASS','FAIL','BLOCKED','SKIPPED')"
                        + "    ORDER BY COALESCE(trr.executed_at, trr.updated_at) DESC, trr.id DESC"
                        + "    LIMIT 1),"
                        + "   tc.updated_at"
                        + " ) AS exec_at"
                        + " FROM test_cases tc"
                        + " WHERE tc.project_id IN (" + inClause(projectIds) + ")"
                        + ") x WHERE 1=1 "
        );
        Map<String, Object> params = new LinkedHashMap<>();
        if (from != null) {
            sql.append(" AND exec_at >= :fromTs ");
            params.put("fromTs", java.sql.Timestamp.from(from));
        }
        if (to != null) {
            sql.append(" AND exec_at < :toTs ");
            params.put("toTs", java.sql.Timestamp.from(to));
        }
        sql.append(" GROUP BY effective_status");
        List<Object[]> rows = nativeList(sql.toString(), projectIds, params);
        long passed = 0;
        long failed = 0;
        long blocked = 0;
        long notRun = 0;
        for (Object[] row : rows) {
            String status = String.valueOf(row[0]);
            long count = toLong(row[1]);
            switch (status) {
                case "PASS" -> passed += count;
                case "FAIL" -> failed += count;
                case "BLOCKED", "SKIPPED" -> blocked += count;
                default -> notRun += count;
            }
        }
        return new CaseStatusCounts(passed, failed, blocked, notRun);
    }

    private List<ChartSliceResponse> executionTrend(List<Long> projectIds, Instant from, Instant to) {
        if (projectIds.isEmpty()) {
            return List.of();
        }
        Instant effectiveFrom = from;
        if (effectiveFrom == null) {
            effectiveFrom = LocalDate.now(ZoneOffset.UTC).minusWeeks(7).atStartOfDay().toInstant(ZoneOffset.UTC);
        }
        Instant effectiveTo = to;
        if (effectiveTo == null) {
            effectiveTo = LocalDate.now(ZoneOffset.UTC).plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        }
        // Real executions only — executed_at must be set; no synthetic zero-days.
        String sql = "SELECT DATE_FORMAT(trr.executed_at, '%Y-%m-%d') AS day_key, COUNT(*) AS cnt "
                + "FROM test_run_results trr "
                + "JOIN test_cases tc ON tc.id = trr.test_case_id "
                + "WHERE tc.project_id IN (" + inClause(projectIds) + ") "
                + "AND trr.executed_at IS NOT NULL "
                + "AND trr.status IN ('PASS','FAIL','BLOCKED','SKIPPED') "
                + "AND trr.executed_at >= :fromTs AND trr.executed_at < :toTs "
                + "GROUP BY day_key ORDER BY day_key";
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("fromTs", java.sql.Timestamp.from(effectiveFrom));
        params.put("toTs", java.sql.Timestamp.from(effectiveTo));
        List<Object[]> rows = nativeList(sql, projectIds, params);
        long trendTotal = rows.stream().mapToLong(r -> toLong(r[1])).sum();
        List<ChartSliceResponse> out = new ArrayList<>();
        for (Object[] row : rows) {
            String day = String.valueOf(row[0]);
            long count = toLong(row[1]);
            out.add(new ChartSliceResponse(
                    day,
                    count,
                    trendTotal <= 0 ? 0d : Math.round(count * 1000.0 / trendTotal) / 10.0,
                    day + ": " + count + " execution(s)"
            ));
        }
        if (out.size() > 30) {
            return out.subList(out.size() - 30, out.size());
        }
        return out;
    }

    private record CaseStatusCounts(long passed, long failed, long blocked, long notRun) {
        static final CaseStatusCounts ZERO = new CaseStatusCounts(0, 0, 0, 0);

        long total() {
            return passed + failed + blocked + notRun;
        }
    }

    public ReportDataResponse report(
            String reportKey,
            Long projectId,
            LocalDate from,
            LocalDate to,
            Long testerId,
            Long developerId,
            String priority,
            String severity,
            String status,
            String search,
            String sort,
            String direction,
            int page,
            int pageSize
    ) {
        User user = projectAccessService.requireCurrentUser();
        ReportCatalog catalog = ReportCatalog.findByKey(reportKey)
                .orElseThrow(() -> new ResourceNotFoundException("Unknown report: " + reportKey));
        List<Long> projectIds = resolveProjectIds(user.getId(), projectId);
        int safePage = Math.max(page, 0);
        // Allow larger pages for exports (up to 5000); UI typically requests ≤200.
        int safeSize = Math.min(Math.max(pageSize, 1), 5000);
        Instant fromTs = toInstantStart(from);
        Instant toTs = toInstantEndExclusive(to);

        return switch (catalog) {
            case TC_STATUS_DISTRIBUTION -> tcStatusDistribution(
                    catalog, projectIds, fromTs, toTs, priority, status, search, safePage, safeSize);
            case TC_EXECUTION_RESULTS -> tcExecutionResults(catalog, projectIds, fromTs, toTs, priority, status, search, sort, direction, safePage, safeSize);
            case TC_PASS_FAIL_BY_PROJECT -> tcPassFailByProject(catalog, projectIds, safePage, safeSize);
            case TC_BY_PRIORITY -> tcByPriority(catalog, projectIds, safePage, safeSize);
            case TC_NOT_RUN -> tcNotRun(catalog, projectIds, search, sort, direction, safePage, safeSize);
            case BUG_BY_STATUS -> bugByStatus(catalog, projectIds, fromTs, toTs, safePage, safeSize);
            case BUG_BY_SEVERITY -> bugBySeverity(catalog, projectIds, fromTs, toTs, safePage, safeSize);
            case BUG_BY_PRIORITY -> bugByPriority(catalog, projectIds, fromTs, toTs, safePage, safeSize);
            case BUG_OPEN_AGING -> bugOpenAging(catalog, projectIds, severity, priority, search, sort, direction, safePage, safeSize);
            case BUG_CRITICAL_OPEN -> bugCriticalOpen(catalog, projectIds, search, sort, direction, safePage, safeSize);
            case BUG_RESOLVED_VS_OPEN -> bugResolvedVsOpen(catalog, projectIds, safePage, safeSize);
            case BUG_BY_REPORTER -> bugByReporter(catalog, projectIds, fromTs, toTs, safePage, safeSize);
            case BUG_BY_DEVELOPER -> bugByDeveloper(catalog, projectIds, developerId, safePage, safeSize);
            case TESTER_WORKLOAD -> testerWorkload(catalog, projectIds, testerId, safePage, safeSize);
            case DEVELOPER_ASSIGNMENT_LOAD -> developerAssignmentLoad(catalog, projectIds, developerId, safePage, safeSize);
            case TESTER_BUG_ACTIVITY -> testerBugActivity(catalog, projectIds, testerId, fromTs, toTs, safePage, safeSize);
            case ACTIVE_CONTRIBUTORS -> activeContributors(catalog, projectIds, safePage, safeSize);
            case BUGS_READY_FOR_RETEST -> bugsReadyForRetest(catalog, projectIds, search, sort, direction, safePage, safeSize);
            case PROJECT_OVERVIEW -> projectOverview(catalog, projectIds, safePage, safeSize);
            case PROJECT_BUG_DENSITY -> projectBugDensity(catalog, projectIds, safePage, safeSize);
            case PROJECT_TEST_COVERAGE -> projectTestCoverage(catalog, projectIds, safePage, safeSize);
            case RECENT_TEST_ACTIVITY -> recentTestActivity(catalog, projectIds, search, safePage, safeSize);
            case PROJECT_HEALTH -> projectHealth(catalog, projectIds, safePage, safeSize);
            case EXECUTIVE_KPI -> executiveKpi(catalog, projectIds, safePage, safeSize);
            case CROSS_PROJECT_DEFECTS -> crossProjectDefects(catalog, projectIds, safePage, safeSize);
            case QUALITY_GATE -> qualityGate(catalog, projectIds, safePage, safeSize);
            case RESOURCE_UTILIZATION -> resourceUtilization(catalog, projectIds, safePage, safeSize);
            case EXPORT_AUDIT -> exportAudit(catalog, user.getId(), safePage, safeSize);
        };
    }

    public ReportSearchResponse search(String q, String type, Long projectId, int page, int pageSize) {
        User user = projectAccessService.requireCurrentUser();
        List<Long> projectIds = resolveProjectIds(user.getId(), projectId);
        if (projectIds.isEmpty()) {
            return new ReportSearchResponse(List.of(), 0, page, pageSize);
        }
        // Blank query → browse recent rows (%%); otherwise title / public-id match.
        String like = (q == null || q.isBlank())
                ? "%"
                : "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        String typeFilter = type == null ? "ALL" : type.trim().toUpperCase(Locale.ROOT);

        List<Map<String, Object>> rows = new ArrayList<>();
        if ("ALL".equals(typeFilter) || "CASE".equals(typeFilter) || "TEST_CASE".equals(typeFilter)) {
            Query query = entityManager.createNativeQuery(
                    "SELECT tc.id, tc.title, p.name AS project_name, tc.execution_status, tc.updated_at "
                            + "FROM test_cases tc JOIN projects p ON p.id = tc.project_id "
                            + "WHERE tc.project_id IN (" + inClause(projectIds) + ") "
                            + "AND LOWER(tc.title) LIKE :like ORDER BY tc.updated_at DESC LIMIT 200"
            );
            query.setParameter("like", like);
            for (Object row : query.getResultList()) {
                Object[] r = (Object[]) row;
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("type", "TEST_CASE");
                map.put("id", toLong(r[0]));
                map.put("title", String.valueOf(r[1]));
                map.put("projectName", String.valueOf(r[2]));
                map.put("status", String.valueOf(r[3]));
                map.put("updatedAt", r[4] == null ? null : String.valueOf(r[4]));
                rows.add(map);
            }
        }
        if ("ALL".equals(typeFilter) || "BUG".equals(typeFilter)) {
            Query query = entityManager.createNativeQuery(
                    "SELECT b.id, b.public_id, b.title, p.name AS project_name, b.status, b.severity, b.updated_at "
                            + "FROM bugs b JOIN projects p ON p.id = b.project_id "
                            + "WHERE b.project_id IN (" + inClause(projectIds) + ") "
                            + "AND (LOWER(b.title) LIKE :like OR LOWER(b.public_id) LIKE :like) "
                            + "ORDER BY b.updated_at DESC LIMIT 200"
            );
            query.setParameter("like", like);
            for (Object row : query.getResultList()) {
                Object[] r = (Object[]) row;
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("type", "BUG");
                map.put("id", toLong(r[0]));
                map.put("publicId", String.valueOf(r[1]));
                map.put("title", String.valueOf(r[2]));
                map.put("projectName", String.valueOf(r[3]));
                map.put("status", String.valueOf(r[4]));
                map.put("severity", String.valueOf(r[5]));
                map.put("updatedAt", r[6] == null ? null : String.valueOf(r[6]));
                rows.add(map);
            }
        }
        if ("ALL".equals(typeFilter) || "RUN".equals(typeFilter) || "TEST_RUN".equals(typeFilter)) {
            Query query = entityManager.createNativeQuery(
                    "SELECT tr.id, tr.name, p.name AS project_name, tr.status, tr.started_at "
                            + "FROM test_runs tr JOIN projects p ON p.id = tr.project_id "
                            + "WHERE tr.project_id IN (" + inClause(projectIds) + ") "
                            + "AND LOWER(tr.name) LIKE :like ORDER BY tr.started_at DESC LIMIT 200"
            );
            query.setParameter("like", like);
            for (Object row : query.getResultList()) {
                Object[] r = (Object[]) row;
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("type", "TEST_RUN");
                map.put("id", toLong(r[0]));
                map.put("title", String.valueOf(r[1]));
                map.put("projectName", String.valueOf(r[2]));
                map.put("status", String.valueOf(r[3]));
                map.put("updatedAt", r[4] == null ? null : String.valueOf(r[4]));
                rows.add(map);
            }
        }

        long total = rows.size();
        int fromIdx = Math.min(safePage * safeSize, rows.size());
        int toIdx = Math.min(fromIdx + safeSize, rows.size());
        return new ReportSearchResponse(rows.subList(fromIdx, toIdx), total, safePage, safeSize);
    }

    @Transactional
    public SavedFilterResponse saveFilter(SavedFilterRequest request) {
        User user = projectAccessService.requireCurrentUser();
        ReportCatalog.findByKey(request.getReportKey())
                .orElseThrow(() -> new BusinessException("Unknown report key: " + request.getReportKey()));
        SavedReportFilter saved = savedReportFilterRepository.save(new SavedReportFilter(
                user,
                request.getName().trim(),
                request.getReportKey().trim(),
                request.getFilterJson()
        ));
        return new SavedFilterResponse(saved);
    }

    public List<SavedFilterResponse> listFilters(String reportKey) {
        User user = projectAccessService.requireCurrentUser();
        List<SavedReportFilter> filters = reportKey == null || reportKey.isBlank()
                ? savedReportFilterRepository.findByUserIdOrderByUpdatedAtDesc(user.getId())
                : savedReportFilterRepository.findByUserIdAndReportKeyOrderByUpdatedAtDesc(user.getId(), reportKey);
        return filters.stream().map(SavedFilterResponse::new).toList();
    }

    @Transactional
    public void deleteFilter(Long id) {
        User user = projectAccessService.requireCurrentUser();
        SavedReportFilter filter = savedReportFilterRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Saved filter not found: " + id));
        savedReportFilterRepository.delete(filter);
    }

    public List<ExportHistoryResponse> exportHistory() {
        User user = projectAccessService.requireCurrentUser();
        return reportExportHistoryRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(ExportHistoryResponse::new)
                .toList();
    }

    @Transactional
    public ReportExportService.ExportFile export(
            String reportKey,
            String format,
            Long projectId,
            LocalDate from,
            LocalDate to,
            Long testerId,
            Long developerId,
            String priority,
            String severity,
            String status,
            String search
    ) {
        User user = projectAccessService.requireCurrentUser();
        ReportDataResponse data = report(
                reportKey, projectId, from, to, testerId, developerId,
                priority, severity, status, search, null, null, 0, 5000
        );
        String filterSummary = buildFilterSummary(projectId, from, to, priority, severity, status, search);
        ReportExportService.ExportFile file = reportExportService.export(data, format, filterSummary);
        String filterJson = "{\"projectId\":" + projectId
                + ",\"from\":\"" + from + "\",\"to\":\"" + to + "\""
                + ",\"priority\":\"" + priority + "\",\"severity\":\"" + severity + "\""
                + ",\"status\":\"" + status + "\",\"search\":\"" + search + "\"}";
        reportExportHistoryRepository.save(new ReportExportHistory(
                user,
                reportKey,
                format.toUpperCase(Locale.ROOT),
                filterJson,
                data.getRows().size(),
                file.fileName()
        ));
        return file;
    }

    private static String buildFilterSummary(
            Long projectId,
            LocalDate from,
            LocalDate to,
            String priority,
            String severity,
            String status,
            String search
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("Project: ").append(projectId == null ? "All accessible" : projectId);
        sb.append(" | From: ").append(from == null ? "—" : from);
        sb.append(" | To: ").append(to == null ? "—" : to);
        sb.append(" | Priority: ").append(blankDash(priority));
        sb.append(" | Severity: ").append(blankDash(severity));
        sb.append(" | Status: ").append(blankDash(status));
        sb.append(" | Search: ").append(blankDash(search));
        return sb.toString();
    }

    private static String blankDash(String value) {
        return value == null || value.isBlank() ? "—" : value.trim();
    }

    // --- Report implementations ---

    private ReportDataResponse tcStatusDistribution(
            ReportCatalog catalog,
            List<Long> projectIds,
            Instant from,
            Instant to,
            String priority,
            String status,
            String search,
            int page,
            int size
    ) {
        List<String> columns = List.of(
                "id", "title", "project", "status", "priority", "severity", "executionDate"
        );
        if (projectIds.isEmpty()) {
            return empty(catalog, columns, page, size);
        }

        StringBuilder sql = new StringBuilder(
                "SELECT tc.id, tc.title, p.name, tc.execution_status, tc.priority, tc.updated_at "
                        + "FROM test_cases tc JOIN projects p ON p.id = tc.project_id "
                        + "WHERE tc.project_id IN (" + inClause(projectIds) + ") "
        );
        Map<String, Object> params = new LinkedHashMap<>();
        appendTime(sql, params, "tc.updated_at", from, to);
        if (priority != null && !priority.isBlank()) {
            sql.append(" AND tc.priority = :priority ");
            params.put("priority", priority.trim().toUpperCase(Locale.ROOT));
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND tc.execution_status = :status ");
            params.put("status", status.trim().toUpperCase(Locale.ROOT));
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND LOWER(tc.title) LIKE :search ");
            params.put("search", "%" + search.trim().toLowerCase(Locale.ROOT) + "%");
        }
        sql.append(" ORDER BY tc.updated_at DESC");

        List<Object[]> all = nativeList(sql.toString(), projectIds, params);
        List<ChartSliceResponse> chart = List.of(
                slice("Not Run", all.stream().filter(r -> "NOT_RUN".equals(String.valueOf(r[3]))).count()),
                slice("Passed", all.stream().filter(r -> "PASS".equals(String.valueOf(r[3]))).count()),
                slice("Failed", all.stream().filter(r -> "FAIL".equals(String.valueOf(r[3]))).count()),
                slice("Skipped", all.stream().filter(r -> "SKIPPED".equals(String.valueOf(r[3]))).count())
        );
        List<Map<String, Object>> mapped = all.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", toLong(r[0]));
            m.put("title", String.valueOf(r[1]));
            m.put("project", String.valueOf(r[2]));
            m.put("status", String.valueOf(r[3]));
            m.put("priority", String.valueOf(r[4]));
            // Test cases have no severity column — keep column for export parity.
            m.put("severity", "—");
            m.put("executionDate", r[5] == null ? null : String.valueOf(r[5]));
            return m;
        }).toList();
        return paged(catalog, chart, columns, mapped, page, size);
    }

    private ReportDataResponse tcExecutionResults(
            ReportCatalog catalog, List<Long> projectIds, Instant from, Instant to,
            String priority, String status, String search, String sort, String direction, int page, int size
    ) {
        List<String> columns = List.of(
                "id", "title", "project", "tester", "priority", "executionStatus", "executionDate"
        );
        if (projectIds.isEmpty()) {
            return empty(catalog, columns, page, size);
        }
        String latestStatusExpr = "COALESCE("
                + "(SELECT trr.status FROM test_run_results trr "
                + " WHERE trr.test_case_id = tc.id AND trr.status IN ('PASS','FAIL','BLOCKED','SKIPPED') "
                + " ORDER BY COALESCE(trr.executed_at, trr.updated_at) DESC, trr.id DESC LIMIT 1),"
                + "tc.execution_status)";
        String latestExecAtExpr = "COALESCE("
                + "(SELECT COALESCE(trr.executed_at, trr.updated_at) FROM test_run_results trr "
                + " WHERE trr.test_case_id = tc.id AND trr.status IN ('PASS','FAIL','BLOCKED','SKIPPED') "
                + " ORDER BY COALESCE(trr.executed_at, trr.updated_at) DESC, trr.id DESC LIMIT 1),"
                + "tc.updated_at)";
        StringBuilder sql = new StringBuilder(
                "SELECT tc.id, tc.title, p.name, u.username, tc.priority, "
                        + latestStatusExpr + " AS effective_status, "
                        + latestExecAtExpr + " AS execution_date "
                        + "FROM test_cases tc "
                        + "JOIN projects p ON p.id = tc.project_id "
                        + "JOIN users u ON u.id = tc.created_by_id "
                        + "WHERE tc.project_id IN (" + inClause(projectIds) + ") "
        );
        Map<String, Object> params = new LinkedHashMap<>();
        appendTime(sql, params, latestExecAtExpr, from, to);
        if (priority != null && !priority.isBlank()) {
            sql.append(" AND tc.priority = :priority ");
            params.put("priority", priority.trim().toUpperCase(Locale.ROOT));
        }
        String statusFilter = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (!statusFilter.isBlank()) {
            if ("BLOCKED".equals(statusFilter)) {
                sql.append(" AND ").append(latestStatusExpr).append(" IN ('BLOCKED','SKIPPED') ");
            } else {
                sql.append(" AND ").append(latestStatusExpr).append(" = :status ");
                params.put("status", statusFilter);
            }
        } else {
            sql.append(" AND ").append(latestStatusExpr).append(" <> 'NOT_RUN' ");
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND LOWER(tc.title) LIKE :search ");
            params.put("search", "%" + search.trim().toLowerCase(Locale.ROOT) + "%");
        }
        String orderCol = switch (sort == null ? "" : sort) {
            case "title" -> "tc.title";
            case "priority" -> "tc.priority";
            case "status" -> "effective_status";
            case "tester" -> "u.username";
            default -> "execution_date";
        };
        sql.append(" ORDER BY ").append(orderCol).append(" ")
                .append("ASC".equalsIgnoreCase(direction) ? "ASC" : "DESC");

        List<Object[]> all = nativeList(sql.toString(), projectIds, params);
        List<ChartSliceResponse> chart = List.of(
                slice("Passed", all.stream().filter(r -> "PASS".equals(String.valueOf(r[5]))).count()),
                slice("Failed", all.stream().filter(r -> "FAIL".equals(String.valueOf(r[5]))).count()),
                slice("Blocked", all.stream().filter(r -> {
                    String s = String.valueOf(r[5]);
                    return "BLOCKED".equals(s) || "SKIPPED".equals(s);
                }).count())
        );
        List<Map<String, Object>> mapped = all.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", toLong(r[0]));
            m.put("title", String.valueOf(r[1]));
            m.put("project", String.valueOf(r[2]));
            m.put("tester", String.valueOf(r[3]));
            m.put("priority", String.valueOf(r[4]));
            String effective = String.valueOf(r[5]);
            m.put("executionStatus", "SKIPPED".equals(effective) ? "BLOCKED" : effective);
            m.put("executionDate", r[6] == null ? null : String.valueOf(r[6]));
            return m;
        }).toList();
        return paged(catalog, chart, columns, mapped, page, size);
    }

    private ReportDataResponse tcPassFailByProject(ReportCatalog catalog, List<Long> projectIds, int page, int size) {
        if (projectIds.isEmpty()) {
            return empty(catalog, List.of("project", "passed", "failed", "skipped", "notRun"), page, size);
        }
        String sql = "SELECT p.name, "
                + "SUM(CASE WHEN tc.execution_status='PASS' THEN 1 ELSE 0 END), "
                + "SUM(CASE WHEN tc.execution_status='FAIL' THEN 1 ELSE 0 END), "
                + "SUM(CASE WHEN tc.execution_status='SKIPPED' THEN 1 ELSE 0 END), "
                + "SUM(CASE WHEN tc.execution_status='NOT_RUN' THEN 1 ELSE 0 END) "
                + "FROM projects p LEFT JOIN test_cases tc ON tc.project_id = p.id "
                + "WHERE p.id IN (" + inClause(projectIds) + ") GROUP BY p.id, p.name ORDER BY p.name";
        List<Object[]> all = nativeList(sql, projectIds, Map.of());
        List<ChartSliceResponse> chart = all.stream()
                .map(r -> slice(String.valueOf(r[0]), toLong(r[1]) + toLong(r[2])))
                .toList();
        List<String> columns = List.of("project", "passed", "failed", "skipped", "notRun");
        List<Map<String, Object>> rows = all.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("project", String.valueOf(r[0]));
            m.put("passed", toLong(r[1]));
            m.put("failed", toLong(r[2]));
            m.put("skipped", toLong(r[3]));
            m.put("notRun", toLong(r[4]));
            return m;
        }).toList();
        return paged(catalog, chart, columns, rows, page, size);
    }

    private ReportDataResponse tcByPriority(ReportCatalog catalog, List<Long> projectIds, int page, int size) {
        List<String> priorities = List.of("LOW", "MEDIUM", "HIGH", "CRITICAL");
        List<ChartSliceResponse> chart = new ArrayList<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String p : priorities) {
            long c = projectIds.isEmpty() ? 0 : countLong(
                    "SELECT COUNT(*) FROM test_cases tc WHERE tc.project_id IN (" + inClause(projectIds)
                            + ") AND tc.priority = '" + p + "'",
                    projectIds
            );
            chart.add(slice(p, c));
            rows.add(row("priority", p, "count", c));
        }
        return ok(catalog, chart, List.of("priority", "count"), rows, rows.size(), page, size);
    }

    private ReportDataResponse tcNotRun(
            ReportCatalog catalog, List<Long> projectIds, String search, String sort, String direction, int page, int size
    ) {
        if (projectIds.isEmpty()) {
            return empty(catalog, List.of("id", "title", "project", "priority", "createdAt"), page, size);
        }
        StringBuilder sql = new StringBuilder(
                "SELECT tc.id, tc.title, p.name, tc.priority, tc.created_at FROM test_cases tc "
                        + "JOIN projects p ON p.id = tc.project_id "
                        + "WHERE tc.project_id IN (" + inClause(projectIds) + ") AND tc.execution_status = 'NOT_RUN' "
        );
        Map<String, Object> params = new LinkedHashMap<>();
        if (search != null && !search.isBlank()) {
            sql.append(" AND LOWER(tc.title) LIKE :search ");
            params.put("search", "%" + search.trim().toLowerCase(Locale.ROOT) + "%");
        }
        sql.append(" ORDER BY ").append("title".equals(sort) ? "tc.title" : "tc.created_at")
                .append(" ").append("ASC".equalsIgnoreCase(direction) ? "ASC" : "DESC");
        List<Object[]> all = nativeList(sql.toString(), projectIds, params);
        List<Map<String, Object>> rows = all.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", toLong(r[0]));
            m.put("title", String.valueOf(r[1]));
            m.put("project", String.valueOf(r[2]));
            m.put("priority", String.valueOf(r[3]));
            m.put("createdAt", r[4] == null ? null : String.valueOf(r[4]));
            return m;
        }).toList();
        return paged(catalog, List.of(slice("Not Run", rows.size())), List.of("id", "title", "project", "priority", "createdAt"), rows, page, size);
    }

    private ReportDataResponse bugByStatus(
            ReportCatalog catalog, List<Long> projectIds, Instant from, Instant to, int page, int size
    ) {
        List<String> statuses = List.of(
                "OPEN", "IN_PROGRESS", "READY_FOR_RETEST", "RESOLVED", "CLOSED", "DUPLICATE");
        List<ChartSliceResponse> chart = new ArrayList<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String st : statuses) {
            long c = countBugs(projectIds, "b.status = '" + st + "'", from, to);
            chart.add(slice(st, c));
            rows.add(row("status", st, "count", c));
        }
        return ok(catalog, chart, List.of("status", "count"), rows, rows.size(), page, size);
    }

    private ReportDataResponse bugBySeverity(
            ReportCatalog catalog, List<Long> projectIds, Instant from, Instant to, int page, int size
    ) {
        List<String> severities = List.of("LOW", "MEDIUM", "HIGH", "CRITICAL");
        List<ChartSliceResponse> chart = new ArrayList<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String s : severities) {
            long c = countBugs(projectIds, "b.severity = '" + s + "'", from, to);
            chart.add(slice(s, c));
            rows.add(row("severity", s, "count", c));
        }
        return ok(catalog, chart, List.of("severity", "count"), rows, rows.size(), page, size);
    }

    private ReportDataResponse bugByPriority(
            ReportCatalog catalog, List<Long> projectIds, Instant from, Instant to, int page, int size
    ) {
        List<String> priorities = List.of("P1", "P2", "P3", "P4");
        List<ChartSliceResponse> chart = new ArrayList<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String p : priorities) {
            long c = countBugs(projectIds, "b.priority = '" + p + "'", from, to);
            chart.add(slice(p, c));
            rows.add(row("priority", p, "count", c));
        }
        return ok(catalog, chart, List.of("priority", "count"), rows, rows.size(), page, size);
    }

    private ReportDataResponse bugOpenAging(
            ReportCatalog catalog, List<Long> projectIds, String severity, String priority,
            String search, String sort, String direction, int page, int size
    ) {
        if (projectIds.isEmpty()) {
            return empty(catalog, List.of("bugId", "publicId", "title", "project", "severity", "priority", "status", "ageDays"), page, size);
        }
        StringBuilder sql = new StringBuilder(
                "SELECT b.id, b.public_id, b.title, p.name, b.severity, b.priority, b.status, "
                        + "TIMESTAMPDIFF(DAY, b.created_at, UTC_TIMESTAMP()) AS age_days "
                        + "FROM bugs b JOIN projects p ON p.id = b.project_id "
                        + "WHERE b.project_id IN (" + inClause(projectIds) + ") "
                        + "AND b.status IN ('OPEN','IN_PROGRESS','READY_FOR_RETEST') "
        );
        Map<String, Object> params = new LinkedHashMap<>();
        if (severity != null && !severity.isBlank()) {
            sql.append(" AND b.severity = :severity ");
            params.put("severity", severity.trim().toUpperCase(Locale.ROOT));
        }
        if (priority != null && !priority.isBlank()) {
            sql.append(" AND b.priority = :priority ");
            params.put("priority", priority.trim().toUpperCase(Locale.ROOT));
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(b.title) LIKE :search OR LOWER(b.public_id) LIKE :search) ");
            params.put("search", "%" + search.trim().toLowerCase(Locale.ROOT) + "%");
        }
        sql.append(" ORDER BY ").append("title".equals(sort) ? "b.title" : "age_days")
                .append(" ").append("ASC".equalsIgnoreCase(direction) ? "ASC" : "DESC");
        List<Object[]> all = nativeList(sql.toString(), projectIds, params);
        List<Map<String, Object>> rows = mapBugRows(all);
        long over7 = rows.stream().filter(r -> toLong(r.get("ageDays")) >= 7).count();
        long over30 = rows.stream().filter(r -> toLong(r.get("ageDays")) >= 30).count();
        List<ChartSliceResponse> chart = List.of(
                slice("Open", rows.size()),
                slice("Age ≥ 7d", over7),
                slice("Age ≥ 30d", over30)
        );
        return paged(catalog, chart, List.of("bugId", "publicId", "title", "project", "severity", "priority", "status", "ageDays"), rows, page, size);
    }

    private ReportDataResponse bugCriticalOpen(
            ReportCatalog catalog, List<Long> projectIds, String search, String sort, String direction, int page, int size
    ) {
        if (projectIds.isEmpty()) {
            return empty(catalog, List.of("bugId", "publicId", "title", "project", "status", "priority", "reporter"), page, size);
        }
        StringBuilder sql = new StringBuilder(
                "SELECT b.id, b.public_id, b.title, p.name, b.status, b.priority, u.full_name "
                        + "FROM bugs b JOIN projects p ON p.id = b.project_id "
                        + "JOIN users u ON u.id = b.reported_by_user_id "
                        + "WHERE b.project_id IN (" + inClause(projectIds) + ") "
                        + "AND b.severity = 'CRITICAL' AND b.status IN ('OPEN','IN_PROGRESS','READY_FOR_RETEST') "
        );
        Map<String, Object> params = new LinkedHashMap<>();
        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(b.title) LIKE :search OR LOWER(b.public_id) LIKE :search) ");
            params.put("search", "%" + search.trim().toLowerCase(Locale.ROOT) + "%");
        }
        sql.append(" ORDER BY b.updated_at DESC");
        List<Object[]> all = nativeList(sql.toString(), projectIds, params);
        List<Map<String, Object>> rows = all.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("bugId", toLong(r[0]));
            m.put("publicId", String.valueOf(r[1]));
            m.put("title", String.valueOf(r[2]));
            m.put("project", String.valueOf(r[3]));
            m.put("status", String.valueOf(r[4]));
            m.put("priority", String.valueOf(r[5]));
            m.put("reporter", String.valueOf(r[6]));
            return m;
        }).toList();
        return paged(catalog, List.of(slice("Critical Open", rows.size())),
                List.of("bugId", "publicId", "title", "project", "status", "priority", "reporter"), rows, page, size);
    }

    private ReportDataResponse bugResolvedVsOpen(ReportCatalog catalog, List<Long> projectIds, int page, int size) {
        long open = countBugsByStatuses(projectIds, List.of("OPEN", "IN_PROGRESS", "READY_FOR_RETEST"));
        long resolved = countBugsByStatuses(projectIds, List.of("RESOLVED", "CLOSED"));
        List<ChartSliceResponse> chart = List.of(slice("Open pipeline", open), slice("Resolved/Closed", resolved));
        List<Map<String, Object>> rows = List.of(
                row("bucket", "Open pipeline", "count", open),
                row("bucket", "Resolved/Closed", "count", resolved)
        );
        return ok(catalog, chart, List.of("bucket", "count"), rows, rows.size(), page, size);
    }

    private ReportDataResponse bugByReporter(
            ReportCatalog catalog, List<Long> projectIds, Instant from, Instant to, int page, int size
    ) {
        if (projectIds.isEmpty()) {
            return empty(catalog, List.of("reporter", "bugCount"), page, size);
        }
        StringBuilder sql = new StringBuilder(
                "SELECT u.full_name, COUNT(*) FROM bugs b JOIN users u ON u.id = b.reported_by_user_id "
                        + "WHERE b.project_id IN (" + inClause(projectIds) + ") "
        );
        Map<String, Object> params = new LinkedHashMap<>();
        appendTime(sql, params, "b.created_at", from, to);
        sql.append(" GROUP BY u.id, u.full_name ORDER BY COUNT(*) DESC");
        List<Object[]> all = nativeList(sql.toString(), projectIds, params);
        List<ChartSliceResponse> chart = all.stream().map(r -> slice(String.valueOf(r[0]), toLong(r[1]))).toList();
        List<Map<String, Object>> rows = all.stream().map(r -> row("reporter", String.valueOf(r[0]), "bugCount", toLong(r[1]))).toList();
        return paged(catalog, chart, List.of("reporter", "bugCount"), rows, page, size);
    }

    private ReportDataResponse bugByDeveloper(
            ReportCatalog catalog, List<Long> projectIds, Long developerId, int page, int size
    ) {
        if (projectIds.isEmpty()) {
            return empty(catalog, List.of("developer", "total", "open", "inProgress", "readyForRetest"), page, size);
        }
        StringBuilder sql = new StringBuilder(
                "SELECT COALESCE(u.full_name, '(Unassigned)'), COUNT(*), "
                        + "SUM(CASE WHEN b.status='OPEN' THEN 1 ELSE 0 END), "
                        + "SUM(CASE WHEN b.status='IN_PROGRESS' THEN 1 ELSE 0 END), "
                        + "SUM(CASE WHEN b.status='READY_FOR_RETEST' THEN 1 ELSE 0 END) "
                        + "FROM bugs b LEFT JOIN users u ON u.id = b.assigned_developer_user_id "
                        + "WHERE b.project_id IN (" + inClause(projectIds) + ") "
        );
        Map<String, Object> params = new LinkedHashMap<>();
        if (developerId != null) {
            sql.append(" AND b.assigned_developer_user_id = :developerId ");
            params.put("developerId", developerId);
        }
        sql.append(" GROUP BY b.assigned_developer_user_id, u.full_name ORDER BY COUNT(*) DESC");
        List<Object[]> all = nativeList(sql.toString(), projectIds, params);
        List<ChartSliceResponse> chart = all.stream().map(r -> slice(String.valueOf(r[0]), toLong(r[1]))).toList();
        List<Map<String, Object>> rows = all.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("developer", String.valueOf(r[0]));
            m.put("total", toLong(r[1]));
            m.put("open", toLong(r[2]));
            m.put("inProgress", toLong(r[3]));
            m.put("readyForRetest", toLong(r[4]));
            return m;
        }).toList();
        return paged(catalog, chart, List.of("developer", "total", "open", "inProgress", "readyForRetest"), rows, page, size);
    }

    private ReportDataResponse testerWorkload(
            ReportCatalog catalog, List<Long> projectIds, Long testerId, int page, int size
    ) {
        if (projectIds.isEmpty()) {
            return empty(catalog, List.of("tester", "casesCreated", "bugsReported", "bugsAssigned"), page, size);
        }
        String sql = "SELECT u.id, u.full_name, "
                + "(SELECT COUNT(*) FROM test_cases tc WHERE tc.created_by_id = u.id AND tc.project_id IN (" + inClause(projectIds) + ")), "
                + "(SELECT COUNT(*) FROM bugs b WHERE b.reported_by_user_id = u.id AND b.project_id IN (" + inClause(projectIds) + ")), "
                + "(SELECT COUNT(*) FROM bugs b2 WHERE b2.assigned_tester_user_id = u.id AND b2.project_id IN (" + inClause(projectIds) + ")) "
                + "FROM users u WHERE u.active = 1 "
                + (testerId != null ? " AND u.id = " + testerId + " " : "")
                + "HAVING "
                + "(SELECT COUNT(*) FROM test_cases tc WHERE tc.created_by_id = u.id AND tc.project_id IN (" + inClause(projectIds) + ")) > 0 "
                + "OR (SELECT COUNT(*) FROM bugs b WHERE b.reported_by_user_id = u.id AND b.project_id IN (" + inClause(projectIds) + ")) > 0 "
                + "OR (SELECT COUNT(*) FROM bugs b2 WHERE b2.assigned_tester_user_id = u.id AND b2.project_id IN (" + inClause(projectIds) + ")) > 0 "
                + "ORDER BY 3 DESC";
        Query query = entityManager.createNativeQuery(sql);
        @SuppressWarnings("unchecked")
        List<Object[]> all = query.getResultList();
        List<ChartSliceResponse> chart = all.stream().map(r -> slice(String.valueOf(r[1]), toLong(r[2]) + toLong(r[3]))).toList();
        List<Map<String, Object>> rows = all.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("tester", String.valueOf(r[1]));
            m.put("casesCreated", toLong(r[2]));
            m.put("bugsReported", toLong(r[3]));
            m.put("bugsAssigned", toLong(r[4]));
            return m;
        }).toList();
        return paged(catalog, chart, List.of("tester", "casesCreated", "bugsReported", "bugsAssigned"), rows, page, size);
    }

    private ReportDataResponse developerAssignmentLoad(
            ReportCatalog catalog, List<Long> projectIds, Long developerId, int page, int size
    ) {
        return bugByDeveloper(catalog, projectIds, developerId, page, size);
    }

    private ReportDataResponse testerBugActivity(
            ReportCatalog catalog, List<Long> projectIds, Long testerId, Instant from, Instant to, int page, int size
    ) {
        return bugByReporter(catalog, projectIds, from, to, page, size);
    }

    private ReportDataResponse activeContributors(ReportCatalog catalog, List<Long> projectIds, int page, int size) {
        if (projectIds.isEmpty()) {
            return empty(catalog, List.of("user", "role", "cases", "bugsReported", "bugsAssignedDev"), page, size);
        }
        String sql = "SELECT u.full_name, u.role, "
                + "(SELECT COUNT(*) FROM test_cases tc WHERE tc.created_by_id = u.id AND tc.project_id IN (" + inClause(projectIds) + ")), "
                + "(SELECT COUNT(*) FROM bugs b WHERE b.reported_by_user_id = u.id AND b.project_id IN (" + inClause(projectIds) + ")), "
                + "(SELECT COUNT(*) FROM bugs b2 WHERE b2.assigned_developer_user_id = u.id AND b2.project_id IN (" + inClause(projectIds) + ")) "
                + "FROM users u WHERE u.active = 1 "
                + "HAVING "
                + "(SELECT COUNT(*) FROM test_cases tc WHERE tc.created_by_id = u.id AND tc.project_id IN (" + inClause(projectIds) + ")) > 0 "
                + "OR (SELECT COUNT(*) FROM bugs b WHERE b.reported_by_user_id = u.id AND b.project_id IN (" + inClause(projectIds) + ")) > 0 "
                + "OR (SELECT COUNT(*) FROM bugs b2 WHERE b2.assigned_developer_user_id = u.id AND b2.project_id IN (" + inClause(projectIds) + ")) > 0 "
                + "ORDER BY 3 + 4 + 5 DESC";
        Query query = entityManager.createNativeQuery(sql);
        @SuppressWarnings("unchecked")
        List<Object[]> all = query.getResultList();
        List<ChartSliceResponse> chart = List.of(slice("Active contributors", all.size()));
        List<Map<String, Object>> rows = all.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("user", String.valueOf(r[0]));
            m.put("role", String.valueOf(r[1]));
            m.put("cases", toLong(r[2]));
            m.put("bugsReported", toLong(r[3]));
            m.put("bugsAssignedDev", toLong(r[4]));
            return m;
        }).toList();
        return paged(catalog, chart, List.of("user", "role", "cases", "bugsReported", "bugsAssignedDev"), rows, page, size);
    }

    private ReportDataResponse bugsReadyForRetest(
            ReportCatalog catalog, List<Long> projectIds, String search, String sort, String direction, int page, int size
    ) {
        if (projectIds.isEmpty()) {
            return empty(catalog, List.of("bugId", "publicId", "title", "project", "severity", "developer", "tester"), page, size);
        }
        StringBuilder sql = new StringBuilder(
                "SELECT b.id, b.public_id, b.title, p.name, b.severity, "
                        + "COALESCE(d.full_name,'(Unassigned)'), COALESCE(t.full_name,'(Unassigned)') "
                        + "FROM bugs b JOIN projects p ON p.id = b.project_id "
                        + "LEFT JOIN users d ON d.id = b.assigned_developer_user_id "
                        + "LEFT JOIN users t ON t.id = b.assigned_tester_user_id "
                        + "WHERE b.project_id IN (" + inClause(projectIds) + ") AND b.status = 'READY_FOR_RETEST' "
        );
        Map<String, Object> params = new LinkedHashMap<>();
        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(b.title) LIKE :search OR LOWER(b.public_id) LIKE :search) ");
            params.put("search", "%" + search.trim().toLowerCase(Locale.ROOT) + "%");
        }
        sql.append(" ORDER BY b.updated_at DESC");
        List<Object[]> all = nativeList(sql.toString(), projectIds, params);
        List<Map<String, Object>> rows = all.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("bugId", toLong(r[0]));
            m.put("publicId", String.valueOf(r[1]));
            m.put("title", String.valueOf(r[2]));
            m.put("project", String.valueOf(r[3]));
            m.put("severity", String.valueOf(r[4]));
            m.put("developer", String.valueOf(r[5]));
            m.put("tester", String.valueOf(r[6]));
            return m;
        }).toList();
        return paged(catalog, List.of(slice("Ready for Retest", rows.size())),
                List.of("bugId", "publicId", "title", "project", "severity", "developer", "tester"), rows, page, size);
    }

    private ReportDataResponse projectOverview(ReportCatalog catalog, List<Long> projectIds, int page, int size) {
        if (projectIds.isEmpty()) {
            return empty(catalog, List.of("project", "testCases", "executed", "passed", "failed", "openBugs", "criticalBugs"), page, size);
        }
        String sql = "SELECT p.name, "
                + "COUNT(DISTINCT tc.id), "
                + "SUM(CASE WHEN tc.execution_status <> 'NOT_RUN' THEN 1 ELSE 0 END), "
                + "SUM(CASE WHEN tc.execution_status = 'PASS' THEN 1 ELSE 0 END), "
                + "SUM(CASE WHEN tc.execution_status = 'FAIL' THEN 1 ELSE 0 END), "
                + "(SELECT COUNT(*) FROM bugs b WHERE b.project_id = p.id AND b.status IN ('OPEN','IN_PROGRESS','READY_FOR_RETEST')), "
                + "(SELECT COUNT(*) FROM bugs b2 WHERE b2.project_id = p.id AND b2.severity='CRITICAL' AND b2.status IN ('OPEN','IN_PROGRESS','READY_FOR_RETEST')) "
                + "FROM projects p LEFT JOIN test_cases tc ON tc.project_id = p.id "
                + "WHERE p.id IN (" + inClause(projectIds) + ") GROUP BY p.id, p.name ORDER BY p.name";
        List<Object[]> all = nativeList(sql, projectIds, Map.of());
        List<ChartSliceResponse> chart = all.stream().map(r -> slice(String.valueOf(r[0]), toLong(r[1]))).toList();
        List<Map<String, Object>> rows = all.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("project", String.valueOf(r[0]));
            m.put("testCases", toLong(r[1]));
            m.put("executed", toLong(r[2]));
            m.put("passed", toLong(r[3]));
            m.put("failed", toLong(r[4]));
            m.put("openBugs", toLong(r[5]));
            m.put("criticalBugs", toLong(r[6]));
            return m;
        }).toList();
        return paged(catalog, chart, List.of("project", "testCases", "executed", "passed", "failed", "openBugs", "criticalBugs"), rows, page, size);
    }

    private ReportDataResponse projectBugDensity(ReportCatalog catalog, List<Long> projectIds, int page, int size) {
        ReportDataResponse overview = projectOverview(catalog, projectIds, 0, 5000);
        List<Map<String, Object>> rows = overview.getRows().stream().map(r -> {
            long cases = toLong(r.get("testCases"));
            long bugs = toLong(r.get("openBugs"));
            double density = cases == 0 ? 0.0 : Math.round((bugs * 1000.0 / cases)) / 1000.0;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("project", r.get("project"));
            m.put("testCases", cases);
            m.put("openBugs", bugs);
            m.put("bugsPerCase", density);
            return m;
        }).toList();
        List<ChartSliceResponse> chart = rows.stream()
                .map(r -> slice(String.valueOf(r.get("project")), Math.round(toDouble(r.get("bugsPerCase")) * 100)))
                .toList();
        return paged(catalog, chart, List.of("project", "testCases", "openBugs", "bugsPerCase"), rows, page, size);
    }

    private ReportDataResponse projectTestCoverage(ReportCatalog catalog, List<Long> projectIds, int page, int size) {
        ReportDataResponse overview = projectOverview(catalog, projectIds, 0, 5000);
        List<Map<String, Object>> rows = overview.getRows().stream().map(r -> {
            long cases = toLong(r.get("testCases"));
            long executed = toLong(r.get("executed"));
            int pct = cases == 0 ? 0 : (int) Math.round(executed * 100.0 / cases);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("project", r.get("project"));
            m.put("testCases", cases);
            m.put("executed", executed);
            m.put("coveragePercent", pct);
            return m;
        }).toList();
        List<ChartSliceResponse> chart = rows.stream()
                .map(r -> slice(String.valueOf(r.get("project")), toLong(r.get("coveragePercent"))))
                .toList();
        return paged(catalog, chart, List.of("project", "testCases", "executed", "coveragePercent"), rows, page, size);
    }

    private ReportDataResponse recentTestActivity(
            ReportCatalog catalog, List<Long> projectIds, String search, int page, int size
    ) {
        if (projectIds.isEmpty()) {
            return empty(catalog, List.of("type", "id", "title", "project", "status", "updatedAt"), page, size);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        String like = search == null || search.isBlank() ? null : "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
        String caseSql = "SELECT 'TEST_CASE', tc.id, tc.title, p.name, tc.execution_status, tc.updated_at "
                + "FROM test_cases tc JOIN projects p ON p.id = tc.project_id "
                + "WHERE tc.project_id IN (" + inClause(projectIds) + ") "
                + (like != null ? " AND LOWER(tc.title) LIKE :search " : "")
                + "ORDER BY tc.updated_at DESC LIMIT 100";
        Map<String, Object> params = new LinkedHashMap<>();
        if (like != null) {
            params.put("search", like);
        }
        for (Object[] r : nativeList(caseSql, projectIds, params)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("type", String.valueOf(r[0]));
            m.put("id", toLong(r[1]));
            m.put("title", String.valueOf(r[2]));
            m.put("project", String.valueOf(r[3]));
            m.put("status", String.valueOf(r[4]));
            m.put("updatedAt", r[5] == null ? null : String.valueOf(r[5]));
            rows.add(m);
        }
        String bugSql = "SELECT 'BUG', b.id, CONCAT(b.public_id, ' — ', b.title), p.name, b.status, b.updated_at "
                + "FROM bugs b JOIN projects p ON p.id = b.project_id "
                + "WHERE b.project_id IN (" + inClause(projectIds) + ") "
                + (like != null ? " AND (LOWER(b.title) LIKE :search OR LOWER(b.public_id) LIKE :search) " : "")
                + "ORDER BY b.updated_at DESC LIMIT 100";
        for (Object[] r : nativeList(bugSql, projectIds, params)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("type", String.valueOf(r[0]));
            m.put("id", toLong(r[1]));
            m.put("title", String.valueOf(r[2]));
            m.put("project", String.valueOf(r[3]));
            m.put("status", String.valueOf(r[4]));
            m.put("updatedAt", r[5] == null ? null : String.valueOf(r[5]));
            rows.add(m);
        }
        rows.sort((a, b) -> String.valueOf(b.get("updatedAt")).compareTo(String.valueOf(a.get("updatedAt"))));
        return paged(catalog, List.of(slice("Recent items", rows.size())),
                List.of("type", "id", "title", "project", "status", "updatedAt"), rows, page, size);
    }

    private ReportDataResponse projectHealth(ReportCatalog catalog, List<Long> projectIds, int page, int size) {
        ReportDataResponse overview = projectOverview(catalog, projectIds, 0, 5000);
        List<Map<String, Object>> rows = overview.getRows().stream().map(r -> {
            long executed = toLong(r.get("executed"));
            long passed = toLong(r.get("passed"));
            long critical = toLong(r.get("criticalBugs"));
            int passRate = executed == 0 ? 0 : (int) Math.round(passed * 100.0 / executed);
            int score = Math.max(0, Math.min(100, passRate - (int) (critical * 10)));
            String grade = score >= 80 ? "Healthy" : score >= 50 ? "Watch" : "At Risk";
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("project", r.get("project"));
            m.put("passRatePercent", passRate);
            m.put("criticalBugs", critical);
            m.put("healthScore", score);
            m.put("grade", grade);
            return m;
        }).toList();
        List<ChartSliceResponse> chart = rows.stream()
                .map(r -> slice(String.valueOf(r.get("project")), toLong(r.get("healthScore"))))
                .toList();
        return paged(catalog, chart, List.of("project", "passRatePercent", "criticalBugs", "healthScore", "grade"), rows, page, size);
    }

    private ReportDataResponse executiveKpi(ReportCatalog catalog, List<Long> projectIds, int page, int size) {
        User user = projectAccessService.requireCurrentUser();
        AnalyticsKpiResponse real = kpisInternal(user.getId(), projectIds);
        List<ChartSliceResponse> chart = List.of(
                slice("Projects", real.getTotalProjects()),
                slice("Test Cases", real.getTotalTestCases()),
                slice("Passed", real.getPassed()),
                slice("Failed", real.getFailed()),
                slice("Open Bugs", real.getOpenBugs()),
                slice("Critical", real.getCriticalBugs())
        );
        List<Map<String, Object>> rows = List.of(
                row("metric", "Total Projects", "value", real.getTotalProjects()),
                row("metric", "Total Test Cases", "value", real.getTotalTestCases()),
                row("metric", "Executed", "value", real.getTestCasesExecuted()),
                row("metric", "Passed", "value", real.getPassed()),
                row("metric", "Failed", "value", real.getFailed()),
                row("metric", "Blocked", "value", real.getBlocked()),
                row("metric", "Open Bugs", "value", real.getOpenBugs()),
                row("metric", "Critical Bugs", "value", real.getCriticalBugs()),
                row("metric", "Resolved Bugs", "value", real.getResolvedBugs()),
                row("metric", "Active Testers", "value", real.getActiveTesters())
        );
        return ok(catalog, chart, List.of("metric", "value"), rows, rows.size(), page, size);
    }

    private ReportDataResponse crossProjectDefects(ReportCatalog catalog, List<Long> projectIds, int page, int size) {
        ReportDataResponse overview = projectOverview(catalog, projectIds, 0, 5000);
        List<Map<String, Object>> rows = overview.getRows().stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("project", r.get("project"));
            m.put("openBugs", r.get("openBugs"));
            m.put("criticalBugs", r.get("criticalBugs"));
            return m;
        }).toList();
        List<ChartSliceResponse> chart = rows.stream()
                .map(r -> slice(String.valueOf(r.get("project")), toLong(r.get("openBugs"))))
                .toList();
        return paged(catalog, chart, List.of("project", "openBugs", "criticalBugs"), rows, page, size);
    }

    private ReportDataResponse qualityGate(ReportCatalog catalog, List<Long> projectIds, int page, int size) {
        ReportDataResponse health = projectHealth(catalog, projectIds, 0, 5000);
        List<Map<String, Object>> rows = health.getRows().stream().map(r -> {
            int passRate = (int) toLong(r.get("passRatePercent"));
            long critical = toLong(r.get("criticalBugs"));
            boolean pass = passRate >= 70 && critical == 0;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("project", r.get("project"));
            m.put("passRatePercent", passRate);
            m.put("criticalBugs", critical);
            m.put("gate", pass ? "PASS" : "FAIL");
            return m;
        }).toList();
        long passing = rows.stream().filter(r -> "PASS".equals(r.get("gate"))).count();
        List<ChartSliceResponse> chart = List.of(
                slice("Gate PASS", passing),
                slice("Gate FAIL", rows.size() - passing)
        );
        return paged(catalog, chart, List.of("project", "passRatePercent", "criticalBugs", "gate"), rows, page, size);
    }

    private ReportDataResponse resourceUtilization(ReportCatalog catalog, List<Long> projectIds, int page, int size) {
        return activeContributors(catalog, projectIds, page, size);
    }

    private ReportDataResponse exportAudit(ReportCatalog catalog, Long userId, int page, int size) {
        List<ReportExportHistory> history = reportExportHistoryRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<Map<String, Object>> rows = history.stream().map(h -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", h.getId());
            m.put("reportKey", h.getReportKey());
            m.put("format", h.getExportFormat());
            m.put("rowCount", h.getRowCount());
            m.put("fileName", h.getFileName());
            m.put("createdAt", h.getCreatedAt() == null ? null : h.getCreatedAt().toString());
            return m;
        }).toList();
        Map<String, Long> byFormat = rows.stream().collect(Collectors.groupingBy(
                r -> String.valueOf(r.get("format")), Collectors.counting()
        ));
        List<ChartSliceResponse> chart = byFormat.entrySet().stream()
                .map(e -> slice(e.getKey(), e.getValue()))
                .toList();
        return paged(catalog, chart, List.of("id", "reportKey", "format", "rowCount", "fileName", "createdAt"), rows, page, size);
    }

    // --- helpers ---

    private AnalyticsKpiResponse kpisInternal(Long userId, List<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return new AnalyticsKpiResponse(0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }
        long totalProjects = projectIds.size();
        long totalTestCases = countLong(
                "SELECT COUNT(*) FROM test_cases tc WHERE tc.project_id IN (" + inClause(projectIds) + ")",
                projectIds
        );
        long passed = countCasesByExecution(projectIds, "PASS");
        long failed = countCasesByExecution(projectIds, "FAIL");
        long skipped = countCasesByExecution(projectIds, "SKIPPED");
        long notRun = countCasesByExecution(projectIds, "NOT_RUN");
        long blocked = countLong(
                "SELECT COUNT(*) FROM test_run_results trr "
                        + "JOIN test_runs tr ON tr.id = trr.test_run_id "
                        + "WHERE tr.project_id IN (" + inClause(projectIds) + ") AND trr.status = 'BLOCKED'",
                projectIds
        );
        if (blocked == 0) {
            blocked = skipped;
        }
        long openBugs = countBugsByStatuses(projectIds, List.of("OPEN", "IN_PROGRESS", "READY_FOR_RETEST"));
        long criticalBugs = countLong(
                "SELECT COUNT(*) FROM bugs b WHERE b.project_id IN (" + inClause(projectIds) + ") "
                        + "AND b.severity = 'CRITICAL' AND b.status IN ('OPEN','IN_PROGRESS','READY_FOR_RETEST')",
                projectIds
        );
        long resolvedBugs = countBugsByStatuses(projectIds, List.of("RESOLVED", "CLOSED", "READY_FOR_RETEST"));
        long activeTesters = countLong(
                "SELECT COUNT(DISTINCT uid) FROM ("
                        + " SELECT tc.created_by_id AS uid FROM test_cases tc WHERE tc.project_id IN (" + inClause(projectIds) + ")"
                        + " UNION "
                        + " SELECT b.reported_by_user_id AS uid FROM bugs b WHERE b.project_id IN (" + inClause(projectIds) + ")"
                        + " UNION "
                        + " SELECT b.assigned_tester_user_id AS uid FROM bugs b WHERE b.project_id IN (" + inClause(projectIds) + ")"
                        + "   AND b.assigned_tester_user_id IS NOT NULL"
                        + ") t",
                projectIds
        );
        return new AnalyticsKpiResponse(
                totalProjects, totalTestCases, Math.max(totalTestCases - notRun, 0),
                passed, failed, blocked, openBugs, criticalBugs, resolvedBugs, activeTesters
        );
    }

    private List<Long> resolveProjectIds(Long userId, Long projectId) {
        List<Long> accessible = new ArrayList<>(projectMemberRepository.findAccessibleProjectIds(userId));
        // Also include owned projects in case membership row is missing on older data
        projectRepository.findByCreatedByIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId)
                .forEach(p -> {
                    if (!accessible.contains(p.getId())) {
                        accessible.add(p.getId());
                    }
                });
        if (projectId != null) {
            projectAccessService.requireProjectAccess(projectId);
            if (!accessible.contains(projectId)) {
                throw new BusinessException("You do not have access to this project.");
            }
            return List.of(projectId);
        }
        return accessible;
    }

    private long countCasesByExecution(List<Long> projectIds, String status) {
        return countCasesByExecution(projectIds, status, null, null);
    }

    private long countCasesByExecution(List<Long> projectIds, String status, Instant from, Instant to) {
        if (projectIds.isEmpty()) {
            return 0;
        }
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM test_cases tc WHERE tc.project_id IN (" + inClause(projectIds)
                        + ") AND tc.execution_status = '" + status + "' "
        );
        Map<String, Object> params = new LinkedHashMap<>();
        appendTime(sql, params, "tc.updated_at", from, to);
        return countLong(sql.toString(), projectIds, params);
    }

    private long countBugsByStatuses(List<Long> projectIds, List<String> statuses) {
        return countBugsByStatuses(projectIds, statuses, null, null);
    }

    private long countBugsByStatuses(List<Long> projectIds, List<String> statuses, Instant from, Instant to) {
        if (projectIds.isEmpty() || statuses.isEmpty()) {
            return 0;
        }
        String in = statuses.stream().map(s -> "'" + s + "'").collect(Collectors.joining(","));
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM bugs b WHERE b.project_id IN (" + inClause(projectIds)
                        + ") AND b.status IN (" + in + ") "
        );
        Map<String, Object> params = new LinkedHashMap<>();
        appendTime(sql, params, "b.created_at", from, to);
        return countLong(sql.toString(), projectIds, params);
    }

    private long countBugs(List<Long> projectIds, String extraWhere, Instant from, Instant to) {
        if (projectIds.isEmpty()) {
            return 0;
        }
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM bugs b WHERE b.project_id IN (" + inClause(projectIds) + ") AND " + extraWhere + " "
        );
        Map<String, Object> params = new LinkedHashMap<>();
        appendTime(sql, params, "b.created_at", from, to);
        return countLong(sql.toString(), projectIds, params);
    }

    /**
     * Inclusive local calendar From date → Instant at start of that day in the JVM zone.
     */
    private Instant toInstantStart(LocalDate from) {
        if (from == null) {
            return null;
        }
        return from.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant();
    }

    /**
     * Inclusive local calendar To date → exclusive Instant at start of the next day (covers the full To day).
     */
    private Instant toInstantEndExclusive(LocalDate to) {
        if (to == null) {
            return null;
        }
        return to.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant();
    }

    private void appendTime(StringBuilder sql, Map<String, Object> params, String column, Instant from, Instant to) {
        if (from != null) {
            sql.append(" AND ").append(column).append(" >= :fromTs ");
            params.put("fromTs", java.sql.Timestamp.from(from));
        }
        if (to != null) {
            sql.append(" AND ").append(column).append(" < :toTs ");
            params.put("toTs", java.sql.Timestamp.from(to));
        }
    }

    /** Safe IN-list from Long IDs only (never user-supplied strings). */
    private String inClause(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private long countLong(String sql, List<Long> projectIds) {
        return countLong(sql, projectIds, Map.of());
    }

    private long countLong(String sql, List<Long> projectIds, Map<String, Object> named) {
        Query query = entityManager.createNativeQuery(sql);
        named.forEach(query::setParameter);
        Object result = query.getSingleResult();
        return toLong(result);
    }

    private List<Object[]> nativeList(String sql, List<Long> projectIds, Map<String, Object> named) {
        Query query = entityManager.createNativeQuery(sql);
        named.forEach(query::setParameter);
        @SuppressWarnings("unchecked")
        List<Object[]> list = query.getResultList();
        return list;
    }

    private List<Map<String, Object>> mapBugRows(List<Object[]> all) {
        return all.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("bugId", toLong(r[0]));
            m.put("publicId", String.valueOf(r[1]));
            m.put("title", String.valueOf(r[2]));
            m.put("project", String.valueOf(r[3]));
            m.put("severity", String.valueOf(r[4]));
            m.put("priority", String.valueOf(r[5]));
            m.put("status", String.valueOf(r[6]));
            m.put("ageDays", toLong(r[7]));
            return m;
        }).toList();
    }

    private ReportDataResponse ok(
            ReportCatalog catalog,
            List<ChartSliceResponse> chart,
            List<String> columns,
            List<Map<String, Object>> rows,
            long total,
            int page,
            int size
    ) {
        return new ReportDataResponse(
                catalog.getKey(), catalog.getName(), catalog.getDescription(), catalog.isAggregated(),
                chart, columns, rows, total, page, size
        );
    }

    private ReportDataResponse paged(
            ReportCatalog catalog,
            List<ChartSliceResponse> chart,
            List<String> columns,
            List<Map<String, Object>> rows,
            int page,
            int size
    ) {
        int from = Math.min(page * size, rows.size());
        int to = Math.min(from + size, rows.size());
        return ok(catalog, chart, columns, rows.subList(from, to), rows.size(), page, size);
    }

    private ReportDataResponse empty(ReportCatalog catalog, List<String> columns, int page, int size) {
        return ok(catalog, List.of(), columns, List.of(), 0, page, size);
    }

    private ChartSliceResponse slice(String label, long value) {
        return new ChartSliceResponse(label, value);
    }

    private Map<String, Object> row(String k1, Object v1, String k2, Object v2) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put(k1, v1);
        m.put(k2, v2);
        return m;
    }

    private long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }

    private double toDouble(Object value) {
        if (value == null) {
            return 0d;
        }
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return 0d;
        }
    }
}
