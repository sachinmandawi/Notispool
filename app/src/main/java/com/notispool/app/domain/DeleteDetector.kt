package com.notispool.app.domain

object DeleteDetector {
    private val deletedMarkers = setOf(
        "this message was deleted",
        "you deleted this message",
        "message was deleted",
        "message deleted",
        "deleted this message",
        "this message has been deleted",
        "unsent a message",
        "removed a message",
        "deleted a message",
        "yah sandesh mitaya gaya",
        "ye sandesh mitaya gaya",
        "यह संदेश मिटाया गया"
    )

    private val redactedMarkers = setOf(
        "sensitive notification content hidden",
        "contents hidden",
        "content hidden"
    )

    private val stripInvisible = Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]")
    private val trailingPunct = Regex("[.!।\\s]+$")
    private val leadingPrefix = Regex("^[^:.!?\\n]{1,40}:\\s+")
    private val namedDeletePattern = Regex(
        "^(?!(?:i|we|he|she|they|why|how|if|when|someone|nobody|dont|don't)\\s)" +
            "(?!.*\\b(?:accidentally|just|already|never|also|maybe|probably)\\b)" +
            "[^:.!?\\n\\s]+(?:\\s+[^:.!?\\n\\s]+)?\\s+(unsent|removed) a message$"
    )

    private fun normalizeCandidates(text: String): List<String> {
        val cleaned = text
            .replace(stripInvisible, "")
            .replace("🚫", "")
            .trim()
            .lowercase()
            .replace(trailingPunct, "")
            .trim()
        if (cleaned.isEmpty()) return emptyList()
        val withoutSender = cleaned.replaceFirst(leadingPrefix, "").trim()
        return if (withoutSender != cleaned && withoutSender.isNotEmpty()) {
            listOf(cleaned, withoutSender)
        } else {
            listOf(cleaned)
        }
    }

    fun isDeletedMarker(text: String): Boolean {
        val candidates = normalizeCandidates(text)
        if (candidates.isEmpty()) return false
        return candidates.any { it in deletedMarkers || namedDeletePattern.matches(it) }
    }

    fun isRedactedSensitive(text: String): Boolean {
        val candidates = normalizeCandidates(text)
        if (candidates.isEmpty()) return false
        return candidates.any { it in redactedMarkers }
    }
}
