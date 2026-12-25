package com.cyberraksha.ai

import com.cyberraksha.ai.core.AppLanguage
import com.cyberraksha.ai.core.AppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageSupportTest {

    @Test
    fun `contains English plus all 22 scheduled Indian languages plus Hinglish`() {
        assertEquals(24, AppLanguage.entries.size)
        val codes = AppLanguage.entries.map { it.code }.toSet()
        assertEquals(24, codes.size)
        assertTrue(codes.contains("en"))
        assertTrue(codes.contains("hi-Latn"))
        assertTrue(codes.containsAll(listOf(
            "hi", "bn", "te", "mr", "ta", "ur", "gu", "kn", "ml", "or", "pa", "as",
            "mai", "sa", "ne", "kok", "sd", "doi", "mni", "brx", "sat", "ks"
        )))
    }

    @Test
    fun `RTL enabled strictly for Urdu Sindhi and Kashmiri`() {
        AppLanguage.entries.forEach { lang ->
            val expectedRtl = lang.code in setOf("ur", "sd", "ks")
            assertEquals("RTL mismatch for ${lang.code}", expectedRtl, lang.isRtl)
        }
    }

    @Test
    fun `every non-English language has non-English nav golden rule and alert strings plus coverage report`() {
        val en = AppStrings.forLanguage(AppLanguage.ENGLISH)
        AppLanguage.entries.forEach { lang ->
            val s = AppStrings.forLanguage(lang)
            val (translated, total) = AppStrings.coverageStats(lang)
            val pct = (translated * 100) / total
            println("LANG_COVERAGE ${lang.code} (${lang.englishName}): $translated/$total ($pct%)")

            assertTrue(s.navHome.isNotBlank())
            assertTrue(s.goldenRule.isNotBlank())
            assertTrue(s.alertThreatTitle.isNotBlank())

            if (lang != AppLanguage.ENGLISH) {
                assertNotEquals("navHome still English for ${lang.code}", en.navHome, s.navHome)
                assertNotEquals("navShields still English for ${lang.code}", en.navShields, s.navShields)
                assertNotEquals("navCheck still English for ${lang.code}", en.navCheck, s.navCheck)
                assertNotEquals("navAlerts still English for ${lang.code}", en.navAlerts, s.navAlerts)
                assertNotEquals("navFamily still English for ${lang.code}", en.navFamily, s.navFamily)
                assertNotEquals("goldenRule still English for ${lang.code}", en.goldenRule, s.goldenRule)
                assertNotEquals("alertThreatTitle still English for ${lang.code}", en.alertThreatTitle, s.alertThreatTitle)
                assertNotEquals("call1930 still English for ${lang.code}", en.call1930, s.call1930)
                assertTrue("Expected >= 55% key coverage for ${lang.code}, got $pct%", pct >= 55)
            }
        }
        val fallback = AppStrings.forCode("xx-unknown")
        assertEquals(AppLanguage.ENGLISH, fallback.language)
        assertFalse(fallback.goldenRule.isBlank())
    }
}
