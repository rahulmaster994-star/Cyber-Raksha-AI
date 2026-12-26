package com.cyberraksha.ai

import com.cyberraksha.ai.core.RealProtectionStatus
import com.cyberraksha.ai.engine.UnifiedRiskEngine
import com.cyberraksha.ai.ui.call_protection.CallBlocklistStore
import com.cyberraksha.ai.ui.call_protection.TraiPrefixType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseAProtectionTest {

    @Test
    fun `trusted DLT sender and genuine OTP suppressed as benign`() {
        assertTrue(UnifiedRiskEngine.isTrustedDltSender("AD-SBIINB"))
        assertTrue(UnifiedRiskEngine.isTrustedDltSender("VK-HDFCBK-T"))
        assertFalse(UnifiedRiskEngine.isTrustedDltSender("+919876543210"))
        assertFalse(UnifiedRiskEngine.isTrustedDltSender("AD-FAKEBK"))

        val res = UnifiedRiskEngine.evaluate(
            text = "482910 is your OTP for SBI login. Do not share this OTP with anyone.",
            sender = "AD-SBIINB"
        )
        assertEquals("BENIGN", res.category)
        assertEquals("LOW", res.severity)
        assertTrue(res.riskScore <= 10.0f)
    }

    @Test
    fun `scam KYC message from personal mobile still flagged critical`() {
        val res = UnifiedRiskEngine.evaluate(
            text = "Urgent! Your SBI bank account will be blocked today. Update KYC immediately at https://sbi-kyc-verify.xyz",
            sender = "+919876543210"
        )
        assertTrue(res.severity == "CRITICAL" || res.severity == "HIGH")
        assertTrue(res.riskScore >= 70.0f)
    }

    @Test
    fun `TRAI 140 and 160 prefix classification`() {
        assertEquals(TraiPrefixType.PROMOTIONAL_140, CallBlocklistStore.classifyTraiPrefix("1409876543"))
        assertEquals(TraiPrefixType.PROMOTIONAL_140, CallBlocklistStore.classifyTraiPrefix("+911409876543"))
        assertEquals(TraiPrefixType.SERVICE_1600_BFSI_GOVT, CallBlocklistStore.classifyTraiPrefix("1600123456"))
        assertEquals(TraiPrefixType.NONE, CallBlocklistStore.classifyTraiPrefix("+919876543210"))
    }

    @Test
    fun `real protection posture reflects actual OS state not toggles`() {
        val allOff = RealProtectionStatus(
            smsPermissionGranted = false,
            callScreeningRoleHeld = false,
            notificationListenerEnabled = false,
            vpnServiceRunning = false
        )
        assertEquals(
            "ACTION_REQUIRED",
            allOff.computePosture(autonomousEnabled = true, smsPref = true, callPref = true, webPref = true)
        )

        val partial = allOff.copy(smsPermissionGranted = true)
        assertEquals(
            "PARTIAL",
            partial.computePosture(autonomousEnabled = true, smsPref = true, callPref = true, webPref = true)
        )

        val protected = allOff.copy(
            smsPermissionGranted = true,
            callScreeningRoleHeld = true,
            vpnServiceRunning = true
        )
        assertEquals(
            "PROTECTED",
            protected.computePosture(autonomousEnabled = true, smsPref = true, callPref = true, webPref = true)
        )
        assertEquals(
            "PAUSED",
            protected.computePosture(autonomousEnabled = false, smsPref = true, callPref = true, webPref = true)
        )
    }
}
