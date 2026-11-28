ALTER TABLE bugs DROP CHECK ck_bugs_status;

ALTER TABLE bugs
    ADD CONSTRAINT ck_bugs_status CHECK (status IN (
        'OPEN', 'IN_PROGRESS', 'READY_FOR_RETEST', 'RESOLVED', 'CLOSED'
    ));

UPDATE bugs
SET status = 'READY_FOR_RETEST'
WHERE status = 'RESOLVED';

ALTER TABLE bug_comments
    ADD COLUMN edited TINYINT(1) NOT NULL DEFAULT 0 AFTER body,
    ADD COLUMN edited_at TIMESTAMP NULL AFTER edited;
