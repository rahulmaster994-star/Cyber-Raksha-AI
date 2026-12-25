package com.cyberraksha.ai.core

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.LayoutDirection

/**
 * Complete Indian language catalog for Cyber Raksha AI:
 * English + all 22 Eighth-Schedule Indian languages + Hinglish (24 total).
 */
enum class AppLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val isRtl: Boolean = false
) {
    ENGLISH("en", "English", "English"),
    HINGLISH("hi-Latn", "Hinglish", "Hinglish"),
    HINDI("hi", "Hindi", "हिन्दी"),
    BENGALI("bn", "Bengali", "বাংলা"),
    TELUGU("te", "Telugu", "తెలుగు"),
    MARATHI("mr", "Marathi", "मराठी"),
    TAMIL("ta", "Tamil", "தமிழ்"),
    URDU("ur", "Urdu", "اردو", isRtl = true),
    GUJARATI("gu", "Gujarati", "ગુજરાતી"),
    KANNADA("kn", "Kannada", "ಕನ್ನಡ"),
    MALAYALAM("ml", "Malayalam", "മലയാളം"),
    ODIA("or", "Odia", "ଓଡ଼ିଆ"),
    PUNJABI("pa", "Punjabi", "ਪੰਜਾਬੀ"),
    ASSAMESE("as", "Assamese", "অসমীয়া"),
    MAITHILI("mai", "Maithili", "मैथिली"),
    SANSKRIT("sa", "Sanskrit", "संस्कृतम्"),
    NEPALI("ne", "Nepali", "नेपाली"),
    KONKANI("kok", "Konkani", "कोंकणी"),
    SINDHI("sd", "Sindhi", "سنڌي", isRtl = true),
    DOGRI("doi", "Dogri", "डोगरी"),
    MANIPURI("mni", "Manipuri (Meitei)", "ꯃꯩꯇꯩꯂꯣನ್"),
    BODO("brx", "Bodo", "बड़ो"),
    SANTHALI("sat", "Santhali", "ᱥᱟᱱᱛᱟᱲᱤ"),
    KASHMIRI("ks", "Kashmiri", "کٲشُر", isRtl = true);

    val layoutDirection: LayoutDirection
        get() = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: ENGLISH
    }
}

/**
 * Safety-first localized strings with guaranteed non-blank fallback to English.
 */
