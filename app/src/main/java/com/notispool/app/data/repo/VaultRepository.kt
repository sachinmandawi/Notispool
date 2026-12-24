package com.notispool.app.data.repo

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.notispool.app.data.db.AppRuleCount
import com.notispool.app.data.db.AppRuleEntity
import com.notispool.app.data.db.IgnoredWordEntity
import com.notispool.app.data.db.NotificationDao
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.data.db.ThreadRuleEntity
import com.notispool.app.data.db.ThreadSummary
import com.notispool.app.data.db.WatchKeywordEntity
import com.notispool.app.data.prefs.ThemeMode
import com.notispool.app.data.prefs.VaultPrefs
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.domain.CategoryClassifier
import com.notispool.app.domain.TrashPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

class VaultRepository(
    private val context: Context,
    private val dao: NotificationDao,
    private val prefs: VaultPrefs
) {
    private val pm: PackageManager = context.applicationContext.packageManager
    private val selfPackage: String = context.applicationContext.packageName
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

    fun startOfSevenDaysAgoMs(): Long = startOfTodayMs() - TimeUnit.DAYS.toMillis(6)

    fun observeFeed(): Flow<List<NotificationEntity>> = dao.observeFeed()
    fun observeTodayItems(startOfDayMs: Long = startOfTodayMs()): Flow<List<NotificationEntity>> = dao.observeTodayItems(startOfDayMs)
    fun observeChats(): Flow<List<ThreadSummary>> = dao.observeChatThreads()
    fun observeThread(threadKey: String): Flow<List<NotificationEntity>> = dao.observeThread(threadKey)
    fun observeTotalCount(): Flow<Int> = dao.observeTotalCount()
    fun observeTodayCount(startOfDayMs: Long = startOfTodayMs()): Flow<Int> = dao.observeTodayCount(startOfDayMs)
    fun observeDeletedCount(): Flow<Int> = dao.observeDeletedCount()
    fun observeDeletedCountSince(startOfDayMs: Long): Flow<Int> = dao.observeDeletedCountSince(startOfDayMs)
    fun observeMatchedCount(): Flow<Int> = dao.observeMatchedCount()
    fun observeMatchedCountSince(startOfDayMs: Long): Flow<Int> = dao.observeMatchedCountSince(startOfDayMs)
    fun observeMutedTodayCount(startOfDayMs: Long = startOfTodayMs()): Flow<Int> = dao.observeMutedTodayCount(startOfDayMs)
    fun observeUnreadChatCount(): Flow<Int> = dao.observeUnreadChatCount()
    fun observeUnreadFeedCount(): Flow<Int> = dao.observeUnreadFeedCount()
    fun observeUnreadMutedTodayCount(startOfDayMs: Long = startOfTodayMs()): Flow<Int> = dao.observeUnreadMutedTodayCount(startOfDayMs)
    fun observeAppRules(startOfDayMs: Long = startOfTodayMs()): Flow<List<AppRuleCount>> = dao.observeAppRules(startOfDayMs)
    fun observeThreadRule(threadKey: String): Flow<ThreadRuleEntity?> = dao.observeThreadRule(threadKey)
    fun observeExcludedContacts(): Flow<List<ThreadRuleEntity>> = dao.observeExcludedThreadRules()
    fun observeWatchKeywords(): Flow<List<WatchKeywordEntity>> = dao.observeWatchKeywords()
    fun observeIgnoredWords(): Flow<List<IgnoredWordEntity>> = dao.observeIgnoredWords()
    fun observeTimestampsSince(sinceMs: Long): Flow<List<Long>> = dao.observeTimestampsSince(sinceMs)
    fun observeTimestampsLastWeek(): Flow<List<Long>> = dao.observeTimestampsSince(startOfSevenDaysAgoMs())
    fun observeTrashed(): Flow<List<NotificationEntity>> = dao.observeTrashed()
    fun observeTrashedCount(): Flow<Int> = dao.observeTrashedCount()

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val seen = linkedMapOf<String, String>()
        runCatching {
            val resolved = pm.queryIntentActivities(launcherIntent, 0)
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == selfPackage || pkg in seen) continue
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault("")
                    .ifBlank { resolveAppLabel(pkg) }
                seen[pkg] = label
                labelCache[pkg] = label
            }
        }
        seen.entries
            .map { InstalledAppInfo(packageName = it.key, label = it.value) }
            .sortedBy { it.label.lowercase() }
    }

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
        // All apps default to OFF — users explicitly opt in from the Apps tab.
        val created = AppRuleEntity(
            packageName = packageName,
            appLabel = appLabel,
            saveEnabled = false,
            digestMuted = false,
            dismissFromShade = false,
            lastSeenAt = nowMs
        )
        dao.insertRuleIfMissing(created)
        return created
    }

    private suspend fun ensureRuleExists(packageName: String, appLabel: String) {
        if (dao.getRule(packageName) == null) {
            dao.insertRuleIfMissing(
                AppRuleEntity(
                    packageName = packageName,
                    appLabel = appLabel.ifBlank { resolveAppLabel(packageName) },
                    saveEnabled = false,
                    digestMuted = false,
                    dismissFromShade = false,
                    lastSeenAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun insertNotification(entity: NotificationEntity) = dao.insert(entity)
    suspend fun importNotifications(items: List<NotificationEntity>): Int = dao.insertAll(items)
    suspend fun markLastDeleted(threadKey: String) = dao.markLastDeleted(threadKey)
    suspend fun markThreadRead(threadKey: String) = dao.markThreadRead(threadKey)
    suspend fun markNotificationRead(id: Long) = dao.markNotificationRead(id)
    suspend fun markMutedTodayRead() = dao.markMutedTodayRead(startOfTodayMs())
    suspend fun markAllRead() = dao.markAllRead()
    suspend fun markIdsRead(ids: List<Long>) {
        if (ids.isNotEmpty()) dao.markIdsRead(ids)
    }
    suspend fun trashThread(threadKey: String, trashedAtMs: Long = System.currentTimeMillis()): Long {
        dao.trashThread(threadKey, trashedAtMs)
        return trashedAtMs
    }

    suspend fun trashNotification(id: Long, trashedAtMs: Long = System.currentTimeMillis()): Long {
        dao.trashById(id, trashedAtMs)
        return trashedAtMs
    }

    suspend fun restoreNotification(id: Long) = dao.restoreById(id)
    suspend fun restoreTrashedBatch(trashedAtMs: Long) = dao.restoreBatch(trashedAtMs)
    suspend fun deleteForever(id: Long) = dao.deleteById(id)
    suspend fun emptyTrash() = dao.emptyTrash()
    suspend fun deleteThread(threadKey: String) = dao.deleteThread(threadKey)
    suspend fun deleteNotification(id: Long) = dao.deleteById(id)
    suspend fun clearAll() = dao.clearAll()
    suspend fun getAllForExport(): List<NotificationEntity> = dao.getAllForExport()

    suspend fun getThreadRule(threadKey: String): ThreadRuleEntity? = dao.getThreadRule(threadKey)

    suspend fun setThreadPinned(
        threadKey: String,
        packageName: String,
        appLabel: String,
        title: String,
        pinned: Boolean
    ) = updateThreadRule(threadKey, packageName, appLabel, title) { it.copy(pinned = pinned) }

    suspend fun setThreadMuted(
        threadKey: String,
        packageName: String,
        appLabel: String,
        title: String,
        muted: Boolean
    ) = updateThreadRule(threadKey, packageName, appLabel, title) { it.copy(muted = muted) }

    suspend fun setThreadExcluded(
        threadKey: String,
        packageName: String,
        appLabel: String,
        title: String,
        excluded: Boolean
    ) = updateThreadRule(threadKey, packageName, appLabel, title) { it.copy(excluded = excluded) }

    private suspend fun updateThreadRule(
        threadKey: String,
        packageName: String,
        appLabel: String,
        title: String,
        transform: (ThreadRuleEntity) -> ThreadRuleEntity
    ) {
        val current = dao.getThreadRule(threadKey) ?: ThreadRuleEntity(
            threadKey = threadKey,
            packageName = packageName,
            appLabel = appLabel,
            title = title
        )
        val updated = transform(
            current.copy(packageName = packageName, appLabel = appLabel, title = title)
        ).copy(updatedAt = System.currentTimeMillis())
        dao.upsertThreadRule(updated)
    }

    suspend fun setDigestMutedForApp(packageName: String, muted: Boolean) =
        dao.setDigestMuted(packageName, muted)

    suspend fun setAppSaveEnabled(packageName: String, appLabel: String, enabled: Boolean) {
        ensureRuleExists(packageName, appLabel)
        dao.setSaveEnabled(packageName, enabled)
    }

    suspend fun setAppDigestMuted(packageName: String, appLabel: String, muted: Boolean) {
        ensureRuleExists(packageName, appLabel)
        dao.setDigestMuted(packageName, muted)
    }

    suspend fun setAppDismissFromShade(packageName: String, appLabel: String, dismiss: Boolean) {
        ensureRuleExists(packageName, appLabel)
        dao.setDismissFromShade(packageName, dismiss)
    }

    suspend fun setAllAppsSaveEnabled(apps: List<InstalledAppInfo>, enabled: Boolean) {
        val now = System.currentTimeMillis()
        for (app in apps) {
            dao.insertRuleIfMissing(
                AppRuleEntity(
                    packageName = app.packageName,
                    appLabel = app.label,
                    saveEnabled = enabled,
                    digestMuted = false,
                    dismissFromShade = false,
                    lastSeenAt = now
                )
            )
            dao.setSaveEnabled(app.packageName, enabled)
        }
    }

    suspend fun getTodayCountSync(): Int = dao.getTodayCountSince(startOfTodayMs())
    suspend fun getDeletedCountSync(): Int = dao.getDeletedCountSync()
    suspend fun getMutedCountToday(): Int = dao.getMutedCountSince(startOfTodayMs())
    suspend fun getUnreadCountSync(): Int = dao.getUnreadCountSync()
    suspend fun getWatchKeywordsSync(): List<String> = dao.getWatchKeywordsSync()
    suspend fun getIgnoredWordsSync(): List<String> = dao.getIgnoredWordsSync()

    suspend fun addWatchKeyword(keyword: String) {
        for (term in CategoryClassifier.parseTerms(keyword)) {
            dao.addWatchKeyword(WatchKeywordEntity(keyword = term))
        }
    }

    suspend fun deleteWatchKeyword(keyword: String) = dao.deleteWatchKeyword(keyword)

    suspend fun addIgnoredWords(raw: String) {
        for (term in CategoryClassifier.parseTerms(raw)) {
            dao.addIgnoredWord(IgnoredWordEntity(word = term))
        }
    }

    suspend fun deleteIgnoredWord(word: String) = dao.deleteIgnoredWord(word)

    suspend fun purgeExpired() {
        val now = System.currentTimeMillis()
        // Trash Bin items always expire after 7 days regardless of active vault retention.
        dao.purgeTrashOlderThan(TrashPolicy.expiryCutoffMs(now))
        val days = prefs.settings.value.retentionDays
        if (days <= 0) return
        val cutoff = now - TimeUnit.DAYS.toMillis(days.toLong())
        dao.purgeOlderThan(cutoff)
    }

    fun setDisclosureAccepted(accepted: Boolean) = prefs.setDisclosureAccepted(accepted)
    fun setBiometricLockEnabled(enabled: Boolean) = prefs.setBiometricLockEnabled(enabled)
    fun setKeepAliveEnabled(enabled: Boolean) = prefs.setKeepAliveEnabled(enabled)
    fun setLauncherBadgeEnabled(enabled: Boolean) = prefs.setLauncherBadgeEnabled(enabled)
    fun setCapturePaused(paused: Boolean) = prefs.setCapturePaused(paused)
    fun setWatchAlertsEnabled(enabled: Boolean) = prefs.setWatchAlertsEnabled(enabled)
    fun setUpdateNotificationsEnabled(enabled: Boolean) = prefs.setUpdateNotificationsEnabled(enabled)
    fun getLastUpdateCheckMs(): Long = prefs.getLastUpdateCheckMs()
    fun setLastUpdateCheckMs(value: Long) = prefs.setLastUpdateCheckMs(value)
    fun getLastNotifiedUpdateVersion(): String? = prefs.getLastNotifiedUpdateVersion()
    fun setLastNotifiedUpdateVersion(tag: String?) = prefs.setLastNotifiedUpdateVersion(tag)
    fun setNotifPermPrompted(prompted: Boolean) = prefs.setNotifPermPrompted(prompted)
    fun setRetentionDays(days: Int) = prefs.setRetentionDays(days)
    fun setDigestTime(hour: Int, minute: Int) = prefs.setDigestTime(hour, minute)
    fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    fun selectTheme(id: String, dark: Boolean) = prefs.selectTheme(id, dark)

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
