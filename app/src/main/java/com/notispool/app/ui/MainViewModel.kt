package com.notispool.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.notispool.app.NotispoolApp
import com.notispool.app.data.db.AppRuleCount
import com.notispool.app.data.db.IgnoredWordEntity
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.data.db.ThreadRuleEntity
import com.notispool.app.data.db.ThreadSummary
import com.notispool.app.data.db.WatchKeywordEntity
import com.notispool.app.data.prefs.ThemeMode
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.data.repo.InstalledAppInfo
import com.notispool.app.data.repo.VaultRepository
import com.notispool.app.domain.VaultBackupCodec
import com.notispool.app.service.KeepAliveService
import com.notispool.app.service.LauncherBadge
import com.notispool.app.ui.screens.CategoryStat
import com.notispool.app.ui.screens.DayBarStat
import com.notispool.app.ui.screens.ManagedAppItem
import com.notispool.app.util.SpoolLogger
import com.notispool.app.widget.NotispoolWidgetProvider
import com.notispool.app.worker.WorkScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class VaultTab { THREADS, FEED, APPS, DIGEST }
enum class VaultFilter { ALL, DELETED, WATCHED }

data class OpenThread(
    val threadKey: String,
    val title: String,
    val appLabel: String,
    val packageName: String
)

data class AppFilter(
    val packageName: String,
    val appLabel: String
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as NotispoolApp).repository

    val settings: StateFlow<VaultSettings> = repo.settings

    private val _tab = MutableStateFlow(VaultTab.THREADS)
    val tab: StateFlow<VaultTab> = _tab.asStateFlow()

    private val _filter = MutableStateFlow(VaultFilter.ALL)
    val filter: StateFlow<VaultFilter> = _filter.asStateFlow()

    private val _appFilter = MutableStateFlow<AppFilter?>(null)
    val appFilter: StateFlow<AppFilter?> = _appFilter.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _searchOpen = MutableStateFlow(false)
    val searchOpen: StateFlow<Boolean> = _searchOpen.asStateFlow()

    private val _openThread = MutableStateFlow<OpenThread?>(null)
    val openThread: StateFlow<OpenThread?> = _openThread.asStateFlow()

    private val _logsOpen = MutableStateFlow(false)
    val logsOpen: StateFlow<Boolean> = _logsOpen.asStateFlow()

    private val _settingsOpen = MutableStateFlow(false)
    val settingsOpen: StateFlow<Boolean> = _settingsOpen.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _dayTick = MutableStateFlow(repo.startOfTodayMs())
    private val _locked = MutableStateFlow(repo.settings.value.biometricLockEnabled)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()
    private var lastTrashStampMs = 0L

    init {
        refreshInstalledApps()
        viewModelScope.launch { repo.purgeExpired() }
    }

    fun setLocked(value: Boolean) {
        _locked.value = value
    }

    fun refreshDayBoundary() {
        val todayStart = repo.startOfTodayMs()
        if (_dayTick.value != todayStart) {
            _dayTick.value = todayStart
        }
    }

    private fun nextTrashStamp(): Long {
        val now = System.currentTimeMillis()
        val next = if (now > lastTrashStampMs) now else lastTrashStampMs + 1L
        lastTrashStampMs = next
        return next
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = repo.loadInstalledApps()
        }
    }

    val totalCount: StateFlow<Int> = repo.observeTotalCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val todayCount: StateFlow<Int> = _dayTick
        .flatMapLatest { start -> repo.observeTodayCount(start) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val deletedTodayCount: StateFlow<Int> = _dayTick
        .flatMapLatest { start -> repo.observeDeletedCountSince(start) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val matchedTodayCount: StateFlow<Int> = _dayTick
        .flatMapLatest { start -> repo.observeMatchedCountSince(start) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val mutedTodayCount: StateFlow<Int> = _dayTick
        .flatMapLatest { start -> repo.observeMutedTodayCount(start) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val unreadChatCount: StateFlow<Int> = repo.observeUnreadChatCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val unreadFeedCount: StateFlow<Int> = repo.observeUnreadFeedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val unreadMutedTodayCount: StateFlow<Int> = _dayTick
        .flatMapLatest { start -> repo.observeUnreadMutedTodayCount(start) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val appRulesToday = _dayTick
        .flatMapLatest { start -> repo.observeAppRules(start) }

    /**
     * Merges ALL launchable installed apps on the device with Room rules.
     * Any app without an explicit rule defaults to saveEnabled = false (OFF).
     */
    val allManagedApps: StateFlow<List<ManagedAppItem>> = combine(
        _installedApps,
        appRulesToday
    ) { installed, rules ->
        val rulesByPkg = rules.associateBy { it.packageName }
        val merged = linkedMapOf<String, ManagedAppItem>()

        for (info in installed) {
            val rule = rulesByPkg[info.packageName]
            merged[info.packageName] = ManagedAppItem(
                packageName = info.packageName,
                appLabel = info.label,
                saveEnabled = rule?.saveEnabled ?: false,
                digestMuted = rule?.digestMuted ?: false,
                dismissFromShade = rule?.dismissFromShade ?: false,
                todayCount = rule?.todayCount ?: 0,
                totalCount = rule?.totalCount ?: 0,
                deletedCount = rule?.deletedCount ?: 0
            )
        }

        // Keep any previously tracked package (e.g. non-launcher system app or uninstalled app with history).
        for (rule in rules) {
            if (rule.packageName !in merged && (rule.totalCount > 0 || rule.saveEnabled)) {
                merged[rule.packageName] = ManagedAppItem(
                    packageName = rule.packageName,
                    appLabel = rule.appLabel,
                    saveEnabled = rule.saveEnabled,
                    digestMuted = rule.digestMuted,
                    dismissFromShade = rule.dismissFromShade,
                    todayCount = rule.todayCount,
                    totalCount = rule.totalCount,
                    deletedCount = rule.deletedCount
                )
            }
        }

        merged.values.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredManagedApps: StateFlow<List<ManagedAppItem>> = combine(
        allManagedApps,
        _query
    ) { list, q ->
        val needle = q.trim().lowercase()
        if (needle.isEmpty()) list
        else list.filter {
            it.appLabel.lowercase().contains(needle) || it.packageName.lowercase().contains(needle)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val enabledAppsCount: StateFlow<Int> = allManagedApps
        .map { list -> list.count { it.saveEnabled } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val topApps: StateFlow<List<AppRuleCount>> = appRulesToday
        .map { list -> list.filter { it.todayCount > 0 }.sortedByDescending { it.todayCount }.take(5) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val watchKeywords: StateFlow<List<WatchKeywordEntity>> = repo.observeWatchKeywords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val ignoredWords: StateFlow<List<IgnoredWordEntity>> = repo.observeIgnoredWords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val excludedContacts: StateFlow<List<ThreadRuleEntity>> = repo.observeExcludedContacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trashedItems: StateFlow<List<NotificationEntity>> = repo.observeTrashed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trashedCount: StateFlow<Int> = repo.observeTrashedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val weeklyBars: StateFlow<List<DayBarStat>> = _dayTick
        .flatMapLatest { start ->
            val weekStart = start - (6L * 24L * 60L * 60L * 1_000L)
            repo.observeTimestampsSince(weekStart)
        }
        .map { timestamps -> buildWeeklyBars(timestamps) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), buildWeeklyBars(emptyList()))

    @OptIn(ExperimentalCoroutinesApi::class)
    private val todayItems = _dayTick
        .flatMapLatest { start -> repo.observeTodayItems(start) }

    val mutedTodayFeed: StateFlow<List<NotificationEntity>> = todayItems
        .map { list -> list.filter { it.isDigestMuted } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categoryStatsToday: StateFlow<List<CategoryStat>> = todayItems
        .map { today ->
            val counts = today.groupingBy { it.category }.eachCount()
            listOf("chat", "finance", "social", "promo", "system")
                .mapNotNull { key ->
                    val count = counts[key] ?: 0
                    if (count > 0) CategoryStat(key, count) else null
                }
                .sortedByDescending { it.count }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val chats: StateFlow<List<ThreadSummary>> = combine(
        repo.observeChats(),
        _filter,
        _appFilter,
        _query
    ) { list, filter, selectedApp, q ->
        val needle = q.trim().lowercase()
        list.filter { item ->
            val matchApp = selectedApp == null || item.packageName == selectedApp.packageName
            val matchFilter = when (filter) {
                VaultFilter.ALL -> true
                VaultFilter.DELETED -> item.deletedCount > 0
                VaultFilter.WATCHED -> false
            }
            val matchQuery = needle.isEmpty() ||
                item.title.lowercase().contains(needle) ||
                item.appLabel.lowercase().contains(needle) ||
                item.lastText.lowercase().contains(needle)
            matchApp && matchFilter && matchQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val feed: StateFlow<List<NotificationEntity>> = combine(
        repo.observeFeed(),
        _filter,
        _appFilter,
        _query
    ) { list, filter, selectedApp, q ->
        val needle = q.trim().lowercase()
        list.filter { item ->
            val matchApp = selectedApp == null || item.packageName == selectedApp.packageName
            val matchFilter = when (filter) {
                VaultFilter.ALL -> true
                VaultFilter.DELETED -> item.isDeleted
                VaultFilter.WATCHED -> item.isMatched
            }
            val matchQuery = needle.isEmpty() ||
                item.title.lowercase().contains(needle) ||
                item.appLabel.lowercase().contains(needle) ||
                item.text.lowercase().contains(needle) ||
                item.category.lowercase().contains(needle)
            matchApp && matchFilter && matchQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val threadMessages: StateFlow<List<NotificationEntity>> = _openThread
        .flatMapLatest { thread ->
            if (thread == null) flowOf(emptyList()) else repo.observeThread(thread.threadKey)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val openThreadRule: StateFlow<ThreadRuleEntity?> = _openThread
        .flatMapLatest { thread ->
            if (thread == null) flowOf(null) else repo.observeThreadRule(thread.threadKey)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectTab(newTab: VaultTab) {
        _tab.value = newTab
        if (newTab != VaultTab.THREADS && newTab != VaultTab.FEED) {
            _filter.value = VaultFilter.ALL
        } else if (newTab == VaultTab.THREADS && _filter.value == VaultFilter.WATCHED) {
            _filter.value = VaultFilter.ALL
        }
    }

    fun selectFilter(newFilter: VaultFilter) {
        _filter.value = newFilter
        if (newFilter == VaultFilter.WATCHED && _tab.value == VaultTab.THREADS) {
            _tab.value = VaultTab.FEED
        }
    }

    fun openWatchedFeed() {
        _appFilter.value = null
        _tab.value = VaultTab.FEED
        _filter.value = VaultFilter.WATCHED
    }

    fun openAppHistory(packageName: String, appLabel: String) {
        _appFilter.value = AppFilter(packageName, appLabel)
        _filter.value = VaultFilter.ALL
        _tab.value = VaultTab.FEED
    }

    fun clearAppFilter() {
        _appFilter.value = null
    }

    fun toggleSearch() {
        val next = !_searchOpen.value
        _searchOpen.value = next
        if (!next) _query.value = ""
    }

    fun updateQuery(value: String) {
        _query.value = value
    }

    fun clearQuery() {
        _query.value = ""
    }

    fun openThread(item: ThreadSummary) {
        _openThread.value = OpenThread(
            threadKey = item.threadKey,
            title = item.title,
            appLabel = item.appLabel,
            packageName = item.packageName
        )
        markThreadRead(item.threadKey)
    }

    fun markThreadRead(threadKey: String) {
        viewModelScope.launch {
            repo.markThreadRead(threadKey)
            syncSurfaces()
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch {
            repo.markNotificationRead(id)
            syncSurfaces()
        }
    }

    fun markMutedTodayRead() {
        viewModelScope.launch {
            repo.markMutedTodayRead()
            syncSurfaces()
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            repo.markAllRead()
            syncSurfaces()
        }
    }

    fun markIdsRead(ids: List<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repo.markIdsRead(ids)
            syncSurfaces()
        }
    }

    fun closeThread() {
        _openThread.value = null
    }

    fun openLogs() {
        _logsOpen.value = true
    }

    fun closeLogs() {
        _logsOpen.value = false
    }

    fun openSettings() {
        _settingsOpen.value = true
    }

    fun closeSettings() {
        _settingsOpen.value = false
    }

    fun acceptDisclosure() = repo.setDisclosureAccepted(true)

    fun deleteThread(threadKey: String, onTrashed: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val stamp = nextTrashStamp()
            repo.trashThread(threadKey, stamp)
            _openThread.value = null
            syncSurfaces()
            onTrashed?.invoke(stamp)
        }
    }

    fun setThreadPinned(threadKey: String, packageName: String, appLabel: String, title: String, pinned: Boolean) {
        viewModelScope.launch {
            repo.setThreadPinned(threadKey, packageName, appLabel, title, pinned)
        }
    }

    fun setThreadMuted(threadKey: String, packageName: String, appLabel: String, title: String, muted: Boolean) {
        viewModelScope.launch {
            repo.setThreadMuted(threadKey, packageName, appLabel, title, muted)
            syncSurfaces()
        }
    }

    fun setThreadExcluded(threadKey: String, packageName: String, appLabel: String, title: String, excluded: Boolean) {
        viewModelScope.launch {
            repo.setThreadExcluded(threadKey, packageName, appLabel, title, excluded)
        }
    }

    fun deleteNotification(id: Long, onTrashed: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val stamp = nextTrashStamp()
            repo.trashNotification(id, stamp)
            syncSurfaces()
            onTrashed?.invoke(stamp)
        }
    }

    fun undoTrash(trashedAtMs: Long) {
        viewModelScope.launch {
            repo.restoreTrashedBatch(trashedAtMs)
            syncSurfaces()
        }
    }

    fun restoreFromTrash(id: Long) {
        viewModelScope.launch {
            repo.restoreNotification(id)
            syncSurfaces()
        }
    }

    fun deleteForever(id: Long) {
        viewModelScope.launch {
            repo.deleteForever(id)
            syncSurfaces()
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repo.emptyTrash()
            syncSurfaces()
        }
    }

    fun toggleAppSaveEnabled(packageName: String, appLabel: String, enabled: Boolean) {
        viewModelScope.launch { repo.setAppSaveEnabled(packageName, appLabel, enabled) }
    }

    fun toggleAppDigestMuted(packageName: String, appLabel: String, muted: Boolean) {
        viewModelScope.launch {
            repo.setAppDigestMuted(packageName, appLabel, muted)
            syncSurfaces()
        }
    }

    fun toggleAppDismissFromShade(packageName: String, appLabel: String, dismiss: Boolean) {
        viewModelScope.launch { repo.setAppDismissFromShade(packageName, appLabel, dismiss) }
    }

    fun turnAllAppsOff() {
        viewModelScope.launch {
            val enabled = allManagedApps.value.filter { it.saveEnabled }
                .map { InstalledAppInfo(it.packageName, it.appLabel) }
            if (enabled.isNotEmpty()) {
                repo.setAllAppsSaveEnabled(enabled, false)
            }
        }
    }

    fun addWatchKeyword(raw: String) {
        viewModelScope.launch { repo.addWatchKeyword(raw) }
    }

    fun removeWatchKeyword(keyword: String) {
        viewModelScope.launch { repo.deleteWatchKeyword(keyword) }
    }

    fun addIgnoredWords(raw: String) {
        viewModelScope.launch { repo.addIgnoredWords(raw) }
    }

    fun removeIgnoredWord(word: String) {
        viewModelScope.launch { repo.deleteIgnoredWord(word) }
    }

    fun setThemeMode(mode: ThemeMode) = repo.setThemeMode(mode)

    fun selectTheme(id: String, dark: Boolean) = repo.selectTheme(id, dark)

    fun setBiometricLock(enabled: Boolean) = repo.setBiometricLockEnabled(enabled)

    fun setKeepAliveEnabled(enabled: Boolean) = repo.setKeepAliveEnabled(enabled)

    fun setLauncherBadgeEnabled(enabled: Boolean) {
        repo.setLauncherBadgeEnabled(enabled)
        viewModelScope.launch { syncSurfaces() }
    }

    fun setCapturePaused(paused: Boolean) {
        repo.setCapturePaused(paused)
        viewModelScope.launch { syncSurfaces() }
    }

    fun setWatchAlertsEnabled(enabled: Boolean) = repo.setWatchAlertsEnabled(enabled)

    fun setUpdateNotificationsEnabled(enabled: Boolean) = repo.setUpdateNotificationsEnabled(enabled)

    fun getLastUpdateCheckMs(): Long = repo.getLastUpdateCheckMs()

    fun setLastUpdateCheckMs(value: Long) = repo.setLastUpdateCheckMs(value)

    fun markNotifPrompted() = repo.setNotifPermPrompted(true)

    fun setRetentionDays(days: Int) = repo.setRetentionDays(days)

    fun setDigestTime(hour24: Int, minute: Int) {
        repo.setDigestTime(hour24, minute)
        WorkScheduler.scheduleDigest(getApplication(), hour24, minute)
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repo.clearAll()
            SpoolLogger.clear()
            KeepAliveService.clearOwnAlertBadges(getApplication())
            syncSurfaces()
        }
    }

    fun refreshSurfaces() {
        viewModelScope.launch { syncSurfaces() }
    }

    private suspend fun syncSurfaces() {
        val ctx = getApplication<Application>()
        val today = repo.getTodayCountSync()
        val deleted = repo.getDeletedCountSync()
        val muted = repo.getMutedCountToday()
        val unread = repo.getUnreadCountSync()
        KeepAliveService.updateCounts(ctx, today, deleted, unread)
        LauncherBadge.sync(ctx, unread, settings.value.launcherBadgeEnabled)
        NotispoolWidgetProvider.updateAll(ctx, today, deleted, muted)
    }

    fun exportVaultTxt(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val items = repo.getAllForExport()
            val report = withContext(Dispatchers.Default) { VaultBackupCodec.encodeTxt(items) }
            onReady(report)
        }
    }

    fun exportVaultJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val items = repo.getAllForExport()
            val json = withContext(Dispatchers.Default) { VaultBackupCodec.encodeJson(items) }
            onReady(json)
        }
    }

    fun importVaultBackup(rawText: String, onResult: (imported: Int, skipped: Int, error: String?) -> Unit) {
        viewModelScope.launch {
            try {
                val parsed = withContext(Dispatchers.Default) {
                    VaultBackupCodec.decodeBackup(rawText, VaultRepository.CHAT_PACKAGES) { pkg ->
                        repo.resolveAppLabel(pkg)
                    }
                }
                if (parsed.isEmpty()) {
                    onResult(0, 0, "No valid saved notifications found")
                    return@launch
                }
                val inserted = repo.importNotifications(parsed)
                val skipped = (parsed.size - inserted).coerceAtLeast(0)
                syncSurfaces()
                onResult(inserted, skipped, null)
            } catch (t: Throwable) {
                onResult(0, 0, t.message ?: "Invalid backup format")
            }
        }
    }

    private fun buildWeeklyBars(timestamps: List<Long>): List<DayBarStat> {
        val dayKeyFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val dayLabelFmt = SimpleDateFormat("EEE", Locale.US)
        val countsByDay = mutableMapOf<String, Int>()
        timestamps.forEach { ts ->
            val key = dayKeyFmt.format(Date(ts))
            countsByDay[key] = (countsByDay[key] ?: 0) + 1
        }
        return (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val key = dayKeyFmt.format(cal.time)
            val label = if (daysAgo == 0) "Today" else dayLabelFmt.format(cal.time).take(3)
            DayBarStat(label = label, count = countsByDay[key] ?: 0, isToday = daysAgo == 0)
        }
    }
}
