package com.cyberraksha.ai.engine

import java.util.regex.Pattern

data class RiskAssessment(
    val category: String,
    val severity: String, // LOW, MEDIUM, HIGH, CRITICAL
    val riskScore: Float, // 0.0 to 100.0
    val reasons: List<String>,
    val recommendedAction: String,
    val extractedUrls: List<String>
)

object UnifiedRiskEngine {

    // 10 Comprehensive Fraud Categories with High-Precision Signatures
    private val PATTERNS = mapOf(
        "GOV_IMPERSONATION" to listOf(
            Regex("""\bdigital\s+arrest\b""", RegexOption.IGNORE_CASE),
            Regex("""\bcbi\s+(?:notice|order|department|officer|summons|investigation)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bpolice\s+(?:warrant|arrest|summons|fir|custody|investigation)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bnarcotics\s+(?:control|bureau|drugs|parcel|seizure)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bcustoms\s+(?:seizure|confiscation|held|parcel|illegal)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bcyber\s+crime\s+(?:branch|police|department|complaint|cell)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bcourt\s+summons\b""", RegexOption.IGNORE_CASE),
            Regex("""\bed\s+(?:raid|notice|inquiry|investigation)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:arrest\s+warrant|money\s+laundering|skype\s+hearing|digital\s+hearing)\b""", RegexOption.IGNORE_CASE)
        ),
        "OTP_THEFT" to listOf(
            Regex("""\bshare\s+(?:your\s+)?(?:otp|one\s+time\s+password|pin)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:asking|demanding|requesting)\s+(?:for\s+)?(?:the\s+|your\s+)?otp\b""", RegexOption.IGNORE_CASE),
            Regex("""\botp\s+(?:for|to)\s+(?:verification|receive|refund|claim|activation|verify)\b""", RegexOption.IGNORE_CASE),
            Regex("""\btell\s+(?:me\s+)?(?:the\s+)?(?:otp|6\s*digit\s*code|pin)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bsend\s+(?:back\s+)?otp\b""", RegexOption.IGNORE_CASE),
            Regex("""\bforward\s+(?:this\s+)?(?:otp|sms)\b""", RegexOption.IGNORE_CASE),
            Regex("""\benter\s+otp\s+to\s+receive\b""", RegexOption.IGNORE_CASE)
        ),
        "UPI_FRAUD" to listOf(
            Regex("""\benter\s+(?:your\s+)?upi\s*pin\s+(?:to\s+)?(?:receive|get|claim)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:enter|share)\s+(?:your\s+)?upi\s*(?:pin|id)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bcollect\s+request\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:paytm|phonepe|gpay|bhim)\s+(?:cashback|reward|winner|request)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bscan\s+(?:this\s+)?qr\s*(?:code)?\b""", RegexOption.IGNORE_CASE),
            Regex("""\bapprove\s+(?:the\s+)?request\s+to\s+(?:get|receive)\b""", RegexOption.IGNORE_CASE),
            Regex("""\brefund\s+(?:of\s+rs\.?|credited|approved)\b""", RegexOption.IGNORE_CASE)
        ),
        "BANKING_FRAUD" to listOf(
            // Account blocking/suspension threats with flexible tense ("will be blocked", "has been blocked", "to avoid permanent suspension")
            Regex("""\b(?:bank\s+)?account\s+(?:will\s+be|is|has\s+been|was|to\s+be|going\s+to\s+be)?\s*(?:temporarily\s+|permanently\s+)?(?:blocked|suspended|deactivated|frozen|closed)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bkyc\s+(?:verification\s+|details\s+)?(?:is|has|status)?\s*(?:been\s+)?(?:pending|expired|suspended|required|failed|incomplete)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:provide|enter|submit|share|update)\s+(?:your\s+)?(?:banking\s+|login\s+|account\s+)?credentials\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:avoid|prevent)\s+(?:permanent\s+|account\s+)?(?:suspension|deactivation|blocking|closure)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:immediately\s+verify|verify\s+(?:your\s+)?(?:bank\s+)?account)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:update|verify|link|validate)\s+(?:your\s+)?(?:pan|aadhaar|kyc)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bnet\s*banking\s+(?:access\s+)?(?:suspended|blocked|expired)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bunauthorized\s+(?:transaction|login|debit|access)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:sbi|hdfc|icici|axis|pnb|bob|kotak|canara|union\s*bank|bank\s*of\s*baroda)\s*(?:bank)?\s*(?:account|yono|netbanking)?\s*(?:is|has\s+been|will\s+be)?\s*(?:blocked|alert|kyc|suspended)\b""", RegexOption.IGNORE_CASE)
        ),
        "DELIVERY_SCAM" to listOf(
            Regex("""\b(?:parcel|package|courier|shipment)\s+(?:is\s+)?(?:on\s+hold|held|undelivered|delayed)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bupdate\s+(?:delivery\s+)?address\s+(?:within|now|immediately)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bpay\s+(?:pending\s+)?delivery\s+(?:fee|charges|cost)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:indiapost|delhivery|bluedart|speedpost)\s+(?:delivery|parcel|tracking)\b""", RegexOption.IGNORE_CASE)
        ),
        "LOTTERY_SCAM" to listOf(
            Regex("""\b(?:won|winner|congratulations)\s+(?:lottery|prize|lucky\s*draw|reward)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bkbc\s+(?:lottery|winner|jackpot)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bclaim\s+(?:your\s+)?(?:prize|car|cash|reward)\b""", RegexOption.IGNORE_CASE)
        ),
        "LOAN_SCAM" to listOf(
            Regex("""\binstant\s+(?:personal\s+)?loan\s+approved\b""", RegexOption.IGNORE_CASE),
            Regex("""\bloan\s+of\s+rs\.?\s*\d+\s*(?:approved|sanctioned)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bzero\s+(?:interest|cibil|document)\s+loan\b""", RegexOption.IGNORE_CASE)
        ),
        "JOB_SCAM" to listOf(
            Regex("""\bpart\s*time\s+job\s*(?:from\s+home)?\b""", RegexOption.IGNORE_CASE),
            Regex("""\bearn\s+rs\.?\s*\d+\s*(?:daily|per\s+day|hourly)\b""", RegexOption.IGNORE_CASE),
            Regex("""\byoutube\s+(?:like|subscribe|video)\s+and\s+earn\b""", RegexOption.IGNORE_CASE)
        ),
        "INVESTMENT_FRAUD" to listOf(
            Regex("""\bguaranteed\s+(?:\d+%\s*)?(?:returns|profit|roi|income)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bdouble\s+(?:your\s+)?(?:money|paisa|investment)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:crypto|usdt|bitcoin|forex)\s+(?:vip|signal|group|trading\s+profit|doubler|pump|investment)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:paisa\s+double|nivesh\s+karo|daily\s+profit\s+group|guaranteed\s+munafa)\b""", RegexOption.IGNORE_CASE)
        ),
        "LOAN_APP_SCAM" to listOf(
            Regex("""\binstant\s+(?:personal\s+)?loan\s+(?:approved|without\s+cibil|zero\s+cibil|no\s+documents)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:loan|advance)\s+(?:processing|approval|disbursement)\s+fee\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:contact\s+list|morphed\s+photo|send\s+to\s+relatives|loan\s+repayment\s+threat)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:turant\s+loan|bina\s+cibil|kam\s+byaj\s+loan)\b""", RegexOption.IGNORE_CASE)
        ),
        "UTILITY_DISCONNECTION_SCAM" to listOf(
            Regex("""\belectricity\s+(?:bill|power|connection)\s+(?:unpaid|overdue|disconnected|will\s+be\s+cut)\b""", RegexOption.IGNORE_CASE),
            Regex("""\bpower\s+(?:will\s+be\s+)?disconnected\s+(?:tonight|today|in\s+\d+)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:gas|water|broadband)\s+(?:bill|connection)\s+(?:unpaid|disconnected|suspended)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:bijli\s+(?:bill|connection|kat|kaat)|light\s+kat\s+jayegi)\b""", RegexOption.IGNORE_CASE)
        ),
        "SEXTORTION_SCAM" to listOf(
            Regex("""\b(?:video\s+call|intimate\s+video|private\s+video)\s+(?:recorded|viral|upload|leak)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:upload|post|share)\s+(?:your\s+)?video\s+(?:on\s+)?(?:youtube|facebook|instagram|contacts)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:sextortion|pay\s+to\s+delete|nude\s+video|compromised\s+video)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:ashleel\s+video|video\s+viral\s+kar\s+dunga|badnaam)\b""", RegexOption.IGNORE_CASE)
        ),
        "REFUND_ECOMMERCE_SCAM" to listOf(
            Regex("""\b(?:amazon|flipkart|meesho|myntra|swiggy|zomato)\s+(?:refund|order\s+cancelled|cashback|customer\s+care)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:scan\s+qr|enter\s+pin|click\s+link)\s+(?:to\s+)?(?:get|receive|claim)\s+refund\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:wapas\s+paise|refund\s+lijiye|order\s+cancel\s+refund)\b""", RegexOption.IGNORE_CASE)
        ),
        "RENTAL_TICKET_SCAM" to listOf(
            Regex("""\b(?:army|military|cisf|defence)\s+(?:officer|posting|transfer)\s+(?:flat|house|rent|bike|car)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:token\s+amount|gate\s+pass|visit\s+pass|advance\s+booking)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:tatkal|ipl|concert|match)\s+tickets?\s+(?:available|urgent|advance)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:kiraya\s+token|olx\s+qr|fauji\s+officer)\b""", RegexOption.IGNORE_CASE)
        ),
        "TECH_SUPPORT_REMOTE_ACCESS" to listOf(
            Regex("""\b(?:anydesk|teamviewer|quicksupport|rustdesk|ammyy|screen\s*share)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:install|download)\s+(?:remote|support|apk)\s*(?:app|tool)?\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:virus|malware|hacked)\s+detected.*(?:call|support|helpline)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:remote\s+access\s+app|screen\s+share\s+karo|apk\s+install\s+karo)\b""", RegexOption.IGNORE_CASE)
        ),
        "CHARITY_SCAM" to listOf(
            Regex("""\b(?:urgent|emergency)\s+(?:\w+\s+){0,2}(?:medical|cancer|hospital|surgery|flood|disaster)(?:\s+\w+){0,2}\s+(?:donation|help|fund|upi)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:donate\s+via\s+upi|send\s+help\s+(?:on|via)\s+(?:gpay|upi|phonepe|paytm)|orphanage\s+donation|temple\s+fund)\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(?:madad\s+kare|chanda|ilaj\s+ke\s+liye\s+paise|daan\s+kare)\b""", RegexOption.IGNORE_CASE)
        ),
        "REGIONAL_SCAM_KEYWORDS" to listOf(
            // Kannada
            Regex("""(?:khate\s+block|otp\s+kodi|vidyut\s+bill|lottery\s+geddiddira|ಖಾತೆ\s+ಬ್ಲಾಕ್|ಒಟಿಪಿ|ವಿದ್ಯುತ್\s+ಸಂಪರ್ಕ|ಲಾಟರಿ)""", RegexOption.IGNORE_CASE),
            // Tamil
            Regex("""(?:kanakku\s+block|otp\s+anuppunga|minsaara\s+kattanam|lottery\s+vendru|கணக்கு\s+முடக்கப்படும்|ஓடிபி|மின்சார\s+இணைப்பு|லாட்டரி)""", RegexOption.IGNORE_CASE),
            // Telugu
            Regex("""(?:khata\s+block|otp\s+pampandi|current\s+bill\s+cut|lottery\s+gelicharu|ఖాతా\s+బ్లాక్|ఓటీపీ|విద్యుత్\s+కనెక్షన్|లాటరీ)""", RegexOption.IGNORE_CASE)
        )
    )

