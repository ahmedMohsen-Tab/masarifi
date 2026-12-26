package com.personalfinance.tracker.domain.util

/**
 * Normalizes and parses lightweight transaction tags (stored comma-separated without '#').
 */
object TagCodec {
    val SUGGESTED_TAGS: List<String> = listOf("work", "travel", "family", "urgent", "gift")

    fun normalizeSingle(raw: String): String {
        val cleaned = raw.trim()
            .removePrefix("#")
            .lowercase()
            .replace(Regex("[^\\p{L}\\p{N}_-]"), "")
            .take(20)
        return cleaned
    }

    fun decode(serialized: String?): List<String> {
        if (serialized.isNullOrBlank()) return emptyList()
        return serialized.split(',')
            .map { normalizeSingle(it) }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun encode(tags: List<String>): String {
        return tags.map { normalizeSingle(it) }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(",")
    }
}
