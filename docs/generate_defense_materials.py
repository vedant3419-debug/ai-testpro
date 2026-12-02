#!/usr/bin/env python3
"""
AI TestPro defense materials — whiteboard-focused.

Whiteboard checklist:
  1) OOP (all concepts)  2) UI  3) DB connection
  4) Clean Code / Good Application / Report (Master Thesis)
  Timing: 20–25 min Presentation + 5 min Demo + 5 min Q&A
  Extra: JUnit Test / Swing

Each OOP / Swing / Backend slide shows:
  - short CODE from the real project
  - what the code MEANS (teacher explanation)
  - WHERE it lives in the repo

Outputs:
  docs/output/AI_TestPro_Project_Report.pdf
  docs/output/AI_TestPro_Presentation.pptx
"""

from __future__ import annotations

from pathlib import Path

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN
from pptx.util import Inches, Pt, Emu
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_JUSTIFY, TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import cm
from reportlab.platypus import (
    ListFlowable,
    ListItem,
    PageBreak,
    Paragraph,
    Preformatted,
    SimpleDocTemplate,
    Spacer,
    Table,
    TableStyle,
)

OUT_DIR = Path(__file__).resolve().parent / "output"
PROJECT = "AI TestPro"
STUDENT = "Vedant Sawant"
COURSE = "Master Project / Thesis Defense"

NAVY = RGBColor(0x0B, 0x3D, 0x5C)
ACCENT = RGBColor(0x1F, 0x6F, 0x8B)
CODE_BG = RGBColor(0xF4, 0xF6, 0xF8)
DARK = RGBColor(0x22, 0x22, 0x22)
GREEN = RGBColor(0x1B, 0x7A, 0x3D)


# ---------------------------------------------------------------------------
# PDF helpers
# ---------------------------------------------------------------------------

def _pdf_styles():
    styles = getSampleStyleSheet()
    styles.add(ParagraphStyle(name="CoverTitle", parent=styles["Title"], fontSize=22, spaceAfter=12, alignment=TA_CENTER))
    styles.add(ParagraphStyle(name="CoverSub", parent=styles["Normal"], fontSize=12, alignment=TA_CENTER, spaceAfter=6))
    styles.add(ParagraphStyle(name="H1Custom", parent=styles["Heading1"], fontSize=14, spaceBefore=16, spaceAfter=8, textColor=colors.HexColor("#0B3D5C")))
    styles.add(ParagraphStyle(name="H2Custom", parent=styles["Heading2"], fontSize=12, spaceBefore=10, spaceAfter=6, textColor=colors.HexColor("#1F4E79")))
    styles.add(ParagraphStyle(name="BodyJust", parent=styles["Normal"], fontSize=10, leading=14, alignment=TA_JUSTIFY, spaceAfter=8))
    styles.add(ParagraphStyle(name="BulletBody", parent=styles["Normal"], fontSize=10, leading=13))
    styles.add(ParagraphStyle(name="SayThis", parent=styles["Normal"], fontSize=10, leading=13, textColor=colors.HexColor("#1B7A3D"), spaceAfter=6))
    styles.add(ParagraphStyle(name="CodeBlock", parent=styles["Code"], fontName="Courier", fontSize=8, leading=10, backColor=colors.HexColor("#F4F6F8"), leftIndent=4, spaceAfter=8))
    return styles


