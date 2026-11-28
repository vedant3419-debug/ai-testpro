CREATE TABLE user_preferences (
    user_id           BIGINT       PRIMARY KEY,
    theme             VARCHAR(20)  NOT NULL DEFAULT 'SYSTEM',
    default_browser   VARCHAR(40)  NULL,
    updated_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT ck_user_prefs_theme CHECK (theme IN ('LIGHT', 'DARK', 'SYSTEM')),
    CONSTRAINT fk_user_prefs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE test_cases (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id        BIGINT       NOT NULL,
    requirement_id    BIGINT       NULL,
    title             VARCHAR(250) NOT NULL,
    preconditions     TEXT,
    steps             TEXT         NOT NULL,
    expected_result   TEXT         NOT NULL,
    case_type         VARCHAR(30)  NOT NULL DEFAULT 'POSITIVE',
    priority          VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',
    status            VARCHAR(30)  NOT NULL DEFAULT 'READY',
    created_by_id     BIGINT       NOT NULL,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT ck_test_cases_type CHECK (case_type IN ('POSITIVE', 'NEGATIVE', 'BOUNDARY', 'EDGE', 'SECURITY', 'OTHER')),
    CONSTRAINT ck_test_cases_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT ck_test_cases_status CHECK (status IN ('DRAFT', 'READY', 'DEPRECATED')),
    CONSTRAINT fk_test_cases_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_test_cases_requirement FOREIGN KEY (requirement_id) REFERENCES requirements (id) ON DELETE SET NULL,
    CONSTRAINT fk_test_cases_created_by FOREIGN KEY (created_by_id) REFERENCES users (id)
);

CREATE INDEX idx_test_cases_project ON test_cases (project_id);
CREATE INDEX idx_test_cases_requirement ON test_cases (requirement_id);

CREATE TABLE test_runs (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id        BIGINT       NOT NULL,
    name              VARCHAR(200) NOT NULL,
    build_version     VARCHAR(80)  NULL,
    status            VARCHAR(30)  NOT NULL DEFAULT 'IN_PROGRESS',
    notes             VARCHAR(1000),
    created_by_id     BIGINT       NOT NULL,
    started_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at      TIMESTAMP    NULL,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT ck_test_runs_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'ABANDONED')),
    CONSTRAINT fk_test_runs_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_test_runs_created_by FOREIGN KEY (created_by_id) REFERENCES users (id)
);

CREATE INDEX idx_test_runs_project ON test_runs (project_id);
CREATE INDEX idx_test_runs_status ON test_runs (status);

CREATE TABLE test_run_results (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_run_id       BIGINT       NOT NULL,
    test_case_id      BIGINT       NOT NULL,
    sort_order        INT          NOT NULL DEFAULT 0,
    status            VARCHAR(20)  NOT NULL DEFAULT 'NOT_RUN',
    actual_result     TEXT,
    executed_at       TIMESTAMP    NULL,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_test_run_case UNIQUE (test_run_id, test_case_id),
    CONSTRAINT ck_test_run_results_status CHECK (status IN ('PASS', 'FAIL', 'BLOCKED', 'NOT_RUN')),
    CONSTRAINT fk_trr_run FOREIGN KEY (test_run_id) REFERENCES test_runs (id) ON DELETE CASCADE,
    CONSTRAINT fk_trr_case FOREIGN KEY (test_case_id) REFERENCES test_cases (id) ON DELETE CASCADE
);

CREATE INDEX idx_trr_run ON test_run_results (test_run_id);
CREATE INDEX idx_trr_status ON test_run_results (status);

CREATE TABLE bugs (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id           BIGINT       NOT NULL,
    test_run_result_id   BIGINT       NOT NULL,
    title                VARCHAR(250) NOT NULL,
    description          TEXT,
    severity             VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',
    status               VARCHAR(30)  NOT NULL DEFAULT 'OPEN',
    screenshot_path      VARCHAR(500),
    environment_notes    VARCHAR(500),
    created_by_id        BIGINT       NOT NULL,
    created_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_bugs_result UNIQUE (test_run_result_id),
    CONSTRAINT ck_bugs_severity CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT ck_bugs_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED')),
    CONSTRAINT fk_bugs_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_bugs_result FOREIGN KEY (test_run_result_id) REFERENCES test_run_results (id) ON DELETE CASCADE,
    CONSTRAINT fk_bugs_created_by FOREIGN KEY (created_by_id) REFERENCES users (id)
);

CREATE INDEX idx_bugs_project ON bugs (project_id);
CREATE INDEX idx_bugs_status ON bugs (status);

CREATE TABLE bug_retests (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    bug_id            BIGINT       NOT NULL,
    build_version     VARCHAR(80)  NOT NULL,
    actual_result     TEXT         NOT NULL,
    outcome           VARCHAR(20)  NOT NULL,
    notes             VARCHAR(1000),
    created_by_id     BIGINT       NOT NULL,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_bug_retests_outcome CHECK (outcome IN ('PASS', 'FAIL', 'BLOCKED')),
    CONSTRAINT fk_bug_retests_bug FOREIGN KEY (bug_id) REFERENCES bugs (id) ON DELETE CASCADE,
    CONSTRAINT fk_bug_retests_created_by FOREIGN KEY (created_by_id) REFERENCES users (id)
);

CREATE INDEX idx_bug_retests_bug ON bug_retests (bug_id);
