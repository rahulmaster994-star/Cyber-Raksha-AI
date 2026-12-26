# SHERUU_LANGUAGE_FULL.md — Entire-App Language Shift (all 24 languages, 100%)

## Why
Master tested v1.0.2: shifting language does NOT adapt the entire app. Known defect:
only ~37 core keys are catalogued (81–100% coverage per language); ~160–181
hardcoded secondary labels/hints in Compose screens remain English. Master’s
requirement, repeated since 2026-12-25: **when language changes, the ENTIRE app
shifts** — every screen, button, dialog, alert, notification, guidance line.

Baseline: `main` @ `da79ede` (v1.0.2). Preserve untracked `SHERUU_DEPLOY_FIX.md`.
One writer: Antigravity writes, sheruu supervises/verifies. Work continuously,
phase by phase, no silent deferrals. If something cannot be translated, it goes
in the explicit exceptions list with reason — never quietly left English.

Languages (24): English, Hinglish, Hindi, Bengali, Telugu, Marathi, Tamil,
Urdu, Gujarati, Kannada, Malayalam, Odia, Punjabi, Assamese, Maithili,
Sanskrit, Nepali, Konkani, Sindhi, Dogri, Manipuri, Bodo, Santhali, Kashmiri.
RTL: Urdu, Sindhi, Kashmiri.

## Phase 1 — Exhaustive string inventory
- Inventory EVERY user-facing string in the Android app:
  - All Compose `Text("...")`, button/tab/chip labels, placeholders, hints
  - Dialogs (incl. MobileOtpDialog), snackbars/toasts, error messages
  - Notifications + explainable alerts (SMS/call/VPN/chat/share paths)
  - Onboarding, Auth, Dashboard, Shields, Call/SMS/Web/Chats/Payments/Family,
    Alerts, Settings, Safety Toolkit (UPI/QR, OCR, Apps/APK, Email, SIM-swap)
  - Accessibility `contentDescription`s and semantic labels
  - String templates with placeholders (counts, amounts, numbers, dates) —
    parameterise, never concatenate translated fragments
  - Plurals where count-dependent wording exists
- Exclude only: proper nouns (Cyber Raksha, app/brand names), numbers, URLs,
  user content (the scam message itself), developer/log strings.
- Deliverable: inventory count + `LANGUAGE_COVERAGE.md` skeleton listing every
  key, its screen, and current per-language status. Report the exact total.

## Phase 2 — Move everything into the catalog
- Every inventoried string becomes a catalog/resource key consumed via the
  existing language system (extend `AppStrings`/catalog; do not fork a second
  system). No screen may read a hardcoded English literal for UI.
- Language switch must recompose the whole UI **instantly, no app restart**,
  persist across restarts, and apply to notifications/alerts generated after
  the switch.
- RTL (ur/sd/ks): full layout mirroring, correct text alignment/direction,
  icons that imply direction mirrored where appropriate, no clipped text.
- Fonts/scripts: verify each script renders (Devanagari, Bengali, Tamil,
  Telugu, Kannada, Malayalam, Gujarati, Gurmukhi, Odia, Assamese, Perso-Arabic,
  Ol Chiki for Santhali, Meitei Mayek for Manipuri, etc.); bundle a fallback
  font only if a script demonstrably fails, report APK size impact.
- Elderly/reduced-motion mode and live-simulation themes must keep working in
  every language; long translations must wrap/scale, never overflow buttons.

## Phase 3 — Translate all 24 languages, 100% of keys
- Translate EVERY key into all 23 non-English options. Target: **100% keys in
  every language**, zero English fallthrough except the explicit exceptions
  list (proper nouns etc. from Phase 1).
- Safety-critical strings first and with extra care: scam warnings, DO NOT
  instructions, OTP guidance, guardian/1930 actions, permission explanations.
  Meaning must be unambiguous for a first-time, low-literacy user.
- Hinglish: natural Roman-script Hindi as users actually type it.
- ⚠️ Translation-quality warning (state it in the report and in
  `LANGUAGE_COVERAGE.md`): machine/AI translation at this scale will contain
  errors, especially Maithili, Dogri, Bodo, Santhali, Konkani, Manipuri,
  Kashmiri, Sanskrit. Native-speaker review is recommended before marketing
  “full support” for those languages. Do not claim native-verified quality.
- Fallback rule: missing key → English, never blank/crash — but a missing key
  at ship time is a defect to list, not an acceptable silent state.

## Phase 4 — Proof: zero-hardcoded audit + coverage table
- Grep audit over Android sources for hardcoded UI strings
  (`Text("`, `contentDescription = "`, dialog/notification literals, etc.).
  Result must be **zero** outside the explicit exceptions list; paste the
  audit command and its output summary in the report. Add the audit as a
  repeatable script/test so future strings cannot regress silently.
- `LANGUAGE_COVERAGE.md` final: table of keys × 24 languages with % per
  language (target 100% each) + exceptions list + quality warning.
- Catalog-completeness unit test that FAILS if any language is missing any
  key or if a hardcoded-string scan finds new literals.

## Phase 5 — Tests
- Android unit tests: catalog completeness (all 24 × all keys), fallback
  behaviour, RTL flags for ur/sd/ks, persistence of chosen language,
  placeholder formatting in sample languages.
- Language-switching logic proof for at least Hindi, Kannada, and Urdu (RTL):
  key resolution returns translated (non-English) strings for previously
  hardcoded screens (e.g. Settings, Safety Toolkit, alerts).
- Screenshots per language sample (Hindi/Kannada/Urdu, key screens) if an
  emulator/device is available; if not, state that honestly and rely on
  logic/audit proof — do not fake screenshots.
- Full Android test suite + backend tests if backend strings touched; exact
  counts, zero fabricated numbers.

## Phase 6 — Ship v1.0.3
- Bump `versionCode = 4`, `versionName = "1.0.3"`.
- Build signed `dist-apk/CyberRaksha-v1.0.3.apk` with the SAME release signer
  (cert SHA-256 `77ccefee…aeb610`); report size + SHA-256; in-place update
  from v1.0.2 must work. Keystore/passwords never committed or printed.
- Commit and push **code only** to GitHub `origin main` (no force-push, no
  APK/keystore/secrets/build outputs); verify with `git ls-remote`.
- Draft `docs/RELEASE_NOTES_v1.0.3.md` (full-language shift, coverage table
  summary, translation-quality/native-review note, install/update steps,
  SHA-256, signer) but **do NOT publish the GitHub Release until Master
  explicitly approves**.

## Done means
Switching to any of the 24 languages shifts the entire app — every screen,
dialog, alert, notification, and guidance line — instantly, persisted, RTL
correct, zero hardcoded UI English outside documented exceptions, coverage
table at 100% per language, tests green with exact counts, signed v1.0.3 APK
built, code pushed, release notes drafted unpublished.

## Final report must include
Inventory total, keys added, per-language coverage %, hardcoded-audit result,
exceptions list, test counts (Android + any backend), APK size/SHA-256/signer,
commit hash + ls-remote proof, screenshots or honest emulator blocker,
translation-quality warning, anything deferred with exact reason.
Do not fake translations, coverage, screenshots, or verification.
