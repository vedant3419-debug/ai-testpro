-- =============================================================================
-- AI TestPro — MySQL Workbench demo queries
-- Schema: ai_testpro  (same database used by Spring Boot)
-- Source of truth: live information_schema + Flyway V1–V7
--
-- How to use in Workbench:
-- 1. Connect to "AI TestPro Database"
-- 2. Double-click schema ai_testpro (or run: USE ai_testpro;)
-- 3. Select ONE query block at a time and click the lightning bolt (Execute)
-- =============================================================================

USE ai_testpro;

-- -----------------------------------------------------------------------------
-- 1) Display all tables in the application database
-- -----------------------------------------------------------------------------
SHOW TABLES;

SELECT TABLE_NAME, TABLE_ROWS, ENGINE, TABLE_COLLATION
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'ai_testpro'
  AND TABLE_TYPE = 'BASE TABLE'
ORDER BY TABLE_NAME;

-- -----------------------------------------------------------------------------
-- 2) Flyway migration history (proves schema versions applied)
-- -----------------------------------------------------------------------------
SELECT installed_rank, version, description, script, installed_on, success
FROM flyway_schema_history
ORDER BY installed_rank;

-- -----------------------------------------------------------------------------
-- 3) Structure of each application table
-- -----------------------------------------------------------------------------
DESCRIBE users;
DESCRIBE projects;
DESCRIBE project_members;
DESCRIBE requirements;
DESCRIBE requirement_history;
DESCRIBE testing_sessions;
DESCRIBE smoke_test_runs;
DESCRIBE smoke_test_run_cases;
DESCRIBE data_operations_log;

-- Columns + keys (detailed)
SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_KEY, COLUMN_DEFAULT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'ai_testpro'
ORDER BY TABLE_NAME, ORDINAL_POSITION;

-- Foreign keys / relationships
SELECT
    TABLE_NAME,
    COLUMN_NAME,
    CONSTRAINT_NAME,
    REFERENCED_TABLE_NAME,
    REFERENCED_COLUMN_NAME
FROM information_schema.KEY_COLUMN_USAGE
WHERE TABLE_SCHEMA = 'ai_testpro'
  AND REFERENCED_TABLE_NAME IS NOT NULL
ORDER BY TABLE_NAME, CONSTRAINT_NAME;

-- -----------------------------------------------------------------------------
-- 4) Record counts (quick overview for the teacher)
-- -----------------------------------------------------------------------------
SELECT 'users' AS table_name, COUNT(*) AS row_count FROM users
UNION ALL SELECT 'projects_all', COUNT(*) FROM projects
UNION ALL SELECT 'projects_active', COUNT(*) FROM projects WHERE deleted_at IS NULL
UNION ALL SELECT 'projects_soft_deleted', COUNT(*) FROM projects WHERE deleted_at IS NOT NULL
UNION ALL SELECT 'project_members', COUNT(*) FROM project_members
UNION ALL SELECT 'requirements', COUNT(*) FROM requirements
UNION ALL SELECT 'requirement_history', COUNT(*) FROM requirement_history
UNION ALL SELECT 'testing_sessions', COUNT(*) FROM testing_sessions
UNION ALL SELECT 'smoke_test_runs', COUNT(*) FROM smoke_test_runs
UNION ALL SELECT 'smoke_test_run_cases', COUNT(*) FROM smoke_test_run_cases
UNION ALL SELECT 'data_operations_log', COUNT(*) FROM data_operations_log;

-- -----------------------------------------------------------------------------
-- 5) Fetch all projects (active first)
-- -----------------------------------------------------------------------------
SELECT
    id,
    name,
    website_url,
    status,
    created_by_id,
    created_at,
    updated_at,
    deleted_at,
    deleted_by_id
FROM projects
ORDER BY created_at DESC;

-- Active projects only (what the Swing Projects screen shows)
SELECT id, name, website_url, status, updated_at
FROM projects
WHERE deleted_at IS NULL
ORDER BY updated_at DESC;

-- Soft-deleted projects (Recycle Bin)
SELECT id, name, website_url, deleted_at, deleted_by_id
FROM projects
WHERE deleted_at IS NOT NULL
ORDER BY deleted_at DESC;

