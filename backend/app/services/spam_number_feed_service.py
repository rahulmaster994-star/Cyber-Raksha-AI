"""
Cyber Raksha AI - Spam-call number feed ingestion.

Lawful source implemented here: FTC Do Not Call (DNC) Reported Calls daily CSVs
(https://www.ftc.gov/policy-notices/open-government/data-sets/do-not-call-data).
US federal government work / public domain; no API key needed for the CSVs.
The complaints are UNVERIFIED and caller ID is often spoofed, so records are
capped at HIGH (warn, never auto-block), require a report-count threshold over
a multi-day window, and expire. See SPAM_NUMBER_SOURCES.md for the full source
review (TRAI/Chakshu publish no downloadable scam-number list for India).
"""
import csv
import json
import urllib.parse
import io
import re
import time
import urllib.request
from collections import Counter, defaultdict
from datetime import datetime, timedelta, timezone
from typing import Callable, Dict, Optional, Tuple

from sqlalchemy.orm import Session

from app.core.config import settings
from app.models.phone_reputation import PhoneReputation
from app.models.threat_intel import ThreatFeedLog
from app.services.phone_reputation_service import AUTHORITATIVE_SOURCES

SOURCE_FTC = "FTC_DNC_REPORTED_CALLS"
ATTRIBUTION = (
    "Source: U.S. Federal Trade Commission, Do Not Call Reported Calls data "
    "(unverified consumer complaints; caller ID may be spoofed)."
)
_TOLLFREE_AREA_CODES = {"800", "833", "844", "855", "866", "877", "888"}
_EMERGENCY = {"911", "112", "100", "101", "102", "108", "1930", "1909"}


def normalize_us_number(raw: str) -> Optional[str]:
    """Return +1 E.164 for a plausible NANP number, else None (skip)."""
    if not raw:
        return None
    digits = re.sub(r"\D", "", str(raw))
    if digits in _EMERGENCY:
        return None
    if len(digits) == 11 and digits.startswith("1"):
        digits = digits[1:]
    if len(digits) != 10:
        return None
    area, exchange = digits[:3], digits[3:6]
    if area[0] in "01" or exchange[0] in "01":
        return None  # invalid NANP
    if area in _TOLLFREE_AREA_CODES:
        return None  # toll-free numbers are routinely spoofed; do not flag owners
    if exchange == "555":
        return None  # directory-assistance / fictional range
    return f"+1{digits}"


def _category_for_subject(subject: str) -> str:
    s = (subject or "").lower()
    if any(k in s for k in ("impersonat", "government", "irs", "social security")):
        return "IMPERSONATION"
    if "debt" in s:
        return "DEBT_COLLECTION"
    if any(k in s for k in ("tech support", "computer")):
        return "TECH_SUPPORT_SCAM"
    if any(k in s for k in ("loan", "credit", "mortgage", "financial")):
        return "FINANCIAL_SCAM"
    if any(k in s for k in ("prize", "lottery", "sweepstakes", "won")):
        return "LOTTERY_SCAM"
    if any(k in s for k in ("health", "medical", "insurance")):
        return "HEALTH_SCAM"
    return "UNWANTED_CALL"


def parse_ftc_csv(text: str) -> Tuple[Counter, Dict[str, Counter], int]:
    """Aggregate originating numbers + subjects from one FTC daily CSV."""
    counts: Counter = Counter()
    subjects: Dict[str, Counter] = defaultdict(Counter)
    rows = 0
    reader = csv.DictReader(io.StringIO(text))
    if not reader.fieldnames:
        return counts, subjects, 0
    fields = {f.lower().strip(): f for f in reader.fieldnames if f}
    phone_field = next(
        (fields[k] for k in fields if "phone" in k or "originat" in k or "company" in k),
        None,
    )
    if phone_field is None:
        return counts, subjects, 0
    subject_field = next((fields[k] for k in fields if "subject" in k), None)
    for row in reader:
        rows += 1
        number = normalize_us_number(row.get(phone_field) or "")
        if not number:
            continue
        counts[number] += 1
        if subject_field:
            subjects[number][_category_for_subject(row.get(subject_field) or "")] += 1
    return counts, subjects, rows


