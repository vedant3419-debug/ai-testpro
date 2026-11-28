ALTER TABLE daily_reports
    ADD COLUMN excluded_test_case_ids VARCHAR(2000) NULL AFTER tester_comments;
