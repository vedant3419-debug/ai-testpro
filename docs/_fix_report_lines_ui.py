from pathlib import Path

api = Path(r"C:\Users\dines\Projects\ai-testpro\desktop\src\main\java\com\aitestpro\desktop\api\BackendApiClient.java")
at = api.read_text(encoding="utf-8")

# Update importDailyReportProject to pass reset flag
old_imp = '''    public JsonNode importDailyReportProject(long reportId, String mode) throws ApiException {
        return sendJson("POST", "/api/daily-reports/" + reportId + "/import-project?mode=" + encode(mode), "{}", 200);
    }'''
new_imp = '''    public JsonNode importDailyReportProject(long reportId, String mode) throws ApiException {
        return importDailyReportProject(reportId, mode, false);
    }

    public JsonNode importDailyReportProject(long reportId, String mode, boolean reset) throws ApiException {
        return sendJson("POST", "/api/daily-reports/" + reportId
                + "/import-project?mode=" + encode(mode) + "&reset=" + reset, "{}", 200);
    }

    public JsonNode ensureDailyReportLines(long reportId, String mode) throws ApiException {
        return sendJson("POST", "/api/daily-reports/" + reportId + "/ensure-lines?mode=" + encode(mode), "{}", 200);
    }

    public JsonNode lookupDailyReportTestCase(long projectId, String testCaseRef, String preferredStatus) throws ApiException {
        String path = "/api/daily-reports/lookup/test-case?projectId=" + projectId
                + "&testCaseRef=" + encode(testCaseRef);
        if (preferredStatus != null && !preferredStatus.isBlank()) {
            path += "&preferredStatus=" + encode(preferredStatus);
        }
        return getJson(path);
    }

    public JsonNode removeDailyReportLines(long id, java.util.Collection<Long> lineIds) throws ApiException {
        ObjectMapper mapper = mapper();
        var arr = mapper.createArrayNode();
        for (Long lineId : lineIds) {
            arr.add(lineId);
        }
        return sendJson("POST", "/api/daily-reports/" + id + "/lines/remove", arr.toString(), 200);
    }'''

if old_imp not in at:
    # maybe already patched partially
    if "ensureDailyReportLines" not in at:
        raise SystemExit("importDailyReportProject method not found for patch")
else:
    at = at.replace(old_imp, new_imp, 1)
    api.write_text(at, encoding="utf-8")
    print("API client updated")

form = Path(r"C:\Users\dines\Projects\ai-testpro\desktop\src\main\java\com\aitestpro\desktop\ui\dailyreports\DailyReportFormPanel.java")
ft = form.read_text(encoding="utf-8")

# Multi-select on table
if "ListSelectionModel.MULTIPLE_INTERVAL_SELECTION" not in ft:
    ft = ft.replace(
        "linesTable.setRowHeight(26);",
        "linesTable.setRowHeight(26);\n"
        "        linesTable.setSelectionMode(javax.swing.ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);"
    )

# Pass/fail percent labels near summary - update refreshSummaryCards
old_cards = '''    private void refreshSummaryCards(JsonNode summary) {
        if (summary == null || summary.isMissingNode()) {
            totalCard.setValue("0");
            passedCard.setValue("0");
            failedCard.setValue("0");
            skippedCard.setValue("0");
            blockedCard.setValue("0");
            notExecutedCard.setValue("0");
            return;
        }
        totalCard.setValue(String.valueOf(summary.path("total").asInt(0)));
        passedCard.setValue(String.valueOf(summary.path("passed").asInt(0)));
        failedCard.setValue(String.valueOf(summary.path("failed").asInt(0)));
        skippedCard.setValue(String.valueOf(summary.path("skipped").asInt(0)));
        blockedCard.setValue(String.valueOf(summary.path("blocked").asInt(0)));
        notExecutedCard.setValue(String.valueOf(summary.path("notExecuted").asInt(0)));
    }'''