    private val URL_REGEX = Pattern.compile(
        """(https?://[^\s/$.?#].[^\s]*|(?:www\.)[^\s/$.?#].[^\s]*|[a-zA-Z0-9\-]+(?:\.[a-zA-Z0-9\-]+)*\.(?:com|in|org|net|xyz|top|site|online|club|live|link|vip|app|shop|ru|cn)(?:/[^\s]*)?)""",
        Pattern.CASE_INSENSITIVE
    )

    private val SUSPICIOUS_DOMAINS = listOf(
        "xyz", "top", "site", "online", "club", "live", "link", "vip", "ru", "cn", "cc", "tk"
    )

    // Verified Indian TRAI DLT header entity suffixes (e.g., AD-SBIINB, VK-HDFCBK, VM-ICICIB)
    private val DLT_HEADER_REGEX = Regex("""^[A-Z]{2}-([A-Z0-9]{4,8})(?:-[STPG])?$""")
    private val TRUSTED_DLT_SENDERS = setOf(
        "SBIINB", "SBIPSG", "CBSSBI", "SBIUPI", "SBICRD",
        "HDFCBK", "HDFCCC", "ICICIB", "ICICIT", "AXISBK", "AXISMR",
        "KOTAKB", "PNBSMS", "BOBTXN", "CANBNK", "UNIONB", "IDFCFB",
        "INDUSB", "YESBNK", "CENTBK", "IOBCHN", "PAYTMB", "PHONEP",
        "GOOGLE", "NPCIUP", "UIDAI", "EPFOHO", "INCOMT"
    )

