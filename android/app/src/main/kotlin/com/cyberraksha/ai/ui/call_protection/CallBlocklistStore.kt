package com.cyberraksha.ai.ui.call_protection

import android.content.Context
import org.json.JSONObject

/**
 * TRAI numbering series are NEUTRAL labels, never spam verdicts by themselves:
 * 140xx = promotional (user DND choice governs; do not auto-block/tag spam),
 * 1600xx = BFSI/government service, 1601xx = other-sector service
 * (service series must never be blocked/filtered on prefix alone).
 */
enum class TraiPrefixType {
    PROMOTIONAL_140,
    SERVICE_1600_BFSI_GOVT,
    SERVICE_1601_OTHER,
    NONE
}

data class CachedCallReputation(
    val normalizedNumber: String,
    val riskLevel: String,
    val category: String,
    val riskScore: Float,
    val cachedAtMs: Long
)

/**
 * Fast, offline-safe local call blocklist, "Not Spam" allowlist, and reputation cache.
 * Used by CyberRakshaCallScreeningService for sub-second (<10ms) offline screening decisions.
 */
object CallBlocklistStore {
    private const val PREFS_NAME = "cyber_raksha_call_blocklist"
    private const val KEY_BLOCKED = "blocked_numbers"
    private const val KEY_NOT_SPAM = "not_spam_numbers"
    private const val KEY_CACHE = "reputation_cache_json"
    private const val CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L // 7 days

    fun normalizeNumber(raw: String): String {
        val digits = raw.replace(Regex("[^0-9]"), "")
        return when {
            digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
            digits.length == 13 && digits.startsWith("091") -> digits.substring(3)
            digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
            else -> digits
        }
    }

    fun classifyTraiPrefix(raw: String): TraiPrefixType {
        val norm = normalizeNumber(raw)
        return when {
            norm.length >= 10 && norm.startsWith("140") -> TraiPrefixType.PROMOTIONAL_140
            norm.length >= 10 && norm.startsWith("1600") -> TraiPrefixType.SERVICE_1600_BFSI_GOVT
            norm.length >= 10 && norm.startsWith("1601") -> TraiPrefixType.SERVICE_1601_OTHER
            else -> TraiPrefixType.NONE
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isBlocked(context: Context, rawNumber: String): Boolean {
        val norm = normalizeNumber(rawNumber)
        if (norm.isBlank()) return false
        if (isNotSpam(context, norm)) return false
        return getBlockedNumbers(context).contains(norm)
    }

    fun isNotSpam(context: Context, rawNumber: String): Boolean {
        val norm = normalizeNumber(rawNumber)
        if (norm.isBlank()) return false
        return getNotSpamNumbers(context).contains(norm)
    }

    fun getBlockedNumbers(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_BLOCKED, emptySet())?.toSet() ?: emptySet()

    fun getNotSpamNumbers(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_NOT_SPAM, emptySet())?.toSet() ?: emptySet()

    fun blockNumber(context: Context, rawNumber: String) {
        val norm = normalizeNumber(rawNumber)
        if (norm.isBlank()) return
        val blocked = getBlockedNumbers(context).toMutableSet()
        val allow = getNotSpamNumbers(context).toMutableSet()
        blocked.add(norm)
        allow.remove(norm)
        prefs(context).edit()
            .putStringSet(KEY_BLOCKED, blocked)
            .putStringSet(KEY_NOT_SPAM, allow)
            .apply()
    }

    fun unblockNumber(context: Context, rawNumber: String) {
        val norm = normalizeNumber(rawNumber)
        if (norm.isBlank()) return
        val blocked = getBlockedNumbers(context).toMutableSet()
        blocked.remove(norm)
        prefs(context).edit()
            .putStringSet(KEY_BLOCKED, blocked)
            .apply()
    }

    fun markNotSpam(context: Context, rawNumber: String) {
        val norm = normalizeNumber(rawNumber)
        if (norm.isBlank()) return
        val blocked = getBlockedNumbers(context).toMutableSet()
        val allow = getNotSpamNumbers(context).toMutableSet()
        blocked.remove(norm)
        allow.add(norm)
        // Drop cached reputation too, so a stale CRITICAL cannot re-block.
        val rawJson = prefs(context).getString(KEY_CACHE, "{}") ?: "{}"
        val root = runCatching { JSONObject(rawJson) }.getOrElse { JSONObject() }
        root.remove(norm)
        prefs(context).edit()
            .putStringSet(KEY_BLOCKED, blocked)
            .putStringSet(KEY_NOT_SPAM, allow)
            .putString(KEY_CACHE, root.toString())
            .apply()
        // Allowlist wins over synced spam-number lists immediately.
        com.cyberraksha.ai.core.ThreatListStore.removeScamNumber(context, rawNumber)
    }

    fun cacheReputation(
        context: Context,
        rawNumber: String,
        riskLevel: String,
        category: String,
        riskScore: Float
    ) {
        val norm = normalizeNumber(rawNumber)
        if (norm.isBlank()) return
        val rawJson = prefs(context).getString(KEY_CACHE, "{}") ?: "{}"
        val root = runCatching { JSONObject(rawJson) }.getOrElse { JSONObject() }
        val entry = JSONObject().apply {
            put("riskLevel", riskLevel.uppercase())
            put("category", category)
            put("riskScore", riskScore.toDouble())
            put("cachedAtMs", System.currentTimeMillis())
        }
        root.put(norm, entry)
        prefs(context).edit().putString(KEY_CACHE, root.toString()).apply()
    }

    fun getCachedReputation(context: Context, rawNumber: String): CachedCallReputation? {
        val norm = normalizeNumber(rawNumber)
        if (norm.isBlank()) return null
        val rawJson = prefs(context).getString(KEY_CACHE, null) ?: return null
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        val entry = root.optJSONObject(norm) ?: return null
        val cachedAt = entry.optLong("cachedAtMs", 0L)
        if (System.currentTimeMillis() - cachedAt > CACHE_TTL_MS) return null
        return CachedCallReputation(
            normalizedNumber = norm,
            riskLevel = entry.optString("riskLevel", "UNKNOWN"),
            category = entry.optString("category", "UNKNOWN"),
            riskScore = entry.optDouble("riskScore", 0.0).toFloat(),
            cachedAtMs = cachedAt
        )
    }
}
