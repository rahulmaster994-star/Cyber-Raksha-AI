package com.cyberraksha.ai.engine

import android.content.ClipboardManager
import android.content.Context

data class ClipboardUpiFinding(
    val rawText: String,
    val candidate: String,
    val isUpiUri: Boolean
)

/**
 * User-triggered clipboard checker for UPI payment links (upi://...) and VPA IDs (name@bank).
 * Never sends clipboard contents over the network.
 */
object ClipboardUpiHelper {
    private val VPA_REGEX = Regex("""\b[a-zA-Z0-9._\-]{2,64}@[a-zA-Z]{2,32}(?!\.[a-zA-Z])\b""")

    fun findUpiCandidate(text: String): ClipboardUpiFinding? {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.lowercase().startsWith("upi://")) {
            return ClipboardUpiFinding(trimmed, trimmed, isUpiUri = true)
        }
        val uriMatch = Regex("""upi://[^\s]+""", RegexOption.IGNORE_CASE).find(trimmed)
        if (uriMatch != null) {
            return ClipboardUpiFinding(trimmed, uriMatch.value, isUpiUri = true)
        }
        val vpaMatch = VPA_REGEX.find(trimmed)
        if (vpaMatch != null) {
            val candidate = vpaMatch.value
            // Skip ordinary email domains
            val domain = candidate.substringAfter("@").lowercase()
            if (domain !in setOf("gmail.com", "yahoo.com", "outlook.com", "hotmail.com", "example.com", "org", "net", "in")) {
                return ClipboardUpiFinding(trimmed, candidate, isUpiUri = false)
            }
        }
        return null
    }

    fun inspectClipboard(context: Context): ClipboardUpiFinding? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        val text = clip.getItemAt(0).coerceToText(context)?.toString() ?: return null
        return findUpiCandidate(text)
    }
}
