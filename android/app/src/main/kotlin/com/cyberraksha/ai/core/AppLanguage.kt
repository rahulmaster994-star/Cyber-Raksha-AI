package com.cyberraksha.ai.core

import android.content.Context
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
 * App-wide localized strings across navigation, posture, safety rules, alerts,
 * settings, and feature screens. Missing keys safely fall back to English (never blank).
 */
data class AppStrings(
    val language: AppLanguage,
    // Navigation (5)
    val navHome: String = "Home",
    val navShields: String = "Shields",
    val navCheck: String = "Check",
    val navAlerts: String = "Alerts",
    val navFamily: String = "Family",
    // Safety actions & alerts (6)
    val callGuardian: String = "Call Guardian",
    val call1930: String = "Call 1930",
    val goldenRule: String = "NEVER share OTP, UPI PIN, ATM PIN or passwords with anyone.",
    val alertThreatTitle: String = "Scam Threat Detected",
    val doNotActionLabel: String = "DO NOT share OTP, PIN, or click unknown links.",
    val reportBtn: String = "Report Fraud",
    // Posture labels (5)
    val shieldsActive: String = "Shields Active",
    val partialCoverage: String = "Partial Coverage",
    val actionNeeded: String = "Action Needed",
    val atRisk: String = "At Risk",
    val protectionPaused: String = "Protection Paused",
    // Screen titles & common buttons (8)
    val settingsTitle: String = "Settings",
    val languageTitle: String = "App Language",
    val searchLanguage: String = "Search language",
    val closeBtn: String = "Close",
    val callShieldTitle: String = "Call Fraud Shield",
    val safetyToolkitTitle: String = "Safety Toolkit",
    val keypadShieldTitle: String = "Family Shield",
    val onboardingActionWarning: String = "ACTION REQUIRED: Some core shield permissions are not granted yet.",
    // Accessibility & Cinematic UI toggles (4)
    val lightThemeLabel: String = "Light Theme",
    val reducedMotionLabel: String = "Reduced Motion",
    val elderlyModeLabel: String = "Elderly Mode",
    val soundsLabel: String = "Interaction Sounds",
    // Toolkit tabs (6)
    val tabUpiQr: String = "UPI/QR",
    val tabOcr: String = "OCR",
    val tabAppsApk: String = "Apps/APK",
    val tabEmail: String = "Email",
    val tabSettings: String = "Settings",
    val tabSimSwap: String = "SIM-Swap",
    // Call actions (3)
    val blockBtn: String = "Block",
    val unblockBtn: String = "Unblock",
    val notSpamBtn: String = "Not Spam",
    // Honest fallback note (1)
    val fallbackNote: String = "Any untranslated secondary label falls back to English.",
    // Extended UI key map (OTP, dialogs, auth, settings, alerts, accessibility)
    val extra: Map<String, String> = emptyMap()
) {
    /** Resolves an extended key with safe English fallback (never blank, never raw key). */
    fun tr(key: String, fallback: String = ""): String =
        extra[key]?.takeIf { it.isNotBlank() }
            ?: coreValue(key).takeIf { it.isNotBlank() }
            ?: AppStringsExtra.english(key).takeIf { it.isNotBlank() && it != key }
            ?: AppStringsFull.english(key).takeIf { it.isNotBlank() && it != key }
            ?: fallback

    /** Core property lookup by key name (for reuse keys wired through tr). */
    fun coreValue(key: String): String = when (key) {
        "navHome" -> navHome; "navShields" -> navShields; "navCheck" -> navCheck
        "navAlerts" -> navAlerts; "navFamily" -> navFamily
        "callGuardian" -> callGuardian; "call1930" -> call1930
        "tabEmail" -> tabEmail; "blockBtn" -> blockBtn; "unblockBtn" -> unblockBtn
        "notSpamBtn" -> notSpamBtn; "closeBtn" -> closeBtn
        else -> ""
    }

    /** Localized template with {0}.. placeholders substituted. */
    fun trf(key: String, vararg args: Any?): String {
        var s = tr(key)
        args.forEachIndexed { i, a -> s = s.replace("{$i}", a?.toString() ?: "") }
        return s
    }

    /** Localize a known engine/backend English phrase (exact or template match); unknown text passes through. */
    fun localizeDynamic(text: String): String {
        if (language == AppLanguage.ENGLISH || text.isBlank()) return text
        AppStringsFull.englishKeyFor(text)?.let { return tr(it) }
        return AppStringsFull.localizeTemplate(text, this)
    }

    companion object {
        val ALL_KEYS = listOf(
            "navHome", "navShields", "navCheck", "navAlerts", "navFamily",
            "callGuardian", "call1930", "goldenRule", "alertThreatTitle", "doNotActionLabel", "reportBtn",
            "shieldsActive", "partialCoverage", "actionNeeded", "atRisk", "protectionPaused",
            "settingsTitle", "languageTitle", "searchLanguage", "closeBtn",
            "callShieldTitle", "safetyToolkitTitle", "keypadShieldTitle", "onboardingActionWarning",
            "lightThemeLabel", "reducedMotionLabel", "elderlyModeLabel", "soundsLabel",
            "tabUpiQr", "tabOcr", "tabAppsApk", "tabEmail", "tabSettings", "tabSimSwap",
            "blockBtn", "unblockBtn", "notSpamBtn"
        )

        fun forCode(code: String?): AppStrings = forLanguage(AppLanguage.fromCode(code))
        fun forLanguage(lang: AppLanguage): AppStrings =
            AppStringsCatalog.forLanguage(lang).copy(extra = AppStringsExtra.forLanguage(lang) + AppStringsFull.forLanguage(lang))

        fun coverageStats(lang: AppLanguage): Pair<Int, Int> {
            val en = AppStrings(language = AppLanguage.ENGLISH)
            val s = forLanguage(lang)
            if (lang == AppLanguage.ENGLISH) return ALL_KEYS.size to ALL_KEYS.size
            val pairs = listOf(
                s.navHome to en.navHome, s.navShields to en.navShields, s.navCheck to en.navCheck,
                s.navAlerts to en.navAlerts, s.navFamily to en.navFamily,
                s.callGuardian to en.callGuardian, s.call1930 to en.call1930,
                s.goldenRule to en.goldenRule, s.alertThreatTitle to en.alertThreatTitle,
                s.doNotActionLabel to en.doNotActionLabel, s.reportBtn to en.reportBtn,
                s.shieldsActive to en.shieldsActive, s.partialCoverage to en.partialCoverage,
                s.actionNeeded to en.actionNeeded, s.atRisk to en.atRisk, s.protectionPaused to en.protectionPaused,
                s.settingsTitle to en.settingsTitle, s.languageTitle to en.languageTitle,
                s.searchLanguage to en.searchLanguage, s.closeBtn to en.closeBtn,
                s.callShieldTitle to en.callShieldTitle, s.safetyToolkitTitle to en.safetyToolkitTitle,
                s.keypadShieldTitle to en.keypadShieldTitle, s.onboardingActionWarning to en.onboardingActionWarning,
                s.lightThemeLabel to en.lightThemeLabel, s.reducedMotionLabel to en.reducedMotionLabel,
                s.elderlyModeLabel to en.elderlyModeLabel, s.soundsLabel to en.soundsLabel,
                s.tabUpiQr to en.tabUpiQr, s.tabOcr to en.tabOcr, s.tabAppsApk to en.tabAppsApk,
                s.tabEmail to en.tabEmail, s.tabSettings to en.tabSettings, s.tabSimSwap to en.tabSimSwap,
                s.blockBtn to en.blockBtn, s.unblockBtn to en.unblockBtn, s.notSpamBtn to en.notSpamBtn
            )
            return pairs.count { it.first != it.second } to pairs.size
        }

        fun extraCoverageStats(lang: AppLanguage): Pair<Int, Int> {
            val map = AppStringsExtra.forLanguage(lang)
            val total = AppStringsExtra.ALL_EXTRA_KEYS.size
            val present = AppStringsExtra.ALL_EXTRA_KEYS.count { !map[it].isNullOrBlank() }
            return present to total
        }

        fun fullCoverageStats(lang: AppLanguage): Pair<Int, Int> {
            val map = AppStringsFull.forLanguage(lang)
            val total = AppStringsFull.ALL_FULL_KEYS.size
            val present = AppStringsFull.ALL_FULL_KEYS.count { !map[it].isNullOrBlank() }
            return present to total
        }
    }
}

val LocalAppStrings = compositionLocalOf { AppStrings.forLanguage(AppLanguage.ENGLISH) }

/**
 * Process-wide current strings for non-Compose code (services, receivers,
 * ViewModels, notifications). Updated by MainActivity on language change and
 * restored from the SharedPreferences mirror on cold start.
 */
object CurrentStrings {
    @Volatile var strings: AppStrings = AppStrings.forLanguage(AppLanguage.ENGLISH)
        private set
    fun set(lang: AppLanguage) { strings = AppStrings.forLanguage(lang) }
    fun setCode(code: String?) { set(AppLanguage.fromCode(code)) }
    /** Restore chosen language from SharedPreferences mirror (cold start / background services). */
    fun restore(context: Context) {
        val code = context.getSharedPreferences("lang_mirror", Context.MODE_PRIVATE)
            .getString("app_language_code", null)
        if (!code.isNullOrBlank()) setCode(code)
    }
    fun tr(key: String): String = strings.tr(key)
    fun trf(key: String, vararg args: Any?): String = strings.trf(key, *args)
    fun localizeDynamic(text: String): String = strings.localizeDynamic(text)
}
