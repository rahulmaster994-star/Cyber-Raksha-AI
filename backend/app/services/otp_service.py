"""
Cyber Raksha AI - Mobile OTP Verification Service
Supports secure 6-digit cryptographic OTP generation, expiry, rate limiting, and verification.
Integrates Fast2SMS and Twilio telecom gateways with truthful delivery status reporting.
"""
import re
import hmac
import hashlib
import logging
from datetime import datetime, timezone, timedelta
from typing import Tuple, Optional, Dict, Any
import httpx
from sqlalchemy.orm import Session
from app.models.user import User
from app.core.config import settings
from app.core.auth_utils import generate_otp

logger = logging.getLogger("cyber_raksha.otp")


def hash_otp(user_id: int, normalized_mobile: str, otp: str) -> str:
    """Computes a salted HMAC-SHA256 hex digest of an OTP (never stored in plaintext)."""
    secret = (settings.JWT_SECRET_KEY or "cyber-raksha-otp-fallback").encode("utf-8")
    msg = f"cyber_raksha_otp_v1:{user_id}:{normalized_mobile}:{otp.strip()}".encode("utf-8")
    return hmac.new(secret, msg, hashlib.sha256).hexdigest()


def normalize_indian_mobile(mobile: str) -> Optional[str]:
    """
    Normalizes Indian mobile numbers to standard E.164 format (+91XXXXXXXXXX).
    Rejects non-Indian or invalid 10-digit formats.
    """
    clean = re.sub(r"[\s\-\(\)]", "", mobile.strip())
    if clean.startswith("+91"):
        clean = clean[3:]
    elif clean.startswith("91") and len(clean) == 12:
        clean = clean[2:]
    elif clean.startswith("0") and len(clean) == 11:
        clean = clean[1:]

    # Valid Indian mobile starts with 6, 7, 8, or 9 and has 10 digits
    if re.match(r"^[6-9]\d{9}$", clean):
        return f"+91{clean}"
    return None


def mask_mobile_number(mobile: str) -> str:
    """Masks mobile number for privacy (e.g., +91 ******4567)."""
    if not mobile or len(mobile) < 6:
        return "****"
    return f"{mobile[:3]} ******{mobile[-4:]}"


