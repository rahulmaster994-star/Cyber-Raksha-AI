# SHERUU OTP FIX — Cyber Raksha mobile OTP verification

Master reported 2026-12-26: "otp verification is not working" after installing
CyberRaksha-v1.0.1.apk. Implement this fully, continuously, in one run.
Antigravity writes, sheruu supervises. Do not fake delivery, tests, signing,
or runtime results.

## Root cause already verified by sheruu (do not re-litigate, fix it)

- Backend `backend/app/services/otp_service.py` only sends a real SMS if
  `FAST2SMS_API_KEY` (or Twilio creds) is set in the server environment
  (`backend/app/core/config.py:60`). Render has no such key, so
  `_dispatch_telecom_sms` returns `telecom_delivered=false`
  (`AWAITING_TELECOM_GATEWAY_CONFIG`) and no SMS ever reaches the phone.
- Android `AuthScreen.kt` (~line 300-316) reads `telecom_delivered` but shows
  the OTP entry dialog either way, so the user waits for an SMS that cannot
  arrive and is stuck at a dead-end prompt.
- Wrong OTP (`AuthScreen.kt` ~line 412-420) closes the dialog and sets an
  error behind it, so the user cannot retry in place and may proceed
  unverified without understanding what happened.
- OTP is stored in plaintext: `user.mobile_otp = otp`
  (`otp_service.py:138`, column `mobile_otp String(10)` in
  `backend/app/models/user.py:22`), compared with plain `!=`.
- Settings shows "Pending OTP Verification" (`SettingsScreen.kt:518-519`)
  but offers no way to verify or resend from Settings.
- Existing good behaviour to keep: 6-digit cryptographic OTP, 10-minute
  expiry (`OTP_EXPIRY_MINUTES=10`), max 3 attempts (`OTP_MAX_ATTEMPTS=3`),
  masked mobile in logs, honest `telecom_delivered` flag in
  `POST /api/v1/auth/send-mobile-otp` response.

## Phase 1 — Interim UX: never trap the user (Android)

In `AuthScreen.kt` and any other OTP entry point:

1. If `telecom_delivered == false` (or the send call fails / response is
   missing the flag): do NOT show the OTP entry field at all. Show a clear,
   calm message instead, e.g. "SMS verification is coming soon. Your number
   is saved; you can verify later from Settings." with a single
   **Continue** button that proceeds into the app. No dead end, no fake
   "OTP sent" claim, no countdown pretending an SMS is coming.
2. If `telecom_delivered == true`: show the OTP dialog as today, with
   masked number, expiry note ("valid for 10 minutes"), attempts remaining
   after a wrong entry, and a **Resend OTP** action (see Phase 2) with a
   sensible cooldown (e.g. 30s) and disabled state while sending.
3. Wrong/expired/locked OTP: keep the dialog OPEN, show the backend error
   message visibly inside the dialog (red, readable, not behind it), clear
   or keep the input sensibly, and do NOT proceed into the app as verified.
   Only a successful verify, or an explicit user choice on the
   coming-soon/skip path, closes the dialog. Network failure also keeps
   the dialog open with a retryable error.
4. Verified state must be truthful everywhere: `isMobileVerified` in
   AppPreferences / Settings / profile only becomes true after a real
   successful `verify-mobile-otp` response. The coming-soon Continue path
   leaves it false / "Pending OTP Verification".

## Phase 2 — Settings: Verify mobile + resend (Android)

In `SettingsScreen.kt` account section (near Mobile (+91) / Mobile Status):

1. If mobile is linked but not verified: show a **Verify mobile** button.
   Tapping it calls `send-mobile-otp` and then follows exactly the Phase 1
   rules: delivered → OTP dialog with resend; not delivered → coming-soon
   message, no OTP field, no fake claim.
2. If no mobile is linked: allow entering a mobile number and starting the
   same flow (validate Indian mobile format client-side, reuse existing
   normalisation expectations; backend remains source of truth).
3. If already verified: show verified state, no verify button (changing
   number, if supported, resets verified state — do not silently keep a
   verified badge for a new number).
4. Resend: available in the OTP dialog and rate-limit friendly — cooldown
   timer, max resends handled by backend response, backend error shown
   in-dialog. Resend must request a fresh OTP (old code invalidated by
   backend overwrite) and reset the attempts display per backend response.

## Phase 3 — Backend: hash OTP at rest, clear attempts/expiry

In `backend/app/services/otp_service.py`, `backend/app/models/user.py`,
`backend/app/api/routes/auth.py`, `backend/app/schemas/auth.py` as needed:

1. Never store the plaintext OTP. Store a salted hash (e.g. HMAC-SHA256
   with a server secret from env, or PBKDF2 consistent with existing auth
   utils) plus expiry and attempts. Widen/rename the column as needed with
   a non-destructive migration path for existing SQLite/PostgreSQL rows
   (existing plaintext rows must not verify after upgrade — clear them).
   Compare using constant-time comparison (`hmac.compare_digest`).
