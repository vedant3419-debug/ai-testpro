SELECT COUNT(*) AS total_test_cases FROM test_cases;

SELECT effective_status, COUNT(*) AS c FROM (
  SELECT COALESCE(
    (SELECT trr.status FROM test_run_results trr
     WHERE trr.test_case_id = tc.id
       AND trr.status IN ('PASS','FAIL','BLOCKED','SKIPPED')
     ORDER BY COALESCE(trr.executed_at, trr.updated_at) DESC, trr.id DESC
     LIMIT 1),
    tc.execution_status
  ) AS effective_status
  FROM test_cases tc
) x GROUP BY effective_status;

SELECT
  SUM(effective_status = 'PASS') AS passed,
  SUM(effective_status = 'FAIL') AS failed,
  SUM(effective_status IN ('BLOCKED','SKIPPED')) AS blocked,
  SUM(effective_status = 'NOT_RUN') AS not_run,
  COUNT(*) AS total
FROM (
  SELECT COALESCE(
    (SELECT trr.status FROM test_run_results trr
     WHERE trr.test_case_id = tc.id
       AND trr.status IN ('PASS','FAIL','BLOCKED','SKIPPED')
     ORDER BY COALESCE(trr.executed_at, trr.updated_at) DESC, trr.id DESC
     LIMIT 1),
    tc.execution_status
  ) AS effective_status
  FROM test_cases tc
) x;

SELECT
  SUM(status IN ('OPEN','IN_PROGRESS','READY_FOR_RETEST')) AS open_bugs,
  SUM(status IN ('RESOLVED','CLOSED','DUPLICATE')) AS resolved_bugs,
  COUNT(*) AS total_bugs
FROM bugs;

SELECT status, COUNT(*) AS c FROM bugs GROUP BY status ORDER BY status;

SELECT DATE_FORMAT(trr.executed_at, '%Y-%m-%d') AS day_key, COUNT(*) AS executions
FROM test_run_results trr
WHERE trr.executed_at IS NOT NULL
  AND trr.status IN ('PASS','FAIL','BLOCKED','SKIPPED')
GROUP BY day_key
ORDER BY day_key;
