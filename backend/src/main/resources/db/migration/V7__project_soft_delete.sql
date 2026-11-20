-- Phase 1 Data Management: soft-delete for projects + operation audit log.
-- Non-destructive: existing rows remain active (deleted_at NULL).

ALTER TABLE projects
    ADD COLUMN deleted_at TIMESTAMP NULL,
    ADD COLUMN deleted_by_id BIGINT NULL;

-- Allow reusing a name after soft-delete: drop hard unique, enforce uniqueness in service for active rows.
ALTER TABLE projects DROP INDEX uk_projects_name;
CREATE INDEX idx_projects_name ON projects (name);
CREATE INDEX idx_projects_deleted_at ON projects (deleted_at);

ALTER TABLE projects
    ADD CONSTRAINT fk_projects_deleted_by FOREIGN KEY (deleted_by_id) REFERENCES users (id);

CREATE TABLE data_operations_log (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    record_type     VARCHAR(50)  NOT NULL,
    record_id       BIGINT       NOT NULL,
    record_name     VARCHAR(200) NOT NULL,
    operation       VARCHAR(40)  NOT NULL,
    performed_by_id BIGINT       NULL,
    details         VARCHAR(1000),
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_data_ops_operation CHECK (
        operation IN (
            'CREATE', 'UPDATE', 'SOFT_DELETE', 'RESTORE', 'PERMANENT_DELETE', 'VERIFY'
        )
    ),
    CONSTRAINT fk_data_ops_performed_by FOREIGN KEY (performed_by_id) REFERENCES users (id)
);

CREATE INDEX idx_data_ops_record ON data_operations_log (record_type, record_id);
CREATE INDEX idx_data_ops_created ON data_operations_log (created_at);
