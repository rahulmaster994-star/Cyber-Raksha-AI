# SHERUU_LANGUAGE_FINISH — Entire-App Language Shift, Finish Round

Master's requirement (unchanged since 2026-12-25): when language shifts, the
ENTIRE app adapts to that language. v1.0.3 (c3af315) does NOT satisfy this:
catalog is 62 keys at 89–100% combined coverage and the audit script still
reports 172 hardcoded UI lines falling back to English. This round finishes it.
No partial credit: audit must reach 0 and coverage must be 100%.

## Baseline
- main @ c3af315, v1.0.3, catalog 62 keys (37 core + 25 extra), audit = 172.
- Preserve untracked SHERUU_DEPLOY_FIX.md. One writer: Antigravity.

## Phase 1 — Migrate ALL remaining 172 hardcoded UI lines
Files (audit counts at baseline): SafetyToolkitScreen.kt 37,
SettingsScreen.kt 27, KeypadProtectionScreen.kt 26, WebProtectionScreen.kt 21,
ComplaintAssistantScreen.kt 17, DashboardScreen.kt 16, CallProtectionScreen.kt 13,
SmsProtectionScreen.kt 6, AuthScreen.kt 5, CyberComponents.kt 2,
CyberRakshaDnsVpnService.kt 1, OnboardingScreen.kt 1.
- Every hardcoded Text("..."), contentDescription, placeholder, dialog,
  notification/alert string, error message, and accessibility label in these
  files moves into the language catalog with a stable key. Deduplicate repeats
  into shared keys; report lines migrated vs unique new keys created.
- Also sweep for hardcoded strings the audit regex may miss: string templates
  with literal English fragments, Toast/Snackbar text, notification channel
  names/descriptions, semantics labels, and strings built in ViewModels/helpers
  that reach the UI. Extend scripts/audit_hardcoded_strings.ps1 if needed so
  the audit cannot be gamed by moving literals one layer down.
- Dynamic values (numbers, names, user content, scam message text) stay as
  format placeholders inside translated templates — never concatenated English.

## Phase 2 — Translate 100%, fix core gaps too
- Every new key translated into all 24 languages (English + 22 scheduled +
  Hinglish). No English fallback entries disguised as translations.
- Fix existing core gaps: the 5–7 acronym/tab keys per language
  (tabUpiQr, tabOcr, tabAppsApk, tabEmail, tabSettings, tabSimSwap,
  lightThemeLabel) must either get real translations or be moved to the
  explicit exceptions list with written justification per key (true acronym /
  proper noun only, e.g. "UPI", "OCR", "APK", "SIM" — surrounding words like
  "Settings"/"Email"/"Light theme" are translatable and must be translated).
- Safety strings (warnings, DO NOT instructions, 1930/guardian actions) get
  extra care: simple words, no ambiguity, imperative clarity preserved.
- RTL Urdu/Sindhi/Kashmiri full mirroring; script/font rendering verified;
  no overflow/truncation regressions; elderly mode + live-simulation intact.
- Instant recompose on language switch, no restart; persisted choice;
  notifications follow the selected language.

## Phase 3 — Proof (all required)
- `scripts/audit_hardcoded_strings.ps1` output: HARDCODED_UI_LINES_REMAINING=0.
  Any remaining literal must be on the explicit exceptions list in
  LANGUAGE_COVERAGE.md with per-item justification (proper noun/acronym/
  number/URL only). Exceptions do not count as translated coverage.
- LANGUAGE_COVERAGE.md regenerated: total keys × 24 languages, 100% every
  language (exceptions listed separately, not hidden in the percentage).
- Catalog-completeness test strict over ALL keys (core + extra + new):
  fails on any missing/blank/English-fallback entry outside exceptions.
- Hindi / Kannada / Urdu-RTL switching proof on previously hardcoded screens
  (SafetyToolkit, Settings, Keypad, Web, Dashboard): test-level proof at
  minimum; screenshots if emulator/device available, else state honestly
  that screenshots were not possible and why. Never fake screenshots.

## Phase 4 — Ship v1.0.4
- versionCode 5 / versionName 1.0.4.
- Android unit tests exact count, 0 failures; backend untouched unless needed
  (state if not rerun).
- Signed dist-apk/CyberRaksha-v1.0.4.apk, same release signer
  77ccefee…aeb610 (in-place update), report size + SHA-256, READ_SMS absent.
- Commit + push code only to origin main (no force-push, no APK/keystore/
  secrets/build outputs), ls-remote verify.
- Draft docs/RELEASE_NOTES_v1.0.4.md; publish GitHub Release ONLY after
  Master's explicit approval.

## Translation-quality warning (must appear in final report)
AI/machine-assisted translations at 24-language scale will contain phrasing
errors — especially Maithili, Dogri, Bodo, Santhali, Konkani, Manipuri,
Kashmiri, Sanskrit. Native-speaker review is required before marketing
"full support" for those languages. Do not claim native-verified quality.

## Final report must include
Inventory before/after, unique new keys, total catalog keys, per-language
coverage table, audit command + output (=0), exceptions list with
justifications, exact test counts, commit hash, APK size/SHA-256/signer,
switching-proof evidence, translation-quality warning, anything deferred
with exact reason. Do not fake translations, coverage, screenshots, or
verification. If 0 cannot be reached, say so plainly with the remaining
count and reason — do not redefine done.
