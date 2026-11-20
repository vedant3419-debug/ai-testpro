-- Persist smoke test executions and case-level results

CREATE TABLE smoke_test_runs (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id          BIGINT       NOT NULL,
    testing_session_id  BIGINT       NULL,
    website_url         VARCHAR(2048) NOT NULL,
    overall_status      VARCHAR(30)  NOT NULL,
    total_tests         INT          NOT NULL DEFAULT 0,
    passed_count        INT          NOT NULL DEFAULT 0,
    failed_count        INT          NOT NULL DEFAULT 0,
    skipped_count       INT          NOT NULL DEFAULT 0,
    blocked_count       INT          NOT NULL DEFAULT 0,
    duration_ms         BIGINT       NOT NULL DEFAULT 0,
    screenshot_path     VARCHAR(1000) NULL,
    message             VARCHAR(2000) NULL,
    executed_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_smoke_runs_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_smoke_runs_session FOREIGN KEY (testing_session_id) REFERENCES testing_sessions (id) ON DELETE SET NULL,
    CONSTRAINT ck_smoke_runs_status CHECK (overall_status IN ('PASSED', 'FAILED', 'INCOMPLETE'))
);

CREATE INDEX idx_smoke_runs_project ON smoke_test_runs (project_id);
CREATE INDEX idx_smoke_runs_executed ON smoke_test_runs (executed_at);

CREATE TABLE smoke_test_run_cases (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    run_id              BIGINT       NOT NULL,
    test_id             VARCHAR(40)  NOT NULL,
    scenario            VARCHAR(300) NOT NULL,
    expected_result     VARCHAR(500) NOT NULL,
    actual_result       VARCHAR(2000) NULL,
    status              VARCHAR(30)  NOT NULL,
    duration_ms         BIGINT       NOT NULL DEFAULT 0,
    sort_order          INT          NOT NULL DEFAULT 0,
    error_message       VARCHAR(2000) NULL,
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_smoke_cases_run FOREIGN KEY (run_id) REFERENCES smoke_test_runs (id) ON DELETE CASCADE,
    CONSTRAINT ck_smoke_cases_status CHECK (status IN ('PASSED', 'FAILED', 'SKIPPED', 'BLOCKED'))
);

CREATE INDEX idx_smoke_cases_run ON smoke_test_run_cases (run_id);
CREATE INDEX idx_smoke_cases_status ON smoke_test_run_cases (status);