def build_pdf(path: Path) -> None:
    styles = _pdf_styles()
    doc = SimpleDocTemplate(
        str(path), pagesize=A4,
        leftMargin=2 * cm, rightMargin=2 * cm, topMargin=2 * cm, bottomMargin=2 * cm,
        title=f"{PROJECT} — Project Report", author=STUDENT,
    )
    story = []

    story.append(Spacer(1, 2.5 * cm))
    story.append(Paragraph(PROJECT, styles["CoverTitle"]))
    story.append(Paragraph("Defense Report — Code + Explanation (Master Thesis style)", styles["CoverSub"]))
    story.append(Paragraph(f"<b>Author:</b> {STUDENT}", styles["CoverSub"]))
    story.append(Paragraph(f"<b>Course:</b> {COURSE}", styles["CoverSub"]))
    story.append(Paragraph("<b>Stack:</b> Java 21 · Swing (FlatLaf) · Spring Boot · MySQL · Flyway · JUnit", styles["CoverSub"]))
    story.append(Spacer(1, 0.6 * cm))
    story.append(Paragraph(
        "This report is built for the whiteboard rubric: <b>OOP (all concepts)</b>, <b>UI / Swing</b>, "
        "<b>DB connection</b>, <b>Clean Code / Good Application / Report</b>, plus <b>JUnit</b>. "
        "For every concept: show the real project code, then explain what it means and where it is used.",
        styles["BodyJust"],
    ))
    story.append(PageBreak())

    # What is the app
    story.append(Paragraph("1. What is AI TestPro? (say this first)", styles["H1Custom"]))
    story.append(Paragraph(
        "<b>SAY:</b> AI TestPro is a desktop QA platform. Testers and developers manage projects, "
        "test cases, bugs, reports, learning content, and team chat. The Swing frontend talks to a "
        "Spring Boot REST backend. Data is stored in MySQL. Login uses password + Email OTP or SMS OTP.",
        styles["SayThis"],
    ))
    story.append(Paragraph(
        "<b>How it works:</b> Desktop UI → ApiClient HTTP → Controller → Service → Repository/JPA → MySQL. "
        "Roles (QA_TESTER / DEVELOPER) come from the database and lock the portal.",
        styles["BodyJust"],
    ))

    # Checklist
    story.append(Paragraph("2. Whiteboard checklist mapping", styles["H1Custom"]))
    data = [
        ["#", "Requirement", "Where in AI TestPro"],
        ["1", "OOP all concepts", "Bug/BaseEntity, services, Swing panels, enums, repositories"],
        ["2", "UI", "LoginFrame, MainFrame, TrackBugsPanel (Swing + FlatLaf)"],
        ["3", "DB connection", "Spring datasource + Flyway + JPA entities ↔ MySQL ai_testpro"],
        ["4", "Clean Code / Good App / Report", "Layered packages + this PDF + PPTX"],
        ["Extra", "JUnit", "BugLifecycleTest and Maven tests"],
        ["Extra", "Swing", "Entire desktop module is Swing"],
    ]
    table = Table(data, colWidths=[1.4 * cm, 4.5 * cm, 11 * cm])
    table.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), colors.HexColor("#0B3D5C")),
        ("TEXTCOLOR", (0, 0), (-1, 0), colors.white),
        ("FONTNAME", (0, 0), (-1, 0), "Helvetica-Bold"),
        ("FONTSIZE", (0, 0), (-1, -1), 8),
        ("GRID", (0, 0), (-1, -1), 0.4, colors.grey),
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("ROWBACKGROUNDS", (0, 1), (-1, -1), [colors.whitesmoke, colors.Color(0.93, 0.95, 0.98)]),
        ("LEFTPADDING", (0, 0), (-1, -1), 4),
        ("TOPPADDING", (0, 0), (-1, -1), 4),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 4),
    ]))
    story.append(table)
    story.append(PageBreak())

    # OOP sections with code
    story.append(Paragraph("3. OOP — All Concepts (highest focus)", styles["H1Custom"]))

    story.append(Paragraph("3.1 Encapsulation", styles["H2Custom"]))
    story.append(Paragraph(
        "<b>Meaning:</b> Hide internal data; change state only through methods that enforce rules.",
        styles["BodyJust"],
    ))
    story.append(Paragraph(
        "<b>SAY:</b> In Bug, status and duplicateOf are private. UI cannot set status = DUPLICATE freely. "
        "It must call markDuplicate(original), which validates the original bug and then updates both fields.",
        styles["SayThis"],
    ))
    story.append(Preformatted(
        """// Bug.java — fields private (encapsulation)
private BugStatus status = BugStatus.OPEN;
private Bug duplicateOf;

public void markDuplicate(Bug original) {
    if (original == null) throw new BusinessException("...");
    if (original == this) throw new BusinessException("cannot duplicate itself");
    this.duplicateOf = original;
    this.status = BugStatus.DUPLICATE;
}""",
        styles["CodeBlock"],
    ))
    story.append(Paragraph("<i>File:</i> backend/.../domain/Bug.java", styles["BulletBody"]))

    story.append(Paragraph("3.2 Inheritance", styles["H2Custom"]))
    story.append(Paragraph(
        "<b>Meaning:</b> A child class reuses and extends a parent class.",
        styles["BodyJust"],
    ))
    story.append(Paragraph(
        "<b>SAY:</b> Every entity inherits id, createdAt, updatedAt from BaseEntity. "
        "Bug extends BaseEntity so I do not rewrite primary-key and timestamp logic. "
        "On UI side, TrackBugsPanel extends JPanel — inheritance from Swing.",
        styles["SayThis"],
    ))
    story.append(Preformatted(
        """// BaseEntity.java
@MappedSuperclass
public abstract class BaseEntity {
    @Id @GeneratedValue private Long id;
    private Instant createdAt;
    private Instant updatedAt;
}

// Bug.java
public class Bug extends BaseEntity { ... }

// TrackBugsPanel.java (Swing)
public class TrackBugsPanel extends JPanel { ... }""",
        styles["CodeBlock"],
    ))

    story.append(Paragraph("3.3 Polymorphism", styles["H2Custom"]))
    story.append(Paragraph(
        "<b>Meaning:</b> Same operation, different behavior depending on type/channel/role.",
        styles["BodyJust"],
    ))
    story.append(Paragraph(
        "<b>SAY:</b> Login channel EMAIL vs SMS uses the same OTP flow but different delivery "
        "(Gmail SMTP vs Twilio). Roles QA_TESTER vs DEVELOPER share login but open different dashboards.",
        styles["SayThis"],
    ))
    story.append(Preformatted(
        """// AuthService — channel polymorphism
OtpChannel channel = request.getChannel() == null ? OtpChannel.EMAIL : request.getChannel();
if (channel == OtpChannel.SMS) { /* Twilio SMS */ }
else { /* Gmail SMTP email */ }

// BugStatus enum values behave differently in UI badges / filters
OPEN | IN_PROGRESS | READY_FOR_RETEST | CLOSED | DUPLICATE""",
        styles["CodeBlock"],
    ))

    story.append(Paragraph("3.4 Abstraction", styles["H2Custom"]))
    story.append(Paragraph(
        "<b>Meaning:</b> Hide complexity behind interfaces / layers; callers do not need MySQL SQL.",
        styles["BodyJust"],
    ))
    story.append(Paragraph(
        "<b>SAY:</b> BugRepository extends JpaRepository — I call findById, Spring generates SQL. "
        "Desktop ApiClient abstracts REST URLs so panels do not build HTTP manually everywhere.",
        styles["SayThis"],
    ))
    story.append(Preformatted(
        """// BugRepository.java — abstraction over MySQL
public interface BugRepository extends JpaRepository<Bug, Long> { }

// Layer: Controller → Service → Repository → MySQL
// Desktop: TrackBugsPanel → ApiClient → /api/bugs/...""",
        styles["CodeBlock"],
    ))
    story.append(PageBreak())

    # UI / Swing
    story.append(Paragraph("4. UI + Swing (Requirement 2 + Extra)", styles["H1Custom"]))
    story.append(Paragraph(
        "<b>SAY:</b> The whole frontend is Java Swing with FlatLaf theme — not a web page. "
        "LoginFrame collects role + Email/Mobile OTP. MainFrame hosts modules. "
        "Bug screens: TrackBugsPanel, BugTicketPanel — status dropdown includes Duplicate with grey badge.",
        styles["SayThis"],
    ))
    story.append(Preformatted(
        """// MainFrame extends JFrame  — top Swing window
// TrackBugsPanel extends JPanel
//   filter: All | Review | Fix | Ready for retest | Closed | Duplicate
//   button: Mark Duplicate → asks original Bug ID → API updateStatus(DUPLICATE)
// ThemeManager installs FlatLaf before windows open""",
        styles["CodeBlock"],
    ))

    # Backend + DB
    story.append(Paragraph("5. Backend + Database connection", styles["H1Custom"]))
    story.append(Paragraph(
        "<b>SAY:</b> Spring Boot on port 8080. Controllers receive JSON, Services apply business rules, "
        "Repositories persist via JPA. Flyway migrations create/upgrade MySQL schema ai_testpro "
        "(example: V32 added DUPLICATE status + duplicate_of_bug_id).",
        styles["SayThis"],
    ))
    story.append(Preformatted(
        """-- MySQL (after Flyway)
bugs.status IN (..., 'DUPLICATE')
bugs.duplicate_of_bug_id → bugs.id

-- Flow
POST /api/bugs/{id}/status  { "status":"DUPLICATE", "originalBugPublicId":"BUG-000002" }
→ BugService.updateStatus → bug.markDuplicate(original) → save → response""",
        styles["CodeBlock"],
    ))

    # Clean code
    story.append(Paragraph("6. Clean Code / Good Application / Report", styles["H1Custom"]))
    bullets = [
        "Packages: domain, dto, service, controller, repository (backend); ui, api (desktop).",
        "BusinessException + GlobalExceptionHandler for clear API errors.",
        "Secrets via environment variables (MAIL_*, TWILIO_*, DB_*) — not hardcoded in git.",
        "Useful product: projects, cases, bugs (incl. Duplicate), reports, OTP auth, Connect.",
        "This PDF + PPTX = Master Thesis style report + presentation.",
    ]
    story.append(ListFlowable([ListItem(Paragraph(b, styles["BulletBody"])) for b in bullets], bulletType="bullet", leftIndent=12))

    # JUnit
    story.append(Paragraph("7. Extra — JUnit", styles["H1Custom"]))
    story.append(Paragraph(
        "<b>SAY:</b> BugLifecycleTest proves status rules without needing the UI — open → in progress → "
        "retest → close → reopen, and Duplicate cannot point to itself.",
        styles["SayThis"],
    ))
    story.append(Preformatted(
        """@Test
void passingRetestPathCanCloseAndReopen() {
    Bug bug = new Bug(...);
    bug.markInProgress();
    bug.markReadyForRetest();
    bug.close();
    bug.reopen();
    assertEquals(BugStatus.OPEN, bug.getStatus());
}""",
        styles["CodeBlock"],
    ))
    story.append(PageBreak())

    # Problems / Q&A
    story.append(Paragraph("8. Problems faced &amp; how we overcame them (Q&amp;A gold)", styles["H1Custom"]))
    problems = [
        ("Email OTP 500 / SMTP auth", "Used Gmail App Password + MAIL_MODE=smtp; clearer BusinessException messages."),
        ("Twilio trial SMS body rejected", "Detected sms_2fa template and parse delivered code; hash that code."),
        ("Flyway checksum mismatch", "Repair / validate-on-migrate false for local; keep V32 migration for Duplicate."),
        ("Duplicate not visible in UI", "Added Mark Duplicate + filter + grey badge on Track Bugs / ticket."),
        ("Wrong user 403 on project bugs", "Permissions: reporter, assigned tester, or project developer only."),
        ("Port 8080 already in use", "Stop old Java Spring process, restart spring-boot:run."),
    ]
    for title, fix in problems:
        story.append(Paragraph(f"<b>Problem:</b> {title}", styles["BodyJust"]))
        story.append(Paragraph(f"<b>Overcome:</b> {fix}", styles["BodyJust"]))

    story.append(Paragraph("9. Likely teacher questions — short answers", styles["H1Custom"]))
    qa = [
        ("What is the app?", "Desktop QA tool: test + bug lifecycle with secure OTP login."),
        ("Where is OOP?", "Bug encapsulation; BaseEntity inheritance; EMAIL/SMS polymorphism; Repository abstraction."),
        ("Why Swing?", "Course extra points + full desktop UI control with FlatLaf."),
        ("Where is DB?", "MySQL ai_testpro; show bugs table status=DUPLICATE in Workbench."),
        ("How do frontend and backend talk?", "REST JSON over HTTP; Bearer token after OTP."),
        ("What is clean code here?", "Layers, DTOs, no secrets in source, tested domain rules."),
    ]
    for q, a in qa:
        story.append(Paragraph(f"<b>Q:</b> {q}<br/><b>A:</b> {a}", styles["BodyJust"]))

    story.append(Paragraph("10. Demo script (5 min)", styles["H1Custom"]))
    demo = [
        "Show LoginFrame → Email OTP → Tester dashboard (Swing UI).",
        "Open Track Bugs → filter Duplicate / Mark Duplicate with original Bug ID.",
        "MySQL Workbench: SELECT public_id, status, duplicate_of_bug_id FROM bugs;",
        "Optional: mvn -pl backend -Dtest=BugLifecycleTest test",
        "Point to PPT slide: Encapsulation code in Bug.markDuplicate.",
    ]
    story.append(ListFlowable([ListItem(Paragraph(d, styles["BulletBody"])) for d in demo], bulletType="1", leftIndent=12))

    story.append(Spacer(1, 0.8 * cm))
    story.append(Paragraph("— End of Report —", styles["CoverSub"]))
    doc.build(story)


