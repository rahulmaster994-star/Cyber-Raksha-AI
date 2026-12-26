# SHERUU CORRECTION 7 — App inspection defects (fix before demo)
1. Security Score % toggle-derived can show 100% with zero permissions: compute from real OS state (SMS permission, call-screening role, notification listener, VPN running) like ProtectionStatusHelper; never 100% unless all real.
2. Apply 8 per-feature themes actually (CHATS unused etc.) across screens.
3. Explainable alerts + guardian actions on SMS/call/VPN paths too, not only notifications. Fix misleading SMS "Blocked" titles (warn-only).
4. Dead features wire or remove claims: share-image handler, family code-word verification flow, synced scam numbers into call screening, settings notification toggles.
5. Add <queries> for remote-access apps + installed-app scan visibility; APK checker accept downloaded .apk file via picker.
6. Language: continue full app-wide translation beyond 37 keys.
7. Reduced-motion app-wide; accelerometer lifecycle pause.
Tests + assembleRelease + commit/push origin main, final report exact results + hash. No force-push/secrets.
