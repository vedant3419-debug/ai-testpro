-- Add Duplicate bug status + optional link to the original bug (by FK).
ALTER TABLE bugs DROP CHECK ck_bugs_status;

ALTER TABLE bugs
    ADD CONSTRAINT ck_bugs_status CHECK (status IN (
        'OPEN', 'IN_PROGRESS', 'READY_FOR_RETEST', 'RESOLVED', 'CLOSED', 'DUPLICATE'
    ));

ALTER TABLE bugs
    ADD COLUMN duplicate_of_bug_id BIGINT NULL AFTER parent_bug_id;

ALTER TABLE bugs
    ADD CONSTRAINT fk_bugs_duplicate_of
        FOREIGN KEY (duplicate_of_bug_id) REFERENCES bugs (id) ON DELETE SET NULL;

CREATE INDEX idx_bugs_duplicate_of ON bugs (duplicate_of_bug_id);
CREATE INDEX idx_bugs_status_duplicate ON bugs (status);
