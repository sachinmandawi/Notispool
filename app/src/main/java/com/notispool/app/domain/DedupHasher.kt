package com.notispool.app.domain

import java.security.MessageDigest

object DedupHasher {
    private const val BUCKET_MS = 10_000L

    fun hash(threadKey: String, text: String, postTimeMs: Long, occurrenceIndex: Int = 0): String {
        val bucket = postTimeMs / BUCKET_MS
        val suffix = if (occurrenceIndex > 0) "#$occurrenceIndex" else ""
        val raw = "$threadKey|${text.trim()}|$bucket$suffix"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}
