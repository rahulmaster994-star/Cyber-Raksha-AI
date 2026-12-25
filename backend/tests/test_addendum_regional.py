"""
Addendum Verification Tests:
- Kannada, Tamil, and Telugu scam keywords (transliterated and native script)
"""
from app.database.session import SessionLocal, init_db
from app.services.sms_analysis_service import SmsAnalysisService


def test_addendum_regional_scam_keywords_detected():
    init_db()
    db = SessionLocal()
    svc = SmsAnalysisService()
    samples = [
        ("KN_TRANS", "Nimma bank khate block agutte, otp kodi"),
        ("KN_NATIVE", "ನಿಮ್ಮ ಖಾತೆ ಬ್ಲಾಕ್ ಆಗಿದೆ, ಒಟಿಪಿ ಕಳುಹಿಸಿ"),
        ("TA_TRANS", "Ungal kanakku block aagum, otp anuppunga"),
        ("TA_NATIVE", "உங்கள் கணக்கு முடக்கப்படும், ஓடிபி அனுப்பவும்"),
        ("TE_TRANS", "Mee khata block avutundi, otp pampandi"),
        ("TE_NATIVE", "మీ ఖాతా బ్లాక్ అవుతుంది, ఓటీపీ పంపండి"),
    ]
    try:
        for label, msg in samples:
            res = svc.analyze_sms(db=db, device_id="addendum-reg", message_text=msg)
            assert res["risk_level"] in ("HIGH", "CRITICAL"), (label, res)
            assert res["risk_score"] >= 60.0, (label, res)
    finally:
        db.close()
