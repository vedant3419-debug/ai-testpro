ALTER TABLE test_cases
    ADD COLUMN execution_status VARCHAR(20) NOT NULL DEFAULT 'NOT_RUN' AFTER status,
    ADD COLUMN actual_result TEXT NULL AFTER execution_status;

ALTER TABLE test_cases
    ADD CONSTRAINT ck_test_cases_execution_status
        CHECK (execution_status IN ('NOT_RUN', 'PASS', 'FAIL', 'SKIPPED'));
