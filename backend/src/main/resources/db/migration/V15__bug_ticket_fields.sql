ALTER TABLE bugs
    ADD COLUMN reported_by_user_id BIGINT NULL AFTER created_by_id,
    ADD COLUMN test_case_id BIGINT NULL AFTER test_run_result_id,
    ADD COLUMN parent_bug_id BIGINT NULL AFTER test_case_id,
    ADD COLUMN steps_to_reproduce TEXT NULL AFTER description,
    ADD COLUMN expected_result TEXT NULL AFTER steps_to_reproduce,
    ADD COLUMN actual_result TEXT NULL AFTER expected_result;

UPDATE bugs
SET reported_by_user_id = created_by_id
WHERE reported_by_user_id IS NULL;

ALTER TABLE bugs
    MODIFY COLUMN reported_by_user_id BIGINT NOT NULL;

ALTER TABLE bugs
    DROP FOREIGN KEY fk_bugs_result;

ALTER TABLE bugs
    DROP INDEX uk_bugs_result;

ALTER TABLE bugs
    MODIFY COLUMN test_run_result_id BIGINT NULL;

ALTER TABLE bugs
    ADD CONSTRAINT uk_bugs_result UNIQUE (test_run_result_id);

ALTER TABLE bugs
    ADD CONSTRAINT fk_bugs_result
        FOREIGN KEY (test_run_result_id) REFERENCES test_run_results (id) ON DELETE SET NULL;

ALTER TABLE bugs
    ADD CONSTRAINT fk_bugs_reported_by
        FOREIGN KEY (reported_by_user_id) REFERENCES users (id);

ALTER TABLE bugs
    ADD CONSTRAINT fk_bugs_test_case
        FOREIGN KEY (test_case_id) REFERENCES test_cases (id) ON DELETE SET NULL;

ALTER TABLE bugs
    ADD CONSTRAINT fk_bugs_parent
        FOREIGN KEY (parent_bug_id) REFERENCES bugs (id) ON DELETE SET NULL;

CREATE INDEX idx_bugs_reported_by ON bugs (reported_by_user_id);
CREATE INDEX idx_bugs_test_case ON bugs (test_case_id);
CREATE INDEX idx_bugs_parent ON bugs (parent_bug_id);

UPDATE bugs b
JOIN test_run_results r ON r.id = b.test_run_result_id
SET b.test_case_id = r.test_case_id
WHERE b.test_case_id IS NULL AND b.test_run_result_id IS NOT NULL;

CREATE TABLE bug_attachments (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    bug_id          BIGINT       NOT NULL,
    file_name       VARCHAR(255) NOT NULL,
    storage_path    VARCHAR(1000) NOT NULL,
    uploaded_by_id  BIGINT       NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_bug_attachments_bug FOREIGN KEY (bug_id) REFERENCES bugs (id) ON DELETE CASCADE,
    CONSTRAINT fk_bug_attachments_uploader FOREIGN KEY (uploaded_by_id) REFERENCES users (id)
);

CREATE INDEX idx_bug_attachments_bug ON bug_attachments (bug_id);

CREATE TABLE bug_links (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    from_bug_id  BIGINT       NOT NULL,
    to_bug_id    BIGINT       NOT NULL,
    link_type    VARCHAR(30)  NOT NULL DEFAULT 'RELATED',
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_bug_links_pair UNIQUE (from_bug_id, to_bug_id, link_type),
    CONSTRAINT ck_bug_links_type CHECK (link_type IN ('RELATED', 'DUPLICATE', 'BLOCKS', 'BLOCKED_BY')),
    CONSTRAINT fk_bug_links_from FOREIGN KEY (from_bug_id) REFERENCES bugs (id) ON DELETE CASCADE,
    CONSTRAINT fk_bug_links_to FOREIGN KEY (to_bug_id) REFERENCES bugs (id) ON DELETE CASCADE
);

CREATE INDEX idx_bug_links_from ON bug_links (from_bug_id);
CREATE INDEX idx_bug_links_to ON bug_links (to_bug_id);

CREATE TABLE bug_history (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    bug_id          BIGINT       NOT NULL,
    actor_user_id   BIGINT       NOT NULL,
    field_name      VARCHAR(60)  NOT NULL,
    old_value       VARCHAR(500) NULL,
    new_value       VARCHAR(500) NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_bug_history_bug FOREIGN KEY (bug_id) REFERENCES bugs (id) ON DELETE CASCADE,
    CONSTRAINT fk_bug_history_actor FOREIGN KEY (actor_user_id) REFERENCES users (id)
);

CREATE INDEX idx_bug_history_bug ON bug_history (bug_id);
