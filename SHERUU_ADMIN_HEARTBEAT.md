# SHERUU_ADMIN_HEARTBEAT - Admin Control Room Live 3D Heartbeat

Master's instruction (2026-12-26): in the admin control room, the **first thing visible** must be a **heartbeat pumping - live, real, 3D**. This brief implements exactly that as the admin dashboard hero. One continuous run, phase by phase, no stopping between phases. Do not fake live data, screenshots, deploy, or verification results.

## Baseline (preserve, do not disturb)

- Branch `main` @ `9f809f7`. Untracked files `SHERUU_APK_RELEASE.md` and `SHERUU_DEPLOY_FIX.md` exist - preserve them untouched; do not commit them in this run unless they are this brief's own file (`SHERUU_ADMIN_HEARTBEAT.md` may be committed with the code, consistent with prior rounds).
- Existing pieces to reuse, not duplicate: `frontend/src/pages/AdminPage.tsx`, `frontend/src/components/soc/LiveSocFeedCard.tsx`, `frontend/src/components/three/HeroShield3D.tsx` (lazy-loaded), `frontend/src/components/soc/HolographicEarth.tsx`.
- Existing data source: authenticated `GET /api/v1/admin/live-feed` (admin key from `cyber_raksha_admin_key`, as LiveSocFeedCard already does) and public `GET /api/v1/public/live-summary` if aggregate counters are needed. **No new endpoint, no new PII exposure.** Detailed events stay behind admin auth exactly as today.

## Phase 1 - Heartbeat core component (Three.js, lazy)

Create `frontend/src/components/three/AdminHeartbeat3D.tsx` (lazy-loaded like HeroShield3D, its own chunk):

- **First-viewport hero:** the admin dashboard's first screen (before scrolling) is dominated by the heartbeat core. Rework the current admin hero area (HeroShield3D compact + LiveSocFeedCard around AdminPage.tsx:1014) so the heartbeat is the first/central visual, with LiveSocFeedCard and counters beside/below it in glass panels. Do not bury it below tabs or stats.
- **3D core mesh:** a shield/heart core (procedural geometry - extruded shield or icosahedron heart-core with wireframe shell, inner glowing core, orbital rings) that **pumps**: scale/beat deformation on each beat (lub-dub double-pulse easing, not a plain sine), emissive intensity spike on the beat, ring shockwave expanding outward per beat.
- **ECG waveform ring:** a circular ECG trace around the core (line geometry updated per frame) drawing a real heartbeat waveform (P-QRS-T shape) scrolling with the beat; spike amplitude grows with severity.
- **Cursor parallax:** camera/scene tilt follows cursor smoothly (lerped), plus slow idle rotation. Pause rendering when tab hidden or hero off-screen (IntersectionObserver + visibilitychange) - battery/CPU budget.
- **Glass panels:** counters and readouts in glassmorphism cards over/around the canvas, consistent with existing SOC styling.

## Phase 2 - Real data drives the heartbeat (no fake vitals)

Poll the existing authenticated admin live-feed on the same cadence pattern as LiveSocFeedCard (~10s), sharing the fetch if practical instead of double-polling. Derive, from real events only:

- **Pulse rate:** events/min over a rolling window (e.g. last 5 min) mapped to a visual BPM range (calm baseline ~55-65, rising with event rate, capped ~140). The readout must be labelled honestly, e.g. **"Pulse 72 | 14 events/min"** - never present it as a medical measurement. If there are zero events, it rests at calm baseline and says so ("No live events - shields calm"), it does not invent activity.
- **Intensity/amplitude:** severity mix (CRITICAL/HIGH share) drives pump amplitude, ECG spike height, and glow.
- **Color state:** green/emerald = calm, amber = elevated (HIGH events or rising rate), red = critical (CRITICAL event in window). Smooth color transitions, never flashing strobe.
- **Beat spike per incident:** when polling returns a new event not seen before, trigger one visible extra beat: core spike + expanding pulse ring/arc + brief label chip (event type + action BLOCKED/WARNED + severity, no personal data beyond what the feed already shows admin). CRITICAL = bigger red spike; BLOCKED = satisfying shield flash.
- **Counters beside it:** blocked today, warnings today, total scans, active indicators (from live-summary/feed as available) with animated count-up on change. Real numbers only, honest empty states.

## Phase 3 - Accessibility, performance, fallback