    // Genuine transactional bank/OTP/KYC notices that should not trigger false positives
    // unless they contain a suspicious URL, personal mobile sender, or credential-harvesting ask.
    private val GENUINE_TRANSACTIONAL_REGEX = listOf(
        Regex("""\b(?:is\s+your|use)\s+(?:one\s+time\s+password|otp)\b""", RegexOption.IGNORE_CASE),
        Regex("""\botp\s+(?:is\s+)?\d{4,8}\b""", RegexOption.IGNORE_CASE),
        Regex("""\b\d{4,8}\s+is\s+(?:your\s+)?(?:otp|verification\s+code)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(?:debited|credited)\s+(?:with|by|for)\s+(?:inr|rs\.?)\s*[\d,]+""", RegexOption.IGNORE_CASE),
        Regex("""\bavail(?:able)?\s+bal(?:ance)?\s*(?:is|:)\s*(?:inr|rs\.?)\s*[\d,]+""", RegexOption.IGNORE_CASE),
        Regex("""\b(?:do\s+not|never|don't|dont)\s+share\s+(?:this\s+|your\s+)?(?:otp|pin|cvv|password)\b""", RegexOption.IGNORE_CASE),
        Regex("""\bkyc\s+(?:successfully\s+)?(?:completed|updated|verified|approved)\b""", RegexOption.IGNORE_CASE)
    )