# ---------------------------------------------------------------------------
# PowerPoint
# ---------------------------------------------------------------------------

def _run(p, text: str, size: int = 18, bold: bool = False, color: RGBColor | None = None, name: str = "Calibri"):
    run = p.add_run()
    run.text = text
    run.font.size = Pt(size)
    run.font.bold = bold
    run.font.color.rgb = color or NAVY
    run.font.name = name
    return run


def _set_title(slide, title: str):
    box = slide.shapes.add_textbox(Inches(0.5), Inches(0.25), Inches(9.0), Inches(0.55))
    tf = box.text_frame
    tf.paragraphs[0].clear()
    _run(tf.paragraphs[0], title, size=26, bold=True)


def _notes(slide, text: str):
    notes = slide.notes_slide.notes_text_frame
    notes.clear()
    notes.text = text


def add_title_slide(prs: Presentation, title: str, subtitle: str, notes: str = "") -> None:
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    box = slide.shapes.add_textbox(Inches(0.7), Inches(2.0), Inches(8.5), Inches(1.4))
    tf = box.text_frame
    tf.paragraphs[0].clear()
    _run(tf.paragraphs[0], title, size=36, bold=True)
    sub = slide.shapes.add_textbox(Inches(0.7), Inches(3.5), Inches(8.5), Inches(2.0))
    stf = sub.text_frame
    stf.word_wrap = True
    first = True
    for line in subtitle.split("\n"):
        p = stf.paragraphs[0] if first else stf.add_paragraph()
        first = False
        p.clear()
        _run(p, line, size=16, color=ACCENT)
    if notes:
        _notes(slide, notes)