new_cards = '''    private void refreshSummaryCards(JsonNode summary) {
        if (summary == null || summary.isMissingNode()) {
            totalCard.setValue("0");
            passedCard.setValue("0");
            failedCard.setValue("0");
            skippedCard.setValue("0");
            blockedCard.setValue("0");
            notExecutedCard.setValue("0");
            if (ratesLabel != null) {
                ratesLabel.setText("Pass rate: 0% · Fail rate: 0%");
            }
            return;
        }
        totalCard.setValue(String.valueOf(summary.path("total").asInt(0)));
        passedCard.setValue(String.valueOf(summary.path("passed").asInt(0)));
        failedCard.setValue(String.valueOf(summary.path("failed").asInt(0)));
        skippedCard.setValue(String.valueOf(summary.path("skipped").asInt(0)));
        blockedCard.setValue(String.valueOf(summary.path("blocked").asInt(0)));
        notExecutedCard.setValue(String.valueOf(summary.path("notExecuted").asInt(0)));
        if (ratesLabel != null) {
            ratesLabel.setText("Pass rate: " + summary.path("passRate").asText("0")
                    + "% · Fail rate: " + summary.path("failRate").asText("0") + "%");
        }
    }'''

if "ratesLabel" not in ft:
    ft = ft.replace(
        "private final StatCard notExecutedCard = new StatCard(\"Not Executed\", \"0\", \"cases\", AppColors.TEXT_SECONDARY);",
        "private final StatCard notExecutedCard = new StatCard(\"Not Executed\", \"0\", \"cases\", AppColors.TEXT_SECONDARY);\n"
        "    private final JLabel ratesLabel = new JLabel(\"Pass rate: 0% · Fail rate: 0%\");"
    )
    # add ratesLabel under summary strip in build method - find buildSummaryStrip usage
    ft = ft.replace(
        '''    private JPanel buildSummaryStrip() {
        JPanel row = new JPanel(new GridLayout(1, 6, 10, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        row.add(totalCard);
        row.add(passedCard);
        row.add(failedCard);
        row.add(skippedCard);
        row.add(blockedCard);
        row.add(notExecutedCard);
        return row;
    }''',
        '''    private JPanel buildSummaryStrip() {
        JPanel wrap = new JPanel(new BorderLayout(0, 6));
        wrap.setOpaque(false);
        JPanel row = new JPanel(new GridLayout(1, 6, 10, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        row.add(totalCard);
        row.add(passedCard);
        row.add(failedCard);
        row.add(skippedCard);
        row.add(blockedCard);
        row.add(notExecutedCard);
        ratesLabel.setForeground(AppColors.TEXT_SECONDARY);
        wrap.add(row, BorderLayout.CENTER);
        wrap.add(ratesLabel, BorderLayout.SOUTH);
        return wrap;
    }'''
    )

if old_cards in ft:
    ft = ft.replace(old_cards, new_cards, 1)

# Fix parseLong / add parseTestCaseId
old_parse = '''    private static long parseLong(String text) {
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }'''
# find actual parseLong
import re
m = re.search(r"private static long parseLong\(String text\) \{.*?\n    \}", ft, re.S)
if not m:
    raise SystemExit("parseLong not found")
new_parse = '''    private static long parseLong(String text) {
        return parseTestCaseId(text);
    }

    /** Accepts 20, TC-20, TC-000020. Returns <=0 when invalid. */
    private static long parseTestCaseId(String text) {
        if (text == null || text.isBlank()) {
            return -1;
        }
        String digits = text.trim().toUpperCase(Locale.ROOT).replaceAll("[^0-9]", "");
        if (digits.isBlank()) {
            return -1;
        }
        try {
            return Long.parseLong(digits);
        } catch (NumberFormatException ex) {
            return -1;
        }
    }'''
ft = ft[:m.start()] + new_parse + ft[m.end():]

# Improve fetchBug
old_fetch = '''    private void fetchBug() {
        String id = bugIdField.getText().trim();
        if (id.isBlank()) {
            return;
        }
        bugPreview.setText("Looking up…");
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.lookupDailyReportBug(id);
            }

            @Override
            protected void done() {
                try {
                    JsonNode bug = get();
                    bugPreview.setText(bug.path("title").asText("") + " · " + bug.path("severity").asText(""));
                } catch (Exception ex) {
                    bugPreview.setText(ex.getMessage());
                }
            }
        }.execute();
    }'''

