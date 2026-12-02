#!/usr/bin/env python3
"""SDP-style project report for AI TestPro (same section structure as PROJECT_REPORT_SDP.docx)."""

from pathlib import Path

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_LINE_SPACING
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

OUT = Path(__file__).resolve().parent / "output" / "AI_TestPro_PROJECT_REPORT.docx"
COPY = Path(r"C:\Users\dines\Downloads\software exam\AI_TestPro_PROJECT_REPORT.docx")

NAVY = RGBColor(0x0B, 0x3D, 0x5C)
ACCENT = RGBColor(0x1F, 0x4E, 0x79)


def shade(cell, hex_color: str) -> None:
    tc = cell._tc
    tcPr = tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:fill"), hex_color)
    shd.set(qn("w:val"), "clear")
    tcPr.append(shd)


def set_run(run, text, size=11, bold=False, color=None, name="Calibri", italic=False):
    run.text = text
    run.bold = bold
    run.italic = italic
    run.font.size = Pt(size)
    run.font.name = name
    run.font.color.rgb = color or RGBColor(0x22, 0x22, 0x22)


def add_para(doc, text, size=11, bold=False, color=None, align="left", space_after=8, space_before=0, italic=False):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(space_after)
    p.paragraph_format.space_before = Pt(space_before)
    p.paragraph_format.line_spacing = 1.15
    if align == "center":
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    elif align == "justify":
        p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    r = p.add_run()
    set_run(r, text, size=size, bold=bold, color=color, italic=italic)
    return p


def heading(doc, text, level=1):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(14 if level == 1 else 10)
    p.paragraph_format.space_after = Pt(6)
    r = p.add_run()
    set_run(r, text, size=16 if level == 1 else 13, bold=True, color=NAVY if level == 1 else ACCENT)
    return p


def body(doc, text):
    return add_para(doc, text, size=11, align="justify", space_after=8)


def bullet(doc, text):
    p = doc.add_paragraph(style="List Bullet")
    p.paragraph_format.space_after = Pt(3)
    if p.runs:
        p.runs[0].text = text
        p.runs[0].font.size = Pt(11)
        p.runs[0].font.name = "Calibri"
    else:
        r = p.add_run(text)
        set_run(r, text, size=11)
    return p


def add_table(doc, headers, rows, col_widths=None):
    table = doc.add_table(rows=1 + len(rows), cols=len(headers))
    table.style = "Table Grid"
    for i, h in enumerate(headers):
        cell = table.rows[0].cells[i]
        cell.text = ""
        p = cell.paragraphs[0]
        r = p.add_run(h)
        set_run(r, h, size=10, bold=True, color=RGBColor(0xFF, 0xFF, 0xFF))
        shade(cell, "0B3D5C")
    for ri, row in enumerate(rows):
        for ci, val in enumerate(row):
            cell = table.rows[ri + 1].cells[ci]
            cell.text = ""
            p = cell.paragraphs[0]
            r = p.add_run(val)
            set_run(r, val, size=10)
            if ri % 2 == 1:
                shade(cell, "F4F7FA")
    if col_widths:
        for row in table.rows:
            for i, w in enumerate(col_widths):
                row.cells[i].width = Cm(w)
    doc.add_paragraph()
    return table


def page_break(doc):
    doc.add_page_break()


