# AI TestPro

Desktop QA toolkit for college and lab demos: manage projects, generate and run test cases, log bugs, retest, and export PDF reports — with email or SMS one-time-password sign-in.

**Typical flow:** Create project → add or generate test cases → run tests → report a bug → retest → export PDF.

## Features

- Swing desktop client with role-aware navigation (QA Tester / Developer)
- Spring Boot REST API with Flyway-managed MySQL schema
- Sign-up / login with **email OTP** or **SMS OTP** (Twilio)
- Projects, requirements, test cases, test runs, bugs, retests
- Daily execution reports, Connect workspace launcher + team chat
- Learn hub, dashboard analytics, and PDF smoke / run reports
- Optional OpenAI-compatible AI test-case generation (`AI_PROVIDER=builtin` works offline)

## Tech stack

| Layer | Technology |
|-------|------------|
| Desktop | Java 21, Swing, FlatLaf |
| Backend | Spring Boot 3.x, Spring Security, Spring Data JPA |
| Database | MySQL (`ai_testpro`), Flyway migrations |
| Auth | BCrypt passwords, Bearer sessions, hashed OTPs |
| SMS | Twilio (real SMS only — no demo OTP shortcut) |
| Email | SMTP (e.g. Gmail App Password) or local `mail_outbox` |
| PDF | Apache PDFBox (desktop) |

## Prerequisites

- JDK 21+
- Apache Maven 3.9+
- MySQL 8+ (or compatible) listening on `localhost:3306`
- (Optional) Twilio account for SMS OTP
- (Optional) Gmail App Password for email OTP

## Configure secrets locally (do not commit)

Secrets are loaded from **environment variables** or a gitignored `.env` file. Committed config only references placeholders.

1. Copy the template:

```powershell
copy .env.example .env
```

2. Edit `.env` with your MySQL password, mail settings, and Twilio values.  
   `.env` is listed in `.gitignore` and must never be committed.

3. Load into the current shell, then start the apps:

```powershell
.\scripts\load-local-env.ps1
```

Alternatively set the same names as Windows User environment variables (`DB_PASSWORD`, `TWILIO_*`, `MAIL_*`, …) so every new terminal inherits them.

Example files (safe to commit):

- [`.env.example`](.env.example)
- [`config/application-local.example.yml`](config/application-local.example.yml)
- [`docs/OTP_AUTH_SETUP.md`](docs/OTP_AUTH_SETUP.md)

### Required variables

| Variable | Purpose |
|----------|---------|
| `DB_USERNAME` / `DB_PASSWORD` | MySQL credentials |
| `TWILIO_ACCOUNT_SID` / `TWILIO_AUTH_TOKEN` / `TWILIO_FROM_NUMBER` | Real SMS OTP |
| `MAIL_MODE` | `local` (DB outbox) or `smtp` |
| `MAIL_USERNAME` / `MAIL_PASSWORD` / `MAIL_FROM` | When `MAIL_MODE=smtp` |
| `AI_PROVIDER` | `builtin` (default) or `openai` |

## Database setup

1. Start MySQL and ensure you can connect as the user in `DB_USERNAME`.
2. The backend creates / migrates schema `ai_testpro` via Flyway on startup (`createDatabaseIfNotExist=true`).
3. Inspect tables in MySQL Workbench — see [`MYSQL_WORKBENCH_DEMO.md`](MYSQL_WORKBENCH_DEMO.md).

## Run

```powershell
# From the repository root (after load-local-env.ps1 or User env is set)
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"   # adjust if needed

# Terminal 1 — API (http://localhost:8080)
mvn -pl backend spring-boot:run

# Terminal 2 — desktop UI
mvn -pl desktop exec:java
```

### OTP login (short)

1. Choose **Tester** or **Developer**.
2. Continue with **Email** or **Mobile Number**.
3. Enter password → receive 6-digit OTP (5 minutes, 3 attempts, 60s resend).
4. Verify → dashboard.

Role comes from MySQL and cannot be switched at login.

## Build / tests

```powershell
mvn -pl backend,desktop -am -DskipTests compile
mvn -pl backend test
```

## Project layout

```text
backend/     Spring Boot API, Flyway SQL, domain & services
desktop/     Swing client
config/      Example local profiles (no real secrets)
docs/        Setup guides
scripts/     Helper scripts (e.g. load-local-env.ps1)
```

## Security notes for GitHub upload

- Never commit `.env`, `application-local.yml`, IDE launch configs with passwords, or API keys.
- `backend/src/main/resources/application.yml` must only use `${DB_PASSWORD:}` and `${TWILIO_*}` style placeholders.
- Before publishing, search the tree for real passwords and tokens; rotate anything that was ever pasted into chat or terminal history.
- Prefer uploading a clean branch (e.g. `main`) with a clear commit history. See [`docs/SECRETS.md`](docs/SECRETS.md).

## License / course use

Built for academic demonstration of OOP, layered architecture, and end-to-end QA workflows.
