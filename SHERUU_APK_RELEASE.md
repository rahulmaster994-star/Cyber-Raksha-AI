# SHERUU_APK_RELEASE ΓÇö Cyber Raksha APK distribution readiness

Master's instruction (2026-12-26): for users it is ONLY the app. Focus the
APK. After all features are functional, live, and operational, we share the
APK to users to install. This brief makes the APK safe and honest to share.

One continuous run, phase by phase, do not stop between phases. Done =
wired, reachable, and covered by a check. Report exact results; never claim
a state you did not verify (code / wired / tests / built / signed /
installed / runtime-tested / shared are separate states). Do not fake
runtime, signing, or live-backend results.

## Baseline (recorded by sheruu before this brief)
- Branch `main`, HEAD `9f809f7` (correction 8), pushed to origin.
- Only uncommitted item: untracked `SHERUU_DEPLOY_FIX.md` ΓÇö preserve it,
  do not delete; state in the report whether you committed it or left it.
- Android 81/81 unit tests; last release APK 3,016,638 bytes.
- Package `com.cyberraksha.ai`, versionName 1.0.0, versionCode 1,
  minSdk 26, targetSdk/compileSdk 36 (per APK inspection 2026-12-25).
- **Release APK is currently signed with the Android Debug certificate**
  (CN=Android Debug) ΓÇö fine for Master's own phone, NOT acceptable for
  sharing to users. Switching signing keys later means existing installs
  cannot update in place, so the private release key must be created NOW,
  before the first user install.
- Known APK issues from inspection (verify current state, fix if still
  present): `allowBackup=true`, unused `READ_SMS`, versionCode still 1.
  (VPN foreground-service type and boot receiver were fixed in Phase A ΓÇö
  confirm in the built APK, do not assume.)
- Backend baked in: `https://cyberraksha-backend.onrender.com` ΓÇö live
  public summary verified 200, admin feed 401 unauthenticated (2026-12-26).
- Translation: 37 core keys at 81ΓÇô86% across 24 languages; ~160ΓÇô181
  hardcoded secondary labels still fall back to English (correction 8).
- One pre-existing backend test failure:
  `test_admin_feedback_review_workflow` in `test_pilot_validation.py`.
- No Android Emulator/AVD on this laptop; `adb devices` empty. Emulator
  download was too slow last round (~50 KB/s, cancelled).
- Remote guardian push (FCM) is NOT implemented ΓÇö guardian alerts are
  local-device + Call/SMS Guardian intents only. UI must say so honestly.

## Boundaries
- Commit + push CODE ONLY to `origin main` at the end (Master approved).
  No force-push. **Never commit: APK/AAB files, keystore files,
  keystore passwords, signing config with real passwords, `.env`,
  build outputs, secrets.** Verify with `git status` + committed-tree
  listing in the report.
- Do NOT publish anything yet: no GitHub Release, no website download
  link, no Play Store upload. This round produces a share-ready APK +
  report; Master decides hosting after seeing the report.
- Preserve all existing features. No UI redesign in this round beyond
  onboarding truthfulness fixes in Phase 3.
- If a step needs Master's login/decision, finish everything else first,
  then report the exact single step he must do.

---

## Phase 1 ΓÇö Release signing (private keystore, done securely)
Goal: users install an APK signed with Master's own private release key,
and future updates install over it.

