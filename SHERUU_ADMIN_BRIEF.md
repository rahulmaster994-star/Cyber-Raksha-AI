# SHERUU ADMIN BRIEF — Admin Website Cinematic UI + Runtime Verify
Admin website purpose: SOC console for Cyber Raksha operators — monitor live threats/alerts across users/devices, manage threat intelligence (blocklists/indicators), review SMS/call/browser/WhatsApp protection events, handle complaints/incidents, publish APK releases, view analytics/system health, audit admin actions, configure settings. Admin-key protected; never expose admin data publicly.
Tasks:
1. Runtime-verify frontend + backend admin flow locally (build frontend, run, admin login with existing dev key flow, load every tab: Dashboard/Users/Devices/Threat Intel/SMS/Call/Browser/WhatsApp/Complaints/Notifications/APK Releases/Analytics/System Health/Incidents/Audit Logs/Settings). Fix broken tabs/API mismatches. Do not weaken auth.
2. Cinematic UI matching app: dark navy/violet glass, per-section accent themes, live SOC feed pulse, animated charts/counters from real data only, smooth transitions, blueprint scan motif, responsive. No fake metrics.
3. Screenshots of admin dashboard + key tabs for documentation (mask any real user data).
4. Frontend build + backend tests pass; commit + push origin main; final report exact results + commit hash. No force-push, no secrets committed.
