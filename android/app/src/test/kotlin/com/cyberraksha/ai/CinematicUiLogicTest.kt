package com.cyberraksha.ai

import com.cyberraksha.ai.ui.theme.CinematicNavTab
import com.cyberraksha.ai.ui.theme.CinematicSoundHelper
import com.cyberraksha.ai.ui.theme.CinematicStateMapper
import com.cyberraksha.ai.ui.theme.FeatureTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CinematicUiLogicTest {

    @Test
    fun `all 8 feature themes map distinct accents and dark-light palettes`() {
        val themes = FeatureTheme.entries
        assertEquals(8, themes.size)
        val primaries = themes.map { it.primaryHex }.toSet()
        assertEquals(8, primaries.size)
        themes.forEach { t ->
            assertNotEquals(t.bgTop(false), t.bgTop(true))
        }
    }

    @Test
    fun `hero shield color morph reflects real posture and never claims 100 percent`() {
        val protected = CinematicStateMapper.shieldPaletteForPosture("PROTECTED")
        val partial = CinematicStateMapper.shieldPaletteForPosture("PARTIAL")
        val action = CinematicStateMapper.shieldPaletteForPosture("ACTION_REQUIRED")
        val atRisk = CinematicStateMapper.shieldPaletteForPosture("AT_RISK")
        val paused = CinematicStateMapper.shieldPaletteForPosture("PAUSED")

        assertNotEquals(protected.coreHex, atRisk.coreHex)
        assertNotEquals(protected.coreHex, partial.coreHex)
        assertNotEquals(action.coreHex, paused.coreHex)
        listOf(protected, partial, action, atRisk, paused).forEach {
            assertFalse(it.label.contains("100%"))
        }
    }

    @Test
    fun `reduced motion elderly mode and background disable 3D animation`() {
        assertTrue(CinematicStateMapper.is3DMotionEnabled(reducedMotion = false, elderlyMode = false, isForeground = true))
        assertFalse(CinematicStateMapper.is3DMotionEnabled(reducedMotion = true, elderlyMode = false, isForeground = true))
        assertFalse(CinematicStateMapper.is3DMotionEnabled(reducedMotion = false, elderlyMode = true, isForeground = true))
        assertFalse(CinematicStateMapper.is3DMotionEnabled(reducedMotion = false, elderlyMode = false, isForeground = false))
    }

    @Test
    fun `bottom nav routes and elderly Hindi labels are wired`() {
        assertEquals(5, CinematicNavTab.entries.size)
        assertEquals("Home", CinematicNavTab.HOME.label(elderlyMode = false))
        assertEquals("होम", CinematicNavTab.HOME.label(elderlyMode = true))
        assertEquals("परिवार", CinematicNavTab.FAMILY.label(elderlyMode = true))
        assertEquals(FeatureTheme.CALLS, CinematicStateMapper.themeForRoute("call_protection"))
        assertEquals(FeatureTheme.SMS, CinematicStateMapper.themeForRoute("sms_protection"))
        assertEquals(FeatureTheme.WEB, CinematicStateMapper.themeForRoute("web_protection"))
        assertEquals(FeatureTheme.PAYMENTS, CinematicStateMapper.themeForRoute("safety_toolkit"))
        assertEquals(FeatureTheme.FAMILY, CinematicStateMapper.themeForRoute("keypad_protection"))
        assertEquals(FeatureTheme.ALERTS, CinematicStateMapper.themeForRoute("alerts"))
    }

    @Test
    fun `interaction sounds are OFF by default`() {
        assertFalse(CinematicSoundHelper.defaultEnabled)
    }
}
