package com.cyberraksha.ai

import com.cyberraksha.ai.core.AppLanguage
import com.cyberraksha.ai.core.AppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertTrue(codes.containsAll(listOf("hi", "bn", "te", "mr", "ta", "ur", "gu", "kn", "ml", "or", "pa", "as", "mai", "sa", "ne", "kok", "sd", "doi", "mni", "brx", "sat", "ks")))
    }

    @Test
    fun `RTL enabled strictly for Urdu Sindhi and Kashmiri`() {
        AppLanguage.entries.forEach { lang ->
            val expectedRtl = lang.code in setOf("ur", "sd", "ks")
            assertEquals("RTL mismatch for ${lang.code}", expectedRtl, lang.isRtl)
        }
    }

    @Test
    fun `every language yields non-blank safety strings and unknown code falls back to English`() {
        AppLanguage.entries.forEach { lang ->
            val s = AppStrings.forLanguage(lang)
            assertTrue(s.navHome.isNotBlank())
            assertTrue(s.navShields.isNotBlank())
            assertTrue(s.navCheck.isNotBlank())
            assertTrue(s.navAlerts.isNotBlank())
            assertTrue(s.navFamily.isNotBlank())
            assertTrue(s.callGuardian.isNotBlank())
            assertTrue(s.call1930.isNotBlank())
            assertTrue(s.goldenRule.isNotBlank())
        }
        val fallback = AppStrings.forCode("xx-unknown")
        assertEquals(AppLanguage.ENGLISH, fallback.language)
        assertFalse(fallback.goldenRule.isBlank())
    }
}
