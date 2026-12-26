package com.cyberraksha.ai.core

import android.content.Context
import java.time.Instant

data class SyncedSpamNumber(
    val number: String,
    val riskLevel: String,
    val expiresAtMs: Long,
    val source: String = ""
)

/**
 * Pure expiry/encoding logic for synced spam numbers (unit-testable, no Android deps).
 * Storage format per line: normalizedNumber<TAB>expiresAtMs<TAB>riskLevel<TAB>source
 */
object SpamNumberListLogic {
    fun normalizeNumber(raw: String): String {
        val digits = raw.replace(Regex("[^0-9]"), "")
        return when {
            digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
            digits.length == 13 && digits.startsWith("091") -> digits.substring(3)
            digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
            else -> digits // e.g. US +1 numbers stay 11 digits starting with 1
        }
    }

    fun parseExpiryMs(iso: String?, nowMs: Long): Long =
        runCatching { Instant.parse(iso).toEpochMilli() }
            .getOrElse { nowMs + 90L * 24 * 60 * 60 * 1000 }

    fun encode(entries: Collection<SyncedSpamNumber>): String =
        entries.joinToString("\n") { e ->
            listOf(normalizeNumber(e.number), e.expiresAtMs.toString(),
                e.riskLevel.uppercase(), e.source).joinToString("\t")
        }

    fun decode(raw: String?): Map<String, SyncedSpamNumber> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.lineSequence().mapNotNull { line ->
            val parts = line.split("\t")
            if (parts.size < 3) return@mapNotNull null
            val number = normalizeNumber(parts[0])
            val expiry = parts[1].toLongOrNull() ?: return@mapNotNull null
            if (number.isBlank()) null
            else number to SyncedSpamNumber(number, parts[2], expiry, parts.getOrElse(3) { "" })
        }.toMap()
    }

    fun pruneExpired(
        entries: Map<String, SyncedSpamNumber>,
        nowMs: Long
    ): Map<String, SyncedSpamNumber> = entries.filterValues { it.expiresAtMs > nowMs }

    /** Full replace from a server sync page set, minus tombstones and expired rows. */
    fun replace(
        incoming: Collection<SyncedSpamNumber>,
        tombstoneNumbers: Collection<String>,
        nowMs: Long
    ): Map<String, SyncedSpamNumber> {
        val tombstones = tombstoneNumbers.map { normalizeNumber(it) }.toSet()
        return pruneExpired(
            incoming.associateBy { normalizeNumber(it.number) }
                .filterKeys { it.isNotBlank() && it !in tombstones },
            nowMs
        )
    }

    fun activeEntry(
        entries: Map<String, SyncedSpamNumber>,
        rawNumber: String,
        nowMs: Long
    ): SyncedSpamNumber? =
        entries[normalizeNumber(rawNumber)]?.takeIf { it.expiresAtMs > nowMs }
}

/**
 * Persists synced threat intelligence lists (domains, scam numbers with expiry,
 * last-sync timestamp) so DNS VPN and Call Screening work offline across restarts.
 * Spam numbers are replace-synced (not merge-only): expired/disputed numbers are
 * removed via expiry pruning and server tombstones.
 */
object ThreatListStore {
    private const val PREFS_NAME = "cyber_raksha_threat_lists"
    private const val KEY_DOMAINS = "synced_malicious_domains"
    private const val KEY_NUMBERS = "synced_scam_numbers" // legacy merge-only set
    private const val KEY_NUMBERS_V2 = "synced_scam_numbers_v2"
    private const val KEY_UPDATED_AT = "threat_list_updated_at"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveDomains(context: Context, domains: Collection<String>) {
        val cleaned = domains.map { it.lowercase().trim().trimEnd('.') }.filter { it.isNotBlank() }.toSet()
        val merged = getDomains(context).toMutableSet().apply { addAll(cleaned) }
        prefs(context).edit()
            .putStringSet(KEY_DOMAINS, merged)
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()
    }

    fun getDomains(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_DOMAINS, emptySet())?.toSet() ?: emptySet()

    /** Legacy merge entry point; entries now carry a 90-day expiry. */
    fun saveScamNumbers(context: Context, numbers: Collection<String>) {
        val now = System.currentTimeMillis()
        val incoming = numbers.map {
            SyncedSpamNumber(it, "HIGH", now + 90L * 24 * 60 * 60 * 1000, "LEGACY")
        }
        val merged = getScamNumberEntries(context).toMutableMap()
        incoming.forEach { merged[SpamNumberListLogic.normalizeNumber(it.number)] = it }
        persistNumbers(context, SpamNumberListLogic.pruneExpired(merged, now))
    }

    /** Authoritative replace from GET /api/v1/mobile/spam-numbers. */
    fun replaceScamNumbers(
        context: Context,
        entries: Collection<SyncedSpamNumber>,
        tombstoneNumbers: Collection<String> = emptyList()
    ) {
        val now = System.currentTimeMillis()
        persistNumbers(context, SpamNumberListLogic.replace(entries, tombstoneNumbers, now))
    }

    fun getScamNumberEntries(context: Context): Map<String, SyncedSpamNumber> {
        val now = System.currentTimeMillis()
        val decoded = SpamNumberListLogic.decode(prefs(context).getString(KEY_NUMBERS_V2, null))
        val pruned = SpamNumberListLogic.pruneExpired(decoded, now)
        if (pruned.size != decoded.size) persistNumbers(context, pruned)
        return pruned
    }

    fun getScamNumbers(context: Context): Set<String> = getScamNumberEntries(context).keys

    fun getSyncedEntry(context: Context, rawNumber: String): SyncedSpamNumber? =
        SpamNumberListLogic.activeEntry(
            getScamNumberEntries(context), rawNumber, System.currentTimeMillis()
        )

    /** User marked "Not Spam": drop the synced entry immediately. */
    fun removeScamNumber(context: Context, rawNumber: String) {
        val key = SpamNumberListLogic.normalizeNumber(rawNumber)
        val entries = getScamNumberEntries(context).toMutableMap()
        if (entries.remove(key) != null) persistNumbers(context, entries)
    }

    private fun persistNumbers(context: Context, entries: Map<String, SyncedSpamNumber>) {
        prefs(context).edit()
            .putString(KEY_NUMBERS_V2, SpamNumberListLogic.encode(entries.values))
            .remove(KEY_NUMBERS)
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()
    }

    fun getLastUpdatedMs(context: Context): Long =
        prefs(context).getLong(KEY_UPDATED_AT, 0L)
}
