USE ai_testpro;

SELECT COUNT(*) AS total_projects
FROM projects
WHERE deleted_at IS NULL;

SELECT COUNT(*) AS total_test_cases
FROM test_cases tc
JOIN projects p ON p.id = tc.project_id
WHERE p.deleted_at IS NULL;

SELECT
    SUM(CASE WHEN tc.execution_status <> 'NOT_RUN' THEN 1 ELSE 0 END) AS executed,
    SUM(CASE WHEN tc.execution_status = 'PASS' THEN 1 ELSE 0 END) AS passed,
    SUM(CASE WHEN tc.execution_status = 'FAIL' THEN 1 ELSE 0 END) AS failed,
    SUM(CASE WHEN tc.execution_status = 'SKIPPED' THEN 1 ELSE 0 END) AS skipped_or_blocked_fallback,
    SUM(CASE WHEN tc.execution_status = 'NOT_RUN' THEN 1 ELSE 0 END) AS not_run
FROM test_cases tc
JOIN projects p ON p.id = tc.project_id
WHERE p.deleted_at IS NULL;

SELECT COUNT(*) AS blocked_run_results
FROM test_run_results trr
JOIN test_runs tr ON tr.id = trr.test_run_id
JOIN projects p ON p.id = tr.project_id
WHERE p.deleted_at IS NULL
  AND trr.status = 'BLOCKED';

SELECT
    SUM(CASE WHEN b.status IN ('OPEN','IN_PROGRESS','READY_FOR_RETEST') THEN 1 ELSE 0 END) AS open_pipeline_bugs,
    SUM(CASE WHEN b.severity = 'CRITICAL'
              AND b.status IN ('OPEN','IN_PROGRESS','READY_FOR_RETEST') THEN 1 ELSE 0 END) AS critical_open_bugs,
    SUM(CASE WHEN b.status IN ('RESOLVED','CLOSED','READY_FOR_RETEST') THEN 1 ELSE 0 END) AS resolved_bucket_bugs
FROM bugs b
JOIN projects p ON p.id = b.project_id
WHERE p.deleted_at IS NULL;

SELECT COUNT(DISTINCT uid) AS active_testers
FROM (
    SELECT tc.created_by_id AS uid
    FROM test_cases tc
    JOIN projects p ON p.id = tc.project_id
    WHERE p.deleted_at IS NULL
    UNION
    SELECT b.reported_by_user_id
    FROM bugs b
    JOIN projects p ON p.id = b.project_id
    WHERE p.deleted_at IS NULL
    UNION
    SELECT b.assigned_tester_user_id
    FROM bugs b
    JOIN projects p ON p.id = b.project_id
    WHERE p.deleted_at IS NULL
      AND b.assigned_tester_user_id IS NOT NULL
) t;

SELECT tc.execution_status, COUNT(*) AS cnt
FROM test_cases tc
JOIN projects p ON p.id = tc.project_id
WHERE p.deleted_at IS NULL
GROUP BY tc.execution_status
ORDER BY tc.execution_status;

SELECT b.status, COUNT(*) AS cnt
FROM bugs b
JOIN projects p ON p.id = b.project_id
WHERE p.deleted_at IS NULL
GROUP BY b.status;

SELECT b.severity, COUNT(*) AS cnt
FROM bugs b
JOIN projects p ON p.id = b.project_id
WHERE p.deleted_at IS NULL
GROUP BY b.severity;

SELECT b.priority, COUNT(*) AS cnt
FROM bugs b
JOIN projects p ON p.id = b.project_id
WHERE p.deleted_at IS NULL
GROUP BY b.priority;

SELECT
    p.name AS project,
    COUNT(DISTINCT tc.id) AS test_cases,
    SUM(CASE WHEN tc.execution_status <> 'NOT_RUN' THEN 1 ELSE 0 END) AS executed,
    SUM(CASE WHEN tc.execution_status = 'PASS' THEN 1 ELSE 0 END) AS passed,
    SUM(CASE WHEN tc.execution_status = 'FAIL' THEN 1 ELSE 0 END) AS failed,
    (SELECT COUNT(*) FROM bugs b
      WHERE b.project_id = p.id
        AND b.status IN ('OPEN','IN_PROGRESS','READY_FOR_RETEST')) AS open_bugs
FROM projects p
LEFT JOIN test_cases tc ON tc.project_id = p.id
WHERE p.deleted_at IS NULL
GROUP BY p.id, p.name
ORDER BY p.name;

SELECT COUNT(*) AS saved_report_filters FROM saved_report_filters;
SELECT COUNT(*) AS report_export_history FROM report_export_history;

SELECT id, name, report_key, updated_at
FROM saved_report_filters
ORDER BY updated_at DESC
LIMIT 20;

SELECT id, report_key, export_format, row_count, file_name, created_at
FROM report_export_history
ORDER BY created_at DESC
LIMIT 20;
