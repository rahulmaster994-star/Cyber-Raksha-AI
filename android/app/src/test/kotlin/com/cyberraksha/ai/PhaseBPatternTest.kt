package com.cyberraksha.ai

import com.cyberraksha.ai.engine.UnifiedRiskEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseBPatternTest {

    @Test
    fun `obfuscation normalizer strips zero-width defangs urls and collapses spaced tokens`() {
        val raw = "Urgent! Sh\u200bare o t p and k y c on hxxps://sbi-kyc[.]xyz now"
        val norm = UnifiedRiskEngine.normalizeObfuscatedText(raw)
        assertFalse(norm.contains("\u200b"))
        assertTrue(norm.contains("otp", ignoreCase = true))
        assertTrue(norm.contains("kyc", ignoreCase = true))
        assertTrue(norm.contains("https://sbi-kyc.xyz", ignoreCase = true))
    }

    @Test
    fun `all eight phase B pattern packs flagged high or critical`() {
        val samples = listOf(
            "Join our crypto VIP group for guaranteed 50% returns and double your money!",
            "Instant personal loan approved without CIBIL. Pay advance processing fee now.",
            "Your electricity power will be disconnected tonight due to unpaid bill.",
            "Your private video call was recorded. Pay to delete or we upload on YouTube.",
            "Amazon refund ready! Scan QR to receive refund for cancelled order.",
            "Army officer posting transfer flat rent. Pay token amount for visit pass.",
            "Install AnyDesk and share screen immediately to fix bank error.",
            "Urgent medical cancer donation needed. Send help via UPI immediately."
        )
        samples.forEach { msg ->
            val res = UnifiedRiskEngine.evaluate(msg)
            assertTrue("Expected HIGH/CRITICAL for: $msg (got ${res.severity} ${res.riskScore})", res.riskScore >= 70.0f)
        }
    }

    @Test
    fun `hindi hinglish scam keywords detected on device`() {
        val bijli = UnifiedRiskEngine.evaluate("Aapka bijli bill unpaid hai, bijli connection kat jayega.")
        assertTrue(bijli.riskScore >= 70.0f)

        val remote = UnifiedRiskEngine.evaluate("Support ke liye screen share karo aur apk install karo.")
        assertTrue(remote.riskScore >= 70.0f)
    }
}