def _confidence(count: int) -> float:
    return round(min(0.85, 0.60 + 0.02 * count), 2)


def ingest_counts(
    db: Session,
    counts: Counter,
    subjects: Optional[Dict[str, Counter]] = None,
    source_reference: str = "",
    now: Optional[datetime] = None,
    min_reports: Optional[int] = None,
    expiry_days: Optional[int] = None,
) -> Dict[str, int]:
    """Upsert threshold-qualified numbers. Never overwrites authority records
    and never reactivates dispute-downgraded records."""
    now = now or datetime.now(timezone.utc)
    min_reports = settings.FTC_DNC_MIN_REPORTS if min_reports is None else min_reports
    expiry_days = settings.FTC_DNC_EXPIRY_DAYS if expiry_days is None else expiry_days
    subjects = subjects or {}
    stats = {"qualified": 0, "added": 0, "updated": 0,
             "skipped_authority": 0, "skipped_disputed": 0, "below_threshold": 0}
    expires = now + timedelta(days=expiry_days)
    for number, count in counts.items():
        if count < min_reports:
            stats["below_threshold"] += 1
            continue
        stats["qualified"] += 1
        category = subjects[number].most_common(1)[0][0] if subjects.get(number) else "UNWANTED_CALL"
        record = db.query(PhoneReputation).filter(PhoneReputation.phone_number == number).first()
        if record and (record.is_verified_authority or record.source in AUTHORITATIVE_SOURCES):
            stats["skipped_authority"] += 1
            continue
        if record and (record.dispute_count or 0) >= 2:
            stats["skipped_disputed"] += 1
            continue
        if record is None:
            record = PhoneReputation(
                phone_number=number, created_at=now, dispute_count=0,
                distinct_reporting_devices="[]",
            )
            db.add(record)
            stats["added"] += 1
        else:
            stats["updated"] += 1
        record.risk_level = "HIGH"  # hard cap: unverified complaints never auto-block
        record.fraud_category = category
        record.report_count = max(count, record.report_count or 0) if record.source == SOURCE_FTC else count
        record.confidence_score = _confidence(count)
        record.source = SOURCE_FTC
        record.is_verified_authority = False
        record.notes = ATTRIBUTION
        record.classification_reason = (
            f"Reported in {count} unverified FTC Do Not Call complaints in the "
            f"ingestion window. Warning only; caller ID may be spoofed."
        )
        record.expires_at = expires
        record.is_active = True
        record.source_reference = source_reference[:512]
        record.last_seen_at = now
        record.last_reported_at = now
        record.updated_at = now
    # Expire stale feed records so they become sync tombstones.
    stale = (
        db.query(PhoneReputation)
        .filter(PhoneReputation.source == SOURCE_FTC,
                PhoneReputation.is_active == True,  # noqa: E712
                PhoneReputation.expires_at.isnot(None),
                PhoneReputation.expires_at <= now)
        .all()
    )
    for record in stale:
        record.is_active = False
        record.updated_at = now
    stats["expired"] = len(stale)
    db.commit()
    return stats


def parse_ftc_api_page(payload: Dict) -> Tuple[Counter, Dict[str, Counter], int]:
    counts: Counter = Counter()
    subjects: Dict[str, Counter] = defaultdict(Counter)
    for item in payload.get("data", []):
        attrs = item.get("attributes", {})
        number = normalize_us_number(attrs.get("company-phone-number") or "")
        if not number:
            continue
        counts[number] += 1
        subjects[number][_category_for_subject(attrs.get("subject") or "")] += 1
    total = int(payload.get("meta", {}).get("records-total", 0) or 0)
    return counts, subjects, total


