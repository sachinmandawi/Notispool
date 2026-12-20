package com.notispool.app.domain

/**
 * Retention rules for user-trashed notifications (7-day undo window).
 * Separate from sender-deleted messages (`isDeleted`).
 */
object TrashPolicy {
    const val RETENTION_DAYS = 7
    const val DAY_MS = 24L * 60L * 60L * 1_000L
    const val RETENTION_MS = RETENTION_DAYS * DAY_MS

    fun expiryCutoffMs(nowMs: Long): Long = nowMs - RETENTION_MS

    fun remainingDays(trashedAtMs: Long, nowMs: Long): Int {
        val remainingMs = (trashedAtMs + RETENTION_MS - nowMs).coerceAtLeast(0L)
        return (remainingMs / DAY_MS).toInt().coerceIn(0, RETENTION_DAYS)
    }

    fun expiryLabel(trashedAtMs: Long, nowMs: Long): String {
        val days = remainingDays(trashedAtMs, nowMs)
        return if (days <= 0) "Expires today" else "${days}d left"
    }
}
