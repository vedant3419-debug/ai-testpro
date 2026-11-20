-- BaseEntity requires updated_at on all mapped tables
ALTER TABLE smoke_test_run_cases
    ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP;