def fetch_ftc_api_counts(api_key: str, now: datetime, page_fetcher=None):
    """Aggregate recent complaints via api.ftc.gov (50 records/page)."""
    date_from = (now - timedelta(days=settings.FTC_DNC_WINDOW_DAYS)).date().isoformat()
    date_to = now.date().isoformat()
    counts: Counter = Counter()
    subjects: Dict[str, Counter] = defaultdict(Counter)
    offset, total, rows = 0, None, 0
    for _ in range(settings.FTC_DNC_API_MAX_PAGES):
        query = urllib.parse.urlencode({
            "created_date_from": f'"{date_from}"',
            "created_date_to": f'"{date_to}"',
            "items_per_page": 50, "offset": offset,
        })
        url = f"https://api.ftc.gov/v0/dnc-complaints?{query}"
        if page_fetcher is not None:
            payload = page_fetcher(url)
        else:
            request = urllib.request.Request(url, headers={
                "User-Agent": "CyberRaksha/1.0.6 (+spam-number-feed)",
                "X-Api-Key": api_key,
            })
            with urllib.request.urlopen(request, timeout=30) as response:
                payload = json.loads(response.read().decode("utf-8"))
        page_counts, page_subjects, page_total = parse_ftc_api_page(payload)
        if total is None:
            total = page_total
        counts.update(page_counts)
        for number, cats in page_subjects.items():
            subjects[number].update(cats)
        rows += len(payload.get("data", []))
        offset += 50
        if rows >= (total or 0) or not payload.get("data"):
            break
    return counts, subjects, rows, total or rows


def fetch_csv(url: str) -> str:
    request = urllib.request.Request(url, headers={"User-Agent": "CyberRaksha/1.0.6 (+spam-number-feed)"})
    with urllib.request.urlopen(request, timeout=30) as response:  # noqa: S310 - fixed FTC template
        return response.read().decode("utf-8-sig", errors="replace")


def ingest_ftc_dnc(
    db: Session,
    now: Optional[datetime] = None,
    force: bool = False,
    fetcher: Callable[[str], str] = fetch_csv,
) -> Dict:
    """Fetch up to FTC_DNC_WINDOW_DAYS recent daily CSVs (skipping weekends/
    holidays with no file) and aggregate before applying the threshold."""
    now = now or datetime.now(timezone.utc)
    if not settings.SPAM_NUMBER_FEED_ENABLED and not force:
        return {"status": "SKIPPED_DISABLED", "source": SOURCE_FTC}
    started = time.time()
    template = settings.FTC_DNC_CSV_URL
    counts: Counter = Counter()
    subjects: Dict[str, Counter] = defaultdict(Counter)
    files, errors, total_rows = [], [], 0
    if "{date}" in template:
        # Look back up to window+7 calendar days to collect `window` published files.
        for offset in range(0, settings.FTC_DNC_WINDOW_DAYS + 7):
            if len(files) >= settings.FTC_DNC_WINDOW_DAYS:
                break
            day = (now - timedelta(days=offset)).date()
            url = template.format(date=day.isoformat())
            try:
                text = fetcher(url)
            except Exception as exc:  # 404 on weekends/holidays is expected
                errors.append(f"{day.isoformat()}: {type(exc).__name__}")
                continue
            day_counts, day_subjects, rows = parse_ftc_csv(text)
            if rows == 0:
                errors.append(f"{day.isoformat()}: empty/unrecognised CSV")
                continue
            counts.update(day_counts)
            for number, cats in day_subjects.items():
                subjects[number].update(cats)
            total_rows += rows
            files.append(day.isoformat())
    else:
        try:
            counts, subjects, total_rows = parse_ftc_csv(fetcher(template))
            files.append(template)
        except Exception as exc:
            errors.append(f"{template}: {type(exc).__name__}: {exc}")

    if not files and settings.FTC_DNC_API_KEY:
        try:
            counts, subjects, total_rows, _total = fetch_ftc_api_counts(settings.FTC_DNC_API_KEY, now)
            if total_rows:
                files = [f"api.ftc.gov {settings.FTC_DNC_WINDOW_DAYS}d window"]
        except Exception as exc:
            errors.append(f"api.ftc.gov: {type(exc).__name__}")

    if not files:
        db.add(ThreatFeedLog(source_name=SOURCE_FTC, feed_url=template[:512], status="FAILED",
                             records_added=0, records_updated=0,
                             duration_seconds=round(time.time() - started, 2),
                             error_message="; ".join(errors)[:1000], fetched_at=now))
        db.commit()
        return {"status": "FAILED", "source": SOURCE_FTC, "errors": errors}

    stats = ingest_counts(db, counts, subjects,
                          source_reference=f"FTC DNC feed: {', '.join(files)}", now=now)
    db.add(ThreatFeedLog(source_name=SOURCE_FTC, feed_url=template[:512], status="SUCCESS",
                         records_added=stats["added"], records_updated=stats["updated"],
                         duration_seconds=round(time.time() - started, 2),
                         error_message=("; ".join(errors)[:1000] or None), fetched_at=now))
    db.commit()
    return {"status": "SUCCESS", "source": SOURCE_FTC, "files": files, "rows": total_rows,
            "distinct_numbers": len(counts), "attribution": ATTRIBUTION, **stats}


