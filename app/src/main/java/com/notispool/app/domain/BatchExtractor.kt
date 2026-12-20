package com.notispool.app.domain

/**
 * Pure JVM extraction for MessagingStyle notification message batches so rapid bursts of
 * incoming messages are all preserved in order (even identical texts in the same bucket).
 */
data class RawMessagingItem(
    val sender: String,
    val text: String,
    val timestampMs: Long
)

data class ExtractedNotificationItem(
    val title: String,
    val text: String,
    val postedAt: Long,
    val occurrenceIndex: Int,
    val fromMessagingStyle: Boolean
)

object BatchExtractor {

    private const val BUCKET_MS = 10_000L
    private val SELF_SENDERS = setOf("you", "me")

    fun extractFromMessagingItems(
        conversationTitle: String?,
        baseTitle: String,
        fallbackPostTimeMs: Long,
        items: List<RawMessagingItem>
    ): List<ExtractedNotificationItem> {
        if (items.isEmpty()) return emptyList()
        val convTitle = conversationTitle?.trim().takeIf { !it.isNullOrEmpty() }
        val fallbackTitle = baseTitle.trim()
        val seenBuckets = HashMap<String, Int>(items.size)
        val out = ArrayList<ExtractedNotificationItem>(items.size)

        for (raw in items) {
            val cleanText = raw.text.trim()
            if (cleanText.isEmpty()) continue
            val cleanSender = raw.sender.trim()
            val isSelf = cleanSender.lowercase() in SELF_SENDERS
            val finalTitle = when {
                convTitle != null -> convTitle
                cleanSender.isNotEmpty() && !(isSelf && fallbackTitle.isNotEmpty()) -> cleanSender
                else -> fallbackTitle
            }
            val finalBody = if (convTitle != null && cleanSender.isNotEmpty() && cleanSender != convTitle) {
                "$cleanSender: $cleanText"
            } else {
                cleanText
            }
            val postedAt = if (raw.timestampMs > 0L) raw.timestampMs else fallbackPostTimeMs
            val bucketKey = "$finalTitle|${finalBody.trim()}|${postedAt / BUCKET_MS}"
            val occ = seenBuckets[bucketKey] ?: 0
            seenBuckets[bucketKey] = occ + 1

            out.add(
                ExtractedNotificationItem(
                    title = finalTitle,
                    text = finalBody,
                    postedAt = postedAt,
                    occurrenceIndex = occ,
                    fromMessagingStyle = true
                )
            )
        }
        return out
    }
}