def add_bullets(prs: Presentation, title: str, bullets: list[str], notes: str = "", footer: str = "") -> None:
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    _set_title(slide, title)
    body = slide.shapes.add_textbox(Inches(0.6), Inches(1.0), Inches(8.8), Inches(5.6))
    tf = body.text_frame
    tf.word_wrap = True
    for i, line in enumerate(bullets):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.clear()
        _run(p, "•  " + line, size=17)
        p.space_after = Pt(8)
    if footer:
        fb = slide.shapes.add_textbox(Inches(0.5), Inches(6.9), Inches(9.0), Inches(0.35))
        fb.text_frame.paragraphs[0].clear()
        _run(fb.text_frame.paragraphs[0], footer, size=11, color=ACCENT)
    if notes:
        _notes(slide, notes)


def add_code_explain_slide(
    prs: Presentation,
    title: str,
    meaning: str,
    code: str,
    say: str,
    where: str,
) -> None:
    """Code on left-ish top, explanation below — teacher-friendly."""
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    _set_title(slide, title)

    # Meaning
    mbox = slide.shapes.add_textbox(Inches(0.5), Inches(0.85), Inches(9.0), Inches(0.55))
    mtf = mbox.text_frame
    mtf.word_wrap = True
    mtf.paragraphs[0].clear()
    _run(mtf.paragraphs[0], "Meaning: ", size=14, bold=True, color=GREEN)
    _run(mtf.paragraphs[0], meaning, size=14, color=DARK)

    # Code box
    shape = slide.shapes.add_shape(
        1,  # MSO_SHAPE.RECTANGLE
        Inches(0.5), Inches(1.45), Inches(9.0), Inches(3.15),
    )
    shape.fill.solid()
    shape.fill.fore_color.rgb = CODE_BG
    shape.line.color.rgb = RGBColor(0xD0, 0xD5, 0xDD)
    cbox = slide.shapes.add_textbox(Inches(0.65), Inches(1.55), Inches(8.7), Inches(2.95))
    ctf = cbox.text_frame
    ctf.word_wrap = True
    first = True
    for line in code.split("\n"):
        p = ctf.paragraphs[0] if first else ctf.add_paragraph()
        first = False
        p.clear()
        _run(p, line, size=11, color=DARK, name="Consolas")
        p.space_after = Pt(1)

    # Say this
    sbox = slide.shapes.add_textbox(Inches(0.5), Inches(4.75), Inches(9.0), Inches(1.5))
    stf = sbox.text_frame
    stf.word_wrap = True
    stf.paragraphs[0].clear()
    _run(stf.paragraphs[0], "SAY THIS: ", size=13, bold=True, color=GREEN)
    _run(stf.paragraphs[0], say, size=13, color=NAVY)
    p2 = stf.add_paragraph()
    p2.clear()
    _run(p2, "Where: " + where, size=11, color=ACCENT)

    _notes(slide, f"MEANING: {meaning}\n\nSAY:\n{say}\n\nWHERE: {where}\n\nCODE:\n{code}")


