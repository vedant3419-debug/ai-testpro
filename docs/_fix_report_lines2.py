from pathlib import Path

# Entity
p = Path(r"C:\Users\dines\Projects\ai-testpro\backend\src\main\java\com\aitestpro\backend\domain\DailyReport.java")
t = p.read_text(encoding="utf-8")
if "excludedTestCaseIds" not in t:
    t = t.replace(
        '    @Column(name = "tester_comments", columnDefinition = "TEXT")\n    private String testerComments;',
        '    @Column(name = "tester_comments", columnDefinition = "TEXT")\n'
        '    private String testerComments;\n\n'
        '    /** Comma-separated test case IDs removed from this report (sync must not restore them). */\n'
        '    @Column(name = "excluded_test_case_ids", length = 2000)\n'
        '    private String excludedTestCaseIds;'
    )
    t = t.replace(
        "    public void setTesterComments(String testerComments) {\n"
        "        this.testerComments = testerComments;\n"
        "    }",
        "    public void setTesterComments(String testerComments) {\n"
        "        this.testerComments = testerComments;\n"
        "    }\n\n"
        "    public String getExcludedTestCaseIds() {\n"
        "        return excludedTestCaseIds;\n"
        "    }\n\n"
        "    public void setExcludedTestCaseIds(String excludedTestCaseIds) {\n"
        "        this.excludedTestCaseIds = excludedTestCaseIds;\n"
        "    }"
    )
    p.write_text(t, encoding="utf-8")
    print("entity updated")
else:
    print("entity ok")

svc = Path(r"C:\Users\dines\Projects\ai-testpro\backend\src\main\java\com\aitestpro\backend\service\DailyReportService.java")
st = svc.read_text(encoding="utf-8")

# Rewrite sync branch to respect exclusions and add new non-excluded TCs
old_sync = '''        Map<Long, DailyReportTestCase> byTc = new LinkedHashMap<>();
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
    }'''

new_sync = '''        Set<Long> excluded = parseExcludedIds(report.getExcludedTestCaseIds());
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
    }'''

if old_sync not in st:
    raise SystemExit("sync block missing")
st = st.replace(old_sync, new_sync, 1)

# On full reset, clear exclusions
st = st.replace(
    '''        if (resetAll || existing.isEmpty()) {
            dailyReportTestCaseRepository.deleteAll(existing);
            for (ProjectExecutionRow row : snapshot.rows()) {
                DailyReportTestCase line = new DailyReportTestCase(report, row.status(), row.title());
                applyProjectExecutionRow(line, row);
                dailyReportTestCaseRepository.save(line);
            }
            recalculateSummary(report);
            dailyReportRepository.save(report);''',
    '''        if (resetAll || existing.isEmpty()) {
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
            dailyReportRepository.save(report);'''
)

# removeLine: record exclusion
old_remove = '''    public ReportResponse removeLine(long reportId, long lineId) {
        User user = projectAccessService.requireCurrentUser();
        DailyReport report = loadForWrite(reportId, user);
        DailyReportTestCase line = dailyReportTestCaseRepository.findById(lineId)
                .orElseThrow(() -> new ResourceNotFoundException("Report line not found: " + lineId));
        if (!line.getReport().getId().equals(reportId)) {
            throw new ResourceNotFoundException("Report line not found: " + lineId);
        }
        dailyReportTestCaseRepository.delete(line);
        recalculateSummary(report);
        dailyReportRepository.save(report);
        audit(report, user, "REMOVE_LINE", "Removed line " + lineId);
        return mapToResponse(report);
    }'''

new_remove = '''    public ReportResponse removeLine(long reportId, long lineId) {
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
    }'''

if old_remove not in st:
    raise SystemExit("removeLine missing")
st = st.replace(old_remove, new_remove, 1)

# When manually adding passed/failed/skipped, clear that TC from exclusions
# Patch addPassed after finding testCase
if "removeExcludedId(report.getExcludedTestCaseIds()" not in st:
    st = st.replace(
        "applyTestCaseSnapshot(line, testCase, user, report.getReportDate(), \"PASSED\", null);",
        "report.setExcludedTestCaseIds(removeExcludedId(report.getExcludedTestCaseIds(), testCase.getId()));\n"
        "        applyTestCaseSnapshot(line, testCase, user, report.getReportDate(), \"PASSED\", null);"
    )
    st = st.replace(
        "applyTestCaseSnapshot(line, testCase, user, report.getReportDate(), status, request.getReason());",
        "report.setExcludedTestCaseIds(removeExcludedId(report.getExcludedTestCaseIds(), testCase.getId()));\n"
        "        applyTestCaseSnapshot(line, testCase, user, report.getReportDate(), status, request.getReason());"
    )
    # failed path uses applyBugSnapshot
    st = st.replace(
        "applyBugSnapshot(line, bug, testCase, user, report.getReportDate());",
        "report.setExcludedTestCaseIds(removeExcludedId(report.getExcludedTestCaseIds(), testCase.getId()));\n"
        "        applyBugSnapshot(line, bug, testCase, user, report.getReportDate());"
    )

svc.write_text(st, encoding="utf-8")
print("service exclusions wired")

# Controller batch remove
ctrl = Path(r"C:\Users\dines\Projects\ai-testpro\backend\src\main\java\com\aitestpro\backend\controller\DailyReportController.java")
ct = ctrl.read_text(encoding="utf-8")
if "removeLines" not in ct:
    ct = ct.replace(
        '''    @DeleteMapping("/{id}/lines/{lineId}")
    public ReportResponse removeLine(@PathVariable long id, @PathVariable long lineId) {
        return dailyReportService.removeLine(id, lineId);
    }''',
        '''    @DeleteMapping("/{id}/lines/{lineId}")
    public ReportResponse removeLine(@PathVariable long id, @PathVariable long lineId) {
        return dailyReportService.removeLine(id, lineId);
    }

    @PostMapping("/{id}/lines/remove")
    public ReportResponse removeLines(@PathVariable long id, @RequestBody List<Long> lineIds) {
        return dailyReportService.removeLines(id, lineIds);
    }'''
    )
    if "import java.util.List;" not in ct:
        ct = ct.replace("import java.time.LocalDate;", "import java.time.LocalDate;\nimport java.util.List;")
    ctrl.write_text(ct, encoding="utf-8")
    print("controller batch remove")
else:
    print("controller already has removeLines")

print("done backend2")