1. Generate a private release keystore ON THIS LAPTOP with `keytool`
   (RSA 2048+, validity 25+ years, alias e.g. `cyberraksha-release`),
   stored OUTSIDE the repo tree (e.g. `C:\Users\RAHUL\keys\`), never in
   the project folder, never committed.
2. Passwords: read from a local, git-excluded config
   (`keystore.properties` in repo root or `~/.gradle/gradle.properties`)
   that is listed in `.gitignore`. Commit only a
   `keystore.properties.example` template with placeholder values.
   Never print passwords in the report, logs, or commit messages.
   If Master has not yet chosen passwords, generate strong random ones,
   store them ONLY in that local config, and flag in the report:
   "Master must back up keystore + passwords" (see step 4).
3. Wire `signingConfigs.release` in `android/app/build.gradle.kts` to
   that config; release build type must use it. Remove any
   `signingConfig = debug` from release. Debug builds may keep debug
   signing. Build must fail clearly (not silently fall back to debug)
   if the keystore config is missing.
4. Document in the report (and a short `docs/RELEASE_SIGNING.md` in
   repo, no secrets): keystore location, alias, certificate SHA-256
   fingerprint, and the backup warning in plain words ΓÇö **if the
   keystore or its password is lost, the app can never be updated for
   existing users; they would have to uninstall and reinstall.** Master
   must copy the keystore file + passwords to a safe place (pen drive /
   password manager) ΓÇö exact step listed for him.
5. Version bump for first user release: versionName `1.0.0` ΓåÆ
   keep or bump to `1.0.1` if any code changes in this round;
   versionCode 1 ΓåÆ 2 (must increase; every future shared APK increments
   versionCode, versionName follows semver). State final values.
6. Prove signing: `apksigner verify --verbose --print-certs` on the
   final APK ΓÇö signer must NOT be CN=Android Debug; report cert
   SHA-256 fingerprint + signature schemes (v2/v3).

## Phase 2 ΓÇö APK audit (what users actually receive)
Inspect the FINAL signed APK (aapt2/apksigner/dex listing), not just
source. Report each item with evidence; fix defects found.

1. Identity: package, versionName/versionCode, minSdk (26 = Android 8+;
   state which users are excluded), targetSdk/compileSdk.
2. Permissions: list every permission in the APK; justify each in one
   line (which shield needs it). Remove unused ones ΓÇö specifically
   verify `READ_SMS` (unused per inspection; remove unless a real
   feature needs it) and re-check `READ_PHONE_STATE`, `WAKE_LOCK`,
   `FOREGROUND_SERVICE*` types. Flag restricted permissions
   (SMS/call/notification-listener/VPN) and the exact user-facing
   reason for each ΓÇö needed for install trust and any future Play
   declaration.
3. `allowBackup`: set `false` (or define backup rules excluding
   sensitive data) ΓÇö scam history/alerts must not silently back up.
   Justify the choice in the report.
4. Cleartext: confirm no cleartext traffic allowed
   (`usesCleartextTraffic=false` / network security config), all
   backend traffic HTTPS.
5. Backend URL baked in = production Render URL; verify it answers
   live (public summary 200) from the report run; confirm no
   localhost/dev URLs, no admin keys, no secrets in the APK
   (grep dex/resources for key-like strings, report method + result).
6. Components in APK: SMS receiver, call-screening service,
   notification listener, DNS VPN service (foregroundServiceType
   present), boot receiver, share targets (text + image), WorkManager.
   Exported flags correct per component.
7. Size: final APK bytes; if >10 MB, explain why. Note ML Kit models
   are unbundled (download on first use via Play Services) ΓÇö user
   impact stated honestly.
8. Install/upgrade path: fresh install works; upgrade from previous
   versionCode with same key preserves data/settings/language;
   note the one-time break: anyone who installed the old debug-signed
   APK must uninstall before installing this release-signed one.

## Phase 3 ΓÇö First-run experience (a new user, alone, no help)
1. Onboarding permission flow: each permission asked with a plain-
   language reason BEFORE the system prompt (SMS, call screening role,
   notification access, VPN consent, notifications). Skipping must be
   possible; dashboard posture must then truthfully show Action Needed /
   partial protection ΓÇö never fake "Protected" (security score from
   real OS state, already fixed; re-verify in this build).
2. Core shields operational checklist ΓÇö define and verify the exact
   set a user must enable for "fully protected": SMS shield, call
   screening, chat notification shield, DNS web shield, plus optional
   toolkit checks. In-app status for each must reflect real OS state.
3. First-run defaults safe: strict DNS block OFF by default (warn
   first), opt-in Gmail/Outlook/Instagram scanning OFF by default,
   sound OFF, language picker reachable in onboarding or first
   settings visit, elderly/reduced-motion mode reachable.
4. No dead ends: every button on onboarding/dashboard/settings does
   something real or is removed/honestly labelled. Guardian features
   labelled local-only (no FCM) wherever a user could believe a
   remote alert was sent.
5. Privacy wording in-app matches reality: what stays on device, what
   goes to backend, how to delete history. No "100% protected",
   no "blocks all scams" claims anywhere in UI.

## Phase 4 ΓÇö Runtime verification (install it like a user)
Unit tests are not enough for sharing. In priority order:
1. If an emulator can be installed in reasonable time (retry
   sdkmanager; previous download was ~50 KB/s ΓÇö set a time budget and
   report honestly if it fails again) OR a physical device is
   attached: install the FINAL signed APK fresh, walk onboarding,
   enable each shield, and smoke-test:
   - SMS: send/receive a scam-pattern SMS ΓåÆ warning alert, explainable
     (why flagged + DO NOT + 1930/guardian actions); genuine OTP SMS ΓåÆ
     no false alert.
   - Call: incoming call from blocked/test number ΓåÆ blocked or warned
     per policy; saved contact ΓåÆ allowed.
   - Notification: WhatsApp/Telegram-style scam notification ΓåÆ alert.
   - DNS: visit a known test phishing domain ΓåÆ blocked/warned;
     normal site loads.
   - Toolkit: QR/UPI check (collect request warning), screenshot OCR,
     APK picker, email checker, family code-word verify.
   - Language: switch Hindi + one RTL (Urdu) ΓåÆ UI shifts, no crash,
     persists after restart.
   - Reboot persistence: shields/VPN restore per settings.
   - Logcat: no crashes during the walkthrough.
   Capture themed screenshots (dashboard protected + action-needed,
   alert, toolkit, language) ΓÇö small PNGs to `docs/screenshots/` or
   local paths listed in the report.
2. If NO emulator/device is achievable this round: say so plainly,
   list exactly what remains unverified at runtime, and give Master
   the exact steps (Android Studio SDK Manager ΓåÆ Emulator +
   Command-line Tools + API 35 Google APIs x86_64 image ΓåÆ Pixel AVD,
   or USB-debugging phone) plus the 10-minute manual checklist above
   he can run on his own phone with the final APK. Do not claim
   runtime verification that did not happen.

## Phase 5 ΓÇö Remaining functional gaps: fix or explicitly decide
Before sharing, each of these is either fixed in this round or
reported as a conscious ship-with-it decision for Master:
1. **160-label translation gap:** either (a) complete the remaining
   hardcoded secondary labels for all 24 languages with coverage
   report, or (b) if too large for this round, ship with honest
   in-app wording (core safety text translated; some secondary labels
   in English) and state exact remaining count. Safety-critical
   strings must NOT be among the untranslated.
2. **Backend failing test** `test_admin_feedback_review_workflow`:
   diagnose and fix (code or test, whichever is wrong); full backend
   suite green, exact counts. If the failure reveals a real admin
   workflow bug affecting users, say so.
3. **FCM guardian honesty:** confirm no UI/doc claims remote guardian
   push; local alert + Call/SMS Guardian labelled accurately.
4. Any other known defect that would hit a first user (crash,
   false-block of genuine bank/hospital/family contact, battery
   drain from VPN/accelerometer, ML Kit first-use download failure
   handling) ΓÇö fix or list with severity.

## Phase 6 ΓÇö Distribution package (prepare, do not publish)
1. Final APK file name: `CyberRaksha-v<versionName>.apk`
   (e.g. `CyberRaksha-v1.0.1.apk`), placed in a clearly named local
   folder (not committed), with exact byte size and **SHA-256 hash**
   in the report so any copy can be verified.
2. User install instructions (short, plain language, Hindi + English):
   download ΓåÆ allow "install unknown apps" for the browser/files app ΓåÆ
   install ΓåÆ open ΓåÆ follow onboarding ΓåÆ enable shields. Include:
   Android 8+ requirement, ~3 MB size, permissions they will be
   asked and why, Play Protect warning explanation ("app not from
   Play Store" prompt is expected for direct APK sharing), and how
   to uninstall/disable shields.
3. Update policy: how users get updates under each hosting option,
   versionCode discipline, same-key requirement, and an in-app or
   manual "check for update" recommendation (implement only if
   trivial and safe; otherwise propose).
4. Hosting options compared (no publishing yet): GitHub Release
   (free, versioned, direct APK link, SHA-256 shown), website
   download button on the existing Vercel site (nicer for users,
   needs deploy each release), WhatsApp/Telegram direct share
   (fastest for community, no update channel). Recommend one with
   reasons; Master decides.
5. Release notes draft for v1.0.x: features in user language, honest
   limits (warn vs block, local guardian, language coverage),
   support/report path (1930, cybercrime.gov.in).

## Phase 7 ΓÇö Tests, build, commit, report
1. Android unit tests (exact count), backend tests (exact count),
   frontend build only if touched. `assembleRelease` BUILD SUCCESSFUL
   with the release key; final APK size + SHA-256 + signer fingerprint.
2. Commit code + docs only; push `origin main`; verify
   `git ls-remote` == HEAD; committed tree contains NO apk/keystore/
   passwords/secrets (prove with tree listing grep).
3. Final report: per phase ΓÇö done with evidence / deferred with exact
   reason; signing fingerprint; APK name/size/SHA-256/location;
   runtime evidence or exact unverified list; Master steps remaining
   (keystore backup, hosting choice, emulator/phone test if pending).

## Out of scope
- Documentation submission (Monday) ΓÇö separate.
- Play Store submission, FCM implementation, website redesign,
  new features. Publishing the APK anywhere.

## Amendment 2026-12-26 — Live Simulation + Full-Spectrum Colour (Master)

Not just graphics UI. **Everything in the app must be a LIVE SIMULATION**
of the real protection system, and **not only black + one colour** — use
every colour in the universe that fits each particular feature. This
applies to the APK user experience in this release round (verify/upgrade
existing cinematic UI to this standard; do not ship flat/static screens).

### Live simulation standard (app)
- Every visual element driven by real state/data, simulating the actual
  system: home shield breathing/pulse = real shield posture; call screen
  waveform/radar = real call-screening state; SMS bubbles flow = real
  message scanning; chat glass ripples = notification scanning; web orbit
  rings/particles = DNS shield activity; payment scan beam = real QR/UPI
  check progress; family heartbeat = guardian/keypad state; scan overlays
  = real OCR/APK/email analysis progress; counters = real Room data.
- Idle = calm simulation (gentle pulse, drifting particles), never static,
  never fake activity. Events visibly change the simulation: scam blocked
  = shield flash absorbing impact; warning = amber/red ripple + explainable
  alert; safe result = emerald/gold confirmation wave.
- Simulation parameters map from documented real metrics/state; state the
  mapping in report. No decorative animation implying data that is not real.

### Full-spectrum colour standard (app)
- Backgrounds: deep-space multi-hue gradients, never flat black.
- Per-feature palettes: home navy/violet/saffron; calls electric
  blue/cyan/violet; SMS violet/magenta/amber; chats emerald/teal/lime;
  web cyan/blue/purple; payments gold/amber/orange; family warm
  orange/pink/red; alerts red/orange/yellow; toolkit tabs inherit their
  feature palette. Theme morphs smoothly between features/languages.
- Colour encodes feature + severity + state. Accessibility: contrast,
  colour never the only signal, reduced-motion calms simulation, elderly
  mode calmer/warmer palette + larger text + motion reduced.
- Battery/perf: pause simulation when backgrounded, cap particles/frame
  rate, accelerometer lifecycle-safe, APK size reported if assets added.
- Runtime screenshots (Phase 4) must show the live-simulation screens in
  at least home/calls/payments/family palettes, or state exact blocker.

