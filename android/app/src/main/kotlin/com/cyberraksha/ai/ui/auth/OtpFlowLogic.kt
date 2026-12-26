package com.cyberraksha.ai.ui.auth

/**
 * Pure-JVM state & transition logic for Mobile OTP Verification.
 * Guarantees:
 * - If telecom_delivered == false (or send fails), NEVER shows an OTP input field.
 * - On wrong/expired/locked/network error during verify, dialog STAYS OPEN with a visible error.
 * - isVerified becomes true ONLY on a real successful verify-mobile-otp response.
 */
enum class OtpDialogMode {
    CLOSED,
    COMING_SOON,    // telecom_delivered == false or send failed: no input field, Continue only
    AWAITING_CODE,  // telecom_delivered == true: 6-digit input + resend + expiry note
    VERIFIED        // real verify succeeded
}

data class OtpUiState(
    val mode: OtpDialogMode = OtpDialogMode.CLOSED,
    val maskedMobile: String = "",
    val message: String = "",
    val errorText: String? = null,
    val expiryMinutes: Int = 10,
    val resendCooldownSeconds: Int = 30,
    val isBusy: Boolean = false
)

object OtpFlowLogic {

    fun onSendResult(
        success: Boolean,
        telecomDelivered: Boolean,
        maskedMobile: String? = null,
        expiryMinutes: Int = 10,
        resendCooldownSeconds: Int = 30,
        serverMessage: String? = null
    ): OtpUiState {
        if (!success || !telecomDelivered) {
            return OtpUiState(
                mode = OtpDialogMode.COMING_SOON,
                maskedMobile = maskedMobile.orEmpty(),
                message = com.cyberraksha.ai.core.CurrentStrings.trf("f_sms_verification_is_coming_soon_your_number_is_s_f9ef5f"),
                errorText = null,
                isBusy = false
            )
        }
        val numLabel = if (!maskedMobile.isNullOrBlank()) maskedMobile else com.cyberraksha.ai.core.CurrentStrings.trf("f_your_registered_indian_mobile_number_844a12")
        return OtpUiState(
            mode = OtpDialogMode.AWAITING_CODE,
            maskedMobile = maskedMobile.orEmpty(),
            message = serverMessage?.takeIf { it.isNotBlank() }
                ?: com.cyberraksha.ai.core.CurrentStrings.trf("f_we_sent_a_6_digit_verification_code_to_0_valid_f_a688ff", numLabel, expiryMinutes),
            errorText = null,
            expiryMinutes = expiryMinutes,
            resendCooldownSeconds = resendCooldownSeconds,
            isBusy = false
        )
    }

    fun onVerifySuccess(current: OtpUiState): OtpUiState = current.copy(
        mode = OtpDialogMode.VERIFIED,
        errorText = null,
        isBusy = false
    )

    fun onVerifyFailure(current: OtpUiState, errorDetail: String): OtpUiState = current.copy(
        mode = OtpDialogMode.AWAITING_CODE, // NEVER close dialog or mark verified on failure
        errorText = errorDetail.ifBlank { com.cyberraksha.ai.core.CurrentStrings.trf("f_verification_failed_please_check_the_code_and_tr_141cbf") },
        isBusy = false
    )

    fun isValidIndianMobile(raw: String): Boolean {
        var clean = raw.replace(Regex("[\\s\\-()]"), "")
        if (clean.startsWith("+91")) clean = clean.removePrefix("+91")
        else if (clean.startsWith("91") && clean.length == 12) clean = clean.removePrefix("91")
        else if (clean.startsWith("0") && clean.length == 11) clean = clean.removePrefix("0")
        return Regex("^[6-9]\\d{9}$").matches(clean)
    }

    fun parseFastApiDetail(errorBody: String?, fallback: String): String {
        if (errorBody.isNullOrBlank()) return fallback
        val match = Regex("\"detail\"\\s*:\\s*\"([^\"]+)\"").find(errorBody)
        return match?.groupValues?.getOrNull(1) ?: fallback
    }
}
