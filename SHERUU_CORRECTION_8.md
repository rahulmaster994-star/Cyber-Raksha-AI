# SHERUU_CORRECTION_8 — Cyber Raksha completion round (everything except documentation)

Master's instruction (2026-12-26): complete everything remaining in Cyber Raksha
except documentation. One continuous run, phase by phase, do not stop between
phases. A feature is done only when wired, reachable, and covered by a check —
code present but unreachable is not done. Report exact results; never claim a
state you did not verify (code / wired / tests / built / committed / pushed /
deployed / live are separate states).

## Baseline (recorded by sheruu before this brief)
- Branch `main`, HEAD `97bd5fb` (correction 7), pushed to origin.
- Only uncommitted item: untracked `SHERUU_DEPLOY_FIX.md` — preserve it,
  do not delete; you may commit it with this round or leave it untracked,
  but state which.
- Android 81/81 unit tests, APK 3,016,638 bytes (correction 7 report).
- Website live at https://frontend-lilac-nu-50.vercel.app (admin `/admin`),
  deployed manually; Vercel Git auto-deploy NOT connected.
- No Android Emulator, no AVD, no system-images, no cmdline-tools/sdkmanager
  on this laptop (checked 2026-12-26). SDK at
  `%LOCALAPPDATA%\Android\Sdk` (build-tools, platform-tools, platforms,
  licenses present), Java 17.0.12, `adb devices` empty.

## Boundaries
- Do NOT touch documentation files (Monday submission is separate).
- Commit + push to `origin main` at the end (Master approved). No force-push.
  Exclude build outputs, APKs, screenshots binaries >2 MB total, temp files,
  secrets, keystores, `.env`. Screenshots for evidence go in
  `docs/screenshots/` only if small PNGs; otherwise keep them local and list
  paths in the report.
- Preserve all existing features; no UI redesign beyond Phase 4 polish.
- If a step needs Master's login/permission, finish everything else first,
  then report the exact single step he must do.

---

## Phase 1 — Full app-wide translation (the deferred correction-7 item 6)
Goal: changing language shifts the ENTIRE app, all 24 languages
(English + 22 scheduled + Hinglish), no blank strings, no crashes.

1. Inventory: grep every user-facing hardcoded string in Android UI,
   alerts/notifications, onboarding, settings, Safety Toolkit, keypad/family,
   call/SMS/web protection, dashboard, empty/error states, accessibility
   contentDescriptions. Produce the full key list (expect far beyond the
   current 37 core keys).
2. Extend `AppStrings`/`AppStringsCatalog` to cover every key for all 24
   languages. Safety-critical strings (warnings, DO NOT actions, 1930,
   guardian) translated first and carefully. Proper nouns, numbers, phone
   numbers, and the scam message content itself stay unchanged.
3. Wire every screen/alert/notification to the catalog — zero hardcoded
   user-facing English left outside the catalog (prove with a grep audit
   listed in the report; allowlist only proper nouns/technical terms,
   named explicitly).
4. Fallback chain: selected language → English; never blank, never crash,
   never show a raw key. Test the fallback with a deliberately missing key.
5. RTL: Urdu, Sindhi, Kashmiri flip layout direction app-wide; verify no
   clipped/overlapping text in RTL on main screens (emulator, Phase 2).
6. Persistence: choice survives app restart; switching applies immediately
   without restart.
7. Coverage report (in final report + a `LANGUAGE_COVERAGE.md` in repo):
   per language, keys translated / total keys / % — real numbers from a
   script or test, not estimates. Any language under 100% must list which
   keys fall back and why. Target 100% of UI keys; if a language genuinely
   cannot reach 100% this run, say so plainly with the count.
8. Tests: extend `LanguageSupportTest` — every language has every key or a
   tested English fallback, no empty values, RTL set correct, switching
   changes rendered strings for representative screens.

## Phase 2 — Runtime test on emulator + themed screenshots
No emulator exists yet. Install it via CLI (licences: SDK licence already
accepted on this machine; accept any new licence prompts non-interactively
only for standard Android SDK licences):

