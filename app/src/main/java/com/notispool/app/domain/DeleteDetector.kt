package com.notispool.app.domain

object DeleteDetector {
    private val deletedMarkers = listOf(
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

    private val redactedMarkers = listOf(
        "sensitive notification content hidden",
        "contents hidden",
        "content hidden"
    )

    fun isDeletedMarker(text: String): Boolean {
        val normalized = text.trim().lowercase()
        if (normalized.isEmpty()) return false
        return deletedMarkers.any { normalized.contains(it) }
    }

    fun isRedactedSensitive(text: String): Boolean {
        val normalized = text.trim().lowercase()
        if (normalized.isEmpty()) return false
        return redactedMarkers.any { normalized.contains(it) }
    }
}
