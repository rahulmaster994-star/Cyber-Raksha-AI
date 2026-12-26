# Cyber Raksha AI — v1.0.4 Release Notes (Draft — Not Published Yet)

> Do **not** publish this GitHub Release until Master explicitly approves.

## What's New in v1.0.4 (`versionCode 5`)
- **All 33 Translatable Core Keys Now 100% Localized Across All 24 Languages:** Fixed the remaining translatable core words (`tabEmail`, `tabSettings`, and Hinglish `lightThemeLabel`). Only **4 true acronym tabs** (`UPI/QR`, `OCR`, `Apps/APK`, `SIM-Swap`) remain in standard Latin notation as explicit justified exceptions.
- **25 Extended Keys (`AppStringsExtra`) at 100% (25/25) Across All 24 Languages:** Covers OTP coming-soon dialog, Verify/Resend, Settings account actions, Alerts filters/actions, Auth tabs, and accessibility labels.
- **Shared Catalog Migration Across 12 Screens:** Wired `Back`, `Close`, `Dismiss`, `Alerts`, `Settings`, `Safety Toolkit`, `Call Guardian`, `Call 1930`, and `Report` actions across Call, SMS, Web, Dashboard, Keypad, Complaints, Safety Toolkit, Settings, and CyberComponents.
- **Stricter `LanguageSupportTest`:** Enforces non-English translations for all 33 translatable core keys and 100% completeness for all 25 extended keys across all 24 languages, plus Hindi/Kannada/Urdu-RTL switching checks.
- All v1.0.3 / v1.0.2 OTP fixes, v1.0.1 release-signing/hardening, Safety Toolkit, and live shields preserved.

## Translation-Quality Warning
AI/machine-assisted translations at 24-language scale will contain phrasing errors — especially in **Maithili, Dogri, Bodo, Santhali, Konkani, Manipuri, Kashmiri, and Sanskrit**. Native-speaker review is required before marketing "full support" for those languages.

## Install / Update Instructions
- **Upgrading from `v1.0.1` / `v1.0.2` / `v1.0.3`:** Install `CyberRaksha-v1.0.4.apk` directly over the existing app (same release signing key `77ccefee…aeb610`; data, settings, and language are preserved).
- **Android Requirement:** Android 8.0+ (API 26+) · `READ_SMS` remains removed.
- **SHA-256:** `2418BB21BD444CEE6B8EFBE633EA634D2925E41CC40E43F4EF26D3B3F1027BF2`