- `prefers-reduced-motion`: heartbeat slows to a gentle fade pulse or static core with ECG line still readable; no parallax. Also respect any existing in-app reduced-motion setting if present.
- **WebGL unavailable/fails:** graceful fallback panel (CSS/SVG heart + ECG line animation + same readouts) - admin must never see a blank hero or crash.
- **Sound off by default.** Optional mute/unmute toggle for a soft heartbeat thump synced to beats (WebAudio oscillator/noise, no audio file), only after explicit user click (autoplay policies). Persist preference locally.
- **Performance budget:** lazy chunk (report its gzip size; keep in line with HeroShield3D ~144 kB gzip, justify if larger), capped pixel ratio, geometry reuse, no per-frame allocations in the render loop, dispose on unmount.
- Mobile/narrow admin view: hero stacks, canvas resizes, readouts remain legible.

## Phase 4 - Verify, screenshot, ship

1. Frontend build clean (`npm run build` in `frontend/`), report chunk sizes.
2. Backend tests only if backend touched (it should not be); if touched, run relevant suites and report exact counts. Do not weaken admin auth.
3. **Screenshots:** admin dashboard first viewport showing heartbeat hero in calm state; if possible also elevated/critical state (seeded via test data only in a local/dev context - clearly label any seeded screenshot as such, never present seeded data as live production). Mask any real user data.
4. Commit + push code only to `origin main` (no force-push, no build outputs/APKs/secrets/keystore). Verify `git ls-remote origin refs/heads/main` == HEAD.
5. **Deploy manually via Vercel CLI** from `frontend/` (auto-deploy is not connected; CLI is authenticated as `rahulmaster994-star`): production deploy, then cache-busted live verification:
   - `/admin` loads, heartbeat hero is first thing visible (or login screen if unauthenticated - state which you verified; do not claim the authenticated hero is live if you only saw login),
   - `/` public landing unchanged and still live (3D shield, counters, no Stage-10 badge),
   - live bundle contains the heartbeat component marker.
6. Final report: exact build/test counts, chunk gzip, commit hash, deployment ID/URL, live verification evidence, screenshot paths, and anything deferred with exact reason.

## Out of scope

Documentation, APK changes, backend changes, public landing redesign, new data collection. The heartbeat visualizes existing live data only.

## Amendment 2026-12-26 — Live Simulation + Full-Spectrum Colour (Master)

Not just graphics UI. **Everything must be a LIVE SIMULATION** of the real
system, and **not only black + one colour** — use every colour in the
universe that fits each particular feature.

### Live simulation standard
- Every visual element is driven by real state/data, simulating the actual
  system: heartbeat pulse = real event flow; particles/arcs = threats
  travelling in and being blocked/warned; ECG waveform = severity rhythm;
  counters, rings, glow, and colour state all derive from live-feed values.
- Idle is a calm simulation (slow resting pulse, drifting particles,
  "shields calm"), never a static image and never fake activity.
- Events visibly change the simulation: new incident = beat spike + arc
  strike + ring shockwave; blocked = shield flash absorbing the arc;
  warned = amber ripple passing through with alert chip.
- Simulation parameters (rate, amplitude, particle speed/density, arc
  frequency) map from documented real metrics; state the mapping in code
  comments/report. No decorative animation that implies data that is not real.

### Full-spectrum colour standard
- Backgrounds: deep-space multi-hue gradients (indigo/violet/teal nebula),
  never flat black. Glass panels tinted per feature.
- Admin heartbeat: red/pink/orange core, **rainbow-spectrum ECG ring**
  (gradient flowing through the spectrum), multicolour arcs/particles
  (cyan, violet, magenta, gold, emerald by event type/severity).
- Per-feature palettes across admin + app: calls electric blue/cyan/violet;
  SMS violet/magenta/amber; chats emerald/teal/lime; web cyan/blue/purple;
  payments gold/amber/orange; family warm orange/pink/red; alerts
  red/orange/yellow; home navy/violet/saffron.
- Colour encodes meaning (feature + severity + state), not random rainbow
  noise. Accessibility: text contrast >= WCAG AA on panels, colour never the
  only signal (labels/icons too), reduced-motion calms simulation to gentle
  state changes, elderly mode uses calmer/warmer palette with larger text.
- Performance/battery caps unchanged: capped pixel ratio/particles, pause
  when hidden/off-screen/backgrounded, dispose on unmount.

