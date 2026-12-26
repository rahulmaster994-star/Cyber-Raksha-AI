package com.cyberraksha.ai.ui.theme

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.ui.graphics.Color

/**
 * 8 distinct cinematic feature themes adapted natively for Cyber Raksha AI.
 * Each theme drives background mesh gradient, glass border tint, and scan-line accents.
 */
enum class FeatureTheme(
    val displayName: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val darkBgTopHex: Long,
    val darkBgBottomHex: Long,
    val lightBgTopHex: Long,
    val lightBgBottomHex: Long
) {
    HOME(
        displayName = com.cyberraksha.ai.core.CurrentStrings.trf("navHome"),
        primaryHex = 0xFFFF9933,       // Saffron shield accent
        secondaryHex = 0xFF8B5CF6,     // Violet glow
        darkBgTopHex = 0xFF0A1026,     // Deep navy
        darkBgBottomHex = 0xFF1A1038,  // Navy-violet
        lightBgTopHex = 0xFFF4F6FB,
        lightBgBottomHex = 0xFFFFF4E6
    ),
    CALLS(
        displayName = com.cyberraksha.ai.core.CurrentStrings.trf("f_calls_b21c39"),
        primaryHex = 0xFF38BDF8,       // Electric blue radar
        secondaryHex = 0xFF2563EB,
        darkBgTopHex = 0xFF041226,
        darkBgBottomHex = 0xFF072347,
        lightBgTopHex = 0xFFEFF6FF,
        lightBgBottomHex = 0xFFDBEAFE
    ),
    SMS(
        displayName = "SMS",
        primaryHex = 0xFFA78BFA,       // Violet bubbles
        secondaryHex = 0xFF7C3AED,
        darkBgTopHex = 0xFF100824,
        darkBgBottomHex = 0xFF231144,
        lightBgTopHex = 0xFFF5F3FF,
        lightBgBottomHex = 0xFFEDE9FE
    ),
    CHATS(
        displayName = com.cyberraksha.ai.core.CurrentStrings.trf("f_chats_b39a73"),
        primaryHex = 0xFF34D399,       // Emerald glass
        secondaryHex = 0xFF059669,
        darkBgTopHex = 0xFF031A14,
        darkBgBottomHex = 0xFF062E23,
        lightBgTopHex = 0xFFECFDF5,
        lightBgBottomHex = 0xFFD1FAE5
    ),
    WEB(
        displayName = com.cyberraksha.ai.core.CurrentStrings.trf("f_web_c6e190"),
        primaryHex = 0xFF00F0FF,       // Cyan DNS orbit
        secondaryHex = 0xFF0891B2,
        darkBgTopHex = 0xFF03131E,
        darkBgBottomHex = 0xFF06293B,
        lightBgTopHex = 0xFFECFEFF,
        lightBgBottomHex = 0xFFCFFAFE
    ),
    PAYMENTS(
        displayName = com.cyberraksha.ai.core.CurrentStrings.trf("f_payments_daef64"),
        primaryHex = 0xFFFBBF24,       // Gold QR scan beam
        secondaryHex = 0xFFD97706,
        darkBgTopHex = 0xFF1B1404,
        darkBgBottomHex = 0xFF2E2106,
        lightBgTopHex = 0xFFFFFBEB,
        lightBgBottomHex = 0xFFFEF3C7
    ),
    FAMILY(
        displayName = com.cyberraksha.ai.core.CurrentStrings.trf("navFamily"),
        primaryHex = 0xFFFB923C,       // Warm orange heartbeat
        secondaryHex = 0xFFEA580C,
        darkBgTopHex = 0xFF1C0E05,
        darkBgBottomHex = 0xFF331808,
        lightBgTopHex = 0xFFFFF7ED,
        lightBgBottomHex = 0xFFFFEDD5
    ),
    ALERTS(
        displayName = com.cyberraksha.ai.core.CurrentStrings.trf("navAlerts"),
        primaryHex = 0xFFF43F5E,       // Red (critical only)
        secondaryHex = 0xFFBE123C,
        darkBgTopHex = 0xFF1E060C,
        darkBgBottomHex = 0xFF380915,
        lightBgTopHex = 0xFFFFF1F2,
        lightBgBottomHex = 0xFFFFE4E6
    );

    val primary: Color get() = Color(primaryHex)
    val secondary: Color get() = Color(secondaryHex)
    fun bgTop(lightTheme: Boolean): Color = Color(if (lightTheme) lightBgTopHex else darkBgTopHex)
    fun bgBottom(lightTheme: Boolean): Color = Color(if (lightTheme) lightBgBottomHex else darkBgBottomHex)
}

