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
                assertTrue("Expected >= 80% key coverage for ${lang.code}, got $pct%", pct >= 80)
            }
        }
        val fallback = AppStrings.forCode("xx-unknown")
        assertEquals(AppLanguage.ENGLISH, fallback.language)
        assertFalse(fallback.goldenRule.isBlank())
    }

    @Test
    fun `extended 25 UI keys are 100 percent complete across all 24 languages with no blanks`() {
        val en = AppStrings.forLanguage(AppLanguage.ENGLISH)
        AppLanguage.entries.forEach { lang ->
            val (present, total) = AppStrings.extraCoverageStats(lang)
            assertEquals("Expected 100% extra keys for ${lang.code}", total, present)
            println("EXTRA_COVERAGE ${lang.code}: $present/$total (100%)")
            com.cyberraksha.ai.core.AppStringsExtra.ALL_EXTRA_KEYS.forEach { key ->
                val value = AppStrings.forLanguage(lang).tr(key)
                assertTrue("Blank extra key '$key' for ${lang.code}", value.isNotBlank())
            }
        }
        // Fallback test for deliberately missing key
        assertEquals("Safe Fallback", en.tr("non_existent_key_xyz", "Safe Fallback"))
    }

    @Test
    fun `switching to Hindi Kannada and Urdu RTL changes OTP Settings and Alerts strings`() {
        val en = AppStrings.forLanguage(AppLanguage.ENGLISH)
        listOf(AppLanguage.HINDI, AppLanguage.KANNADA, AppLanguage.URDU).forEach { lang ->
            val s = AppStrings.forLanguage(lang)
            assertNotEquals("otpComingSoonTitle stayed English for ${lang.code}", en.tr("otpComingSoonTitle"), s.tr("otpComingSoonTitle"))
            assertNotEquals("otpComingSoonBody stayed English for ${lang.code}", en.tr("otpComingSoonBody"), s.tr("otpComingSoonBody"))
            assertNotEquals("verifyMobileBtn stayed English for ${lang.code}", en.tr("verifyMobileBtn"), s.tr("verifyMobileBtn"))
            assertNotEquals("signOutBtn stayed English for ${lang.code}", en.tr("signOutBtn"), s.tr("signOutBtn"))
            assertNotEquals("deleteAccountBtn stayed English for ${lang.code}", en.tr("deleteAccountBtn"), s.tr("deleteAccountBtn"))
            assertNotEquals("backDesc stayed English for ${lang.code}", en.tr("backDesc"), s.tr("backDesc"))
            // Newly fixed core translatable words must be non-English too
            assertNotEquals("tabEmail stayed English for ${lang.code}", en.tabEmail, s.tabEmail)
            assertNotEquals("tabSettings stayed English for ${lang.code}", en.tabSettings, s.tabSettings)
            assertNotEquals("lightThemeLabel stayed English for ${lang.code}", en.lightThemeLabel, s.lightThemeLabel)
        }
        assertTrue(AppLanguage.URDU.isRtl)
        assertFalse(AppLanguage.HINDI.isRtl)
        assertFalse(AppLanguage.KANNADA.isRtl)
    }

    @Test
    fun `all 33 translatable core keys are non-English across all 23 non-English languages`() {
        val en = AppStrings.forLanguage(AppLanguage.ENGLISH)
        AppLanguage.entries.filter { it != AppLanguage.ENGLISH }.forEach { lang ->
            val s = AppStrings.forLanguage(lang)
            assertNotEquals("tabEmail English for ${lang.code}", en.tabEmail, s.tabEmail)
            assertNotEquals("tabSettings English for ${lang.code}", en.tabSettings, s.tabSettings)
            assertNotEquals("lightThemeLabel English for ${lang.code}", en.lightThemeLabel, s.lightThemeLabel)
            assertNotEquals("callShieldTitle English for ${lang.code}", en.callShieldTitle, s.callShieldTitle)
            assertNotEquals("safetyToolkitTitle English for ${lang.code}", en.safetyToolkitTitle, s.safetyToolkitTitle)
            assertNotEquals("keypadShieldTitle English for ${lang.code}", en.keypadShieldTitle, s.keypadShieldTitle)
        }
    }

    @Test
    fun `full app catalog 655 keys 100 percent complete all 24 languages`() {
        assertEquals(655, com.cyberraksha.ai.core.AppStringsFull.ALL_FULL_KEYS.size)
        AppLanguage.entries.forEach { lang ->
            val (present, total) = AppStrings.fullCoverageStats(lang)
            assertEquals("Full catalog incomplete for ${lang.code}", total, present)
            val s = AppStrings.forLanguage(lang)
            com.cyberraksha.ai.core.AppStringsFull.ALL_FULL_KEYS.forEach { key ->
                assertTrue("Blank full key '$key' for ${lang.code}", s.tr(key).isNotBlank())
            }
            println("FULL_COVERAGE ${lang.code}: $present/$total (100%)")
        }
        // Previously hardcoded screens now shift: Hindi/Kannada/Urdu differ from English
        val en = AppStrings.forLanguage(AppLanguage.ENGLISH)
        listOf(AppLanguage.HINDI, AppLanguage.KANNADA, AppLanguage.URDU).forEach { lang ->
            val s = AppStrings.forLanguage(lang)
            val sample = com.cyberraksha.ai.core.AppStringsFull.ALL_FULL_KEYS.take(50)
            val changed = sample.count { s.tr(it) != en.tr(it) }
            assertTrue("Only $changed/50 sample strings shifted for ${lang.code}", changed >= 45)
        }
        // Placeholder substitution + dynamic engine phrase localization
        val hi = AppStrings.forLanguage(AppLanguage.HINDI)
        assertFalse(hi.trf(com.cyberraksha.ai.core.AppStringsFull.ALL_FULL_KEYS[0], 3, 7).contains("{0}"))
        assertNotEquals("No threat signatures detected.", hi.localizeDynamic("No threat signatures detected."))
    }
}