def build() -> Document:
    doc = Document()
    section = doc.sections[0]
    section.top_margin = Cm(2)
    section.bottom_margin = Cm(2)
    section.left_margin = Cm(2.2)
    section.right_margin = Cm(2.2)

    # Cover
    add_para(doc, "SRH", size=14, bold=True, color=NAVY, align="center", space_after=0)
    add_para(doc, "Hochschule Heidelberg", size=12, color=ACCENT, align="center", space_after=18)
    add_para(doc, "PROJECT REPORT", size=14, bold=True, color=NAVY, align="center", space_after=2)
    add_para(doc, "Software Development Practice", size=12, color=ACCENT, align="center", space_after=16)
    add_para(doc, "AI TESTPRO", size=28, bold=True, color=NAVY, align="center", space_after=4)
    add_para(doc, "Desktop Quality-Assurance Platform", size=14, color=ACCENT, align="center", space_after=18)
    add_para(doc, "SRH University Heidelberg — Faculty of Information, Media & Design", size=11, align="center", space_after=2)
    add_para(doc, "M.Sc. Applied Computer Science", size=11, align="center", space_after=16)
    add_para(doc, "Supervised by:", size=11, bold=True, align="center", space_after=2)
    add_para(doc, "Kamellia Reshadi, Ajinkya Patil", size=11, align="center", space_after=14)
    add_para(doc, "Author:", size=11, bold=True, align="center", space_after=2)
    add_para(doc, "Vedant Sawant", size=12, align="center", space_after=6)
    add_para(doc, "Java 21  ·  Swing (FlatLaf)  ·  Spring Boot  ·  MySQL  ·  Flyway  ·  JUnit 5", size=10, italic=True, color=ACCENT, align="center")

    page_break(doc)

    heading(doc, "TABLE OF CONTENTS")
    add_table(
        doc,
        ["S.No.", "Topics", "Section"],
        [
            ["1", "INTRODUCTION", "1"],
            ["2", "PURPOSE", "2"],
            ["3", "USER ROLES & PERMISSIONS", "3"],
            ["4", "FEATURES & FUNCTIONALITIES", "4"],
            ["5", "TECHNOLOGY & APPLICATION FLOW", "5"],
            ["6", "SYSTEM CONFIGURATION", "6"],
            ["7", "SYSTEM ARCHITECTURE", "7"],
            ["8", "UI SCREENS", "8"],
            ["9", "EXECUTIVE SUMMARY", "9"],
            ["10", "REFERENCES", "10"],
        ],
        col_widths=[2.2, 11.5, 2.5],
    )

    page_break(doc)

    # 1
    heading(doc, "1. INTRODUCTION")
    body(
        doc,
        "Software teams lose time when test design, execution, defect tracking, and reporting live in separate spreadsheets, chat threads, and email. Testers record steps in one file, developers update status in another, and managers cannot see which bugs are still open, which are ready for retest, and which are duplicates of an existing ticket. After a machine restart, informal notes disappear. Shared lab computers also make a password-only login unsafe.",
    )
    body(
        doc,
        "AI TestPro is a desktop quality-assurance platform that keeps the full test lifecycle in one application. A Java Swing client is the user interface. A Spring Boot REST API applies business rules. MySQL stores projects, requirements, test cases, test runs, bugs, reports, and authentication data. Flyway migrations keep the schema reproducible. Users sign in with a password plus a one-time code sent by email (Gmail SMTP) or SMS (Twilio). The role stored in the database — QA Tester, Developer, or Administrator — decides which screens and actions are available.",
    )
    body(
        doc,
        "The product covers the course evaluation areas directly. Object-oriented design is used in the domain model (encapsulation of bug status, inheritance from a shared entity base class, polymorphism across OTP channels and user roles, and abstraction through repositories and service layers). The user interface is implemented entirely in Swing with the FlatLaf theme. The database connection is a real MySQL schema, not an in-memory substitute. JUnit 5 tests verify bug lifecycle rules, including the Duplicate status, without clicking the UI.",
    )

    # 2
    heading(doc, "2. PURPOSE")
    body(
        doc,
        "The purpose of AI TestPro is to digitize and control the tester–developer loop: plan a project, write or generate test cases, execute them, log defects, retest fixes, and report results. Four objectives guide the design.",
    )
    body(doc, "Centralization. Projects, requirements, test cases, runs, bugs, comments, daily reports, and learning content share one MySQL database (schema ai_testpro). Bug status, including Duplicate and the linked original Bug ID, is stored in the bugs table and reloaded after refresh or restart.")
    body(doc, "Operational efficiency. Repetitive QA steps are supported in the product: draft test cases (built-in generator, with an optional OpenAI-compatible provider), record run results, move a bug through Open → In Progress → Ready for Retest → Closed, and mark a ticket Duplicate of another public ID such as BUG-000002. Dashboard and report queries count statuses from the database.")
    body(doc, "Role empowerment. A QA Tester creates and executes tests and reports defects. A Developer works the assigned fix path and can update bug status, including Duplicate, when they are a project member. An Administrator manages platform-level accounts. A user cannot switch role at the login screen; the role is read from MySQL.")
    body(doc, "Governance and security. Passwords are stored as BCrypt hashes. OTP codes are hashed, expire in five minutes, allow three attempts, and can be resent after 60 seconds. After verification the API issues a Bearer session token. Secrets (database password, Gmail App Password, Twilio credentials) come from environment variables and are not committed to Git.")

    # 3
    heading(doc, "3. USER ROLES & PERMISSIONS")
    body(
        doc,
        "AI TestPro uses three roles defined by the UserRole enumeration: ADMIN, QA_TESTER, and DEVELOPER. Spring Security protects the REST API. Service methods then check project membership and ownership. The Swing client hides or disables actions the signed-in user is not allowed to perform, but the server remains the authority.",
    )
    heading(doc, "QA Tester", level=2)
    body(
        doc,
        "The QA Tester is the primary author of test work. After email or SMS OTP login, the tester opens the Tester portal and can create projects they belong to, maintain requirements and test cases, start test runs, record pass, fail, or blocked results, and raise bugs with severity, priority, steps, expected result, and actual result.",
    )
    body(
        doc,
        "On a bug they reported, or a bug assigned to them, the tester can change status, post comments, and mark the ticket Duplicate by entering the original Bug ID. They can filter the Track Bugs list by Duplicate and see a grey badge. They cannot change another user’s password or bypass project membership.",
    )
    heading(doc, "Developer", level=2)
    body(
        doc,
        "The Developer uses the same login pipeline and a Developer portal. On projects they belong to, they review bugs assigned for a fix, move work to In Progress and Ready for Retest, and can also mark a bug Duplicate of an existing ticket. Closing a bug requires a comment so the reason is recorded. Developers do not gain tester-only report authorship just by opening the desktop client; edit rights for a bug are limited to the reporter, the assigned tester, or a developer on that project.",
    )
    heading(doc, "Administrator", level=2)
    body(
        doc,
        "The Administrator is the platform operator stored with role ADMIN. Administrative actions cover user and platform records rather than day-to-day test execution. Administrators do not replace the tester or developer on a project unless they are also a member of that project. Authentication rules (hashed passwords, OTP, Bearer sessions) apply to every role.",
    )

    add_table(
        doc,
        ["Action", "QA Tester", "Developer", "Admin"],
        [
            ["Sign in with Email or SMS OTP", "Yes", "Yes", "Yes"],
            ["Create / run test cases on member projects", "Yes", "View / support", "If a project member"],
            ["Report a bug", "Yes", "Yes, on member projects", "If a project member"],
            ["Change bug status, including Duplicate", "Reporter or assigned tester", "Project developer", "If permitted by membership"],
            ["Link original Bug ID for Duplicate", "Yes, when allowed to edit", "Yes, when allowed to edit", "Same rule"],
            ["View reports and dashboard counts", "Yes", "Yes", "Yes"],
            ["Manage platform user accounts", "No", "No", "Yes"],
        ],
        col_widths=[6.2, 3.6, 3.8, 3.2],
    )

    # 4
    heading(doc, "4. FEATURES & FUNCTIONALITIES")
    body(
        doc,
        "AI TestPro is organised around one QA workflow. Each feature below is implemented in the Swing client, exposed by the REST API, and stored in MySQL.",
    )
    heading(doc, "SUMMARY", level=2)
    add_table(
        doc,
        ["Feature", "Description"],
        [
            ["Projects & requirements", "Create a project workspace and attach requirements that later link to test cases."],
            ["Test cases & AI drafts", "Write cases manually or generate drafts. Built-in generation works offline; an OpenAI-compatible provider is optional."],
            ["Test runs", "Execute cases and store PASS, FAIL, BLOCKED, or SKIPPED. SKIPPED is treated as blocked in overview charts."],
            ["Bug lifecycle", "Open, In Progress, Ready for Retest, Closed. Status changes are methods on the Bug entity, not free-form field writes."],
            ["Duplicate status", "Mark a bug Duplicate of another ticket by public ID (for example BUG-000002). Stored in status and duplicate_of_bug_id. Grey badge in the UI. Included in filters, dashboard, and bug-by-status reports."],
            ["Comments, history, links", "Threaded comments, history entries, and a DUPLICATE link record when a ticket points at the original bug."],
            ["Reports & dashboard", "KPI cards and charts for execution status and bug status, including Duplicate. PDF export for smoke and run reports (Apache PDFBox)."],
            ["Daily reports", "Testers record daily execution notes tied to project work."],
            ["Learn hub", "In-app learning content for QA practice."],
            ["Connect", "Team messaging workspace inside the desktop client."],
            ["Email & SMS OTP", "Six-digit code, five-minute lifetime, three attempts, 60-second resend. Email via SMTP or local mail outbox. SMS via Twilio."],
        ],
        col_widths=[4.5, 12.3],
    )

    heading(doc, "Project, test design, and execution", level=2)
    body(
        doc,
        "A user creates a project, adds requirements, and adds test cases with title, steps, expected result, type, and priority. Cases can also be drafted by the generator and then saved. A test run executes those cases. The latest result drives dashboard counts: Passed, Failed, Blocked, and Not Run. A failed result can be the source of a bug so the defect stays linked to the case and the run.",
    )
    heading(doc, "Bug tracking and Duplicate", level=2)
    body(
        doc,
        "A new bug starts as OPEN and receives a public identifier such as BUG-000003. Authorised users move it through the pipeline. Selecting Duplicate opens a prompt for the original Bug ID. The domain method markDuplicate rejects a missing original and rejects a bug that points at itself. The service saves the status, the foreign key duplicate_of_bug_id, and a bug link of type DUPLICATE. Reloading the ticket or restarting the application reads the same values from MySQL. Reopening a duplicate clears the link and returns the ticket to OPEN.",
    )
    heading(doc, "Reports", level=2)
    body(
        doc,
        "The overview report reads live rows. Open pipeline is Open + In Progress + Ready for Retest. The resolved card counts Resolved, Closed, and Duplicate. The bug-status chart lists Open, In Progress, Ready for Retest, Resolved, Closed, and Duplicate. The bug-by-status report uses the same status list so a duplicate is visible in analytics and not dropped from the total.",
    )
    heading(doc, "Authentication", level=2)
    body(
        doc,
        "Login collects username or email, password, portal role, and channel (EMAIL or SMS). The server checks the password hash, confirms the role matches the account, and creates an OTP challenge. Email delivery uses Gmail SMTP when MAIL_MODE is smtp, or writes the message to mail_outbox in local mode. SMS delivery uses Twilio. On a trial account, Twilio may deliver through the sms_2fa template; the server reads the code that was actually sent and stores a hash of that code. Verify OTP returns a Bearer token used on later API calls.",
    )

    # 5
    heading(doc, "5. TECHNOLOGY & APPLICATION FLOW")
    heading(doc, "Technology stack", level=2)
    add_table(
        doc,
        ["Layer", "Technology", "Role in AI TestPro"],
        [
            ["Desktop UI", "Java 21, Swing, FlatLaf", "Login, dashboards, bugs, reports. All screens are Swing panels and frames."],
            ["API", "Spring Boot 3.4, Spring Security", "REST on port 8080. Validates tokens and maps JSON to services."],
            ["Domain & services", "Java OOP, JPA entities", "Bug, Project, User, OtpChallenge. Rules live in entity methods and services."],
            ["Persistence", "Spring Data JPA, HikariCP", "Repositories hide SQL. The pool connects to MySQL."],
            ["Database", "MySQL 8, schema ai_testpro", "Tables for users, projects, bugs, OTP, mail and SMS outbox."],
            ["Migrations", "Flyway", "Versioned SQL, including V32 for Duplicate status and duplicate_of_bug_id."],
            ["Auth", "BCrypt, Bearer sessions", "Hashed passwords and hashed OTP codes."],
            ["Email / SMS", "JavaMail SMTP, Twilio", "OTP delivery. Credentials from environment variables."],
            ["PDF", "Apache PDFBox", "Export of smoke and run reports from the desktop client."],
            ["Tests", "JUnit 5, Maven", "BugLifecycleTest covers close, reopen, and Duplicate rules."],
        ],
        col_widths=[3.2, 4.6, 9.0],
    )

    heading(doc, "Object-oriented concepts used in the code", level=2)
    body(
        doc,
        "Encapsulation. Bug.status and Bug.duplicateOf are private. Callers use markDuplicate, applyTicketStatus, close, and reopen. A duplicate cannot be stored without an original bug, and a bug cannot be a duplicate of itself.",
    )
    body(
        doc,
        "Inheritance. BaseEntity is a mapped superclass with id, createdAt, and updatedAt. Bug, Project, User, and the other entities extend it, so identity and timestamps are not copied into every class. On the UI, TrackBugsPanel, BugTicketPanel, and the other screens extend JPanel, and LoginFrame and MainFrame extend JFrame.",
    )
    body(
        doc,
        "Polymorphism. The login service accepts one request and branches on OtpChannel: EMAIL uses AppMailService, SMS uses TwilioSmsService. The same desktop shell loads Tester or Developer navigation from UserRole. BugStatus values share one column and one filter control, and each value renders a different badge colour, with Duplicate in grey.",
    )
    body(
        doc,
        "Abstraction. BugRepository extends JpaRepository. Panels call BackendApiClient instead of JDBC. Controllers do not embed bug transition rules; BugService and the Bug entity do. The UI depends on the API contract, not on table layout.",
    )

    heading(doc, "Application flow — sign-in", level=2)
    bullet(doc, "User opens the Swing LoginFrame and chooses Tester or Developer.")
    bullet(doc, "User continues with Email or Mobile and submits the password.")
    bullet(doc, "POST /api/auth/login checks BCrypt password and role, then creates an OTP challenge.")
    bullet(doc, "The code is sent by Gmail SMTP or Twilio SMS.")
    bullet(doc, "POST /api/auth/otp/verify checks the hash, attempt count, and expiry, then returns a Bearer token.")
    bullet(doc, "MainFrame opens the role dashboard. Later requests send Authorization: Bearer.")

    heading(doc, "Application flow — mark Duplicate", level=2)
    bullet(doc, "Authorised user selects a bug in Track Bugs or opens the ticket Status dropdown.")
    bullet(doc, "User chooses Duplicate and enters the original public ID.")
    bullet(doc, "Desktop ApiClient calls POST /api/bugs/{id}/status with status DUPLICATE and originalBugPublicId.")
    bullet(doc, "BugService loads both bugs, calls bug.markDuplicate(original), writes a DUPLICATE link, and saves.")
    bullet(doc, "MySQL stores status = DUPLICATE and duplicate_of_bug_id. The next GET returns the same link. The badge reads Duplicate → BUG-000002.")

    heading(doc, "Security controls", level=2)
    bullet(doc, "BCrypt password hashing. Raw passwords are never stored or written to API responses.")
    bullet(doc, "OTP codes stored as hashes, with a five-minute TTL, three attempts, and a resend cooldown.")
    bullet(doc, "Bearer session after OTP. Role is taken from the user row, not from a client-side switch.")
    bullet(doc, "Project membership and bug edit checks on the server (reporter, assigned tester, or project developer).")
    bullet(doc, "Database, mail, and Twilio secrets supplied only through environment variables.")

    # 6
    heading(doc, "6. SYSTEM CONFIGURATION")
    body(
        doc,
        "Run MySQL first, then the Spring Boot API, then the Swing desktop. Flyway applies migrations when the API starts, including the Duplicate status change.",
    )
    heading(doc, "Prerequisites", level=2)
    bullet(doc, "JDK 21 or newer.")
    bullet(doc, "Apache Maven 3.9 or newer.")
    bullet(doc, "MySQL 8 (or a compatible server) on localhost:3306.")
    bullet(doc, "Optional: Gmail App Password for real email OTP (MAIL_MODE=smtp).")
    bullet(doc, "Optional: Twilio Account SID, auth token, and From number for SMS OTP.")
    heading(doc, "Step-by-step setup", level=2)
    body(doc, "1. Database. Start MySQL. The API creates the schema ai_testpro when the JDBC URL allows createDatabaseIfNotExist, then Flyway migrates tables. Inspect the result in MySQL Workbench.")
    body(doc, "2. Secrets. Copy .env.example to .env (gitignored) or set user environment variables: DB_USERNAME, DB_PASSWORD, MAIL_MODE, MAIL_USERNAME, MAIL_PASSWORD, MAIL_FROM, TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN, TWILIO_FROM_NUMBER, AI_PROVIDER. Use AI_PROVIDER=builtin for offline test-case drafts.")
    body(doc, "3. Compile and test the backend from the repository root:")
    add_para(doc, "mvn -pl backend test", size=10, italic=True, space_after=6)
    body(doc, "BugLifecycleTest is the focused JUnit class for bug status rules.")
    body(doc, "4. Start the API on port 8080:")
    add_para(doc, "mvn -pl backend spring-boot:run", size=10, italic=True, space_after=6)
    body(doc, "5. In a second terminal, start the desktop client:")
    add_para(doc, "mvn -pl desktop exec:java", size=10, italic=True, space_after=6)
    body(doc, "6. Sign in as a QA Tester or Developer that already belongs to a project. Email OTP can be read from the mailbox when SMTP is configured, or from the mail_outbox table when MAIL_MODE=local.")
    heading(doc, "Verify Duplicate persistence", level=2)
    body(doc, "After marking a bug Duplicate in the UI, run this in MySQL Workbench:")
    add_para(
        doc,
        "SELECT public_id, status, duplicate_of_bug_id FROM bugs ORDER BY id DESC;",
        size=10,
        italic=True,
        space_after=6,
    )
    body(doc, "Restart the API and the desktop client. Open the same bug. Status stays DUPLICATE and the original Bug ID is still shown. That is the persistence check required for this feature.")

    # 7
    heading(doc, "7. SYSTEM ARCHITECTURE")
    body(
        doc,
        "AI TestPro is a layered desktop system. The Swing process never opens a JDBC connection. REST controllers do not contain SQL. Status rules sit in the Bug class and BugService. Repositories and Flyway own the schema.",
    )
    heading(doc, "Figure 7.1 — Layered architecture", level=2)
    add_table(
        doc,
        ["Tier", "Module", "Responsibility"],
        [
            ["Presentation", "desktop (Swing, FlatLaf)", "LoginFrame, MainFrame, bug panels, reports, charts. Calls BackendApiClient."],
            ["API", "backend controllers", "Auth, bugs, projects, reports. JSON in and out. Bearer authentication."],
            ["Application", "services", "AuthService, BugService, AnalyticsService. Transactions and permission checks."],
            ["Domain", "JPA entities & enums", "Bug, Project, User, OtpChallenge, BugStatus, UserRole, OtpChannel."],
            ["Data access", "Spring Data repositories", "BugRepository and related interfaces extend JpaRepository."],
            ["Database", "MySQL ai_testpro", "Foreign keys, status checks, Flyway version history."],
            ["External", "Gmail SMTP, Twilio", "OTP delivery only. Not on the request path for bug reads."],
        ],
        col_widths=[3.2, 5.2, 8.4],
    )
    body(
        doc,
        "Figure 7.1 — Swing desktop and Spring Boot API on port 8080, service and domain layers, JPA repositories, MySQL, and outbound mail/SMS for OTP.",
    )

    heading(doc, "Figure 7.2 — Domain model (OOP)", level=2)
    body(
        doc,
        "BaseEntity is abstract and mapped as a superclass. Concrete entities extend it. Bug holds project, optional test case and test-run result, severity, priority, status, reporter, assigned developer, assigned tester, and duplicateOf (a many-to-one link back to Bug). BugStatus is an enum: OPEN, IN_PROGRESS, READY_FOR_RETEST, RESOLVED (kept for older rows), CLOSED, and DUPLICATE. UserRole is ADMIN, QA_TESTER, or DEVELOPER. OtpChannel is EMAIL or SMS. OtpChallenge stores the hashed code, channel, expiry, and attempt count.",
    )
    body(
        doc,
        "Figure 7.2 — Inheritance from BaseEntity; Bug encapsulation of status transitions; association from a duplicate bug to its original bug; enums for role, channel, and status.",
    )

    heading(doc, "Figure 7.3 — Main relational tables", level=2)
    add_table(
        doc,
        ["Table", "What it stores"],
        [
            ["users", "Username, email, password hash, phone, role."],
            ["projects / project_members", "Project name and which users may access it."],
            ["requirements / test_cases", "Specification and executable cases, including execution status."],
            ["test_runs / test_run_results", "An execution batch and each case outcome."],
            ["bugs", "Title, severity, priority, status, public_id, duplicate_of_bug_id."],
            ["bug_links / bug_comments / bug_history", "DUPLICATE link, discussion, and field-change audit."],
            ["otp_challenges", "Pending login OTP (hashed), channel, expiry, attempts."],
            ["auth_sessions", "Bearer session after a successful OTP verify."],
            ["mail_outbox / sms_outbox", "Delivery log for email and SMS OTP."],
        ],
        col_widths=[6.5, 10.3],
    )
    body(
        doc,
        "Figure 7.3 — Schema ai_testpro. Flyway script V32 adds DUPLICATE to the bug status check and the duplicate_of_bug_id column.",
    )

    heading(doc, "Figure 7.4 — Duplicate sequence", level=2)
    bullet(doc, "TrackBugsPanel or BugTicketPanel collects the original public ID.")
    bullet(doc, "BackendApiClient posts the status change with the Bearer token.")
    bullet(doc, "BugController parses DUPLICATE and passes the original id to BugService.")
    bullet(doc, "BugService loads the original bug in the same project and calls markDuplicate.")
    bullet(doc, "JPA flushes status, duplicate_of_bug_id, history, and the bug link.")
    bullet(doc, "The response DTO includes duplicateOfPublicId. The panel paints the grey badge.")
    body(
        doc,
        "Figure 7.4 — Sequence from the Swing action to MySQL and back. The same path is what a refresh uses: GET bug by id returns the stored Duplicate link.",
    )

    # 8
    heading(doc, "8. UI SCREENS")
    body(
        doc,
        "The client is a Swing desktop application themed with FlatLaf. Screens below are the ones to capture for the report. Paste a screenshot above each caption.",
    )
    screens = [
        ("Figure 8.1 — Sign-in (LoginFrame)",
         "Portal choice (Tester or Developer), Continue with Email or Mobile, password, then the six-digit OTP step. Role cannot be switched away from the account role stored in MySQL."),
        ("Figure 8.2 — Main dashboard (MainFrame / DashboardPanel)",
         "Role home after OTP. Entry points to projects, test work, bugs, reports, Learn, and Connect."),
        ("Figure 8.3 — Projects (ProjectsPanel)",
         "Project list and workspace. Membership decides which projects return data from the API."),
        ("Figure 8.4 — Test cases (ProjectTestCasesPanel / GenerateDraftsPanel)",
         "Manual cases and generated drafts, with steps and expected results, ready to be executed."),
        ("Figure 8.5 — Test runs (ProjectTestRunsPanel)",
         "Run results: pass, fail, blocked. A failed result can lead to a bug."),
        ("Figure 8.6 — Track Bugs (TrackBugsPanel)",
         "Filter: All, Review, Fix, Ready for retest, Closed, Duplicate. Mark Duplicate asks for the original Bug ID. Duplicate rows use a grey badge."),
        ("Figure 8.7 — Bug ticket (BugTicketPanel)",
         "Status dropdown includes Open, In Progress, Ready for Retest, Closed, and Duplicate. When Duplicate is selected the badge shows Duplicate → original public ID. Edit rights follow reporter, assigned tester, or project developer."),
        ("Figure 8.8 — Reports (ReportsAnalyticsPanel)",
         "Execution chart and bug-status chart. Duplicate appears as its own slice and is included in the resolved total together with Resolved and Closed."),
        ("Figure 8.9 — Learn and Connect",
         "Learn hub for QA material, and Connect for team messages, both inside the same desktop shell."),
    ]
    for title, text in screens:
        heading(doc, title, level=2)
        body(doc, text)
        add_para(doc, "[ Insert screenshot here ]", size=10, italic=True, color=ACCENT, space_after=8)

    # 9
    heading(doc, "9. EXECUTIVE SUMMARY")
    body(
        doc,
        "AI TestPro is a desktop quality-assurance platform for testers and developers. It replaces scattered spreadsheets with one Swing application, a Spring Boot API, and a MySQL database. Users manage projects, requirements, test cases, test runs, bugs, daily reports, learning content, and team chat. Sign-in requires a password and a one-time code by email or SMS. Roles are stored in the database and enforced again on the server.",
    )
    body(
        doc,
        "The implementation matches the course criteria. Object-oriented design appears in encapsulated bug transitions, inheritance from BaseEntity and from Swing containers, polymorphic OTP delivery and role-based navigation, and repository abstraction over SQL. The interface is Swing with FlatLaf, which also covers the Swing extra requirement. The database connection is Flyway-managed MySQL, demonstrated by a Duplicate bug that still shows the original Bug ID after a restart. JUnit 5 tests in BugLifecycleTest lock those status rules. Secrets stay in environment variables. The result is a small but complete QA system that can be demonstrated live: log in, mark a bug Duplicate, and show the same row in MySQL Workbench.",
    )

    # 10
    heading(doc, "10. REFERENCES")
    refs = [
        "Project source: AI TestPro repository (backend and desktop Maven modules).",
        "https://www.oracle.com/java/technologies/javase/jdk21-archive-downloads.html",
        "https://spring.io/projects/spring-boot",
        "https://docs.spring.io/spring-security/reference/",
        "https://docs.spring.io/spring-data/jpa/reference/",
        "https://dev.mysql.com/doc/",
        "https://documentation.red-gate.com/fd  (Flyway)",
        "https://www.formdev.com/flatlaf/  (FlatLaf Swing look and feel)",
        "https://docs.oracle.com/javase/tutorial/uiswing/  (Java Swing)",
        "https://www.twilio.com/docs/messaging  (SMS OTP)",
        "https://support.google.com/accounts/answer/185833  (Gmail App Passwords)",
        "https://junit.org/junit5/docs/current/user-guide/",
        "https://pdfbox.apache.org/",
    ]
    for ref in refs:
        bullet(doc, ref)

    return doc


def main() -> None:
    doc = build()
    OUT.parent.mkdir(parents=True, exist_ok=True)
    doc.save(OUT)
    print("Wrote", OUT)
    try:
        COPY.parent.mkdir(parents=True, exist_ok=True)
        doc.save(COPY)
        print("Wrote", COPY)
    except OSError as exc:
        print("Could not copy to Downloads:", exc)


if __name__ == "__main__":
    main()