data class ShieldPalette(
    val coreHex: Long,
    val ringHex: Long,
    val pulsePeriodMs: Int,
    val label: String
)

object CinematicStateMapper {
    /**
     * Pure-JVM mapping from real OS-derived security posture to hero shield colour & pulse.
     * Never returns "100% protected".
     */
    fun shieldPaletteForPosture(posture: String): ShieldPalette = when (posture.uppercase()) {
        "PROTECTED" -> ShieldPalette(
            coreHex = 0xFF10B981, // Emerald / active shield
            ringHex = 0xFF00F0FF, // Cyan DNS orbit
            pulsePeriodMs = 2400,
            label = "Shields Active"
        )
        "PARTIAL" -> ShieldPalette(
            coreHex = 0xFFFBBF24, // Amber / saffron
            ringHex = 0xFFFF9933,
            pulsePeriodMs = 1800,
            label = "Partial Coverage"
        )
        "AT_RISK" -> ShieldPalette(
            coreHex = 0xFFF43F5E, // Critical red
            ringHex = 0xFFFB923C,
            pulsePeriodMs = 900,
            label = com.cyberraksha.ai.core.CurrentStrings.trf("f_at_risk_d772a4")
        )
        com.cyberraksha.ai.core.CurrentStrings.trf("f_paused_99b243") -> ShieldPalette(
            coreHex = 0xFF64748B,
            ringHex = 0xFF94A3B8,
            pulsePeriodMs = 3600,
            label = "Protection Paused"
        )
        else -> ShieldPalette(
            coreHex = 0xFFFB923C, // Action needed / unknown
            ringHex = 0xFFFBBF24,
            pulsePeriodMs = 1500,
            label = "Action Needed"
        )
    }

    fun is3DMotionEnabled(reducedMotion: Boolean, elderlyMode: Boolean, isForeground: Boolean): Boolean =
        !reducedMotion && !elderlyMode && isForeground

    fun themeForRoute(route: String?): FeatureTheme = when (route) {
        "call_protection" -> FeatureTheme.CALLS
        "sms_protection" -> FeatureTheme.SMS
        "web_protection" -> FeatureTheme.WEB
        "safety_toolkit" -> FeatureTheme.PAYMENTS
        "keypad_protection" -> FeatureTheme.FAMILY
        "alerts" -> FeatureTheme.ALERTS
        else -> FeatureTheme.HOME
    }
}

enum class CinematicNavTab(
    val route: String,
    val labelEn: String,
    val labelHi: String,
    val theme: FeatureTheme
) {
    HOME("dashboard", com.cyberraksha.ai.core.CurrentStrings.trf("navHome"), "होम", FeatureTheme.HOME),
    SHIELDS("web_protection", com.cyberraksha.ai.core.CurrentStrings.trf("navShields"), "शील्ड", FeatureTheme.WEB),
    CHECK("safety_toolkit", com.cyberraksha.ai.core.CurrentStrings.trf("navCheck"), "जांच", FeatureTheme.PAYMENTS),
    ALERTS("alerts", com.cyberraksha.ai.core.CurrentStrings.trf("navAlerts"), "अलर्ट", FeatureTheme.ALERTS),
    FAMILY("keypad_protection", com.cyberraksha.ai.core.CurrentStrings.trf("navFamily"), "परिवार", FeatureTheme.FAMILY);

    fun label(elderlyMode: Boolean): String = if (elderlyMode) labelHi else labelEn
}

/**
 * Optional interaction sound helper. Strictly OFF by default; no background music.
 */
object CinematicSoundHelper {
    @Volatile
    var defaultEnabled: Boolean = false

    fun playTap(enabled: Boolean) {
        if (!enabled) return
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_SYSTEM, 25)
            tg.startTone(ToneGenerator.TONE_PROP_ACK, 45)
            tg.release()
        }
    }
}
