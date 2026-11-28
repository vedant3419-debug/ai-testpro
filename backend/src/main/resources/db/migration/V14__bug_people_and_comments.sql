ALTER TABLE bugs
    ADD COLUMN assigned_developer_user_id BIGINT NULL AFTER created_by_id,
    ADD COLUMN assigned_tester_user_id BIGINT NULL AFTER assigned_developer_user_id;

ALTER TABLE bugs
    ADD CONSTRAINT fk_bugs_assigned_developer
        FOREIGN KEY (assigned_developer_user_id) REFERENCES users (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_bugs_assigned_tester
        FOREIGN KEY (assigned_tester_user_id) REFERENCES users (id) ON DELETE SET NULL;

CREATE INDEX idx_bugs_assigned_developer ON bugs (assigned_developer_user_id);
CREATE INDEX idx_bugs_assigned_tester ON bugs (assigned_tester_user_id);

CREATE TABLE bug_cc_users (
    bug_id  BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    PRIMARY KEY (bug_id, user_id),
    CONSTRAINT fk_bug_cc_bug FOREIGN KEY (bug_id) REFERENCES bugs (id) ON DELETE CASCADE,
    CONSTRAINT fk_bug_cc_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_bug_cc_user ON bug_cc_users (user_id);

CREATE TABLE bug_comments (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    bug_id          BIGINT       NOT NULL,
    author_user_id  BIGINT       NOT NULL,
    body            TEXT         NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_bug_comments_bug FOREIGN KEY (bug_id) REFERENCES bugs (id) ON DELETE CASCADE,
    CONSTRAINT fk_bug_comments_author FOREIGN KEY (author_user_id) REFERENCES users (id)
);

CREATE INDEX idx_bug_comments_bug ON bug_comments (bug_id);
