USE ai_testpro;

SELECT id, name, website_url, status, deleted_at, created_at, updated_at
FROM projects
ORDER BY id;

SELECT COUNT(*) AS project_count FROM projects;

SHOW TABLES;

SELECT TABLE_NAME, TABLE_ROWS, ENGINE
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'ai_testpro'
  AND TABLE_TYPE = 'BASE TABLE'
ORDER BY TABLE_NAME;

SELECT installed_rank, version, description, script, installed_on, success
FROM flyway_schema_history
ORDER BY installed_rank;

DESCRIBE projects;
DESCRIBE testing_sessions;
DESCRIBE smoke_test_runs;
DESCRIBE smoke_test_run_cases;
DESCRIBE users;

SELECT *
FROM projects
WHERE id = 2
   OR name = 'SpiceJet Live';

SELECT
    s.id,
    s.project_id,
    p.name AS project_name,
    s.name,
    s.status,
    s.website_url,
    s.browser,
    s.created_at
FROM testing_sessions s
JOIN projects p ON p.id = s.project_id
WHERE p.id = 2
ORDER BY s.id;

SELECT
    r.id AS run_id,
    r.project_id,
    p.name AS project_name,
    r.website_url,
    r.overall_status,
    r.total_tests,
    r.passed_count,
    r.failed_count,
    r.duration_ms,
    r.executed_at
FROM smoke_test_runs r
JOIN projects p ON p.id = r.project_id
WHERE p.id = 2
ORDER BY r.executed_at DESC;

SELECT
    c.id,
    c.run_id,
    c.test_id,
    c.scenario,
    c.status,
    c.duration_ms,
    c.sort_order
FROM smoke_test_run_cases c
JOIN smoke_test_runs r ON r.id = c.run_id
WHERE r.project_id = 2
ORDER BY c.run_id DESC, c.sort_order ASC;

SELECT 'projects' AS table_name, COUNT(*) AS row_count FROM projects
UNION ALL SELECT 'testing_sessions', COUNT(*) FROM testing_sessions WHERE project_id = 2
UNION ALL SELECT 'smoke_test_runs', COUNT(*) FROM smoke_test_runs WHERE project_id = 2
UNION ALL SELECT 'smoke_test_run_cases', COUNT(*) FROM smoke_test_run_cases c
    JOIN smoke_test_runs r ON r.id = c.run_id WHERE r.project_id = 2
UNION ALL SELECT 'users', COUNT(*) FROM users;

SELECT id, name, deleted_at
FROM projects
WHERE deleted_at IS NOT NULL;

SELECT id, name, website_url
FROM projects
WHERE website_url NOT LIKE '%spicejet%'
   OR name NOT LIKE '%SpiceJet%';
