CREATE TABLE bug_id_sequence (
    id          TINYINT      NOT NULL PRIMARY KEY,
    next_value  BIGINT       NOT NULL
);

INSERT INTO bug_id_sequence (id, next_value) VALUES (1, 1);

ALTER TABLE bugs
    ADD COLUMN public_id VARCHAR(20) NULL AFTER id,
    ADD COLUMN priority VARCHAR(10) NOT NULL DEFAULT 'P3' AFTER severity;

UPDATE bugs b
JOIN (
    SELECT id, CONCAT('BUG-', LPAD(ROW_NUMBER() OVER (ORDER BY id), 4, '0')) AS assigned
    FROM bugs
) x ON x.id = b.id
SET b.public_id = x.assigned;

UPDATE bug_id_sequence
SET next_value = (
    SELECT COALESCE(MAX(CAST(SUBSTRING(public_id, 5) AS UNSIGNED)), 0) + 1
    FROM bugs
)
WHERE id = 1;

ALTER TABLE bugs
    MODIFY COLUMN public_id VARCHAR(20) NOT NULL;

ALTER TABLE bugs
    ADD CONSTRAINT uk_bugs_public_id UNIQUE (public_id);

ALTER TABLE bugs
    ADD CONSTRAINT ck_bugs_priority CHECK (priority IN ('P1', 'P2', 'P3', 'P4'));