new_fetch = '''    private void fetchBug() {
        String id = bugIdField.getText().trim();
        if (id.isBlank()) {
            JOptionPane.showMessageDialog(this, "Enter a Bug ID (e.g. BUG-000002).", "Fetch bug",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        bugPreview.setText("Looking up…");
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.lookupDailyReportBug(id);
            }

            @Override
            protected void done() {
                try {
                    JsonNode bug = get();
                    String tc = bug.path("tcCode").asText("");
                    boolean linked = bug.path("hasLinkedTestCase").asBoolean(false);
                    String msg = bug.path("message").asText("");
                    bugPreview.setText("<html>" + bug.path("bugPublicId").asText(id)
                            + " · " + bug.path("title").asText("")
                            + " · " + bug.path("severity").asText("") + "/" + bug.path("priority").asText("")
                            + (linked ? (" · " + tc) : (" · no linked TC"))
                            + (msg.isBlank() ? "" : ("<br/>" + msg))
                            + "</html>");
                    if (!linked) {
                        JOptionPane.showMessageDialog(DailyReportFormPanel.this,
                                msg.isBlank() ? "Bug has no linked test case." : msg,
                                "Fetch bug", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    Throwable t = ex;
                    while (t.getCause() != null) {
                        t = t.getCause();
                    }
                    bugPreview.setText(t.getMessage());
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, t.getMessage(),
                            "Fetch bug failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void fetchPassedTc() {
        fetchTestCasePreview(passTcIdField.getText(), "PASSED", passPreview);
    }

    private void fetchSkippedTc() {
        fetchTestCasePreview(skipTcIdField.getText(),
                String.valueOf(skipStatusCombo.getSelectedItem()), skipPreview);
    }

    private void fetchTestCasePreview(String ref, String preferred, JLabel preview) {
        ProjectItem project = (ProjectItem) projectCombo.getSelectedItem();
        if (project == null || project.id <= 0) {
            JOptionPane.showMessageDialog(this, "Select a project first.", "Fetch", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (ref == null || ref.isBlank()) {
            JOptionPane.showMessageDialog(this, "Enter a Test Case ID (e.g. TC-000020 or 20).", "Fetch",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        preview.setText("Looking up…");
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.lookupDailyReportTestCase(project.id, ref.trim(), preferred);
            }

            @Override
            protected void done() {
                try {
                    JsonNode row = get();
                    preview.setText(row.path("tcCode").asText() + " · " + row.path("title").asText()
                            + " · " + row.path("status").asText());
                } catch (Exception ex) {
                    Throwable t = ex;
                    while (t.getCause() != null) {
                        t = t.getCause();
                    }
                    preview.setText(t.getMessage());
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, t.getMessage(),
                            "Fetch test case failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }'''

if old_fetch not in ft:
    raise SystemExit("fetchBug block missing")
ft = ft.replace(old_fetch, new_fetch, 1)

# Add preview labels and fetch buttons for passed/skipped if missing
if "passPreview" not in ft:
    ft = ft.replace(
        "private final JLabel bugPreview = new JLabel(\" \");",
        "private final JLabel bugPreview = new JLabel(\" \");\n"
        "    private final JLabel passPreview = new JLabel(\" \");\n"
        "    private final JLabel skipPreview = new JLabel(\" \");"
    )

# Patch passed/skipped UI rows to include Fetch
# Find the passed panel construction
if "fetchPassedTc" not in ft.split("addPass.addActionListener")[0]:
    ft = ft.replace(
        '''        passed.add(passTcIdField);
        JButton addPass = new JButton("Add to Report");
        addPass.addActionListener(e -> addPassed());
        passed.add(addPass);''',
        '''        passed.add(passTcIdField);
        JButton fetchPass = new JButton("Fetch");
        fetchPass.addActionListener(e -> fetchPassedTc());
        JButton addPass = new JButton("Add to Report");
        addPass.addActionListener(e -> addPassed());
        passed.add(fetchPass);
        passed.add(addPass);
        passed.add(passPreview);'''
    )
    ft = ft.replace(
        '''        skipped.add(skipReasonField);
        JButton addSkip = new JButton("Add to Report");
        addSkip.addActionListener(e -> addSkipped());
        skipped.add(addSkip);''',
        '''        skipped.add(skipReasonField);
        JButton fetchSkip = new JButton("Fetch");
        fetchSkip.addActionListener(e -> fetchSkippedTc());
        JButton addSkip = new JButton("Add to Report");
        addSkip.addActionListener(e -> addSkipped());
        skipped.add(fetchSkip);
        skipped.add(addSkip);
        skipped.add(skipPreview);'''
    )

