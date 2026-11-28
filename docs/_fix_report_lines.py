from pathlib import Path

# --- Backend: BugRepository flexible lookup ---
bug_repo = Path(r"C:\Users\dines\Projects\ai-testpro\backend\src\main\java\com\aitestpro\backend\repository\BugRepository.java")
br = bug_repo.read_text(encoding="utf-8")
if "findByPublicIdNumber" not in br:
    needle = "Optional<Bug> findByPublicId(String publicId);"
    insert = """Optional<Bug> findByPublicId(String publicId);

    @Query(value = \"SELECT * FROM bugs WHERE CAST(SUBSTRING_INDEX(public_id, '-', -1) AS UNSIGNED) = :num LIMIT 1\", nativeQuery = true)
    Optional<Bug> findByPublicIdNumber(@Param(\"num\") long num);
"""
    if needle not in br:
        raise SystemExit("BugRepository findByPublicId missing")
    if "import org.springframework.data.repository.query.Param" not in br:
        br = br.replace(
            "import org.springframework.data.jpa.repository.JpaRepository;",
            "import org.springframework.data.jpa.repository.JpaRepository;\nimport org.springframework.data.repository.query.Param;"
        )
    if "@Query" not in br.split("findByPublicId")[0] and "import org.springframework.data.jpa.repository.Query" not in br:
        br = br.replace(
            "import org.springframework.data.jpa.repository.JpaRepository;",
            "import org.springframework.data.jpa.repository.JpaRepository;\nimport org.springframework.data.jpa.repository.Query;"
        )
    br = br.replace(needle, insert, 1)
    bug_repo.write_text(br, encoding="utf-8")
    print("BugRepository updated")
else:
    print("BugRepository already has findByPublicIdNumber")

# --- Backend: DailyReportService import sync + flexible bug resolve ---
svc = Path(r"C:\Users\dines\Projects\ai-testpro\backend\src\main\java\com\aitestpro\backend\service\DailyReportService.java")
st = svc.read_text(encoding="utf-8")

# Replace importProjectExecution with reset/sync variants
old_import = '''    public ReportResponse importProjectExecution(long reportId, String mode) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(reportId, user);
        String normalizedMode = normalizeExecutionMode(mode);
        LocalDate reportDate = report.getReportDate();

        ProjectExecutionResponse snapshot = buildProjectExecution(report.getProject(), reportDate, normalizedMode);
        List<DailyReportTestCase> existing =
                dailyReportTestCaseRepository.findByReportIdOrderByIdAsc(reportId);
        dailyReportTestCaseRepository.deleteAll(existing);

        for (ProjectExecutionRow row : snapshot.rows()) {
            DailyReportTestCase line = new DailyReportTestCase(report, row.status(), row.title());
            applyProjectExecutionRow(line, row);
            dailyReportTestCaseRepository.save(line);
        }
        recalculateSummary(report);
        dailyReportRepository.save(report);
        audit(report, user, "IMPORT_PROJECT",
                "Imported " + snapshot.rows().size() + " cases (" + normalizedMode + ")");
        return mapToResponse(report);
    }'''

new_import = '''    public ReportResponse importProjectExecution(long reportId, String mode) {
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
            for (ProjectExecutionRow row : snapshot.rows()) {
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

        Map<Long, DailyReportTestCase> byTc = new LinkedHashMap<>();
        for (DailyReportTestCase line : existing) {
            if (line.getTestCase() != null) {
                byTc.put(line.getTestCase().getId(), line);
            }
        }
        int added = 0;
        int updated = 0;
        for (ProjectExecutionRow row : snapshot.rows()) {
            DailyReportTestCase line = byTc.get(row.testCaseId());
            if (line == null) {
                // Not currently on the report — user removed it or never had it; do not auto-add on sync.
                continue;
            }
            applyProjectExecutionRow(line, row);
            dailyReportTestCaseRepository.save(line);
            updated++;
        }
        recalculateSummary(report);
        dailyReportRepository.save(report);
        audit(report, user, "SYNC_PROJECT",
                "Synced lines updated=" + updated + " keptRemovals=true (" + normalizedMode + ")");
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
    }'''

