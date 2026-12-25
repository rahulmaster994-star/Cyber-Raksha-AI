package com.cyberraksha.ai.core

import android.content.Context

/**
 * Persists synced threat intelligence lists (domains, scam numbers, last-sync timestamp)
 * on-device so DNS VPN and Call Screening work offline immediately across restarts.
 */
object ThreatListStore {
    private const val PREFS_NAME = "cyber_raksha_threat_lists"
    private const val KEY_DOMAINS = "synced_malicious_domains"
    private const val KEY_NUMBERS = "synced_scam_numbers"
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

    fun saveScamNumbers(context: Context, numbers: Collection<String>) {
        val cleaned = numbers.map { it.replace(Regex("[^0-9+]"), "") }.filter { it.length >= 7 }.toSet()
        val merged = getScamNumbers(context).toMutableSet().apply { addAll(cleaned) }
        prefs(context).edit()
            .putStringSet(KEY_NUMBERS, merged)
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()
    }

    fun getScamNumbers(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_NUMBERS, emptySet())?.toSet() ?: emptySet()

    fun getLastUpdatedMs(context: Context): Long =
        prefs(context).getLong(KEY_UPDATED_AT, 0L)
}