# runAutoLoad: ensure vs sync
old_auto = '''    private void runAutoLoad() {
        if (isSubmitted()) {
            return;
        }
        ProjectItem project = (ProjectItem) projectCombo.getSelectedItem();
        if (project == null || project.id <= 0) {
            return;
        }
        String mode = selectedViewMode();
        LocalDate date = reportDateLocal();
        statusLabel.setText("Loading project data…");
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                if (reportId != null) {
                    return apiClient.importDailyReportProject(reportId, mode);
                }
                return apiClient.getDailyReportProjectExecution(project.id, date.format(ISO), mode);
            }

            @Override
            protected void done() {
                try {
                    JsonNode result = get();
                    if (reportId != null) {
                        applyReport(result);
                        if (onChanged != null) {
                            onChanged.run();
                        }
                    } else {
                        applyProjectExecutionPreview(result);
                    }
                    statusLabel.setText(reportId == null ? "Preview" : "Draft · data refreshed");
                } catch (Exception ex) {
                    statusLabel.setText("Load failed");
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this,
                            ex.getCause() instanceof ApiException ? ex.getCause().getMessage() : ex.getMessage(),
                            "Project data", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }'''

new_auto = '''    private void runAutoLoad() {
        runAutoLoad(false);
    }

    private void runAutoLoad(boolean resetAll) {
        if (isSubmitted()) {
            return;
        }
        ProjectItem project = (ProjectItem) projectCombo.getSelectedItem();
        if (project == null || project.id <= 0) {
            return;
        }
        String mode = selectedViewMode();
        LocalDate date = reportDateLocal();
        statusLabel.setText(resetAll ? "Reloading all executions…" : "Loading project data…");
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                if (reportId != null) {
                    if (resetAll) {
                        return apiClient.importDailyReportProject(reportId, mode, true);
                    }
                    // First populate when empty; otherwise sync statuses without restoring removals.
                    JsonNode current = apiClient.getDailyReport(reportId);
                    if (!current.path("testCases").isArray() || current.path("testCases").isEmpty()) {
                        return apiClient.ensureDailyReportLines(reportId, mode);
                    }
                    return apiClient.importDailyReportProject(reportId, mode, false);
                }
                return apiClient.getDailyReportProjectExecution(project.id, date.format(ISO), mode);
            }

            @Override
            protected void done() {
                try {
                    JsonNode result = get();
                    if (reportId != null) {
                        applyReport(result);
                        if (onChanged != null) {
                            onChanged.run();
                        }
                    } else {
                        applyProjectExecutionPreview(result);
                    }
                    statusLabel.setText(reportId == null ? "Preview · review then Save Draft" : "Draft · executions loaded");
                } catch (Exception ex) {
                    statusLabel.setText("Load failed");
                    Throwable t = ex;
                    while (t.getCause() != null) {
                        t = t.getCause();
                    }
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, t.getMessage(),
                            "Project data", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }'''

if old_auto not in ft:
    raise SystemExit("runAutoLoad missing")
ft = ft.replace(old_auto, new_auto, 1)

# Refresh button: sync; add Reload all
ft = ft.replace(
    'refreshData.addActionListener(e -> runAutoLoad());',
    'refreshData.addActionListener(e -> runAutoLoad(false));\n'
    '        JButton reloadAll = new JButton("Reload All Executions");\n'
    '        reloadAll.setToolTipText("Re-import every project test case and clear removals");\n'
    '        reloadAll.addActionListener(e -> {\n'
    '            int ok = JOptionPane.showConfirmDialog(this,\n'
    '                    "Reload all project executions? Removed lines will come back.",\n'
    '                    "Reload All", JOptionPane.YES_NO_OPTION);\n'
    '            if (ok == JOptionPane.YES_OPTION) {\n'
    '                runAutoLoad(true);\n'
    '            }\n'
    '        });'
)
# ensure reloadAll added to panel - find where refreshData is added
if "reloadAll)" not in ft and 'bar.add(refreshData)' in ft:
    ft = ft.replace('bar.add(refreshData);', 'bar.add(refreshData);\n        bar.add(reloadAll);')
elif "reloadAll)" not in ft:
    # try lines section
    ft = ft.replace(
        'removeRow.add(removeLine);',
        'removeRow.add(removeLine);\n        // reloadAll added in action bar when present'
    )