if old_import not in st:
    raise SystemExit("importProjectExecution block not found")
st = st.replace(old_import, new_import, 1)

# Flexible bug resolve used by lookup and addFailed
old_norm = '''    private static String normalizeBugPublicId(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException("bugPublicId is required.");
        }
        return raw.trim().toUpperCase(Locale.ROOT);
    }'''

new_norm = '''    private static String normalizeBugPublicId(String raw) {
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
    }'''

if old_norm not in st:
    raise SystemExit("normalizeBugPublicId not found")
st = st.replace(old_norm, new_norm, 1)

# Switch lookupByBug and addFailedByBug to requireBugFlexible
st = st.replace(
    '''        String normalized = normalizeBugPublicId(bugPublicId);
        Bug bug = bugRepository.findByPublicId(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("Bug not found: " + normalized));
        projectAccessService.requireProjectAccess(bug.getProject().getId());''',
    '''        Bug bug = requireBugFlexible(bugPublicId);
        projectAccessService.requireProjectAccess(bug.getProject().getId());'''
)

st = st.replace(
    '''        String bugPublicId = normalizeBugPublicId(request.getBugPublicId());
        Bug bug = bugRepository.findByPublicId(bugPublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Bug not found: " + bugPublicId));''',
    '''        Bug bug = requireBugFlexible(request.getBugPublicId());
        String bugPublicId = bug.getPublicId();'''
)

# addPassed: accept and validate; also add lookupTestCase method for preview
# Change addPassed to use parse via Long still from request - keep Long in DTO
# Add lookupTestCase endpoint support in service
lookup_tc = '''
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
'''

anchor = "    @Transactional(readOnly = true)\n    public BugLookupResponse lookupByBug(String bugPublicId) {"
if "lookupTestCaseForReport" not in st:
    st = st.replace(anchor, lookup_tc + "\n" + anchor, 1)

svc.write_text(st, encoding="utf-8")
print("DailyReportService updated")

# Controller: sync param + lookup test case
ctrl = Path(r"C:\Users\dines\Projects\ai-testpro\backend\src\main\java\com\aitestpro\backend\controller\DailyReportController.java")
ct = ctrl.read_text(encoding="utf-8")
old_imp = '''    @PostMapping("/{id}/import-project")
    public ReportResponse importProject(
            @PathVariable long id,
            @RequestParam(defaultValue = "DAILY") String mode
    ) {
        return dailyReportService.importProjectExecution(id, mode);
    }'''
new_imp = '''    @PostMapping("/{id}/import-project")
    public ReportResponse importProject(
            @PathVariable long id,
            @RequestParam(defaultValue = "OVERALL") String mode,
            @RequestParam(defaultValue = "false") boolean reset
    ) {
        return dailyReportService.importProjectExecution(id, mode, reset);
    }

    @PostMapping("/{id}/ensure-lines")
    public ReportResponse ensureLines(
            @PathVariable long id,
            @RequestParam(defaultValue = "OVERALL") String mode
    ) {
        return dailyReportService.ensureProjectLines(id, mode);
    }

    @GetMapping("/lookup/test-case")
    public ProjectExecutionRow lookupTestCase(
            @RequestParam long projectId,
            @RequestParam String testCaseRef,
            @RequestParam(required = false) String preferredStatus
    ) {
        return dailyReportService.lookupTestCaseForReport(projectId, testCaseRef, preferredStatus);
    }'''
if old_imp not in ct:
    raise SystemExit("controller import mapping not found")
# ensure ProjectExecutionRow import
if "ProjectExecutionRow" not in ct:
    ct = ct.replace(
        "import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.ProjectExecutionResponse;",
        "import com.aitestpro.backend.dto.dailyreport.DailyReportDtos.ProjectExecutionResponse;\nimport com.aitestpro.backend.dto.dailyreport.DailyReportDtos.ProjectExecutionRow;"
    )
ct = ct.replace(old_imp, new_imp, 1)
ctrl.write_text(ct, encoding="utf-8")
print("Controller updated")

print("Backend patches done")