2. Keep and make explicit: 10-minute expiry, max 3 attempts, then OTP is
   invalidated and user must request a new one; expired OTP invalidated;
   successful verify clears hash/expiry/attempts and sets
   `is_mobile_verified=true`. Error messages state attempts remaining /
   expired / locked clearly, without leaking whether a code was close.
3. `send-mobile-otp` response keeps `telecom_delivered` truthful and adds
   whatever the app needs (expiry minutes, attempts allowed, resend
   cooldown) without ever returning the OTP itself in any response, log,
   or error. Audit logs: masked mobile only, never the code.
4. Rate limiting: keep/strengthen per-user send limits (cooldown between
   sends, daily cap) so resend cannot be abused for SMS flooding once a
   gateway key exists. Return a clear 429-style error the app displays.
5. Fast2SMS path stays env-driven: `FAST2SMS_API_KEY` read from environment
   only. Never commit a key, never hardcode one, never print one. If the
   gateway returns an error, `telecom_delivered=false` with honest channel
   status — the app then shows the coming-soon path, not an OTP field.

## Phase 4 — Fast2SMS setup instructions (docs, for Master)

Add/update a short doc (e.g. `OTP_SMS_SETUP.md` in repo root or docs/):

1. Create a Fast2SMS account, complete sender/DLT requirements Fast2SMS
   asks for OTP route, buy minimal credits, copy the API key.
2. On Render: service `cyberraksha-backend` → Environment → add
   `FAST2SMS_API_KEY` = the key → save (triggers redeploy). Never put the
   key in GitHub, the APK, screenshots, or chat.
3. After redeploy, test: app → Settings → Verify mobile → SMS should
   arrive; backend response `telecom_delivered=true`. If SMS does not
   arrive, check Render logs for `FAST2SMS_FAILED` status code (masked
   number only) and Fast2SMS dashboard delivery report.
4. Note cost/DLT reality honestly: until this is done, the app shows
   "SMS verification coming soon" and users continue unverified — by
   design, not a bug.

## Phase 5 — Tests (Android + backend)

1. Backend tests (pytest, extend existing auth/OTP tests):
   - send without gateway key → `telecom_delivered=false`, OTP not in
     response/logs, hash stored (stored value != plaintext code);
   - verify correct code → success, verified flag set, OTP cleared;
   - wrong code → attempts decrement, error states remaining, code still
     usable until limit; 3 wrong → locked/invalidated;
   - expired code → rejected and invalidated;
   - resend → new code replaces old (old code rejected);
   - rate limit / cooldown enforced.
   Mock the Fast2SMS HTTP call for the delivered=true path; never call the
   real gateway in tests.
2. Android unit tests for the OTP UI state logic (extract pure logic if
   needed): delivered=false → coming-soon state, no OTP field state;
   delivered=true → entry state; wrong OTP → dialog stays open with error;
   success → verified; resend cooldown state.
3. Run full backend suite and Android unit tests; report exact counts.
   Use the temp-mirror build route if OneDrive locks Gradle
   (`%LOCALAPPDATA%\Temp\cyberraksha_android_build`), as before.

## Phase 6 — Version bump, signed APK, commit/push

1. Bump `versionCode` 2 → 3, `versionName` "1.0.1" → "1.0.2" in
   `android/app/build.gradle.kts`. Release signing stays as-is (private
   keystore outside repo, `keystore.properties` git-ignored, build fails
   loudly if missing, never debug fallback). Never commit keystore,
   passwords, APK, or secrets.
2. `assembleRelease`; place final APK at
   `dist-apk/CyberRaksha-v1.0.2.apk`; report exact size and SHA-256 and
   signer fingerprint (must match v1.0.1 signer
   `77ccefee…aeb610` so users can update in place). Verify with
   apksigner/aapt2 (version, READ_SMS still absent).
3. Commit code + docs only, push to GitHub `origin main`, no force-push,
   verify `git ls-remote`. Preserve untracked `SHERUU_DEPLOY_FIX.md`.
4. GitHub Release v1.0.2: prepare release notes (OTP fix, coming-soon UX,
   Settings verify/resend, hash-at-rest, install/update instructions,
   SHA-256) but publish ONLY after Master's explicit approval — sheruu
   will confirm with Master first. Do not publish in this run unless the
   paste prompt says Master already approved.
5. Backend deploy note: Render auto-deploys backend from main if wired;
   verify live `send-mobile-otp` behaviour after push (unauthenticated
   must reject; do not create test accounts on production without need).
   Report exactly what was verified live vs only locally.

## Final report required

Exact test counts (backend + Android), APK size/SHA-256/signer, commit hash
+ ls-remote proof, files changed, live verification evidence, Fast2SMS
setup steps summary for Master, and anything deferred with exact reason.
Do not fake SMS delivery: until Master adds `FAST2SMS_API_KEY` on Render,
the correct user experience is the coming-soon Continue path.