data class AppStrings(
    val language: AppLanguage,
    val navHome: String = "Home",
    val navShields: String = "Shields",
    val navCheck: String = "Check",
    val navAlerts: String = "Alerts",
    val navFamily: String = "Family",
    val callGuardian: String = "Call Guardian",
    val call1930: String = "Call 1930",
    val languageTitle: String = "App Language",
    val languageSubtitle: String = "English, 22 scheduled Indian languages & Hinglish",
    val goldenRule: String = "NEVER share OTP, UPI PIN, ATM PIN or passwords with anyone.",
    val shieldsActive: String = "Shields Active",
    val partialCoverage: String = "Partial Coverage",
    val actionNeeded: String = "Action Needed",
    val atRisk: String = "At Risk",
    val fallbackNote: String = "Untranslated labels safely fall back to English."
) {
    companion object {
        fun forCode(code: String?): AppStrings = forLanguage(AppLanguage.fromCode(code))

        fun forLanguage(lang: AppLanguage): AppStrings = when (lang) {
            AppLanguage.HINGLISH -> AppStrings(
                language = lang,
                navHome = "Home", navShields = "Shields", navCheck = "Check", navAlerts = "Alerts", navFamily = "Family",
                callGuardian = "Guardian Call", call1930 = "1930 Madad",
                languageTitle = "App Bhasha",
                goldenRule = "Kabhi bhi OTP, UPI PIN, ATM PIN ya password kisi ko mat batayein."
            )
            AppLanguage.HINDI -> AppStrings(
                language = lang,
                navHome = "होम", navShields = "शील्ड", navCheck = "जांच", navAlerts = "अलर्ट", navFamily = "परिवार",
                callGuardian = "कॉल अभिभावक", call1930 = "1930 मदद",
                languageTitle = "ऐप की भाषा",
                goldenRule = "किसी के साथ भी OTP, UPI PIN, ATM PIN या पासवर्ड साझा न करें।",
                shieldsActive = "सुरक्षा सक्रिय", partialCoverage = "आंशिक सुरक्षा", actionNeeded = "कार्रवाई आवश्यक", atRisk = "खतरे में"
            )
            AppLanguage.BENGALI -> AppStrings(
                language = lang,
                navHome = "হোম", navShields = "সুরক্ষা", navCheck = "যাচাই", navAlerts = "সতর্কতা", navFamily = "পরিবার",
                callGuardian = "অভিভাবককে কল", call1930 = "1930 সাহায্য",
                languageTitle = "অ্যাপের ভাষা",
                goldenRule = "কাউকে কখনো OTP, UPI PIN, ATM PIN বা পাসওয়ার্ড দেবেন না।"
            )
            AppLanguage.TELUGU -> AppStrings(
                language = lang,
                navHome = "హోమ్", navShields = "రక్షణ", navCheck = "తనిఖీ", navAlerts = "హెచ్చరికలు", navFamily = "కుటుంబం",
                callGuardian = "సంరక్షకులకు కాల్", call1930 = "1930 సహాయం",
                languageTitle = "యాప్ భాష",
                goldenRule = "OTP, UPI PIN, ATM PIN లేదా పాస్‌వర్డ్ ఎవరితోనూ పంచుకోకండి."
            )
            AppLanguage.MARATHI -> AppStrings(
                language = lang,
                navHome = "होम", navShields = "सुरक्षा", navCheck = "तपासणी", navAlerts = "सूचना", navFamily = "कुटुंब",
                callGuardian = "पालकांना कॉल", call1930 = "1930 मदत",
                languageTitle = "अॅप भाषा",
                goldenRule = "OTP, UPI PIN, ATM PIN किंवा पासवर्ड कोणाशीही शेअर करू नका."
            )
            AppLanguage.TAMIL -> AppStrings(
                language = lang,
                navHome = "முகப்பு", navShields = "கவசம்", navCheck = "சரிபார்", navAlerts = "எச்சரிக்கை", navFamily = "குடும்பம்",
                callGuardian = "பாதுகாவலர் அழைப்பு", call1930 = "1930 உதவி",
                languageTitle = "செயலி மொழி",
                goldenRule = "OTP, UPI PIN, ATM PIN அல்லது கடவுச்சொல்லை யாரிடமும் பகிர வேண்டாம்."
            )
            AppLanguage.URDU -> AppStrings(
                language = lang,
                navHome = "ہوم", navShields = "حفاظت", navCheck = "جانچ", navAlerts = "انتباہ", navFamily = "خاندان",
                callGuardian = "سرپرست کو کال", call1930 = "1930 مدد",
                languageTitle = "ایپ کی زبان",
                goldenRule = "کبھی بھی کسی کے ساتھ OTP، UPI PIN، ATM PIN یا پاس ورڈ شیئر نہ کریں۔"
            )
            AppLanguage.GUJARATI -> AppStrings(
                language = lang,
                navHome = "હોમ", navShields = "સુરક્ષા", navCheck = "તપાસ", navAlerts = "એલર્ટ", navFamily = "પરિવાર",
                callGuardian = "વાલીને કૉલ", call1930 = "1930 મદદ",
                languageTitle = "એપ ભાષા",
                goldenRule = "OTP, UPI PIN, ATM PIN અથવા પાસવર્ડ ક્યારેય કોઈની સાથે શેર કરશો નહીં."
            )
            AppLanguage.KANNADA -> AppStrings(
                language = lang,
                navHome = "ಮುಖಪುಟ", navShields = "ರಕ್ಷಣೆ", navCheck = "ಪರಿಶೀಲಿಸಿ", navAlerts = "ಎಚ್ಚರಿಕೆ", navFamily = "ಕುಟುಂಬ",
                callGuardian = "ಪೋಷಕರಿಗೆ ಕರೆ", call1930 = "1930 ಸಹಾಯ",
                languageTitle = "ಆ್ಯಪ್ ಭಾಷೆ",
                goldenRule = "OTP, UPI PIN, ATM PIN ಅಥವಾ ಪಾಸ್‌ವರ್ಡ್ ಅನ್ನು ಯಾರೊಂದಿಗೂ ಹಂಚಿಕೊಳ್ಳಬೇಡಿ."
            )
            AppLanguage.MALAYALAM -> AppStrings(
                language = lang,
                navHome = "ഹോം", navShields = "സുരക്ഷ", navCheck = "പരിശോധന", navAlerts = "മുന്നറിയിപ്പ്", navFamily = "കുടുംബം",
                callGuardian = "രക്ഷകർത്താവിനെ വിളിക്കൂ", call1930 = "1930 സഹായം",
                languageTitle = "ആപ്പ് ഭാഷ",
                goldenRule = "OTP, UPI PIN, ATM PIN, പാസ്‌വേഡ് എന്നിവ ആരോടും പങ്കിടരുത്."
            )
            AppLanguage.ODIA -> AppStrings(
                language = lang,
                navHome = "ହୋମ୍", navShields = "ସୁରକ୍ଷା", navCheck = "ଯାଞ୍ଚ", navAlerts = "ସତର୍କତା", navFamily = "ପରିବାର",
                callGuardian = "ଅଭିଭାବକଙ୍କୁ କଲ୍", call1930 = "1930 ସହାୟତା",
                languageTitle = "ଆପ୍ ଭାଷା",
                goldenRule = "OTP, UPI PIN, ATM PIN କିମ୍ବା ପାସୱାର୍ଡ କାହାକୁ ବି ଦିଅନ୍ତୁ ନାହିଁ।"
            )
            AppLanguage.PUNJABI -> AppStrings(
                language = lang,
                navHome = "ਹੋਮ", navShields = "ਸੁਰੱਖਿਆ", navCheck = "ਜਾਂਚ", navAlerts = "ਚੇਤਾਵਨੀ", navFamily = "ਪਰਿਵਾਰ",
                callGuardian = "ਸਰਪ੍ਰਸਤ ਨੂੰ ਕਾਲ", call1930 = "1930 ਮਦਦ",
                languageTitle = "ਐਪ ਦੀ ਭਾਸ਼ਾ",
                goldenRule = "ਕਿਸੇ ਨਾਲ ਵੀ OTP, UPI PIN, ATM PIN ਜਾਂ ਪਾਸਵਰਡ ਸਾਂਝਾ ਨਾ ਕਰੋ।"
            )
            AppLanguage.ASSAMESE -> AppStrings(
                language = lang,
                navHome = "হোম", navShields = "সুৰক্ষা", navCheck = "পৰীক্ষা", navAlerts = "সতৰ্কবাণী", navFamily = "পৰিয়াল",
                callGuardian = "অভিভাৱকক কল", call1930 = "1930 সহায়",
                languageTitle = "এপৰ ভাষা",
                goldenRule = "OTP, UPI PIN, ATM PIN বা পাছৱৰ্ড কাৰো সৈতে শ্বেয়াৰ নকৰিব।"
            )
            AppLanguage.NEPALI -> AppStrings(
                language = lang,
                navHome = "होम", navShields = "सुरक्षा", navCheck = "जाँच", navAlerts = "सूचना", navFamily = "परिवार",
                callGuardian = "अभिभावकलाई कल", call1930 = "1930 मद्दत",
                languageTitle = "एपको भाषा",
                goldenRule = "OTP, UPI PIN, ATM PIN वा पासवर्ड कसैलाई पनि नदिनुहोस्।"
            )
            AppLanguage.SANSKRIT -> AppStrings(
                language = lang,
                navHome = "गृहम्", navShields = "रक्षा", navCheck = "परीक्षा", navAlerts = "सूचना", navFamily = "कुटुम्बम्",
                languageTitle = "अनुप्रयोगभाषा"
            )
            AppLanguage.SINDHI -> AppStrings(
                language = lang,
                navHome = "گھر", navShields = "حفاظت", navCheck = "چڪاس", navAlerts = "خبردار", navFamily = "خاندان",
                callGuardian = "سرپرست کي ڪال", call1930 = "1930 مدد",
                languageTitle = "ايپ جي ٻولي"
            )
            AppLanguage.KASHMIRI -> AppStrings(
                language = lang,
                navHome = "گھر", navShields = "حفاظت", navCheck = "جانچ", navAlerts = "انتباہ", navFamily = "خاندان",
                callGuardian = "سرپرست کال", call1930 = "1930 مدد",
                languageTitle = "ایپ زَبان"
            )
            // Maithili, Konkani, Dogri, Manipuri, Bodo, Santhali safely use English strings as honest fallback
            else -> AppStrings(language = lang)
        }
    }
}

val LocalAppStrings = compositionLocalOf { AppStrings.forLanguage(AppLanguage.ENGLISH) }
