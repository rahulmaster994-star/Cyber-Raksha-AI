package com.cyberraksha.ai.engine

data class EmailRiskResult(
    val riskScore: Float,
    val riskLevel: String,
    val category: String,
    val reasons: List<String>,
    val doNotAction: String,
    val extractedUrls: List<String>
)

/**
 * On-device email paste/share checker.
 * Evaluates From vs Reply-To spoofing, freemail impersonation, and body phishing patterns.
 */
object EmailSecurityChecker {

    private val FREEMAIL_DOMAINS = setOf(
        "gmail.com", "yahoo.com", "yahoo.in", "outlook.com", "hotmail.com", "rediffmail.com", "proton.me"
    )
    private val INSTITUTION_KEYWORDS = listOf(
        "sbi", "hdfc", "icici", "axis", "rbi", "income tax", "incometax", "cbi", "police",
        "customs", "amazon", "flipkart", "paytm", "phonepe", "microsoft", "apple"
    )

    private fun extractDomain(email: String): String {
        val clean = email.substringAfter("<", email).substringBefore(">").trim().lowercase()
        return clean.substringAfter("@", "").trim()
    }

    fun analyze(
        fromHeader: String,
        replyToHeader: String = "",
        subject: String = "",
        body: String
    ): EmailRiskResult {
        val reasons = mutableListOf<String>()
        var score = 0f

        val fromDomain = extractDomain(fromHeader)
        val replyDomain = extractDomain(replyToHeader)
        val combined = "$subject\n$body"
        val combinedLow = combined.lowercase()

        if (fromDomain.isNotBlank() && replyDomain.isNotBlank() && fromDomain != replyDomain) {
            score += 35f
            reasons.add("Sender/Reply-To domain mismatch: '$fromDomain' vs '$replyDomain' (common phishing spoofing tactic).")
        }

        if (fromDomain in FREEMAIL_DOMAINS) {
            val claimsInstitution = INSTITUTION_KEYWORDS.any {
                fromHeader.lowercase().contains(it) || subject.lowercase().contains(it)
            }
            if (claimsInstitution) {
                score += 40f
                reasons.add("Claims to be an official bank/government/brand but sent from freemail domain '$fromDomain'.")
            }
        }

        val bodyRisk = UnifiedRiskEngine.evaluate(combined, sender = fromHeader.ifBlank { null })
        if (bodyRisk.riskScore > 0f && bodyRisk.category != "BENIGN") {
            score = maxOf(score, bodyRisk.riskScore)
            reasons.addAll(bodyRisk.reasons)
        }

        score = score.coerceIn(0f, 100f)
        val level = when {
            score >= 85f -> "CRITICAL"
            score >= 65f -> "HIGH"
            score >= 35f -> "MEDIUM"
            else -> "LOW"
        }
        val doNotAction = when (level) {
            "CRITICAL", "HIGH" -> "DO NOT click links, download attachments, or reply with personal/banking info."
            "MEDIUM" -> "Verify the sender independently via their official website or customer care."
            else -> "No strong phishing signals detected. Stay cautious with unexpected attachments."
        }

        return EmailRiskResult(
            riskScore = score,
            riskLevel = level,
            category = if (bodyRisk.category != "BENIGN") bodyRisk.category else if (score >= 35f) "EMAIL_SPOOFING" else "BENIGN",
            reasons = reasons.ifEmpty { listOf("No email spoofing or phishing indicators detected.") },
            doNotAction = doNotAction,
            extractedUrls = bodyRisk.extractedUrls
        )
    }
}
