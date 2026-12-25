package com.cyberraksha.ai

import com.cyberraksha.ai.engine.ClipboardUpiHelper
import com.cyberraksha.ai.engine.RemoteAccessDetector
import com.cyberraksha.ai.engine.UnifiedRiskEngine
import com.cyberraksha.ai.vpn.CyberRakshaDnsVpnService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddendumFeaturesTest {

    @Test
    fun `DNS heuristic flags punycode and risky-TLD brand impersonation but spares legit roots`() {
        assertTrue(CyberRakshaDnsVpnService.isSuspiciousHeuristicDomain("sbi-kyc-update.xyz"))
        assertTrue(CyberRakshaDnsVpnService.isSuspiciousHeuristicDomain("xn--sbl-bank-90a.com"))
        assertTrue(CyberRakshaDnsVpnService.isSuspiciousHeuristicDomain("yono-verify.top"))
        assertFalse(CyberRakshaDnsVpnService.isSuspiciousHeuristicDomain("onlinesbi.sbi"))
        assertFalse(CyberRakshaDnsVpnService.isSuspiciousHeuristicDomain("hdfcbank.com"))
        assertFalse(CyberRakshaDnsVpnService.isSuspiciousHeuristicDomain("example.com"))
    }

    @Test
    fun `remote access package detector matches known tools`() {
        assertTrue(RemoteAccessDetector.isRemoteAccessPackage("com.anydesk.anydeskandroid"))
        assertTrue(RemoteAccessDetector.isRemoteAccessPackage("com.teamviewer.quicksupport.market"))
        assertTrue(RemoteAccessDetector.isRemoteAccessPackage("com.carriez.flutter_hbb"))
        assertFalse(RemoteAccessDetector.isRemoteAccessPackage("com.google.android.gm"))
    }

    @Test
    fun `clipboard UPI helper detects upi URI and VPA while skipping ordinary emails`() {
        val uri = ClipboardUpiHelper.findUpiCandidate("upi://pay?pa=shop@okaxis&am=100")
        assertNotNull(uri)
        assertTrue(uri!!.isUpiUri)

        val vpa = ClipboardUpiHelper.findUpiCandidate("Please send to fraudhelp@ybl")
        assertNotNull(vpa)
        assertFalse(vpa!!.isUpiUri)
        assertEquals("fraudhelp@ybl", vpa.candidate)

        assertNull(ClipboardUpiHelper.findUpiCandidate("Email me at alice@gmail.com"))
    }

    @Test
    fun `Kannada Tamil Telugu scam keywords detected on device`() {
        val kn = UnifiedRiskEngine.evaluate("Nimma khate block agutte, otp kodi")
        assertTrue(kn.riskScore >= 70.0f)

        val ta = UnifiedRiskEngine.evaluate("உங்கள் கணக்கு முடக்கப்படும், ஓடிபி அனுப்பவும்")
        assertTrue(ta.riskScore >= 70.0f)

        val te = UnifiedRiskEngine.evaluate("Mee khata block avutundi, otp pampandi")
        assertTrue(te.riskScore >= 70.0f)
    }
}