def build_pptx(path: Path) -> None:
    prs = Presentation()
    prs.slide_width = Inches(10)
    prs.slide_height = Inches(7.5)

    add_title_slide(
        prs,
        PROJECT,
        f"{STUDENT}\nMaster Project Defense\nWhiteboard focus: OOP · UI/Swing · DB · Clean Code · JUnit\n20–25 min + 5 min Demo + 5 min Q&A",
        notes="Start: Hello, I built AI TestPro — a desktop QA platform with Swing UI, Spring Boot backend, and MySQL.",
    )

    add_bullets(
        prs,
        "Agenda (match whiteboard timing)",
        [
            "What the app is & how it works (3 min)",
            "OOP — Encapsulation, Inheritance, Polymorphism, Abstraction WITH CODE (8–10 min)",
            "UI / Swing frontend (4 min)",
            "Backend + DB connection (4 min)",
            "Clean code, JUnit extra, Duplicate feature (3 min)",
            "Live demo 5 min → Q&A: problems & solutions 5 min",
        ],
        notes="Point at whiteboard items 1–4 and Extra as you speak.",
        footer="Teacher checklist: OOP · UI · DB · Clean Code/Report · JUnit/Swing",
    )

    add_bullets(
        prs,
        "What is AI TestPro? / How does it work?",
        [
            "WHAT: Desktop app for Testers & Developers — projects, test cases, bugs, reports, Learn, Connect",
            "HOW: Swing UI → REST ApiClient → Spring Boot (:8080) → MySQL (ai_testpro)",
            "SECURITY: Password + Email OTP (Gmail) or SMS OTP (Twilio); role locked from DB",
            "BUG FLOW: Open → In Progress → Ready for Retest → Closed (+ new status Duplicate)",
            "WHY: Real QA workflow + course needs (OOP, Swing, DB, JUnit)",
        ],
        notes="SAY: This is not only a UI demo — business rules live in domain classes like Bug, and persist in MySQL.",
    )

    add_bullets(
        prs,
        "Whiteboard → project proof map",
        [
            "1 OOP → Bug, BaseEntity, AuthService channel, BugRepository, Swing panels",
            "2 UI → LoginFrame, MainFrame, TrackBugsPanel, FlatLaf ThemeManager",
            "3 DB → JPA + Flyway + MySQL Workbench (bugs.status, duplicate_of_bug_id)",
            "4 Clean Code / Good App / Report → layered packages + this deck + PDF report",
            "Extra JUnit → BugLifecycleTest | Extra Swing → entire desktop module",
        ],
        notes="Spend most time on item 1 OOP with the next 4 code slides.",
        footer="Requirement 1 is the mark booster — show code, then meaning",
    )

    # --- OOP code slides (core of presentation) ---
    add_code_explain_slide(
        prs,
        "OOP 1/4 — Encapsulation (Bug)",
        "Hide fields; change state only through methods that enforce rules.",
        "private BugStatus status = BugStatus.OPEN;\n"
        "private Bug duplicateOf;\n\n"
        "public void markDuplicate(Bug original) {\n"
        "  if (original == null) throw new BusinessException(...);\n"
        "  if (original == this) throw new BusinessException(...);\n"
        "  this.duplicateOf = original;\n"
        "  this.status = BugStatus.DUPLICATE;\n"
        "}",
        "Status is private. The UI cannot set DUPLICATE directly. It must call markDuplicate with the original bug. "
        "That is encapsulation — data + rules together.",
        "backend/src/main/java/.../domain/Bug.java",
    )

    add_code_explain_slide(
        prs,
        "OOP 2/4 — Inheritance (BaseEntity → Bug + Swing)",
        "Child reuses parent fields/behavior instead of copy-paste.",
        "@MappedSuperclass\n"
        "public abstract class BaseEntity {\n"
        "  @Id @GeneratedValue private Long id;\n"
        "  private Instant createdAt, updatedAt;\n"
        "}\n\n"
        "public class Bug extends BaseEntity { ... }\n"
        "public class TrackBugsPanel extends JPanel { ... }",
        "Bug inherits id and timestamps from BaseEntity. TrackBugsPanel inherits layout/painting from Swing JPanel. "
        "One parent, many children — inheritance in backend and frontend.",
        "BaseEntity.java · Bug.java · TrackBugsPanel.java",
    )

    add_code_explain_slide(
        prs,
        "OOP 3/4 — Polymorphism (OTP channel + roles)",
        "Same interface / flow, different runtime behavior.",
        "OtpChannel channel = request.getChannel();\n"
        "// same login pipeline, different delivery:\n"
        "if (channel == OtpChannel.SMS)  → TwilioSmsService\n"
        "else /* EMAIL */               → AppMailService (Gmail)\n\n"
        "Role QA_TESTER vs DEVELOPER → different MainFrame dashboards",
        "One login method, two channels. One app, two role UIs. That is polymorphism — behavior depends on type.",
        "AuthService.java · OtpChannel.java · MainFrame role routing",
    )

    add_code_explain_slide(
        prs,
        "OOP 4/4 — Abstraction (Repository + layers)",
        "Callers use a simple API; MySQL/SQL details stay hidden.",
        "public interface BugRepository\n"
        "        extends JpaRepository<Bug, Long> { }\n\n"
        "// Layers (abstraction boundaries):\n"
        "UI panel → ApiClient → Controller → Service → Repository → MySQL",
        "I never write SELECT in the panel. I call the repository/service. Spring abstracts JDBC/SQL. "
        "That is abstraction — hide complexity behind interfaces and layers.",
        "BugRepository.java · BugController · BugService · desktop ApiClient",
    )

    add_bullets(
        prs,
        "UI / Swing frontend (whiteboard #2 + Extra)",
        [
            "Swing windows: LoginFrame (JFrame flow) → MainFrame (role dashboard)",
            "Panels extend JPanel: TrackBugsPanel, BugTicketPanel, Reports, Learn, Connect",
            "FlatLaf ThemeManager = modern look without leaving Swing",
            "Duplicate UX: status dropdown + Mark Duplicate + grey badge + filter",
            "Frontend job: capture user action → call ApiClient → refresh table/badge",
        ],
        notes="SAY: Extra points for Swing — our entire client is Swing, not HTML. Show Track Bugs Duplicate filter live.",
        footer="Open IDE: desktop/src/main/java/.../ui/",
    )

    add_bullets(
        prs,
        "Backend + API (how server works)",
        [
            "Spring Boot REST on :8080 — Controllers accept JSON",
            "Services hold business rules (BugService.updateStatus → markDuplicate)",
            "Repositories + JPA persist entities to MySQL",
            "Auth: login → OTP challenge → verify → Bearer token",
            "Example: POST /api/bugs/{id}/status {status:DUPLICATE, originalBugPublicId}",
        ],
        notes="SAY: Backend is the brain. Frontend is the face. Database is the memory.",
    )

    add_code_explain_slide(
        prs,
        "DB connection (whiteboard #3)",
        "Java objects map to MySQL tables; Flyway versions the schema.",
        "-- table bugs (MySQL)\n"
        "status ENUM/... includes 'DUPLICATE'\n"
        "duplicate_of_bug_id BIGINT NULL  → bugs.id\n\n"
        "@Entity @Table(name=\"bugs\")\n"
        "public class Bug extends BaseEntity { ... }\n\n"
        "Flyway V32__bug_status_duplicate.sql",
        "Connection: Spring datasource + HikariCP pool to MySQL ai_testpro. "
        "Show Workbench: status DUPLICATE and linked original id — proves DB connection and persistence.",
        "application.yml + Flyway migrations + MySQL Workbench",
    )

    add_bullets(
        prs,
        "Clean Code / Good Application / Report (#4)",
        [
            "Clean: clear packages, DTOs, BusinessException handler, env-based secrets",
            "Good app: real QA workflows + OTP security + reports + Duplicate links",
            "Report: PDF project report + this PPTX (Master Thesis style)",
            "Maven multi-module: backend + desktop — separation of concerns",
            "Readable names: markDuplicate, updateBugStatus, BugLifecycleTest",
        ],
        notes="SAY: Clean code means a teacher can open Bug.java and understand rules without a tour of the whole system.",
    )

    add_code_explain_slide(
        prs,
        "Extra — JUnit Test",
        "Automated proof that domain rules work without clicking the UI.",
        "@Test\n"
        "void passingRetestPathCanCloseAndReopen() {\n"
        "  Bug bug = new Bug(...);\n"
        "  bug.markInProgress();\n"
        "  bug.markReadyForRetest();\n"
        "  bug.close();\n"
        "  bug.reopen();\n"
        "  assertEquals(BugStatus.OPEN, bug.getStatus());\n"
        "}",
        "JUnit gives extra marks. I can run mvn -pl backend -Dtest=BugLifecycleTest test "
        "and show green tests for bug lifecycle including Duplicate rules.",
        "backend/src/test/java/.../BugLifecycleTest.java",
    )

    add_bullets(
        prs,
        "Problems I faced → how I overcame them",
        [
            "Gmail SMTP 535 → use App Password, not normal Gmail password",
            "Twilio trial blocks custom SMS → use sms_2fa template + parse code",
            "Flyway checksum errors → repair / local validate settings + keep migrations",
            "Duplicate missing in UI → add filter, Mark Duplicate, grey badge, reload API fields",
            "403 Forbidden on bugs → enforce/explain role + project membership permissions",
            "Backend port busy → kill old process, restart spring-boot:run",
        ],
        notes="Teachers love honest problems + fixes. Pick 2–3 and speak slowly.",
        footer="Q&A gold — shows engineering maturity",
    )

    add_bullets(
        prs,
        "Q&A cheat sheet (5 min)",
        [
            "Q: What is the app? → Desktop QA platform (Swing + Spring + MySQL)",
            "Q: Where OOP? → Bug encapsulation, BaseEntity inheritance, OTP polymorphism, Repository abstraction",
            "Q: Where Swing? → All desktop UI panels/frames",
            "Q: Where DB? → MySQL ai_testpro; bugs.duplicate_of_bug_id",
            "Q: Frontend vs Backend? → UI actions vs REST business rules",
            "Q: How tested? → JUnit BugLifecycleTest + manual E2E OTP + Duplicate API",
        ],
        notes="If stuck: open Bug.markDuplicate or MySQL SELECT — concrete beats theory.",
    )

    add_bullets(
        prs,
        "Live demo script (5 min)",
        [
            "1) Login with Email OTP → show Swing dashboard",
            "2) Track Bugs → Mark Duplicate → enter original Bug ID → grey badge",
            "3) MySQL: SELECT public_id,status,duplicate_of_bug_id FROM bugs;",
            "4) Optional: run BugLifecycleTest in terminal",
            "5) Point back to Encapsulation slide — same method just executed",
        ],
        notes="Keep demo under 5 minutes. Prefer one happy path over many features.",
        footer="+ then 5 minutes Q&A",
    )

    add_title_slide(
        prs,
        "Thank you",
        "Questions?\nAI TestPro — OOP · Swing UI · MySQL · Clean Code · JUnit\nCode → Meaning → Where used",
        notes="End with: I can open any of the four OOP files live if you want.",
    )

    prs.save(str(path))


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    pdf_path = OUT_DIR / "AI_TestPro_Project_Report.pdf"
    pptx_path = OUT_DIR / "AI_TestPro_Presentation.pptx"
    build_pdf(pdf_path)
    try:
        build_pptx(pptx_path)
    except PermissionError:
        alt = OUT_DIR / "AI_TestPro_Presentation_DEFENSE.pptx"
        build_pptx(alt)
        pptx_path = alt
        print("NOTE: original PPTX was locked (close PowerPoint). Wrote:", alt)
    print("Created:")
    print(" ", pdf_path)
    print(" ", pptx_path)


if __name__ == "__main__":
    main()
