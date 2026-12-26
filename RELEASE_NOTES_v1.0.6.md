# Cyber Raksha v1.0.6 — Draft Release Notes

**Spam-call numbers integration.** Cyber Raksha now syncs real reported
spam-call numbers to the phone and warns before you answer — honestly
labelled, expiring, and never blocking on unverified data alone.

## What's new

- **Real spam-number feed (backend):** daily ingestion of the U.S. FTC Do Not
  Call Reported Calls CSVs (public domain, with attribution). A number must be
  reported at least 5 times in a 7-file window to qualify; records are capped
  at HIGH (warn only, never auto-block), expire after 90 days, and never
  overwrite verified-authority or user-disputed records. See
  `SPAM_NUMBER_SOURCES.md` for the full lawful-source review — India has no
  official downloadable scam-number list, so TRAI series are used as neutral
  labels and Chakshu/1909/1930 remain reporting guidance.
- **Phone sync:** new device-verified `GET /api/v1/mobile/spam-numbers`
  endpoint (pagination, expiry, tombstones for expired/disputed removals).
  The app replace-syncs its on-device list with expiry pruning instead of the
  old merge-only cache, so stale numbers actually disappear.
- **Call screening:** synced HIGH numbers warn and let the call ring; only
  CRITICAL verified-authority numbers may block (if you enabled blocking).
  Your "Not Spam" allowlist still wins over everything and now also clears
  the synced entry and cached reputation immediately.
- **TRAI labels corrected:** 140xx promotional is a neutral label (not
  auto-blocked/tagged spam — your DND choice governs); 1600xx (bank/govt
  service) and 1601xx (other-sector service) are info-only and never
  blocked/filtered on prefix.
- **Bug fix:** threat-indicator sync called a non-existent
  `api/v1/threat-intel/indicators` path; now uses `api/v1/intel/indicators`,
  so domain indicators actually reach the phone. Sync also now sends the
  device token.

## Notes

- FTC complaints are unverified and caller ID can be spoofed — that is why
  these numbers warn instead of blocking, and why they expire.
- Backend ingestion runs on the production scheduler (daily due-check) or via
  the admin trigger. The FTC CSV CDN returned 404 to the laptop and to the
  production backend (verified 2026-12-26), so no numbers are seeded yet;
  setting a free `FTC_DNC_API_KEY` (api.data.gov) on the backend enables the
  automatic api.ftc.gov fallback.
- Version: 1.0.6 (versionCode 7). No new UI strings; existing 24-language
  catalog keys reused (i18n audit remains 0).
