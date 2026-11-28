# OOP talking points for AI TestPro

Use these exact classes when the teacher asks for pillars of OOP.

## Encapsulation

- `Bug.markInProgress()`, `Bug.markResolved()`, `Bug.close()`, `Bug.reopen()` — status rules stay inside the entity.
- `TestRunResult.recordOutcome(ResultStatus, String)` — actual result + status change together.
- `UserPreference.setTheme(...)` updates `updated_at` privately.

## Abstraction

- `ReportExporter` interface + desktop PDF implementation (PDFBox) — UI asks for bytes, not PDF layout details.
- `AppMailService` — local `mail_outbox` vs SMTP without changing AuthService.

## Inheritance

- `BaseEntity` → `TestCase`, `TestRun`, `Bug`, `BugRetest`, …
- Swing: shared panel helpers / `BaseContentPanel` where present; project tabs reuse the same host patterns.

## Polymorphism

- Overridden domain transitions on `Bug` depending on current status.
- Screen `onActivated()` overrides for Dashboard / Projects / AI Generator.

## Extra syllabus items

| Concept | Example |
|---------|---------|
| Class / object | `new TestCase(...)`, `new Bug(...)` |
| Constructor | `TestCase(...)`, `UserPreference(User)` |
| Access modifiers | `private` fields + public getters; `protected` JPA no-arg constructors |
| Interface | `ReportExporter` |
| Composition | `TestRun` contains `TestRunResult` rows; `Bug` links one `TestRunResult` |
| Overloading | Multiple `Project` / DTO constructors; `TestRunResponse.summary` vs `detailed` |
| Overriding | `Bug.close()` / `reopen()` behavior; Swing `toString()` on combo items |
