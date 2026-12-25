package com.cyberraksha.ai.engine

import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class UpiScanResult(
    val isValidUpi: Boolean,
    val isCollectRequest: Boolean,
    val payeeVpa: String,
    val payeeName: String,
    val amount: Double?,
    val note: String,
    val riskScore: Float,
    val riskLevel: String, // LOW, MEDIUM, HIGH, CRITICAL, UNKNOWN
    val reasons: List<String>,
    val doNotAction: String
)

/**
 * Pure-JVM offline UPI QR / deep-link analyzer.
 * Parses upi://pay and upi://collect payloads and warns BEFORE the user approves a payment.
 */
object UpiQrChecker {

    private val DECEPTIVE_NOTE_REGEX = Regex(
        """\b(?:refund|cashback|reward|prize|lottery|kyc|receive|claim|bonus|olx|army|token|verify|unlock)\b""",
        RegexOption.IGNORE_CASE
    )
    private val SUSPICIOUS_VPA_REGEX = Regex(
        """(?:refund|cashback|kyc|helpdesk|support|customercare|lottery|reward|prize|admin|police|cbi)""",
        RegexOption.IGNORE_CASE
    )

    fun analyze(rawPayload: String): UpiScanResult {
        val trimmed = rawPayload.trim()
        if (!trimmed.lowercase().startsWith("upi://")) {
            return UpiScanResult(
                isValidUpi = false,
                isCollectRequest = false,
                payeeVpa = "",
                payeeName = "",
                amount = null,
                note = "",
                riskScore = 0f,
                riskLevel = "UNKNOWN",
                reasons = listOf("Input is not a valid upi:// payment or collect URI."),
                doNotAction = "Do not proceed unless you verify the QR source in person."
            )
        }

        val withoutScheme = trimmed.substring(6)
        val path = withoutScheme.substringBefore("?").lowercase().trim('/')
        val query = withoutScheme.substringAfter("?", "")
        val params = mutableMapOf<String, String>()
        if (query.isNotBlank()) {
            query.split("&").forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val k = pair.substring(0, idx).lowercase()
                    val v = runCatching {
                        URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8.name())
                    }.getOrDefault(pair.substring(idx + 1))
                    params[k] = v.trim()
                }
            }
        }

        val isCollect = path == "collect" || params["mode"]?.equals("collect", true) == true
        val pa = params["pa"] ?: ""
        val pn = params["pn"] ?: ""
        val tn = params["tn"] ?: ""
        val amount = params["am"]?.replace(",", "")?.toDoubleOrNull()
        val callbackUrl = params["url"] ?: ""

        var score = 0f
        val reasons = mutableListOf<String>()

        if (isCollect) {
            score += 65f
            reasons.add("This is a UPI COLLECT request — approving it DEBITS money from your account (never needed to receive money).")
        }

        if (pa.isBlank() || !pa.contains("@")) {
            score += 20f
            reasons.add("Missing or malformed payee UPI ID (pa parameter).")
        } else if (SUSPICIOUS_VPA_REGEX.containsMatchIn(pa)) {
            score += 35f
            reasons.add("Payee UPI ID '$pa' uses deceptive support/refund/prize keywords.")
        }

        if (tn.isNotBlank() && DECEPTIVE_NOTE_REGEX.containsMatchIn(tn)) {
            score += 35f
            reasons.add("Transaction note ('$tn') uses refund/cashback/KYC/lottery pretext — remember: you NEVER enter UPI PIN to receive money.")
        }

        if (amount != null && amount >= 5000.0) {
            score += 15f
            reasons.add("High pre-filled payment amount: Rs $amount. Double-check before entering UPI PIN.")
        }

        if (callbackUrl.isNotBlank()) {
            score += 20f
            reasons.add("Contains external callback URL parameter ($callbackUrl).")
        }

        score = score.coerceIn(0f, 100f)
        val level = when {
            score >= 85f -> "CRITICAL"
            score >= 60f -> "HIGH"
            score >= 30f -> "MEDIUM"
            else -> "LOW"
        }

        val doNotAction = when (level) {
            "CRITICAL", "HIGH" -> "DO NOT enter your UPI PIN or approve this request. Receiving a refund or cashback NEVER requires a PIN."
            "MEDIUM" -> "PAUSE and verify the payee name and amount directly before authorizing."
            else -> "Always verify the payee name on your UPI app screen before entering your PIN."
        }

        return UpiScanResult(
            isValidUpi = true,
            isCollectRequest = isCollect,
            payeeVpa = pa,
            payeeName = pn,
            amount = amount,
            note = tn,
            riskScore = score,
            riskLevel = level,
            reasons = reasons.ifEmpty { listOf("Standard upi://pay link without obvious refund/collect red flags.") },
            doNotAction = doNotAction
        )
    }
}
