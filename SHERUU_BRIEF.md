# Brief for Antigravity Agent — Cyber Raksha (from sheruu, via Master)
Paste this into Antigravity's agent chat. Work only in this project folder.
Do not commit or push. Preserve existing uncommitted changes in android/app/build.gradle.kts and android/app/proguard-rules.pro.

Goal: implement all possible real-time scam-protection features. Block only confirmed scam calls and known phishing/malware domains. Warn loudly + interrupt for SMS, WhatsApp/Telegram, UPI/QR, APK, email, keypad-guardian cases. On-device detection first (<1s, offline-safe); backend enriches only.

Phase A: fix DNS VPN foreground service + manifest type + boot restore; truthful protection status from real permission/role/service state; local call blocklist/cache + 140/160 handling + remove display-name bypass + offline decisions + block/unblock/not-spam; backend auth + per-user scoping (history, privacy, notifications, complaints, feedback, jobs, monitoring, feed triggers); genuine bank/OTP/KYC false-positive suppression + DLT sender allowlist; keypad guardian real notification + fix missing pattern keys.
Phase B: pattern packs (investment/crypto, loan-app, utility disconnection, sextortion, refund/e-commerce, rental/ticket, tech-support/remote-access, charity) in backend + on-device; Hindi/Hinglish keywords; obfuscation normalisation; safe shortened-link expansion before URL scoring.
Phase C: UPI QR checker, APK checker, screenshot OCR/share-image scan, email paste/share checker, expanded notification apps (opt-in), explainable alerts with Call Guardian/1930/Report actions, SIM-swap guidance.

After each phase: run backend tests and Android unit tests, build APK, report files changed + exact test results + anything deferred and why. Never claim a feature works without a test/build result. sheruu will independently inspect the git diff, rerun builds/tests via SSH, and correct anything incomplete.
