CREATE TABLE saved_report_filters (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    name            VARCHAR(120) NOT NULL,
    report_key      VARCHAR(80)  NOT NULL,
    filter_json     TEXT         NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_saved_report_filters_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_saved_report_filters_user ON saved_report_filters (user_id);
CREATE INDEX idx_saved_report_filters_report ON saved_report_filters (report_key);

CREATE TABLE report_export_history (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    report_key      VARCHAR(80)  NOT NULL,
    export_format   VARCHAR(10)  NOT NULL,
    filter_json     TEXT         NULL,
    row_count       INT          NOT NULL DEFAULT 0,
    file_name       VARCHAR(255) NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_report_export_format CHECK (export_format IN ('CSV', 'XLSX', 'PDF')),
    CONSTRAINT fk_report_export_history_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_report_export_history_user ON report_export_history (user_id);
CREATE INDEX idx_report_export_history_created ON report_export_history (created_at);