# Multi remove
old_remove = '''    private void removeSelectedLine() {
        int viewRow = linesTable.getSelectedRow();
        if (viewRow < 0 || reportId == null) {
            return;
        }
        int row = linesTable.convertRowIndexToModel(viewRow);
        if (row < 0) {
            return;
        }
        Object rawId = linesModel.getValueAt(row, 0);
        long lineId = rawId instanceof Number number ? number.longValue() : 0;
        if (lineId <= 0) {
            JOptionPane.showMessageDialog(this, "Save the report to persist line changes.", "Remove line",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.removeDailyReportLine(reportId, lineId);
            }

            @Override
            protected void done() {
                try {
                    applyReport(get());
                    if (onChanged != null) {
                        onChanged.run();
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, ex.getMessage(), "Remove line",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }'''

new_remove = '''    private void removeSelectedLine() {
        int[] viewRows = linesTable.getSelectedRows();
        if (viewRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Select one or more lines to remove.", "Remove",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (reportId == null) {
            // Preview mode: remove from local table only
            java.util.Arrays.sort(viewRows);
            for (int i = viewRows.length - 1; i >= 0; i--) {
                int modelRow = linesTable.convertRowIndexToModel(viewRows[i]);
                if (modelRow >= 0 && modelRow < lineSnapshots.size()) {
                    lineSnapshots.remove(modelRow);
                }
                if (modelRow >= 0) {
                    linesModel.removeRow(modelRow);
                }
            }
            recountFromTable();
            return;
        }
        java.util.List<Long> ids = new java.util.ArrayList<>();
        for (int viewRow : viewRows) {
            int row = linesTable.convertRowIndexToModel(viewRow);
            Object rawId = linesModel.getValueAt(row, 0);
            long lineId = rawId instanceof Number number ? number.longValue() : 0;
            if (lineId > 0) {
                ids.add(lineId);
            }
        }
        if (ids.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Save the report first so lines have IDs.", "Remove line",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.removeDailyReportLines(reportId, ids);
            }

            @Override
            protected void done() {
                try {
                    applyReport(get());
                    if (onChanged != null) {
                        onChanged.run();
                    }
                } catch (Exception ex) {
                    Throwable t = ex;
                    while (t.getCause() != null) {
                        t = t.getCause();
                    }
                    JOptionPane.showMessageDialog(DailyReportFormPanel.this, t.getMessage(), "Remove line",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void recountFromTable() {
        int total = linesModel.getRowCount();
        int passed = 0, failed = 0, skipped = 0, blocked = 0, notExec = 0;
        for (int i = 0; i < total; i++) {
            String status = String.valueOf(linesModel.getValueAt(i, 3));
            switch (status) {
                case "PASSED" -> passed++;
                case "FAILED" -> failed++;
                case "SKIPPED" -> skipped++;
                case "BLOCKED" -> blocked++;
                default -> notExec++;
            }
        }
        totalCard.setValue(String.valueOf(total));
        passedCard.setValue(String.valueOf(passed));
        failedCard.setValue(String.valueOf(failed));
        skippedCard.setValue(String.valueOf(skipped));
        blockedCard.setValue(String.valueOf(blocked));
        notExecutedCard.setValue(String.valueOf(notExec));
        int executed = passed + failed;
        double passRate = executed == 0 ? 0 : (passed * 100.0 / executed);
        double failRate = executed == 0 ? 0 : (failed * 100.0 / executed);
        ratesLabel.setText(String.format(Locale.US, "Pass rate: %.2f%% · Fail rate: %.2f%%", passRate, failRate));
    }'''

if old_remove not in ft:
    raise SystemExit("removeSelectedLine missing")
ft = ft.replace(old_remove, new_remove, 1)

# After saveDraft create, use ensure then optional import - already imports; change to ensure/import reset true once
ft = ft.replace(
    "saved = apiClient.importDailyReportProject(id, selectedViewMode());",
    "saved = apiClient.importDailyReportProject(id, selectedViewMode(), true);"
)

# Locale import
if "import java.util.Locale;" not in ft:
    ft = ft.replace("import java.util.List;", "import java.util.List;\nimport java.util.Locale;")

form.write_text(ft, encoding="utf-8")
print("form updated")
print("UI done")
