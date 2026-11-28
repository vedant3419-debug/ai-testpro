CREATE TABLE daily_report_id_seq (
    id TINYINT NOT NULL PRIMARY KEY,
    next_val BIGINT NOT NULL
);
INSERT INTO daily_report_id_seq (id, next_val) VALUES (1, 1);

CREATE TABLE daily_reports (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    public_id               VARCHAR(20)  NOT NULL,
    project_id              BIGINT       NOT NULL,
    title                   VARCHAR(250) NOT NULL,
    report_date             DATE         NOT NULL,
    day_name                VARCHAR(20)  NOT NULL,
    submitted_at            TIMESTAMP    NULL,
    tester_user_id          BIGINT       NOT NULL,
    qa_lead_user_id         BIGINT       NULL,
    environment            VARCHAR(40)  NOT NULL DEFAULT 'Staging',
    custom_environment      VARCHAR(120) NULL,
    build_version           VARCHAR(80)  NULL,
    testing_summary         TEXT         NULL,
    tester_comments         TEXT         NULL,
    status                  VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    total_count             INT          NOT NULL DEFAULT 0,
    passed_count            INT          NOT NULL DEFAULT 0,
    failed_count            INT          NOT NULL DEFAULT 0,
    skipped_count           INT          NOT NULL DEFAULT 0,
    blocked_count           INT          NOT NULL DEFAULT 0,
    not_executed_count      INT          NOT NULL DEFAULT 0,
    pass_rate               DECIMAL(7,2) NOT NULL DEFAULT 0,
    fail_rate               DECIMAL(7,2) NOT NULL DEFAULT 0,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_daily_reports_public_id UNIQUE (public_id),
    CONSTRAINT ck_daily_reports_status CHECK (status IN ('DRAFT', 'SUBMITTED')),
    CONSTRAINT fk_daily_reports_project FOREIGN KEY (project_id) REFERENCES projects (id),
    CONSTRAINT fk_daily_reports_tester FOREIGN KEY (tester_user_id) REFERENCES users (id),
    CONSTRAINT fk_daily_reports_qa_lead FOREIGN KEY (qa_lead_user_id) REFERENCES users (id)
);

CREATE INDEX idx_daily_reports_project_date ON daily_reports (project_id, report_date);
CREATE INDEX idx_daily_reports_status ON daily_reports (status);
CREATE INDEX idx_daily_reports_tester ON daily_reports (tester_user_id);

CREATE TABLE daily_report_test_cases (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id               BIGINT       NOT NULL,
    result_status           VARCHAR(20)  NOT NULL,
    test_case_id            BIGINT       NULL,
    bug_id                  BIGINT       NULL,
    snapshot_bug_public_id  VARCHAR(20)  NULL,
    snapshot_tc_code        VARCHAR(40)  NULL,
    snapshot_title          VARCHAR(250) NOT NULL,
    snapshot_description    TEXT         NULL,
    snapshot_steps          TEXT         NULL,
    snapshot_expected       TEXT         NULL,
    snapshot_actual         TEXT         NULL,
    snapshot_severity       VARCHAR(20)  NULL,
    snapshot_priority       VARCHAR(20)  NULL,
    snapshot_bug_status     VARCHAR(30)  NULL,
    snapshot_assigned_dev   VARCHAR(120) NULL,
    snapshot_reported_by    VARCHAR(120) NULL,
    snapshot_executed_by    VARCHAR(120) NULL,
    snapshot_execution_date DATE         NULL,
    skip_reason             VARCHAR(500) NULL,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT ck_daily_report_tc_status CHECK (result_status IN ('PASSED', 'FAILED', 'SKIPPED', 'BLOCKED', 'NOT_EXECUTED')),
    CONSTRAINT fk_daily_report_tc_report FOREIGN KEY (report_id) REFERENCES daily_reports (id) ON DELETE CASCADE,
    CONSTRAINT fk_daily_report_tc_case FOREIGN KEY (test_case_id) REFERENCES test_cases (id) ON DELETE SET NULL,
    CONSTRAINT fk_daily_report_tc_bug FOREIGN KEY (bug_id) REFERENCES bugs (id) ON DELETE SET NULL
);

CREATE UNIQUE INDEX uq_daily_report_tc_once ON daily_report_test_cases (report_id, test_case_id);
CREATE INDEX idx_daily_report_tc_status ON daily_report_test_cases (report_id, result_status);

CREATE TABLE daily_report_attachments (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id       BIGINT        NOT NULL,
    file_name       VARCHAR(255)  NOT NULL,
    content_type    VARCHAR(120)  NULL,
    file_size       BIGINT        NOT NULL DEFAULT 0,
    storage_path    VARCHAR(1000) NOT NULL,
    uploaded_by_id  BIGINT        NOT NULL,
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_daily_report_att_report FOREIGN KEY (report_id) REFERENCES daily_reports (id) ON DELETE CASCADE,
    CONSTRAINT fk_daily_report_att_user FOREIGN KEY (uploaded_by_id) REFERENCES users (id)
);

CREATE TABLE daily_report_comments (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id       BIGINT       NOT NULL,
    author_user_id  BIGINT       NOT NULL,
    body            VARCHAR(2000) NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_daily_report_cmt_report FOREIGN KEY (report_id) REFERENCES daily_reports (id) ON DELETE CASCADE,
    CONSTRAINT fk_daily_report_cmt_user FOREIGN KEY (author_user_id) REFERENCES users (id)
);

CREATE TABLE daily_report_shares (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id       BIGINT       NOT NULL,
    client_name     VARCHAR(120) NOT NULL,
    client_email    VARCHAR(200) NOT NULL,
    subject         VARCHAR(250) NOT NULL,
    message_body    TEXT         NULL,
    delivery_status VARCHAR(40)  NOT NULL DEFAULT 'PENDING',
    shared_by_id    BIGINT       NOT NULL,
    shared_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_daily_report_share_report FOREIGN KEY (report_id) REFERENCES daily_reports (id) ON DELETE CASCADE,
    CONSTRAINT fk_daily_report_share_user FOREIGN KEY (shared_by_id) REFERENCES users (id)
);

CREATE TABLE report_audit_logs (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id       BIGINT       NULL,
    actor_user_id   BIGINT       NOT NULL,
    action          VARCHAR(60)  NOT NULL,
    details         VARCHAR(1000) NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_report_audit_report FOREIGN KEY (report_id) REFERENCES daily_reports (id) ON DELETE SET NULL,
    CONSTRAINT fk_report_audit_user FOREIGN KEY (actor_user_id) REFERENCES users (id)
);
