# Secrets & safe GitHub upload

## What must never be committed

- `.env` (use `.env.example` as the template only)
- `**/application-local.yml` or any file with real passwords
- IDE run / launch configs that embed `DB_PASSWORD`, `MAIL_PASSWORD`, or `TWILIO_*`
- API keys, PEM/JKS keystores, Twilio Auth Tokens, Gmail App Passwords

Committed config should only contain placeholders such as `${DB_PASSWORD:}` and `${TWILIO_AUTH_TOKEN:}`.

## Local setup checklist

1. `copy .env.example .env` and fill real values.
2. Run `.\scripts\load-local-env.ps1` (or set Windows User environment variables).
3. Start MySQL, then `mvn -pl backend spring-boot:run` and `mvn -pl desktop exec:java`.
4. Confirm `git status` does **not** list `.env`.

## Scan before upload

From the repo root (PowerShell):

```powershell
# Working tree — look for hard-coded password assignments (review hits carefully)
rg -n "password:\s*[^$\{#\s]|TWILIO_AUTH_TOKEN\s*=\s*\"[0-9a-fA-F]{20,}|MAIL_PASSWORD\s*=\s*\"[^\"]{8,}\"" `
  --glob '!target/**' --glob '!.git/**'
```

If anything real appears in a tracked file, remove it, commit the scrub, and **rotate** that credential with the provider (MySQL, Google, Twilio).

## If a secret was already committed in git history

GitHub Desktop uploads whatever history is on the branch. Removing a file in a new commit does **not** erase older commits.

Remediation options (run locally; do not share rewritten history until you are sure):

1. **Preferred for a course upload:** create a fresh orphan branch with a single clean commit (no secret history), then publish that branch:

```powershell
git checkout --orphan clean-main
git add -A
git status   # confirm .env is NOT staged
git commit -m "Initial AI TestPro release"
# Then use GitHub Desktop to publish clean-main (or rename to main)
```

2. **Rewrite existing history** (advanced): use [`git filter-repo`](https://github.com/newren/git-filter-repo) or BFG Repo-Cleaner to purge specific paths/strings, then force-push only if the remote is private and collaborators agree. Rotate every exposed secret afterward.

3. After any leak: change MySQL password, revoke/regenerate Twilio Auth Token, revoke Gmail App Password.

## Branch naming for Desktop upload

Prefer a simple branch name such as `main` or `release` when publishing. Avoid publishing temporary tool/feature branch names if you want a clean classroom repository.
