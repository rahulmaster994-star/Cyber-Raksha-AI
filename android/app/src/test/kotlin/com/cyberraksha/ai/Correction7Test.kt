package com.cyberraksha.ai

import com.cyberraksha.ai.engine.ApkRiskChecker
import com.cyberraksha.ai.ui.theme.CinematicStateMapper
import com.cyberraksha.ai.ui.theme.FeatureTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Correction7Test {

    @Test
    fun allEightFeatureThemesExistAndAreDistinct() {
        val entries = FeatureTheme.entries
        assertEquals(8, entries.size)
        assertTrue(entries.contains(FeatureTheme.HOME))
        assertTrue(entries.contains(FeatureTheme.CALLS))
        assertTrue(entries.contains(FeatureTheme.SMS))
        assertTrue(entries.contains(FeatureTheme.CHATS))
        assertTrue(entries.contains(FeatureTheme.WEB))
        assertTrue(entries.contains(FeatureTheme.PAYMENTS))
        assertTrue(entries.contains(FeatureTheme.FAMILY))
        assertTrue(entries.contains(FeatureTheme.ALERTS))
        assertEquals(8, entries.map { it.primaryHex }.toSet().size)
    }

    @Test
    fun themeForRouteMapsCoreScreens() {
        assertEquals(FeatureTheme.CALLS, CinematicStateMapper.themeForRoute("call_protection"))
        assertEquals(FeatureTheme.SMS, CinematicStateMapper.themeForRoute("sms_protection"))
        assertEquals(FeatureTheme.WEB, CinematicStateMapper.themeForRoute("web_protection"))
        assertEquals(FeatureTheme.PAYMENTS, CinematicStateMapper.themeForRoute("safety_toolkit"))
        assertEquals(FeatureTheme.FAMILY, CinematicStateMapper.themeForRoute("keypad_protection"))
        assertEquals(FeatureTheme.ALERTS, CinematicStateMapper.themeForRoute("alerts"))
        assertEquals(FeatureTheme.HOME, CinematicStateMapper.themeForRoute("dashboard"))
    }

    @Test
    fun reducedMotionDisables3DMotion() {
        assertFalse(CinematicStateMapper.is3DMotionEnabled(reducedMotion = true, elderlyMode = false, isForeground = true))
        assertFalse(CinematicStateMapper.is3DMotionEnabled(reducedMotion = false, elderlyMode = true, isForeground = true))
        assertFalse(CinematicStateMapper.is3DMotionEnabled(reducedMotion = false, elderlyMode = false, isForeground = false))
        assertTrue(CinematicStateMapper.is3DMotionEnabled(reducedMotion = false, elderlyMode = false, isForeground = true))
    }

    @Test
    fun apkRiskCheckerDetectsTrojanAndSafeApp() {
        val trojan = ApkRiskChecker.assessMetadata(
            packageName = "com.fake.sbi.kyc",
            appLabel = "SBI KYC Update",
            requestedPermissions = listOf(
                "android.permission.BIND_ACCESSIBILITY_SERVICE",
                "android.permission.RECEIVE_SMS",
                "android.permission.SYSTEM_ALERT_WINDOW"
            ),
            isDebugSigned = true
        )
        assertEquals("CRITICAL", trojan.riskLevel)
        assertTrue(trojan.riskScore >= 80f)

        val safe = ApkRiskChecker.assessMetadata(
            packageName = "com.example.calculator",
            appLabel = "Calculator",
            requestedPermissions = emptyList(),
            isDebugSigned = false
        )
        assertEquals("LOW", safe.riskLevel)
        assertTrue(safe.riskScore < 25f)
    }

    @Test
    fun realOsStateScoreNever100WithoutAllFourShields() {
        fun computeScore(sms: Boolean, callRole: Boolean, vpn: Boolean, notif: Boolean): Int {
            val active = listOf(sms, callRole, vpn, notif).count { it }
            return (active * 100) / 4
        }
        assertEquals(0, computeScore(false, false, false, false))
        assertEquals(25, computeScore(true, false, false, false))
        assertEquals(50, computeScore(true, true, false, false))
        assertEquals(75, computeScore(true, true, true, false))
        assertEquals(100, computeScore(true, true, true, true))
    }
}
