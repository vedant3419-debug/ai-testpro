# AI TestPro — MySQL Workbench Teacher Demonstration Guide

This guide shows how to open the **same MySQL database** that Spring Boot uses (`ai_testpro` on `127.0.0.1:3306`) and prove that Swing → Spring Boot → MySQL is real persistence.

**Important:** Do not change the database password. Use the same MySQL user your app already uses (usually `root` via `DB_USERNAME` / `DB_PASSWORD`).

---

## 0. What already exists (inspected — no changes made)

Spring Boot config (`backend/src/main/resources/application.yml`):

| Setting | Value |
|--------|--------|
| Host | `localhost` / `127.0.0.1` |
| Port | `3306` |
| Schema | **`ai_testpro`** |
| Username | `${DB_USERNAME:root}` |
| Password | `${DB_PASSWORD:}` (env only — never hardcode in files) |
| JPA | `ddl-auto: validate` (Hibernate does **not** create tables) |
| Migrations | Flyway `V1`–`V7` |

### Tables currently in `ai_testpro`

| Table | Purpose |
|-------|---------|
| `users` | App users |
| `projects` | Projects (+ soft-delete columns `deleted_at`, `deleted_by_id`) |
| `project_members` | Project ↔ user membership |
| `requirements` | Requirements linked to projects |
| `requirement_history` | Requirement version history |
| `testing_sessions` | Website testing sessions |
| `smoke_test_runs` | Smoke execution summaries |
| `smoke_test_run_cases` | Case-level smoke results |
| `data_operations_log` | CREATE/UPDATE/SOFT_DELETE/RESTORE/PERMANENT_DELETE/VERIFY audit |
| `flyway_schema_history` | Migration history |

### Not in the database yet (do not invent for the teacher)

- Dedicated AI-generated test-cases table  
- Discovered screens table  
- Bug reports table  
- User theme / preferences table  

Those appear only when those features are migrated.

### Live check (already verified against running backend)

- Spring Boot database name: **`ai_testpro`**
- Connection status: **UP**
- Flyway versions **1–7** applied successfully  
- Example counts (may change as you use the app): projects active, users, sessions, smoke runs, requirements

---

## 1. Install MySQL Workbench (if missing)

On this PC, **MySQL Server 26.10 is installed**, but **MySQL Workbench was not found**.

1. Download **MySQL Workbench** from Oracle’s MySQL downloads page (Workbench CE for Windows).
2. Install it (default options are fine).
3. Open **MySQL Workbench** from the Start menu.

You can also use the MySQL Command Line Client for the same schema, but Workbench is better for the teacher demo.

---

## 2. Create the Workbench connection

1. Open **MySQL Workbench**.
2. On the home screen, click the **+** next to **MySQL Connections**.
3. Fill in:

| Field | Value |
|-------|--------|
| Connection Name | `AI TestPro Database` |
| Connection Method | Standard (TCP/IP) |
| Hostname | `127.0.0.1` |
| Port | `3306` |
| Username | same as Spring Boot (usually `root`) |
| Default Schema | `ai_testpro` |

4. Click **Store in Vault…** (or **Store in Keychain**) and enter your existing MySQL password.  
   **Do not invent a new password.**
5. Click **Test Connection**.
6. You should see **Successfully made the MySQL connection**.
7. Click **OK** to save.

### If Test Connection fails

- Confirm MySQL Server service is running (Windows Services → `MySQL…`).
- Confirm hostname `127.0.0.1` and port `3306`.
- Confirm you used the **same password** the app uses (`DB_PASSWORD`).
- Do not reset or change the password without approval.

---

## 3. Open the `ai_testpro` schema

1. Double-click the connection **AI TestPro Database**.
2. In the left **Navigator → Schemas**, find **`ai_testpro`**.
3. Click the schema name once, then click the refresh icon if needed.
4. Expand **`ai_testpro` → Tables**.

You should see the same table list as above.  
This is the **same** database Spring Boot uses — not a separate demo DB.

---

## 4. View all tables and structure

1. Expand any table (for example `projects`).
2. Hover / expand **Columns** to see names and types.
3. Right-click table → **Table Inspector** for indexes and foreign keys.
4. Or open a SQL tab and run:

```sql
USE ai_testpro;
SHOW TABLES;
DESCRIBE projects;
```

More ready-made queries are in:  
`database_demo_queries.sql`

---

## 5. Display stored records

1. Right-click a table (e.g. `projects`).
2. Choose **Select Rows – Limit 1000**.
3. Or run:

```sql
SELECT * FROM projects ORDER BY id;
SELECT * FROM testing_sessions ORDER BY id;
SELECT * FROM smoke_test_runs ORDER BY id;
```

**Tip for the teacher:** After each Swing action, click the **Refresh** icon in the result grid (or re-run the SELECT) so new rows appear.

---

## 6. Run SELECT queries from the demo file

1. In Workbench: **File → Open SQL Script…**
2. Open `C:\Users\dines\Projects\ai-testpro\database_demo_queries.sql`
3. Highlight **one** query block.
4. Click the lightning bolt (**Execute**).
5. Show the Result Grid.

Start with:

- `SHOW TABLES;`
- record-count `UNION ALL` query
- `SELECT … FROM projects`
- soft-deleted projects query
- smoke run + case queries

---

## 7. Demonstrate CREATE (after Workbench works)

1. Start MySQL Server (if not running).
2. Start Spring Boot backend.
3. Launch AI TestPro Swing.
4. Go to **Projects** → **New Project**.
5. Create a clearly labeled project, e.g. name starts with `Demo`.
6. Click **Save**.
7. In Workbench, refresh:

```sql
SELECT id, name, website_url, created_at, deleted_at
FROM projects
ORDER BY id DESC
LIMIT 5;
```

The new row should appear with a new `id`.

---

## 8. Demonstrate UPDATE

1. In Swing, select that project, change the name, **Save**.
2. In Workbench:

```sql
SELECT id, name, updated_at FROM projects WHERE id = <the_id>;
```

`name` and `updated_at` should change.

---

## 9. Demonstrate Soft Delete, Restore, Permanent Delete

### Soft delete

1. In Swing **Projects** or **Data Management**, use **Soft Delete**.
2. In Workbench:

```sql
SELECT id, name, deleted_at, deleted_by_id
FROM projects
WHERE id = <the_id>;
```

`deleted_at` should be **not NULL**. The row still exists.

### Restore

1. In **Data Management → Recycle Bin → Restore**.
2. Re-run the same SELECT — `deleted_at` should be **NULL** again.

### Permanent delete (demonstration records only)

1. Soft-delete first.
2. In Recycle Bin → **Permanently Delete** (type exact name twice as prompted).
3. Verify:

```sql
SELECT COUNT(*) AS still_exists FROM projects WHERE id = <the_id>;
-- Expected: 0
```

Do **not** permanently delete real coursework projects during the presentation unless intentional.

---

## 10. Generate the ER diagram (Reverse Engineer)

1. In Workbench menu: **Database → Reverse Engineer…**
2. Select connection **AI TestPro Database** → Continue.
3. Select schema **`ai_testpro`** only → Continue.
4. Select all tables (or at least `users`, `projects`, `project_members`, `requirements`, `requirement_history`, `testing_sessions`, `smoke_test_runs`, `smoke_test_run_cases`, `data_operations_log`) → Execute / Finish.
5. Workbench opens an EER diagram with PK/FK lines.

Point out:

- `projects.created_by_id` → `users.id`
- `requirements.project_id` → `projects.id`
- `testing_sessions.project_id` → `projects.id`
- `smoke_test_runs.project_id` → `projects.id`
- `smoke_test_run_cases.run_id` → `smoke_test_runs.id`

---

## 11. Suggested talking points for your teacher

1. “The Swing UI never stores projects in memory only — it calls Spring Boot REST APIs.”
2. “Spring Boot uses JPA + Flyway; tables are versioned in `flyway_schema_history`.”
3. “Workbench connects to the same host/schema as `application.yml`: `ai_testpro`.”
4. “Soft delete sets `deleted_at`; permanent delete removes the row after confirmation.”
5. “You can prove each step with these SELECT queries.”

---

## 12. Checklist before class

- [ ] MySQL Server running  
- [ ] Workbench connection **AI TestPro Database** Test Connection = success  
- [ ] Schema `ai_testpro` visible with tables  
- [ ] Spring Boot starts and `/api/data-management/verification` shows `databaseName: ai_testpro`  
- [ ] Swing app opens  
- [ ] `database_demo_queries.sql` opened in Workbench  
- [ ] Practice CREATE → refresh SELECT once  

---

## Stop here until you confirm

Please create the Workbench connection and click **Test Connection**.

Reply when it succeeds (or paste the error).  
Only after that will we insert labeled demonstration data or walk CREATE/UPDATE/DELETE live step-by-step.