def ingest_if_due(db: Session, now: Optional[datetime] = None) -> Dict:
    """Scheduler entry point: at most one FTC ingestion per ~20 hours."""
    now = now or datetime.now(timezone.utc)
    if not settings.SPAM_NUMBER_FEED_ENABLED:
        return {"status": "SKIPPED_DISABLED", "source": SOURCE_FTC}
    last = (
        db.query(ThreatFeedLog)
        .filter(ThreatFeedLog.source_name == SOURCE_FTC, ThreatFeedLog.status == "SUCCESS")
        .order_by(ThreatFeedLog.fetched_at.desc())
        .first()
    )
    if last and last.fetched_at:
        fetched = last.fetched_at
        if fetched.tzinfo is None:
            fetched = fetched.replace(tzinfo=timezone.utc)
        if now - fetched < timedelta(hours=20):
            return {"status": "SKIPPED_NOT_DUE", "source": SOURCE_FTC,
                    "last_success_at": fetched.isoformat()}
    return ingest_ftc_dnc(db, now=now)


def _iso(value) -> Optional[str]:
    if value is None:
        return None
    if value.tzinfo is None:
        value = value.replace(tzinfo=timezone.utc)
    return value.isoformat()


def list_spam_numbers(db: Session, limit: int = 1000, offset: int = 0,
                      updated_since: Optional[datetime] = None) -> Dict:
    """Active HIGH+ numbers for mobile sync plus tombstones for removals."""
    now = datetime.now(timezone.utc)
    limit = max(1, min(limit, settings.SPAM_NUMBER_SYNC_MAX_LIMIT))
    active_q = db.query(PhoneReputation).filter(
        PhoneReputation.is_active == True,  # noqa: E712
        PhoneReputation.risk_level.in_(["HIGH", "CRITICAL"]),
    )
    records = [r for r in active_q.order_by(PhoneReputation.updated_at.desc()).all()
               if r.expires_at is None or _iso(r.expires_at) > _iso(now)]
    total = len(records)
    page = records[offset:offset + limit]
    tomb_q = db.query(PhoneReputation).filter(PhoneReputation.is_active == False)  # noqa: E712
    tombstones = []
    for r in tomb_q.order_by(PhoneReputation.updated_at.desc()).limit(limit).all():
        updated = r.updated_at or r.last_seen_at or r.last_reported_at
        if updated_since and updated:
            u = updated if updated.tzinfo else updated.replace(tzinfo=timezone.utc)
            if u < updated_since:
                continue
        tombstones.append({"phone_number": r.phone_number, "reason": "expired_or_disputed",
                           "updated_at": _iso(updated)})
    return {
        "total": total, "count": len(page), "offset": offset, "limit": limit,
        "generated_at": _iso(now), "attribution": ATTRIBUTION,
        "numbers": [{
            "phone_number": r.phone_number,
            "risk_level": r.risk_level,
            "category": r.fraud_category,
            "source": r.source,
            "confidence_score": r.confidence_score,
            "report_count": r.report_count,
            "expires_at": _iso(r.expires_at),
            "updated_at": _iso(r.updated_at or r.last_seen_at or r.last_reported_at),
        } for r in page],
        "tombstones": tombstones,
    }
