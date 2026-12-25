package com.cyberraksha.ai

import com.cyberraksha.ai.engine.ApkRiskChecker
import com.cyberraksha.ai.engine.EmailSecurityChecker
import com.cyberraksha.ai.engine.SimSwapGuidance
import com.cyberraksha.ai.engine.UnifiedRiskEngine
import com.cyberraksha.ai.engine.UpiQrChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseCCheckersTest {

    @Test
    fun `UPI collect request and deceptive refund note flagged high or critical`() {
        val collect = UpiQrChecker.analyze("upi://collect?pa=refund.helpdesk@ybl&pn=Refund&am=9500&tn=Claim%20cashback")
        assertTrue(collect.isValidUpi)
        assertTrue(collect.isCollectRequest)
        assertTrue(collect.riskLevel == "CRITICAL" || collect.riskLevel == "HIGH")

        val safe = UpiQrChecker.analyze("upi://pay?pa=localchai@okaxis&pn=ChaiShop&am=20&cu=INR")
        assertTrue(safe.isValidUpi)
        assertFalse(safe.isCollectRequest)
        assertEquals("LOW", safe.riskLevel)

        val invalid = UpiQrChecker.analyze("https://example.com")
        assertFalse(invalid.isValidUpi)
        assertEquals("UNKNOWN", invalid.riskLevel)
    }

    @Test
    fun `APK risk checker flags debug-signed impersonating accessibility trojan`() {
        val bad = ApkRiskChecker.assessMetadata(
            packageName = "com.fake.sbi.kycupdate",
            appLabel = "SBI YONO KYC Update",
            requestedPermissions = listOf(
                "android.permission.BIND_ACCESSIBILITY_SERVICE",
                "android.permission.RECEIVE_SMS",
                "android.permission.REQUEST_INSTALL_PACKAGES"
            ),
            isDebugSigned = true
        )
        assertEquals("CRITICAL", bad.riskLevel)
        assertTrue(bad.uninstallGuidance.isNotEmpty())

        val clean = ApkRiskChecker.assessMetadata(
            packageName = "org.example.notes",
            appLabel = "Simple Notes",
            requestedPermissions = listOf("android.permission.INTERNET"),
            isDebugSigned = false
        )
        assertEquals("LOW", clean.riskLevel)
    }

    @Test
    fun `Email checker detects reply-to mismatch and freemail bank impersonation`() {
        val spoof = EmailSecurityChecker.analyze(
            fromHeader = "SBI Alerts <sbisupport@gmail.com>",
            replyToHeader = "collect@evil.invalid",
            subject = "Urgent SBI KYC blocked",
            body = "Your SBI account will be blocked today. Update KYC immediately."
        )
        assertTrue(spoof.riskLevel == "CRITICAL" || spoof.riskLevel == "HIGH")

        val legit = EmailSecurityChecker.analyze(
            fromHeader = "alice@example.org",
            subject = "Meeting notes",
            body = "Here are the meeting notes from Thursday."
        )
        assertEquals("LOW", legit.riskLevel)
    }

    @Test
    fun `SIM swap guidance contains warning signs and 1930 helpline`() {
        assertTrue(SimSwapGuidance.WARNING_SIGNS.size >= 3)
        assertTrue(SimSwapGuidance.EMERGENCY_STEPS.any { it.contains("1930") })
    }

    @Test
    fun `single-match phase B benign mention stays below HIGH without corroboration`() {
        val singleCharity = UnifiedRiskEngine.evaluate("Thank you for your orphanage donation receipt.")
        assertTrue(singleCharity.riskScore < 70.0f)

        val singleAnyDesk = UnifiedRiskEngine.evaluate("We installed AnyDesk for the office printer setup.")
        assertTrue(singleAnyDesk.riskScore < 70.0f)
    }
}
