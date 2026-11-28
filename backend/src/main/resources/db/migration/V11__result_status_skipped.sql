ALTER TABLE test_run_results DROP CHECK ck_test_run_results_status;

ALTER TABLE test_run_results
    ADD CONSTRAINT ck_test_run_results_status
        CHECK (status IN ('PASS', 'FAIL', 'BLOCKED', 'NOT_RUN', 'SKIPPED'));
