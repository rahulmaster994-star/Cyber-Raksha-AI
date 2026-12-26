# Cyber Raksha AI — v1.0.3 Release Notes (Draft — Not Published Yet)

> Do **not** publish this GitHub Release until Master explicitly approves.

## What's New in v1.0.3 (`versionCode 4`)
- **Expanded 24-Language Catalog (62 Keys Total):**
  - Core **37 keys**: 81%–100% translated across all 24 languages (English + Hinglish + 22 Eighth-Schedule Indian languages).
  - New **25 extended keys** (`AppStringsExtra`): **100% complete (25/25)** across all 24 languages covering OTP coming-soon dialog, Verify/Resend actions, Settings account actions, Alerts filters/actions, Auth tabs, and accessibility labels.
  - Instant recomposition without app restart; strict RTL mirroring for **Urdu (`ur`)**, **Sindhi (`sd`)**, and **Kashmiri (`ks`)**.
  - Added repeatable hardcoded-string audit script (`scripts/audit_hardcoded_strings.ps1`) and strict catalog-completeness unit tests.
- All v1.0.2 OTP fixes, v1.0.1 release-signing/hardening, Safety Toolkit, and live shields preserved.

## Translation-Quality Warning
AI/machine-assisted translations at 24-language scale may contain phrasing errors—especially in **Maithili, Dogri, Bodo, Santhali, Konkani, Manipuri, Kashmiri, and Sanskrit**. Native-speaker review is recommended before marketing full native support for those languages.

## Install / Update Instructions
- **Upgrading from `CyberRaksha-v1.0.2.apk` or `v1.0.1`:** Install `CyberRaksha-v1.0.3.apk` directly over the existing app (same release signing key `77ccefee…aeb610`; data, settings, and language are preserved).
- **Android Requirement:** Android 8.0+ (API 26+) · `READ_SMS` remains removed.
- **SHA-256:** `A46AEDBDBFBA8C385EC08698F7BA4DAE11A40356AD0C211E1E2E56683CBD1D73`
