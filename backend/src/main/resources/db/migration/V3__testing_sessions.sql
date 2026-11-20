-- Phase B: Universal Testing Sessions (Website first)

CREATE TABLE testing_sessions (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id              BIGINT       NOT NULL,
    name                    VARCHAR(150) NOT NULL,
    application_type        VARCHAR(30)  NOT NULL,
    status                  VARCHAR(30)  NOT NULL DEFAULT 'DRAFT',
    website_url             VARCHAR(500) NOT NULL,
    start_page              VARCHAR(500) NULL,
    browser                 VARCHAR(30)  NOT NULL DEFAULT 'CHROME',
    instructions            TEXT         NOT NULL,
    authorized_scope        TEXT         NOT NULL,
    created_by_id           BIGINT       NOT NULL,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_testing_sessions_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_testing_sessions_created_by FOREIGN KEY (created_by_id) REFERENCES users (id),
    CONSTRAINT ck_testing_sessions_app_type CHECK (application_type IN ('WEBSITE', 'ANDROID', 'API', 'DESKTOP')),
    CONSTRAINT ck_testing_sessions_status CHECK (status IN (
        'DRAFT', 'READY_FOR_PLAN', 'PLAN_GENERATED', 'PLAN_APPROVED', 'RUNNING', 'COMPLETED', 'FAILED', 'CANCELLED'
    )),
    CONSTRAINT ck_testing_sessions_browser CHECK (browser IN ('CHROME', 'EDGE', 'FIREFOX'))
);

CREATE INDEX idx_testing_sessions_project ON testing_sessions (project_id);
CREATE INDEX idx_testing_sessions_status ON testing_sessions (status);
CREATE INDEX idx_testing_sessions_created_by ON testing_sessions (created_by_id);