    fun isTrustedDltSender(sender: String?): Boolean {
        if (sender.isNullOrBlank()) return false
        val upper = sender.trim().uppercase()
        val match = DLT_HEADER_REGEX.find(upper) ?: return false
        return TRUSTED_DLT_SENDERS.contains(match.groupValues[1])
    }

    fun extractUrls(text: String): List<String> {
        val urls = mutableListOf<String>()
        val matcher = URL_REGEX.matcher(text)
        while (matcher.find()) {
            val url = matcher.group()
            if (url.length >= 4) {
                urls.add(url)
            }
        }
        return urls
    }

    /**
     * Normalizes common scammer obfuscations (zero-width chars, defanged URLs, spaced letters, leetspeak).
     */
    fun normalizeObfuscatedText(text: String): String {
        var s = text.replace(Regex("[\u200b\u200c\u200d\ufeff]"), "")
        s = s.replace(Regex("""\bhxxps://""", RegexOption.IGNORE_CASE), "https://")
        s = s.replace(Regex("""\bhxxp://""", RegexOption.IGNORE_CASE), "http://")
        s = s.replace("[.]", ".").replace("(.)", ".")
        listOf(
            """\bo\s+t\s+p\b""" to "otp",
            """\bk\s+y\s+c\b""" to "kyc",
            """\bu\s+p\s+i\b""" to "upi",
            """\bp\s+i\s+n\b""" to "pin",
            """\bc\s+b\s+i\b""" to "cbi",
            """\bc\s+v\s+v\b""" to "cvv",
            """\bp\s+a\s+n\b""" to "pan"
        ).forEach { (pattern, replacement) ->
            s = s.replace(Regex(pattern, RegexOption.IGNORE_CASE), replacement)
        }
        s = s.replace(Regex("""\b0tp\b""", RegexOption.IGNORE_CASE), "otp")
            .replace(Regex("""\bup1\b""", RegexOption.IGNORE_CASE), "upi")
            .replace(Regex("""\bp1n\b""", RegexOption.IGNORE_CASE), "pin")
            .replace(Regex("""\bfr33\b""", RegexOption.IGNORE_CASE), "free")
            .replace(Regex("""\bcl@im\b""", RegexOption.IGNORE_CASE), "claim")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return s
    }