class OtpService:
    def __init__(self):
        self.mock_sms_gateway_log = []

    def _dispatch_telecom_sms(self, normalized_mobile: str, otp: str) -> Tuple[bool, str, str]:
        """
        Attempts real over-the-air telecom SMS dispatch via configured SMS providers.
        Returns (is_dispatched, channel_status, status_detail).
        """
        # 1. Fast2SMS Integration (Standard Indian SMS Gateway)
        if settings.FAST2SMS_API_KEY and settings.FAST2SMS_API_KEY.strip():
            ten_digit = normalized_mobile.replace("+91", "")
            try:
                headers = {
                    "authorization": settings.FAST2SMS_API_KEY.strip(),
                    "Content-Type": "application/json"
                }
                payload = {
                    "variables_values": otp,
                    "route": "otp",
                    "numbers": ten_digit
                }
                with httpx.Client(timeout=8.0) as client:
                    resp = client.post("https://www.fast2sms.com/dev/bulkV2", json=payload, headers=headers)
                    if resp.status_code == 200:
                        logger.info(f"Fast2SMS dispatched OTP successfully to {mask_mobile_number(normalized_mobile)}")
                        return True, "FAST2SMS_DELIVERED", "SMS dispatched over telecom network via Fast2SMS gateway."
                    else:
                        logger.warning(f"FAST2SMS_FAILED status={resp.status_code} target={mask_mobile_number(normalized_mobile)}")
                        return False, "FAST2SMS_FAILED", f"SMS gateway returned status {resp.status_code}. Please try again later."
            except Exception as e:
                logger.error(f"FAST2SMS_ERROR target={mask_mobile_number(normalized_mobile)} type={type(e).__name__}")
                return False, "FAST2SMS_ERROR", "Unable to reach SMS gateway right now. Please try again later."

        # 2. Twilio Integration (Global Gateway)
        if settings.TWILIO_ACCOUNT_SID and settings.TWILIO_AUTH_TOKEN and settings.TWILIO_FROM_NUMBER:
            try:
                auth = (settings.TWILIO_ACCOUNT_SID.strip(), settings.TWILIO_AUTH_TOKEN.strip())
                data = {
                    "To": normalized_mobile,
                    "From": settings.TWILIO_FROM_NUMBER.strip(),
                    "Body": f"Cyber Raksha AI verification code: {otp}. Valid for 10 minutes. Do not share with anyone."
                }
                url = f"https://api.twilio.com/2010-04-01/Accounts/{settings.TWILIO_ACCOUNT_SID.strip()}/Messages.json"
                with httpx.Client(timeout=8.0) as client:
                    resp = client.post(url, data=data, auth=auth)
                    if resp.status_code in (200, 201):
                        logger.info(f"Twilio dispatched OTP successfully to {mask_mobile_number(normalized_mobile)}")
                        return True, "TWILIO_DELIVERED", "SMS dispatched over telecom network via Twilio gateway."
                    else:
                        logger.warning(f"Twilio API returned status {resp.status_code}: {resp.text}")
                        return False, "TWILIO_FAILED", f"Twilio gateway returned error: {resp.status_code}"
            except Exception as e:
                logger.error(f"Twilio dispatch error: {e}")
                return False, "TWILIO_ERROR", str(e)

        # 3. No Gateway Configured - Truthful audit reporting
        logger.info(f"[SMS GATEWAY AUDIT] Physical SMS delivery awaiting telecom credentials (FAST2SMS_API_KEY or TWILIO_ACCOUNT_SID). Target: {mask_mobile_number(normalized_mobile)}")
        return False, "AWAITING_TELECOM_GATEWAY_CONFIG", "Telecom SMS Gateway API credentials not configured in server environment. OTP generated and stored securely in trusted backend database session."

    def request_otp(self, db: Session, user: User, mobile_number: str) -> Dict[str, Any]:
        """
        Generates and stores OTP for user with 10-minute expiry and attempt counter.
        Returns dict with status, masked mobile, and delivery channel details.
        """
        normalized = normalize_indian_mobile(mobile_number)
        if not normalized:
            return {
                "success": False,
                "message": "Invalid mobile number. Must be a valid 10-digit Indian mobile number (+91).",
                "masked_mobile": None,
                "delivery_channel": "NONE"
            }

        # Check if already used by another verified user
        existing = db.query(User).filter(
            User.mobile_number == normalized,
            User.is_mobile_verified == True,
            User.id != user.id
        ).first()
        if existing:
            return {
                "success": False,
                "message": "This mobile number is already registered and verified with another account.",
                "masked_mobile": None,
                "delivery_channel": "NONE"
            }

        now = datetime.now(timezone.utc)
        today_str = now.strftime("%Y-%m-%d")

        # Cooldown check (prevent rapid resend flooding)
        if user.mobile_otp_last_sent_at is not None:
            last_sent = user.mobile_otp_last_sent_at
            if last_sent.tzinfo is None:
                last_sent = last_sent.replace(tzinfo=timezone.utc)
            elapsed = (now - last_sent).total_seconds()
            if elapsed < settings.OTP_RESEND_COOLDOWN_SECONDS:
                wait_s = max(1, int(settings.OTP_RESEND_COOLDOWN_SECONDS - elapsed))
                return {
                    "success": False,
                    "rate_limited": True,
                    "message": f"Please wait {wait_s} second(s) before requesting another OTP.",
                    "masked_mobile": mask_mobile_number(normalized),
                    "delivery_channel": "RATE_LIMITED",
                    "retry_after_seconds": wait_s,
                }

        # Daily send cap check
        daily_sends = user.mobile_otp_daily_sends or 0
        if user.mobile_otp_send_date != today_str:
            daily_sends = 0
        if daily_sends >= settings.OTP_DAILY_MAX_SENDS:
            return {
                "success": False,
                "rate_limited": True,
                "message": "Daily OTP limit reached. Please try again tomorrow.",
                "masked_mobile": mask_mobile_number(normalized),
                "delivery_channel": "RATE_LIMITED",
            }

        otp = generate_otp(6)
        expires_at = now + timedelta(minutes=settings.OTP_EXPIRY_MINUTES)

        # Changing mobile resets verified state
        if user.mobile_number != normalized:
            user.is_mobile_verified = False

        user.mobile_number = normalized
        user.mobile_otp = hash_otp(user.id, normalized, otp)
        user.mobile_otp_expires_at = expires_at
        user.mobile_otp_attempts = 0
        user.mobile_otp_last_sent_at = now
        user.mobile_otp_send_date = today_str
        user.mobile_otp_daily_sends = daily_sends + 1
        db.commit()

        # Attempt telecom dispatch (never log or return plaintext OTP)
        is_sent, channel, channel_detail = self._dispatch_telecom_sms(normalized, otp)

        self.mock_sms_gateway_log.append({
            "mobile": mask_mobile_number(normalized),
            "channel": channel,
            "timestamp": now.isoformat(),
            "expires_at": expires_at.isoformat()
        })

        return {
            "success": True,
            "message": (
                "Verification code sent via SMS."
                if is_sent
                else "SMS verification is coming soon. Your number is saved; you can verify later from Settings."
            ),
            "masked_mobile": mask_mobile_number(normalized),
            "telecom_delivered": is_sent,
            "delivery_channel": channel,
            "delivery_detail": channel_detail,
            "expiry_minutes": settings.OTP_EXPIRY_MINUTES,
            "attempts_allowed": settings.OTP_MAX_ATTEMPTS,
            "resend_cooldown_seconds": settings.OTP_RESEND_COOLDOWN_SECONDS,
        }

    def verify_otp(self, db: Session, user: User, entered_otp: str) -> Tuple[bool, str]:
        """
        Verifies entered OTP against stored HMAC-SHA256 hash using constant-time comparison.
        Enforces max attempts (invalidates on lock), expiry, and rejects legacy plaintext codes.
        """
        if not user.mobile_otp or not user.mobile_otp_expires_at or not user.mobile_number:
            return False, "No active OTP verification request found. Please request a new OTP."

        # Reject any legacy plaintext OTP row (digest is always 64 hex chars)
        if len(user.mobile_otp) != 64:
            user.mobile_otp = None
            user.mobile_otp_expires_at = None
            user.mobile_otp_attempts = 0
            db.commit()
            return False, "Please request a fresh OTP to continue verification."

        now = datetime.now(timezone.utc)
        # Check attempts
        if user.mobile_otp_attempts >= settings.OTP_MAX_ATTEMPTS:
            user.mobile_otp = None
            user.mobile_otp_expires_at = None
            user.mobile_otp_attempts = 0
            db.commit()
            return False, "Maximum verification attempts exceeded. Please request a new OTP."

        # Check expiry
        expires_at = user.mobile_otp_expires_at
        if expires_at.tzinfo is None:
            expires_at = expires_at.replace(tzinfo=timezone.utc)

        if now > expires_at:
            user.mobile_otp = None
            user.mobile_otp_expires_at = None
            user.mobile_otp_attempts = 0
            db.commit()
            return False, "The OTP has expired. Please request a fresh OTP."

        # Constant-time comparison against salted HMAC-SHA256 digest
        candidate_hash = hash_otp(user.id, user.mobile_number, entered_otp or "")
        if not hmac.compare_digest(user.mobile_otp, candidate_hash):
            user.mobile_otp_attempts += 1
            remaining = settings.OTP_MAX_ATTEMPTS - user.mobile_otp_attempts
            if remaining <= 0:
                user.mobile_otp = None
                user.mobile_otp_expires_at = None
                user.mobile_otp_attempts = 0
                db.commit()
                return False, "Incorrect OTP. Maximum attempts reached — OTP invalidated. Please request a new OTP."
            db.commit()
            return False, f"Incorrect OTP. {remaining} attempt(s) remaining."

        # Success: mark verified and clear hash/expiry/attempts
        user.is_mobile_verified = True
        user.mobile_otp = None
        user.mobile_otp_expires_at = None
        user.mobile_otp_attempts = 0
        db.commit()
        return True, "Mobile number successfully verified."


otp_service = OtpService()
