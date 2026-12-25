# SHERUU ADDENDUM — Remaining Features Only (after master brief completes)
Implement only these additions, real-time, with tests, then full backend tests + Android unit tests + assembleRelease and one final report. No UI redesign/themes/3D. Do not commit or push.
1. Heuristic suspicious-domain alert + optional strict block mode in DNS shield.
2. Installed fake-bank/loan app scan.
3. Remote-access app detection: AnyDesk/TeamViewer/etc installed or active during suspicious call/SMS -> loud warning.
4. Synced threat lists (domains/numbers/patterns) persisted on-device for offline blocking.
5. Clipboard UPI-ID check prompt.
6. Family code word setup + callback verification guidance.
7. Basic Kannada/Tamil/Telugu scam keywords alongside Hindi/Hinglish, backend + Android.
8. Verify browser extension link warnings work against backend; fix if broken.
9. Remote guardian alert via backend device-token/FCM if plumbing exists; otherwise honest local-only labelling + guardian call/SMS intent fallback.
10. Screenshot OCR + camera/gallery QR decoder (ML Kit/CameraX or equivalent): master run deferred these for APK size; implement them now — APK may grow, keep it lean (prefer ML Kit unbundled/on-demand or bundled if needed) and report final APK size. Wire OCR text -> UnifiedRiskEngine and QR decode -> UpiQrChecker, reachable from SafetyToolkitScreen.
