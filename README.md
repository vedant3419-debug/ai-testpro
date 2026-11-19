# AI TestPro

AI-Powered Test Case Generation and Software Testing Automation Platform.

**Phase 1 status:** Maven multi-module skeleton with Spring Boot backend, Swing desktop client, and MySQL connection health check.

## Stack

| Layer | Technology |
|-------|------------|
| Language | Java 21 |
| Backend | Spring Boot 3.4.5 |
| Desktop | Java Swing + FlatLaf |
| Database | MySQL |
| Build | Maven (multi-module) |

## Project structure

```text
ai-testpro/
├── pom.xml                 # Parent POM (modules + shared versions)
├── backend/                # Spring Boot REST API
│   └── src/main/java/...
└── desktop/                # Swing desktop client
    └── src/main/java/...
```

## Prerequisites

- JDK 21 (`JAVA_HOME` should point to JDK 21)
- Maven 3.9+
- MySQL Server running locally

## Database setup

1. Ensure MySQL is running (Windows service `MySQL2610` on this machine).
2. Create the database (optional — Spring can also create it via `createDatabaseIfNotExist=true`):

```sql
CREATE DATABASE IF NOT EXISTS ai_testpro CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

3. Configure credentials using **one** of these options:

**Option A — environment variables (recommended):**

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your_mysql_password"
```

**Option B — local profile file:**

```powershell
Copy-Item backend\src\main\resources\application-local.yml.example `
          backend\src\main\resources\application-local.yml
# Edit application-local.yml and set your password
```

## Build

```powershell
cd C:\Users\dines\Projects\ai-testpro
mvn clean install
```

## Run backend

```powershell
# With env vars:
mvn -pl backend spring-boot:run

# Or with local profile:
mvn -pl backend spring-boot:run "-Dspring-boot.run.profiles=local"
```

Verify in a browser: [http://localhost:8080/api/health](http://localhost:8080/api/health)

Expected JSON when healthy:

```json
{
  "status": "UP",
  "application": "AI TestPro Backend",
  "database": "UP",
  "timestamp": "..."
}
```

## Run desktop

Keep the backend running, then in a **new** terminal:

```powershell
mvn -pl desktop exec:java
```

Click **Check Backend Health** in the window.

## Phase 1 verification checklist

- [ ] `mvn clean install` succeeds
- [ ] Backend starts without datasource errors
- [ ] `/api/health` returns `"database": "UP"`
- [ ] Desktop window opens with FlatLaf look
- [ ] Desktop health button shows **UP**