```powershell
# 1. Command-line tools (sdkmanager/avdmanager are missing)
# Download https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip
# Unzip so sdkmanager is at %LOCALAPPDATA%\Android\Sdk\cmdline-tools\latest\bin\sdkmanager.bat
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
& "$sdk\cmdline-tools\latest\bin\sdkmanager.bat" --sdk_root=$sdk --licenses
& "$sdk\cmdline-tools\latest\bin\sdkmanager.bat" --sdk_root=$sdk "emulator" "platform-tools" "system-images;android-35;google_apis;x86_64"
# 2. Create + boot AVD (use API 35 image; if unavailable, nearest stable google_apis x86_64 and state which)
echo no | & "$sdk\cmdline-tools\latest\bin\avdmanager.bat" create avd -n cyberraksha -k "system-images;android-35;google_apis;x86_64" -d pixel_6
& "$sdk\emulator\emulator.exe" -avd cyberraksha -no-snapshot -gpu swiftshader_indirect
# If acceleration/WHPX errors: check `emulator -accel-check`; report exact error.
```

Then, with the fresh release APK from Phase 5 build (or current APK first,
rebuild after Phase 1 and retest):
1. `adb install -r app-release.apk`, launch, complete onboarding,
   grant/deny permissions in both orders; app must not crash and dashboard
   Security Score must reflect real OS state (0 shields ≠ 100%).
2. Exercise: dashboard, all 5 bottom-nav tabs, Safety Toolkit all tabs,
   QR/UPI check with a sample `upi://pay` and a collect request, email
   checker sample, APK picker screen, family code-word verify (match +
   mismatch), language switch to Hindi + Urdu (RTL) + one more, elderly/
   reduced-motion toggle, settings notification opt-ins.
3. Themed screenshots: every main screen + toolkit + one RTL screen + one
   Hindi screen, via `adb exec-out screencap -p`. Verify each theme is
   visibly applied (8 themes). List screenshot paths in report.
4. Logcat check during the run: no fatal exceptions; report any crash with
   stack trace and fix it in this run if it is app code.
5. If emulator install/boot is blocked (licence, WHPX, download), do NOT
   fake runtime results. Report the exact blocker + the exact Master step,
   e.g. Android Studio → SDK Manager → install Android Emulator +
   system image, Device Manager → create Pixel AVD, then rerun Phase 2.

## Phase 3 — Vercel Git auto-deploy + live verification
1. Connect Git so pushes to `main` auto-deploy production:
   preferred CLI from `frontend/`: `vercel git connect` (Vercel CLI already
   authenticated as rahulmaster994-star). Root Directory = `frontend`,
   Production Branch = `main`, build `npm run build`, output `dist`
   (already in `frontend/vercel.json` — verify, don't duplicate).
2. If CLI connect needs dashboard/OAuth confirmation only Master can give,
   report the exact clicks: Vercel Dashboard → frontend project →
   Settings → Git → Connect `rahulmaster994-star/Cyber-Raksha-AI`,
   Root Directory `frontend`, Production Branch `main`.
3. Proof: after this round's push, a NEW production deployment must trigger
   automatically from the push (no manual `vercel --prod`). Report
   deployment ID, commit SHA it built, readyState.
4. Live verify with cache-busting: `GET /` shows public landing (3D shield,
   feature strip, counters), `GET /admin` shows SOC login, bundle filename
   changed vs previous deploy, public live-summary endpoint 200,
   admin live-feed unauthenticated 401. Compare served bundle marker with
   the build output.

## Phase 4 — Website polish
1. Loading state: no "API OFFLINE / Backend Disconnected" flash on first
   load — show a calm loading/skeleton state until the first health check
   resolves; only show offline if the check actually fails after retry.
2. Counters empty state: zeros must read as a real empty state (e.g.
   "No threats blocked yet today — shields active"), not broken/placeholder.
   Keep anonymised-aggregate labelling; never invent numbers.
3. Remove dev wording: "STAGE 10: RELEASE CANDIDATE (v1.0.0-rc.1)" badge →
   product wording (e.g. "Cyber Raksha v1.0 — Live Protection"). Sweep the
   landing + admin for other dev/stage/rc wording and clean it.
4. 3D shield loading placeholder must be graceful (no layout jump);
   reduced-motion and mobile fallback still work.
5. Frontend build clean; report bundle sizes.

## Phase 5 — Tests, build, commit, push, report
1. Android: `testDebugUnitTest` (temp mirror if OneDrive locks) +
   `assembleRelease`; exact counts + APK bytes.
2. Backend: run full pytest suite if any backend file changed; if none,
   state that and still run live-feed/admin SOC tests as a smoke check.
3. Frontend: `npm run build` clean.
4. Commit everything (except exclusions above), push `origin main`,
   verify `git ls-remote` == HEAD, then Phase 3 auto-deploy proof +
   live verification.
5. Final report: per phase — what was done, evidence (counts, paths,
   deployment ID, live URLs checked), language coverage table, screenshot
   list, anything deferred with exact reason and exact Master step if any.
   No silent deferrals.
