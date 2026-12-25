"""
Phase B Verification Tests:
- All 8 new scam pattern packs (investment/crypto, loan-app, utility disconnection,
  sextortion, refund/e-commerce, rental/ticket, tech-support/remote-access, charity)
- Hindi/Hinglish keywords
- Obfuscation normalization (zero-width chars, hxxp/[.], spaced tokens, leetspeak)
- Safe shortened-link expansion SSRF guard (rejects private/loopback/metadata hosts)
"""
from app.database.session import SessionLocal, init_db
from app.services.sms_analysis_service import SmsAnalysisService


def test_phase_b_obfuscation_normalization():
    raw = "Urgent! Sh\u200bare your o t p and k y c via hxxps://sbi-kyc[.]xyz using 0tp now"
    norm = SmsAnalysisService.normalize_obfuscated_text(raw)
    assert "\u200b" not in norm
    assert "otp" in norm.lower()
    assert "kyc" in norm.lower()
    assert "https://sbi-kyc.xyz" in norm.lower()


def test_phase_b_all_eight_pattern_packs_detected():
    init_db()
    db = SessionLocal()
    svc = SmsAnalysisService()
    samples = [
        ("INVESTMENT_CRYPTO_SCAM", "Join our crypto VIP group for guaranteed 50% returns and double your money!"),
        ("LOAN_APP_SCAM", "Instant personal loan approved without CIBIL. Pay advance processing fee now."),
        ("UTILITY_DISCONNECTION_SCAM", "Your electricity power will be disconnected tonight due to unpaid bill."),
        ("SEXTORTION_SCAM", "Your private video call was recorded. Pay to delete or we will upload on YouTube."),
        ("REFUND_ECOMMERCE_SCAM", "Amazon refund ready! Scan QR to receive refund for cancelled order."),
        ("RENTAL_TICKET_SCAM", "Army officer posting transfer flat rent. Pay token amount for visit pass."),
        ("TECH_SUPPORT_REMOTE_ACCESS", "Install AnyDesk and share screen immediately to fix bank error."),
        ("CHARITY_SCAM", "Urgent medical cancer donation needed. Send help via UPI immediately."),
    ]
    try:
        for expected_cat, msg in samples:
            res = svc.analyze_sms(db=db, device_id="phase-b-test", message_text=msg)
            assert res["risk_level"] in ("MEDIUM", "HIGH", "CRITICAL"), (expected_cat, res)
            assert res["risk_score"] >= 35.0, (expected_cat, res)
    finally:
        db.close()


def test_phase_b_hindi_hinglish_keywords_detected():
    init_db()
    db = SessionLocal()
    svc = SmsAnalysisService()
    try:
        res1 = svc.analyze_sms(
            db=db,
            device_id="phase-b-hi",
            message_text="Aapka bijli connection aaj raat kat jayega, turant bill bhare.",
        )
        assert res1["risk_level"] in ("MEDIUM", "HIGH", "CRITICAL")

        res2 = svc.analyze_sms(
            db=db,
            device_id="phase-b-hi",
            message_text="Bina CIBIL turant loan milega, paisa double nivesh karo!",
        )
        assert res2["risk_level"] in ("MEDIUM", "HIGH", "CRITICAL")
    finally:
        db.close()


def test_phase_b_safe_shortener_ssrf_guard():
    assert SmsAnalysisService._is_safe_public_host("127.0.0.1") is False
    assert SmsAnalysisService._is_safe_public_host("169.254.169.254") is False
    assert SmsAnalysisService._is_safe_public_host("10.0.0.1") is False
    assert SmsAnalysisService._is_safe_public_host("localhost") is False
    # Non-allowlisted host is never expanded
    assert SmsAnalysisService.expand_short_url_safely("http://127.0.0.1/admin") is None
    assert SmsAnalysisService.expand_short_url_safely("https://example.com/path") is None
