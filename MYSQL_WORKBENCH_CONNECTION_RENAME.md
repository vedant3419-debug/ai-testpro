# Rename MySQL Workbench connection: studyByte → AI TestPro

Spring Boot **cannot** rename a Workbench home-screen tile. That label lives only in MySQL Workbench’s own connection list. Follow these clicks.

## Application identity (from this project)

| Item | Value |
|------|--------|
| Application name | **AI TestPro** |
| Window / brand title | AI TestPro |
| MySQL schema used by the app now | **`software_testing_db`** |
| Previous app schema (kept as backup) | `ai_testpro` |
| Unrelated old schema | `studybyte` (only a `users` table — **not** AI TestPro data) |

## Manual Workbench steps (required)

### A) Rename the existing `studyByte` tile

1. Open **MySQL Workbench**.
2. On the **home** screen, find **MySQL Connections**.
3. Find the tile named **`studyByte`**.
4. **Right-click** the tile → **Edit Connection…**  
   (If there is no right-click menu: click the wrench / edit icon on the tile.)
5. Change **Connection Name** from `studyByte` to exactly:

   **`AI TestPro`**

6. Set:
   - Connection Method: **Standard (TCP/IP)**
   - Hostname: **`127.0.0.1`**
   - Port: **`3306`**
   - Username: your existing MySQL user (usually **`root`**)
   - Default Schema: **`software_testing_db`**
7. Click **Store in Vault…** and keep your **existing** password (do not invent a new one).
8. Click **Test Connection** → expect success.
9. Click **OK**.
10. On the home screen you should now see **`AI TestPro`** instead of `studyByte`.

### B) If you prefer a new tile (and keep studyByte)

1. Home → **+** next to MySQL Connections.
2. Connection Name: **`AI TestPro`**
3. Host `127.0.0.1`, Port `3306`, User `root`, Default Schema `software_testing_db`
4. Store password → Test Connection → OK.

### C) Open and show tables to your teacher

1. Double-click **AI TestPro**.
2. In **Navigator → Schemas**, select **`software_testing_db`**.
3. Expand **Tables**. You should see:
   - `users`
   - `projects`
   - `project_members`
   - `requirements`
   - `requirement_history`
   - `testing_sessions`
   - `smoke_test_runs`
   - `smoke_test_run_cases`
   - `data_operations_log`
   - `flyway_schema_history`
4. Right-click `projects` → **Select Rows – Limit 1000**.
5. Repeat for `smoke_test_runs`, `testing_sessions`, `users` as needed.

### D) ER diagram (optional)

**Database → Reverse Engineer…** → connection **AI TestPro** → schema **`software_testing_db`**.

## What was done on the server (already)

- Created schema **`software_testing_db`**.
- Copied all tables and rows from **`ai_testpro`** into it.
- Left **`ai_testpro`** and **`studybyte`** untouched (nothing deleted).
- Pointed Spring Boot `application.yml` at **`software_testing_db`**.

## Verify app and Workbench use the same DB

After restarting the backend, open:

`http://localhost:8080/api/data-management/verification`

Expect: `"databaseName": "software_testing_db"` and `"connected": true`.
