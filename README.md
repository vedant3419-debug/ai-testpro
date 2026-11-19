# AI TestPro

AI-Powered Test Case Generation and Software Testing Automation Platform.

**Current status:** Phase 1 + Phase 2 complete.

- Phase 1: Maven multi-module skeleton, Spring Boot + Swing health check
- Phase 2: Flyway schema, JPA entities, repositories, and CRUD REST APIs for users, projects, and requirements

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

## Phase 2 REST APIs

| Method | Path | Purpose |
|--------|------|---------|
| POST | `/api/users` | Create user (password stored as BCrypt hash) |
| GET | `/api/users` | List users |
| GET | `/api/users/{id}` | Get user |
| PUT | `/api/users/{id}` | Update user |
| DELETE | `/api/users/{id}` | Delete user |
| POST | `/api/projects` | Create project |
| GET | `/api/projects` | List projects (`?status=ACTIVE`) |
| GET | `/api/projects/{id}` | Get project |
| PUT | `/api/projects/{id}` | Update project |
| POST | `/api/projects/{id}/archive` | Archive project |
| DELETE | `/api/projects/{id}` | Delete project |
| GET/POST | `/api/projects/{id}/members` | List / assign members |
| DELETE | `/api/projects/{id}/members/{userId}` | Remove member |
| POST | `/api/requirements` | Create requirement |
| GET | `/api/requirements?projectId=` | List by project |
| GET | `/api/requirements/{id}` | Get requirement |
| PUT | `/api/requirements/{id}` | Update + version history |
| DELETE | `/api/requirements/{id}` | Delete requirement |
| GET | `/api/requirements/{id}/history` | Requirement history |

## Verification checklist

- [x] `mvn clean install` / backend package succeeds
- [x] Backend starts; Flyway applies `V1__init_schema.sql`
- [x] `/api/health` returns `"database": "UP"`
- [x] Desktop health button shows **UP**
- [x] User / Project / Requirement CRUD verified via API