-- -----------------------------------------------------------------------------
-- 6) Fetch requirements (table exists; rows appear when Requirements feature saves)
-- -----------------------------------------------------------------------------
SELECT
    r.id,
    r.project_id,
    p.name AS project_name,
    r.title,
    r.priority,
    r.status,
    r.version_no,
    r.created_at,
    r.updated_at
FROM requirements r
LEFT JOIN projects p ON p.id = r.project_id
ORDER BY r.created_at DESC;

-- -----------------------------------------------------------------------------
-- 7) Generated / AI test cases
-- NOTE: There is NO separate ai_generated_test_cases table yet.
-- Closest implemented tables for executable results:
--   smoke_test_run_cases  (case-level smoke outcomes)
-- -----------------------------------------------------------------------------
SELECT
    c.id,
    c.run_id,
    c.test_id,
    c.scenario,
    c.expected_result,
    c.actual_result,
    c.status,
    c.duration_ms,
    c.sort_order,
    c.error_message,
    c.created_at
FROM smoke_test_run_cases c
ORDER BY c.run_id DESC, c.sort_order ASC;

-- -----------------------------------------------------------------------------
-- 8) Fetch testing sessions
-- -----------------------------------------------------------------------------
SELECT
    s.id,
    s.project_id,
    p.name AS project_name,
    s.name,
    s.application_type,
    s.status,
    s.website_url,
    s.browser,
    s.created_at,
    s.updated_at
FROM testing_sessions s
LEFT JOIN projects p ON p.id = s.project_id
ORDER BY s.created_at DESC;

-- -----------------------------------------------------------------------------
-- 9) Fetch smoke test runs (executions) and joined results
-- -----------------------------------------------------------------------------
SELECT
    r.id AS run_id,
    r.project_id,
    p.name AS project_name,
    r.testing_session_id,
    r.website_url,
    r.overall_status,
    r.total_tests,
    r.passed_count,
    r.failed_count,
    r.skipped_count,
    r.blocked_count,
    r.duration_ms,
    r.executed_at,
    r.message
FROM smoke_test_runs r
LEFT JOIN projects p ON p.id = r.project_id
ORDER BY r.executed_at DESC;

-- One run with its cases (change the run id as needed)
-- SELECT * FROM smoke_test_runs WHERE id = 1;
-- SELECT * FROM smoke_test_run_cases WHERE run_id = 1 ORDER BY sort_order;

-- -----------------------------------------------------------------------------
-- 10) Soft-delete checks
-- -----------------------------------------------------------------------------
-- Rows still physically present after Soft Delete:
SELECT id, name, deleted_at, deleted_by_id
FROM projects
WHERE deleted_at IS NOT NULL;

-- Audit trail for soft delete / restore / permanent delete
SELECT id, record_type, record_id, record_name, operation, performed_by_id, details, created_at
FROM data_operations_log
WHERE operation IN ('SOFT_DELETE', 'RESTORE', 'PERMANENT_DELETE', 'CREATE', 'UPDATE', 'VERIFY')
ORDER BY created_at DESC
LIMIT 50;

-- -----------------------------------------------------------------------------
-- 11) Verify an UPDATE (run AFTER changing a project name in Swing)
-- Replace :project_id with the real id, e.g. 3
-- -----------------------------------------------------------------------------
-- SELECT id, name, description, website_url, updated_at
-- FROM projects
-- WHERE id = 3;

-- -----------------------------------------------------------------------------
-- 12) Verify permanent deletion (run AFTER Permanently Delete in Data Management)
-- Replace 999 with the deleted demonstration id
-- Expected: 0 rows
-- -----------------------------------------------------------------------------
-- SELECT * FROM projects WHERE id = 999;
-- SELECT COUNT(*) AS still_exists FROM projects WHERE id = 999;

-- -----------------------------------------------------------------------------
-- 13) Tables that do NOT exist yet (do not invent them in demos)
-- -----------------------------------------------------------------------------
-- Missing / not migrated yet:
--   - dedicated AI-generated test cases table
--   - discovered screens table
--   - bug reports table
--   - user_preferences / theme preferences table
-- These will be added with Flyway when those features are implemented.