    /**
     * Autonomous local AI evaluation of any text content (SMS, Shared Message, Link description).
     * Returns an immediate, non-blocking risk assessment.
     */
    fun evaluate(text: String, sender: String? = null): RiskAssessment {
        val trimmed = normalizeObfuscatedText(text)
        val extractedUrls = extractUrls(trimmed)
        val reasons = mutableListOf<String>()

        var detectedCategory = "BENIGN"
        var maxScore = 0.0f

        // 1. Evaluate known fraud signatures
        for ((category, regexList) in PATTERNS) {
            val textToEvaluate = if (category == "OTP_THEFT") {
                trimmed.replace(
                    Regex("""\b(?:do\s+not|never|don't|dont)\s+share\s+(?:your\s+)?(?:otp|pin|password)\s*(?:with\s+anyone)?\b""", RegexOption.IGNORE_CASE),
                    ""
                )
            } else {
                trimmed
            }

            for (regex in regexList) {
                if (regex.containsMatchIn(textToEvaluate)) {
                    val score = when (category) {
                        "GOV_IMPERSONATION"          -> 98.0f
                        "OTP_THEFT"                  -> 95.0f
                        "UPI_FRAUD"                  -> 92.0f
                        "BANKING_FRAUD"              -> 94.0f
                        "LOTTERY_SCAM"               -> 85.0f
                        "DELIVERY_SCAM"              -> 88.0f
                        "LOAN_SCAM", "LOAN_APP_SCAM" -> 62.0f
                        "INVESTMENT_FRAUD"           -> 65.0f
                        "JOB_SCAM"                   -> 62.0f
                        "UTILITY_DISCONNECTION_SCAM" -> 62.0f
                        "SEXTORTION_SCAM"            -> 92.0f
                        "REFUND_ECOMMERCE_SCAM"      -> 52.0f
                        "RENTAL_TICKET_SCAM"         -> 52.0f
                        "TECH_SUPPORT_REMOTE_ACCESS" -> 58.0f
                        "CHARITY_SCAM"               -> 48.0f
                        "REGIONAL_SCAM_KEYWORDS"     -> 80.0f
                        else                         -> 50.0f
                    }
                    // Corroboration boost: push Phase B categories to HIGH/CRITICAL when paired
                    // with a second signal (link, urgency, payment/credential ask, or remote share).
                    val hasSecondSignal = extractedUrls.isNotEmpty() || Regex(
                        """\b(?:urgent|immediately|tonight|today|aaj\s+raat|turant|unpaid|overdue|kat\s+jayega|otp|pin|cvv|scan\s+qr|upi|pay|advance|fee|token|share\s+screen|screen\s+share|apk\s+install|double\s+your\s+money|guaranteed\s+\d+%|vip\s+group)\b""",
                        RegexOption.IGNORE_CASE
                    ).containsMatchIn(trimmed)
                    val adjustedScore = if (hasSecondSignal && score in 48.0f..68.0f) {
                        (score + 22.0f).coerceAtMost(94.0f)
                    } else {
                        score
                    }
                    if (adjustedScore > maxScore) {
                        maxScore = adjustedScore
                        detectedCategory = category
                        reasons.add("Detected risk signature matching $category: '${regex.find(trimmed)?.value ?: regex.pattern}'")
                    }
                    break
                }
            }
        }

        // 2. High-Pressure Urgency Boost
        val urgencyRegex = Regex(
            """\b(?:urgent|immediately|action\s+required|within\s+\d+\s*(?:minutes?|hours?|mins?|hrs?)|within\s+24\s*hours?)\b""",
            RegexOption.IGNORE_CASE
        )
        val urgencyMatch = urgencyRegex.find(trimmed)
        if (urgencyMatch != null && detectedCategory != "BENIGN") {
            maxScore = (maxScore + 4.0f).coerceAtMost(100.0f)
            reasons.add("High-pressure urgency markers detected ('${urgencyMatch.value}') attempting to induce panic action.")
        }

        // 3. Credential Harvesting Boost
        val credentialRegex = Regex(
            """\b(?:banking\s+credentials|login\s+credentials|passwords?|credentials|netbanking\s+pin)\b""",
            RegexOption.IGNORE_CASE
        )
        val credMatch = credentialRegex.find(trimmed)
        if (credMatch != null && detectedCategory != "BENIGN") {
            maxScore = (maxScore + 4.0f).coerceAtMost(100.0f)
            reasons.add("Credential harvesting attempt targeting sensitive banking authentication credentials.")
        }

        // 4. Evaluate URL threat heuristics if any URLs exist
        if (extractedUrls.isNotEmpty()) {
            for (url in extractedUrls) {
                val lower = url.lowercase()
                val hasSuspiciousTld = SUSPICIOUS_DOMAINS.any { lower.contains(".$it") }
                val hasDeceptiveSubdomain = lower.contains("sbi") || lower.contains("hdfc") ||
                        lower.contains("yono") || lower.contains("kyc") || lower.contains("pan") ||
                        lower.contains("paytm") || lower.contains("phonepe")

                if (hasSuspiciousTld || hasDeceptiveSubdomain) {
                    val boost = if (hasDeceptiveSubdomain) 25.0f else 15.0f
                    maxScore = (maxScore + boost).coerceAtMost(100.0f)
                    if (detectedCategory == "BENIGN") {
                        detectedCategory = "PHISHING_URL"
                    }
                    reasons.add("Suspicious link identified ($url) matching deceptive brand or TLD patterns.")
                }
            }
        }

        // 5. Sender evaluation (suspicious 10-digit mobile numbers sending banking alerts)
        val trustedDlt = isTrustedDltSender(sender)
        if (sender != null && !trustedDlt) {
            val cleanSender = sender.replace(Regex("""[^0-9]"""), "")
            if (cleanSender.length == 10 && (detectedCategory == "BANKING_FRAUD" || detectedCategory == "OTP_THEFT")) {
                maxScore = (maxScore + 5.0f).coerceAtMost(100.0f)
                reasons.add("Institutional alert originated from personal 10-digit number ($sender) instead of authorized bank sender ID.")
            }
        }

        // 5b. Genuine bank / OTP / KYC false-positive suppression
        val hasSuspiciousLink = extractedUrls.any { url ->
            val lower = url.lowercase()
            SUSPICIOUS_DOMAINS.any { lower.contains(".$it") }
        }
        val isGenuineTransactional = GENUINE_TRANSACTIONAL_REGEX.any { it.containsMatchIn(trimmed) }
        val hasCoercionAsk = Regex(
            """\b(?:share\s+(?:your\s+)?(?:otp|pin)|send\s+(?:back\s+)?otp|enter\s+(?:your\s+)?upi\s*pin|digital\s+arrest|call\s+\+?\d{10})\b""",
            RegexOption.IGNORE_CASE
        ).containsMatchIn(trimmed)

        if (isGenuineTransactional && !hasSuspiciousLink && !hasCoercionAsk) {
            if (trustedDlt) {
                maxScore = 5.0f
                detectedCategory = "BENIGN"
                reasons.clear()
                reasons.add("Verified TRAI DLT bank/service sender ($sender) with genuine transactional OTP/alert pattern.")
            } else if (detectedCategory == "OTP_THEFT" || detectedCategory == "BANKING_FRAUD") {
                maxScore = (maxScore - 45.0f).coerceAtLeast(10.0f)
                if (maxScore < 40.0f) {
                    detectedCategory = "BENIGN"
                }
                reasons.add("Score reduced: matches genuine transactional OTP/bank alert wording without suspicious links or coercion.")
            }
        }

        // 6. Map final severity and recommendations
        val severity = when {
            maxScore >= 90.0f -> "CRITICAL"
            maxScore >= 70.0f -> "HIGH"
            maxScore >= 40.0f -> "MEDIUM"
            else -> "LOW"
        }

        val recommendedAction = when (severity) {
            "CRITICAL" -> "URGENT: Do not click any links, send money, or share OTPs. This message contains verified fraud signatures."
            "HIGH"     -> "WARNING: Highly suspicious message. Verify directly through official customer support."
            "MEDIUM"   -> "Caution advised: Unverified sender or unconfirmed offer."
            else       -> "Message appears safe. No known threat signatures detected."
        }

        return RiskAssessment(
            category = detectedCategory,
            severity = severity,
            riskScore = maxScore,
            reasons = reasons.ifEmpty { listOf("No threat signatures detected.") },
            recommendedAction = recommendedAction,
            extractedUrls = extractedUrls
        )
    }
}
