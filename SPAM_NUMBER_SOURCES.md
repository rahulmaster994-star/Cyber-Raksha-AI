# Spam-Call Number Sources — Cyber Raksha

How Cyber Raksha obtains spam/scam caller numbers, what is lawful to reuse,
and how each source is treated. Implemented in v1.0.6.

## Summary

There is **no official downloadable Indian scam-number list**. India gives us
numbering-series labels (TRAI) and reporting channels (Chakshu / 1909 / 1930),
not a feed. The one lawful, redistributable number feed we ingest is the
**U.S. FTC Do Not Call Reported Calls** daily CSVs, treated as unverified
complaints: threshold + expiry + warn-only.

## Sources reviewed

| Source | What it is | Redistributable feed? | How Cyber Raksha uses it |
|---|---|---|---|
| TRAI numbering plan (140xx / 1600xx / 1601xx) | 140xx promotional, 1600xx BFSI/govt service, 1601xx other-sector service series | Patterns only | Neutral on-device labels. 140xx is **not** auto-blocked or tagged spam (TRAI clarification; the user's DND choice governs). 1600xx/1601xx service calls are **never** blocked/filtered on prefix alone. |
| Chakshu (Sanchar Saathi), 1909 (TRAI DND/complaint), 1930 (cybercrime helpline) | Reporting channels for suspected fraud communication | No — reporting only, no published feed | Guidance shown to users for reporting; no data ingested. |
| FTC Do Not Call Reported Calls (US) | Daily CSVs of unverified consumer complaints: originating number, date/time, subject, robocall flag. Updated each weekday ~noon ET; weekend/holiday data rolls into the next file. https://www.ftc.gov/policy-notices/open-government/data-sets/do-not-call-data (files: `https://ftc.gov/sites/default/files/DNC_Complaint_Numbers_{date}.csv`; API mirror `api.ftc.gov/v0/dnc-complaints` needs an api.data.gov key, CSVs need none) | Yes — U.S. federal government work, public domain, with attribution | **Ingested** (see below). |
| FCC / Ofcom / ACMA / CRTC | Opt-out registers and complaint portals | No redistributable scam-number feed (registers are the wrong data: numbers that opted out, not scammers) | Not used. |
| Grey-hat / unaudited lists (NC-SA licensed dumps, MalwareWorld, scraped sites) | Unverified, licence-encumbered or unaudited | No | Deliberately avoided. |

## FTC ingestion rules (`backend/app/services/spam_number_feed_service.py`)

- Fetch up to `FTC_DNC_WINDOW_DAYS` (default 7) most recent daily CSVs,
  skipping weekends/holidays with no file; aggregate originating numbers.
- A number qualifies only with **≥ `FTC_DNC_MIN_REPORTS` (default 5) complaints**
  in the window. Invalid NANP numbers, emergency numbers, toll-free area codes
  (800/833/844/855/866/877/888 — routinely spoofed) and 555 exchanges are skipped.
- Stored as `PhoneReputation` with `source=FTC_DNC_REPORTED_CALLS`, normalised
  `+1` E.164, confidence scaled by complaint count (cap 0.85), category from the
  dominant complaint subject, `expires_at = now + 90 days`, and attribution in
  notes: *"Source: U.S. Federal Trade Commission, Do Not Call Reported Calls
  data (unverified consumer complaints; caller ID may be spoofed)."*
- **Hard cap HIGH — warn, never auto-block.** Only verified-authority records
  may be CRITICAL. Ingestion never overwrites authority records and never
  reactivates dispute-downgraded records. Expired records deactivate and are
  sent to phones as tombstones.
- Runs from the threat-intel scheduler in production (due-check: at most once
  per ~20 hours; first cycle ~90s after startup) or manually via the admin
  endpoint `POST /api/v1/intel/spam-numbers/ingest`. Every run is logged in
  `ThreatFeedLog`. Config: `SPAM_NUMBER_FEED_ENABLED`, `FTC_DNC_CSV_URL`
  (template with `{date}`), `FTC_DNC_MIN_REPORTS`, `FTC_DNC_WINDOW_DAYS`,
  `FTC_DNC_EXPIRY_DAYS`.
- Note: FTC's CDN (Akamai) returned HTTP 404 to the developer laptop, the
  build VM, and the production Render backend during v1.0.6 (verified
  2026-12-26 in the production scheduler status), so no numbers were seeded
  yet — numbers are never fabricated and raw CSVs are not bundled into the
  app. Remedy: set `FTC_DNC_API_KEY` (free api.data.gov key) on the backend;
  ingestion then falls back to `api.ftc.gov/v0/dnc-complaints` automatically
  when the CSVs are unreachable.

## Mobile sync

- `GET /api/v1/mobile/spam-numbers?device_id=…&skip=&limit=` (device-token
  verified) returns active, unexpired HIGH+ numbers with risk, category,
  source, confidence, report count, `expires_at`, `updated_at`, plus
  tombstones for expired/disputed removals and the FTC attribution string.
- Android `SyncWorker` pages through the list and **replace-syncs** the
  on-device store (`ThreatListStore`, expiry map, pruned on read) — stale
  numbers disappear instead of accumulating merge-only.
- Call screening precedence: emergency → user's "Not Spam" allowlist →
  saved contacts → user's own blocklist (blocks) → TRAI service 1600/1601
  (info, always allowed) → synced list (CRITICAL authority may block if the
  user enabled blocking; HIGH warns and lets it ring) → TRAI 140 label →
  cached/backend reputation. Marking "Not Spam" removes the synced entry and
  cached reputation immediately.
- Also fixed: Android threat-indicator sync now calls
  `api/v1/intel/indicators` (was the non-existent `api/v1/threat-intel/indicators`).

## Verified patterns (no numbers invented)

- 140xx promotional / 1600xx BFSI-govt service / 1601xx other service: neutral labels (above).
- 1800/1860 toll-free numbers *originating* a call are suspicious in India
  (toll-free is for inbound); treated as a caution pattern, not a block rule.
- Premium-rate / wangiri (one-ring) international numbers, invalid/short
  numbers, and international calls displaying a +91 identity: caution
  patterns in detection guidance; no list is bundled for them.
- Report suspected fraud in India: Chakshu on Sanchar Saathi, 1909 for
  unsolicited commercial communication, 1930 / cybercrime.gov.in for
  financial cyber fraud.
