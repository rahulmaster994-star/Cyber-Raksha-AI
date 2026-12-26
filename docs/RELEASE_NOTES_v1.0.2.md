# Cyber Raksha AI — v1.0.2 Release Notes (Draft — Not Published Yet)

> Do **not** publish this GitHub Release until Master explicitly approves.

## What's New in v1.0.2 (`versionCode 3`)
- **Truthful Mobile OTP Flow:** When no SMS gateway is active (`telecom_delivered=false`), the app no longer traps users on a dead-end OTP input dialog. Instead, it displays *"SMS verification is coming soon. Your number is saved; you can verify later from Settings."* with a **Continue** button.
- **Settings Verify & Resend:** Added **Verify mobile** in Settings (including entering a mobile number if none is linked) plus a **30-second Resend OTP** cooldown when SMS delivery is active.
- **In-Dialog Error Handling:** Wrong, expired, locked, or network-failed OTP checks keep the dialog open with a visible red error message instead of silently closing or proceeding as verified.
- **Backend OTP Hardening:**
  - Salted **HMAC-SHA256** hashing at rest (never plaintext) with constant-time comparison.
  - Legacy plaintext OTP rows automatically cleared on startup migration.
  - Explicit **10-minute expiry**, **3-attempt lockout**, **30-second resend cooldown**, and **5 OTPs/day** rate limit (HTTP `429`).
- All existing v1.0.1 shields, Safety Toolkit (UPI/QR, OCR, `.apk` picker, Email, Family Code Word, SIM-Swap), and 24 Indian languages preserved.

## Install / Update Instructions
- **Upgrading from `CyberRaksha-v1.0.1.apk`:** Install `CyberRaksha-v1.0.2.apk` directly over the existing app (same release signing key `77ccefee…aeb610`; data, settings, and language are preserved).
- **Upgrading from an older debug-signed APK (`CN=Android Debug`):** Uninstall once before installing `CyberRaksha-v1.0.2.apk`.
- **Android Requirement:** Android 8.0+ (API 26+) · `READ_SMS` remains removed.
- **SHA-256:** `AACC55339B9FD1B5CBCCF2186C51CFEED7CCC66C00528B3F26B0A99538336F6D`

## Honest Limitations
- Until `FAST2SMS_API_KEY` is configured on Render, SMS verification stays in **"coming soon"** mode by design.
- SMS fraud protection is **warn-only**; guardian alerts are local-device + Call/SMS intents (no remote FCM push).
- Helpline / Reporting: **1930** · `https://cybercrime.gov.in`.
