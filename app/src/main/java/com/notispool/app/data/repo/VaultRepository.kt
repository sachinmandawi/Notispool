package com.notispool.app.data.repo

import android.content.Context
import android.content.pm.PackageManager
import com.notispool.app.data.db.AppRuleCount
import com.notispool.app.data.db.AppRuleEntity
import com.notispool.app.data.db.NotificationDao
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.data.db.ThreadSummary
import com.notispool.app.data.prefs.VaultPrefs
import com.notispool.app.data.prefs.VaultSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class VaultRepository(
    context: Context,
    private val dao: NotificationDao,
    private val prefs: VaultPrefs
) {
    private val pm: PackageManager = context.applicationContext.packageManager
    private val labelCache = ConcurrentHashMap<String, String>()

    val settings: StateFlow<VaultSettings> = prefs.settings

    fun startOfTodayMs(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun observeFeed(): Flow<List<NotificationEntity>> = dao.observeFeed()
    fun observeChats(): Flow<List<ThreadSummary>> = dao.observeChatThreads()
    fun observeThread(threadKey: String): Flow<List<NotificationEntity>> = dao.observeThread(threadKey)
    fun observeTotalCount(): Flow<Int> = dao.observeTotalCount()
    fun observeTodayCount(): Flow<Int> = dao.observeTodayCount(startOfTodayMs())
    fun observeDeletedCount(): Flow<Int> = dao.observeDeletedCount()
    fun observeMutedTodayCount(): Flow<Int> = dao.observeMutedTodayCount(startOfTodayMs())
    fun observeAppRules(): Flow<List<AppRuleCount>> = dao.observeAppRules(startOfTodayMs())

    fun resolveAppLabel(packageName: String): String {
        return labelCache.getOrPut(packageName) {
            try {
                val info = pm.getApplicationInfo(packageName, 0)
                pm.getApplicationLabel(info).toString().ifBlank { fallbackLabel(packageName) }
            } catch (_: Exception) {
                fallbackLabel(packageName)
            }
        }
    }

    private fun fallbackLabel(packageName: String): String {
        return KNOWN_LABELS[packageName]
            ?: packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }

    suspend fun getOrCreateRule(packageName: String, appLabel: String, nowMs: Long): AppRuleEntity {
        val existing = dao.getRule(packageName)
        if (existing != null) {
            dao.touchRule(packageName, appLabel, nowMs)
            return existing
        }
        val created = AppRuleEntity(
            packageName = packageName,
            appLabel = appLabel,
            saveEnabled = true,
            digestMuted = false,
            dismissFromShade = false,
            lastSeenAt = nowMs
        )
        dao.insertRuleIfMissing(created)
        return created
    }

    suspend fun insertNotification(entity: NotificationEntity) = dao.insert(entity)
    suspend fun markLastDeleted(threadKey: String) = dao.markLastDeleted(threadKey)
    suspend fun toggleStar(id: Long) = dao.toggleStar(id)
    suspend fun deleteThread(threadKey: String) = dao.deleteThread(threadKey)
    suspend fun deleteNotification(id: Long) = dao.deleteById(id)
    suspend fun clearUnstarred() = dao.clearUnstarred()
    suspend fun clearAll() = dao.clearAll()
    suspend fun getAllForExport(): List<NotificationEntity> = dao.getAllForExport()
    suspend fun setAppSaveEnabled(packageName: String, enabled: Boolean) = dao.setSaveEnabled(packageName, enabled)
    suspend fun setAppDigestMuted(packageName: String, muted: Boolean) = dao.setDigestMuted(packageName, muted)
    suspend fun getMutedCountToday(): Int = dao.getMutedCountSince(startOfTodayMs())

    suspend fun purgeExpired() {
        val days = prefs.settings.value.retentionDays
        if (days <= 0) return
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days.toLong())
        dao.purgeOlderThan(cutoff)
    }

    fun setDisclosureAccepted(accepted: Boolean) = prefs.setDisclosureAccepted(accepted)
    fun setBiometricLockEnabled(enabled: Boolean) = prefs.setBiometricLockEnabled(enabled)
    fun setKeepAliveEnabled(enabled: Boolean) = prefs.setKeepAliveEnabled(enabled)
    fun setRetentionDays(days: Int) = prefs.setRetentionDays(days)
    fun setDigestTime(hour: Int, minute: Int) = prefs.setDigestTime(hour, minute)

    companion object {
        val CHAT_PACKAGES = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "org.telegram.messenger",
            "org.telegram.plus",
            "com.instagram.android",
            "org.thoughtcrime.securesms",
            "com.facebook.orca",
            "com.Slack",
            "com.discord",
            "com.snapchat.android",
            "com.google.android.apps.messaging"
        )

        private val KNOWN_LABELS = mapOf(
            "com.whatsapp" to "WhatsApp",
            "com.whatsapp.w4b" to "WA Business",
            "org.telegram.messenger" to "Telegram",
            "com.instagram.android" to "Instagram",
            "org.thoughtcrime.securesms" to "Signal",
            "com.google.android.gm" to "Gmail",
            "in.swiggy.android" to "Swiggy",
            "com.application.zomato" to "Zomato",
            "in.amazon.mShop.android.shopping" to "Amazon",
            "com.flipkart.android" to "Flipkart",
            "com.myntra.android" to "Myntra"
        )
    }
}
