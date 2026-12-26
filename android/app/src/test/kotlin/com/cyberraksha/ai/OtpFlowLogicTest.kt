package com.cyberraksha.ai

import com.cyberraksha.ai.ui.auth.OtpDialogMode
import com.cyberraksha.ai.ui.auth.OtpFlowLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OtpFlowLogicTest {

    @Test
    fun `delivered false shows coming soon mode with no OTP entry`() {
        val state = OtpFlowLogic.onSendResult(
            success = true,
            telecomDelivered = false,
            maskedMobile = "+91 ******4321"
        )
        assertEquals(OtpDialogMode.COMING_SOON, state.mode)
        assertTrue(state.message.contains("coming soon", ignoreCase = true))
        assertNull(state.errorText)
    }

    @Test
    fun `send failure shows coming soon mode`() {
        val state = OtpFlowLogic.onSendResult(success = false, telecomDelivered = false)
        assertEquals(OtpDialogMode.COMING_SOON, state.mode)
    }

    @Test
    fun `delivered true opens awaiting code mode with cooldown`() {
        val state = OtpFlowLogic.onSendResult(
            success = true,
            telecomDelivered = true,
            maskedMobile = "+91 ******4321",
            expiryMinutes = 10,
            resendCooldownSeconds = 30
        )
        assertEquals(OtpDialogMode.AWAITING_CODE, state.mode)
        assertEquals(30, state.resendCooldownSeconds)
        assertEquals(10, state.expiryMinutes)
        assertTrue(state.message.contains("+91 ******4321"))
    }

    @Test
    fun `wrong OTP keeps dialog open with visible error`() {
        val start = OtpFlowLogic.onSendResult(true, true, "+91 ******4321")
        val afterFail = OtpFlowLogic.onVerifyFailure(start, "Incorrect OTP. 2 attempt(s) remaining.")
        assertEquals(OtpDialogMode.AWAITING_CODE, afterFail.mode)
        assertNotNull(afterFail.errorText)
        assertTrue(afterFail.errorText!!.contains("2 attempt"))
        assertFalse(afterFail.isBusy)
    }

    @Test
    fun `verify success marks state verified and clears error`() {
        val start = OtpFlowLogic.onVerifyFailure(
            OtpFlowLogic.onSendResult(true, true, "+91 ******4321"),
            "Incorrect OTP. 2 attempt(s) remaining."
        )
        val done = OtpFlowLogic.onVerifySuccess(start)
        assertEquals(OtpDialogMode.VERIFIED, done.mode)
        assertNull(done.errorText)
    }

    @Test
    fun `validates Indian mobile numbers and parses FastAPI detail`() {
        assertTrue(OtpFlowLogic.isValidIndianMobile("9876543210"))
        assertTrue(OtpFlowLogic.isValidIndianMobile("+91 98765 43210"))
        assertFalse(OtpFlowLogic.isValidIndianMobile("1234567890"))
        assertFalse(OtpFlowLogic.isValidIndianMobile("98765"))
        assertEquals(
            "Incorrect OTP. 1 attempt(s) remaining.",
            OtpFlowLogic.parseFastApiDetail("""{"detail":"Incorrect OTP. 1 attempt(s) remaining."}""", "fallback")
        )
    }
}
