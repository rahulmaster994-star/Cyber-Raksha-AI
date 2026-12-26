package com.cyberraksha.ai

import com.cyberraksha.ai.core.SpamNumberListLogic
import com.cyberraksha.ai.core.SyncedSpamNumber
import com.cyberraksha.ai.ui.call_protection.CallBlocklistStore
import com.cyberraksha.ai.ui.call_protection.TraiPrefixType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpamNumberSyncTest {
    private val now = 1_800_000_000_000L
    private val day = 24L * 60 * 60 * 1000

    @Test
    fun `replace sync prunes expired and applies tombstones`() {
        val incoming = listOf(
            SyncedSpamNumber("+12028670101", "HIGH", now + 90 * day, "FTC_DNC_REPORTED_CALLS"),
            SyncedSpamNumber("+12028670102", "HIGH", now - day, "FTC_DNC_REPORTED_CALLS"),
            SyncedSpamNumber("+919876543210", "CRITICAL", now + 90 * day, "GOV_DATABASE")
        )
        val result = SpamNumberListLogic.replace(incoming, listOf("+1 202-867-0101"), now)
        assertEquals(setOf("9876543210"), result.keys)
    }

    @Test
    fun `encode decode round trip and expiry check`() {
        val entries = mapOf(
            "12028670101" to SyncedSpamNumber("+12028670101", "HIGH", now + day, "FTC_DNC_REPORTED_CALLS")
        )
        val decoded = SpamNumberListLogic.decode(SpamNumberListLogic.encode(entries.values))
        assertEquals("HIGH", decoded["12028670101"]?.riskLevel)
        assertTrue(SpamNumberListLogic.activeEntry(decoded, "+1 (202) 867-0101", now) != null)
        assertNull(SpamNumberListLogic.activeEntry(decoded, "+12028670101", now + 2 * day))
    }

    @Test
    fun `normalization matches indian and us formats`() {
        assertEquals("9876543210", SpamNumberListLogic.normalizeNumber("+91 98765 43210"))
        assertEquals("9876543210", SpamNumberListLogic.normalizeNumber("09876543210"))
        assertEquals("12028670101", SpamNumberListLogic.normalizeNumber("+12028670101"))
        assertEquals(
            CallBlocklistStore.normalizeNumber("+12028670101"),
            SpamNumberListLogic.normalizeNumber("+12028670101")
        )
    }

    @Test
    fun `TRAI prefixes are neutral labels split by series`() {
        assertEquals(TraiPrefixType.PROMOTIONAL_140, CallBlocklistStore.classifyTraiPrefix("1409876543"))
        assertEquals(TraiPrefixType.PROMOTIONAL_140, CallBlocklistStore.classifyTraiPrefix("+911409876543"))
        assertEquals(TraiPrefixType.SERVICE_1600_BFSI_GOVT, CallBlocklistStore.classifyTraiPrefix("1600123456"))
        assertEquals(TraiPrefixType.SERVICE_1601_OTHER, CallBlocklistStore.classifyTraiPrefix("+911601123456"))
        assertEquals(TraiPrefixType.NONE, CallBlocklistStore.classifyTraiPrefix("1602123456"))
        assertEquals(TraiPrefixType.NONE, CallBlocklistStore.classifyTraiPrefix("+919876543210"))
    }
}
