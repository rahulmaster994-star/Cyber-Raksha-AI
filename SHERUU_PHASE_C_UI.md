# Phase C + UI Redesign — Go-Ahead Brief (from sheruu, via Master)
Paste into Antigravity after SHERUU_CORRECTION_2.md fixes. Do not commit or push. Preserve uncommitted build.gradle.kts + proguard-rules.pro.

## Order
1. Phase C features (functional first, each with tests):
   - UPI QR checker: camera/gallery QR decode, parse upi:// payload (payee, amount, collect vs pay), risk verdict + warn-before-pay screen. No payment blocking claims.
   - APK checker: pick APK/installed app, permissions + signer + package impersonation risk score, warn + uninstall guidance.
   - Screenshot/share-image scan: OCR (ML Kit on-device preferred) -> UnifiedRiskEngine verdict. Evaluate dependency size; document if deferred.
   - Email paste/share checker: sender/link/urgency analysis reusing backend patterns.
   - Expanded notification apps (opt-in): Instagram/Messenger/etc via existing listener, per-app toggle.
   - Explainable alerts: why flagged + DO NOT action + Call Guardian / 1930 / Report / Block / Not Spam on every HIGH/CRITICAL alert.
   - SIM-swap guidance screen + sudden no-signal checklist.
2. UI redesign "Raksha Shield" (see UI_REDESIGN_BRIEF.md): per-feature live themes (Home navy/violet+saffron shield, Calls electric blue radar, SMS violet bubbles, Chats emerald glass, Web cyan DNS orbit, Payments gold QR beam, Family warm orange heartbeat, Alerts red only critical), 3D tilting glass shield + layered depth cards + gradient mesh + spring theme morphs, live counters from real data only (blocked today, last scan, shield states), bottom nav Home/Shields/Check/Alerts/Family, elderly/reduced-motion mode (big text, Hindi labels, motion off, high contrast), dark+light.
   Assets: Lottie animations (free licence-checked) + 3dicons CC0; no Rive free splash, no Spline watermark in app. Compose Canvas/native animation, battery-safe, pause when backgrounded. No fake scores, no "100% protected".
3. Verify: backend tests, Android unit tests, assembleRelease; report exact results, files changed, deferred items with reasons. Screenshots of each themed screen for documentation.
