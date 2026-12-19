package com.notispool.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.notispool.app.NotispoolApp
import com.notispool.app.data.db.AppRuleCount
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.data.db.ThreadSummary
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.worker.WorkScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class VaultTab { CHATS, FEED, DIGEST }
enum class VaultFilter { ALL, DELETED, STARRED }

data class OpenThread(
    val threadKey: String,
    val title: String,
    val appLabel: String,
    val packageName: String
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as NotispoolApp).repository

    val settings: StateFlow<VaultSettings> = repo.settings

    private val _tab = MutableStateFlow(VaultTab.CHATS)
    val tab: StateFlow<VaultTab> = _tab.asStateFlow()

    private val _filter = MutableStateFlow(VaultFilter.ALL)
    val filter: StateFlow<VaultFilter> = _filter.asStateFlow()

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

    val totalCount: StateFlow<Int> = repo.observeTotalCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val todayCount: StateFlow<Int> = repo.observeTodayCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val deletedCount: StateFlow<Int> = repo.observeDeletedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val mutedTodayCount: StateFlow<Int> = repo.observeMutedTodayCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val appRules: StateFlow<List<AppRuleCount>> = repo.observeAppRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val chats: StateFlow<List<ThreadSummary>> = combine(
        repo.observeChats(),
        _filter,
        _query
    ) { list, filter, q ->
        val needle = q.trim().lowercase()
        list.filter { item ->
            val matchFilter = when (filter) {
                VaultFilter.ALL -> true
                VaultFilter.DELETED -> item.deletedCount > 0
                VaultFilter.STARRED -> item.hasStarred == 1
            }
            val matchQuery = needle.isEmpty() ||
                item.title.lowercase().contains(needle) ||
                item.appLabel.lowercase().contains(needle) ||
                item.lastText.lowercase().contains(needle)
            matchFilter && matchQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val feed: StateFlow<List<NotificationEntity>> = combine(
        repo.observeFeed(),
        _filter,
        _query
    ) { list, filter, q ->
        val needle = q.trim().lowercase()
        list.filter { item ->
            val matchFilter = when (filter) {
                VaultFilter.ALL -> true
                VaultFilter.DELETED -> item.isDeleted
                VaultFilter.STARRED -> item.isStarred
            }
            val matchQuery = needle.isEmpty() ||
                item.title.lowercase().contains(needle) ||
                item.appLabel.lowercase().contains(needle) ||
                item.text.lowercase().contains(needle)
            matchFilter && matchQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val threadMessages: StateFlow<List<NotificationEntity>> = _openThread
        .flatMapLatest { thread ->
            if (thread == null) flowOf(emptyList()) else repo.observeThread(thread.threadKey)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectTab(newTab: VaultTab) {
        _tab.value = newTab
        _filter.value = VaultFilter.ALL
    }

    fun selectFilter(newFilter: VaultFilter) {
        _filter.value = newFilter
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

    fun openDeletedChats() {
        _tab.value = VaultTab.CHATS
        _filter.value = VaultFilter.DELETED
    }

    fun openThread(item: ThreadSummary) {
        _openThread.value = OpenThread(
            threadKey = item.threadKey,
            title = item.title,
            appLabel = item.appLabel,
            packageName = item.packageName
        )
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

    fun toggleStar(id: Long) {
        viewModelScope.launch { repo.toggleStar(id) }
    }

    fun deleteThread(threadKey: String) {
        viewModelScope.launch {
            repo.deleteThread(threadKey)
            _openThread.value = null
        }
    }

    fun deleteNotification(id: Long) {
        viewModelScope.launch { repo.deleteNotification(id) }
    }

    fun toggleAppDigestMuted(packageName: String, muted: Boolean) {
        viewModelScope.launch { repo.setAppDigestMuted(packageName, muted) }
    }

    fun toggleAppSaveEnabled(packageName: String, enabled: Boolean) {
        viewModelScope.launch { repo.setAppSaveEnabled(packageName, enabled) }
    }

    fun setBiometricLock(enabled: Boolean) {
        repo.setBiometricLockEnabled(enabled)
    }

    fun setKeepAliveEnabled(enabled: Boolean) {
        repo.setKeepAliveEnabled(enabled)
    }

    fun setRetentionDays(days: Int) {
        repo.setRetentionDays(days)
    }

    fun setDigestHour(hour: Int) {
        repo.setDigestTime(hour, 0)
        WorkScheduler.scheduleDigest(getApplication(), hour, 0)
    }

    fun clearHistory(includeStarred: Boolean) {
        viewModelScope.launch {
            if (includeStarred) repo.clearAll() else repo.clearUnstarred()
        }
    }

    fun exportVaultText(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val items = repo.getAllForExport()
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
            val report = buildString {
                appendLine("Notispool Export (${items.size} items)")
                appendLine("----------------------------------------")
                items.forEach { n ->
                    val flags = buildList {
                        if (n.isDeleted) add("DELETED")
                        if (n.isStarred) add("STARRED")
                    }.joinToString(",")
                    val tag = if (flags.isNotEmpty()) " [$flags]" else ""
                    appendLine("[${fmt.format(java.util.Date(n.postedAt))}] ${n.appLabel} | ${n.title}$tag")
                    appendLine("  ${n.text.replace('\n', ' ')}")
                }
            }
            onReady(report)
        }
    }
}
