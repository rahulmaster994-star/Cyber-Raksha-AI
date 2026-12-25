# Correction Brief #6 — sheruu watch #5
Verified: cfac982 (i18n catalog) + 94e1c80 (Three.js hero, public aggregate live-summary, admin SOC live feed) pushed, ls-remote == HEAD; backend live-feed/admin 15 passed; frontend build success.
Remaining defects:
1. Language still not entire-app: AppStrings ~30 fields consumed in limited places; most screen body text, alerts, notifications hardcoded English; several languages missing fields (fallback). Extract all user-facing strings, translate all 24, coverage % report per language, test non-English alert strings.
2. Screenshots: themed app screens + admin dashboard/tabs still missing (emulator/device; mask user data).
3. Admin runtime: tab-by-tab verification (16 tabs) not evidenced; run frontend+backend, login, load each tab, fix mismatches, report.
4. SHERUU_ADMIN_BRIEF.md has uncommitted modification; commit or revert intentionally.
Then tests/builds, commit+push, exact report. No force-push/secrets.
