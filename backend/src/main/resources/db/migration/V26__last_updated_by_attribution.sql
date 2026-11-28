ALTER TABLE projects
    ADD COLUMN last_updated_by_id BIGINT NULL;

ALTER TABLE test_cases
    ADD COLUMN last_updated_by_id BIGINT NULL;

ALTER TABLE projects
    ADD CONSTRAINT fk_projects_last_updated_by
        FOREIGN KEY (last_updated_by_id) REFERENCES users (id);

ALTER TABLE test_cases
    ADD CONSTRAINT fk_test_cases_last_updated_by
        FOREIGN KEY (last_updated_by_id) REFERENCES users (id);

CREATE INDEX idx_projects_last_updated_by ON projects (last_updated_by_id);
CREATE INDEX idx_test_cases_last_updated_by ON test_cases (last_updated_by_id);
