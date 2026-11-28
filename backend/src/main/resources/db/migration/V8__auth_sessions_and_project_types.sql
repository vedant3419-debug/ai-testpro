CREATE TABLE auth_sessions (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    token           VARCHAR(64)  NOT NULL,
    expires_at      TIMESTAMP    NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at      TIMESTAMP    NULL,
    CONSTRAINT uk_auth_sessions_token UNIQUE (token),
    CONSTRAINT fk_auth_sessions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_auth_sessions_user ON auth_sessions (user_id);
CREATE INDEX idx_auth_sessions_expires ON auth_sessions (expires_at);

CREATE TABLE password_reset_tokens (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    token_hash      VARCHAR(100) NOT NULL,
    expires_at      TIMESTAMP    NOT NULL,
    used_at         TIMESTAMP    NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_password_reset_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_password_reset_user ON password_reset_tokens (user_id);
CREATE INDEX idx_password_reset_expires ON password_reset_tokens (expires_at);

CREATE TABLE mail_outbox (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient       VARCHAR(150) NOT NULL,
    subject         VARCHAR(250) NOT NULL,
    body            TEXT         NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_mail_outbox_created ON mail_outbox (created_at);

ALTER TABLE projects
    ADD COLUMN project_type VARCHAR(30) NOT NULL DEFAULT 'WEBSITE',
    ADD COLUMN build_version VARCHAR(80) NULL,
    ADD COLUMN platform_notes VARCHAR(500) NULL;

UPDATE projects SET project_type = 'WEBSITE' WHERE project_type IS NULL OR project_type = '';

ALTER TABLE projects
    ADD CONSTRAINT ck_projects_type CHECK (project_type IN ('WEBSITE', 'MOBILE_APP', 'DESKTOP_APP'));
