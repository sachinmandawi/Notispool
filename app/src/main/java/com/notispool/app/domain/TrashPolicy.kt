package com.notispool.app.domain

/**
 * Retention rules for user-trashed notifications (7-day undo window).
 * Separate from sender-deleted messages (`isDeleted`).
 */
object TrashPolicy {
    const val RETENTION_DAYS = 7
    const val HOUR_MS = 60L * 60L * 1_000L
    const val DAY_MS = 24L * HOUR_MS
    const val RETENTION_MS = RETENTION_DAYS * DAY_MS

    fun expiryCutoffMs(nowMs: Long): Long = nowMs - RETENTION_MS

    fun remainingDays(trashedAtMs: Long, nowMs: Long): Int {
        val remainingMs = (trashedAtMs + RETENTION_MS - nowMs).coerceAtLeast(0L)
        if (remainingMs == 0L) return 0
        return ((remainingMs + DAY_MS - 1L) / DAY_MS).toInt().coerceIn(0, RETENTION_DAYS)
    }

    fun expiryLabel(trashedAtMs: Long, nowMs: Long): String {
        val remainingMs = (trashedAtMs + RETENTION_MS - nowMs).coerceAtLeast(0L)
        if (remainingMs >= DAY_MS) {
            val days = ((remainingMs + DAY_MS - 1L) / DAY_MS).toInt().coerceIn(1, RETENTION_DAYS)
            return "${days}d left"
        }
        val hours = (remainingMs / HOUR_MS).toInt()
        return if (hours >= 1) "${hours}h left" else "< 1h left"
    }
}
