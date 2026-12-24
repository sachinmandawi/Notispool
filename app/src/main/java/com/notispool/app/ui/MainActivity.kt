package com.notispool.app.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.biometric.BiometricPrompt
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.notispool.app.BuildConfig
import com.notispool.app.security.BiometricGate
import com.notispool.app.security.LockAvailability
import com.notispool.app.service.KeepAliveService
import com.notispool.app.service.LauncherBadge
import com.notispool.app.service.NotiListenerService
import com.notispool.app.ui.components.SeasonalEvent
import com.notispool.app.ui.components.SeasonalParticlesOverlay
import com.notispool.app.ui.components.SpoolBottomBar
import com.notispool.app.ui.components.SpoolFilterRow
import com.notispool.app.ui.components.SpoolHeader
import com.notispool.app.ui.components.SpoolSearchField
import com.notispool.app.ui.components.SpoolToastData
import com.notispool.app.ui.components.SpoolToastHost
import com.notispool.app.ui.components.SpoolToastTone
import com.notispool.app.ui.components.currentSeasonalEvent
import com.notispool.app.ui.screens.AppsScreen
import com.notispool.app.ui.screens.ChatsScreen
import com.notispool.app.ui.screens.DigestScreen
import com.notispool.app.ui.screens.FeedScreen
import com.notispool.app.ui.screens.LogsScreen
import com.notispool.app.ui.screens.OnboardingScreen
import com.notispool.app.ui.screens.SettingsScreen
import com.notispool.app.ui.screens.ThreadScreen
import com.notispool.app.ui.theme.NotispoolTheme
import com.notispool.app.ui.theme.SpoolPaletteCurrent
import com.notispool.app.ui.theme.SpoolThemeCatalog
import com.notispool.app.ui.theme.SpoolThemeMetaCurrent
import com.notispool.app.ui.theme.spoolScreenWallpaper
import com.notispool.app.util.SpoolLogger
import com.notispool.app.util.UpdateChecker
import com.notispool.app.util.UpdateNotifier
import com.sachinmandawi.updater.UpdateAvailableDialog
import com.sachinmandawi.updater.UpdateCardInfo
import com.sachinmandawi.updater.UpdateDialogColors
import com.sachinmandawi.updater.UpdateDialogState
import com.sachinmandawi.updater.UpdateDownloadDialog
import com.sachinmandawi.updater.WhatsNewDialog
import com.sachinmandawi.updater.extractReleaseBullets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var permEnabled by mutableStateOf(false)
    private var notifPermGranted by mutableStateOf(true)
    private var batteryExempt by mutableStateOf(false)
    private var seasonalEvent by mutableStateOf(SeasonalEvent.NONE)
    private var lockAvailability by mutableStateOf(LockAvailability.READY)
    private var lockError by mutableStateOf<String?>(null)
    private var authPromptInFlight = false
    private var authGeneration = 0L
    private var lastAuthStartMs = 0L
    private var skipNextRelock = false
    private var activeToast by mutableStateOf<SpoolToastData?>(null)
    private var toastSeq = 0L
    private var pendingInstallApkPath by mutableStateOf<String?>(null)

    private fun showSpoolToast(message: String, tone: SpoolToastTone = SpoolToastTone.SUCCESS) {
        toastSeq += 1L
        activeToast = SpoolToastData(id = toastSeq, message = message, tone = tone)
    }

    private fun showUndoToast(message: String, onUndo: () -> Unit) {
        toastSeq += 1L
        activeToast = SpoolToastData(
            id = toastSeq,
            message = message,
            tone = SpoolToastTone.INFO,
            actionLabel = "Undo",
            onAction = onUndo,
            durationMs = 4_000L
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

        if (viewModel.settings.value.updateNotificationsEnabled) {
            UpdateNotifier.schedule(this, replaceExisting = false)
        } else {
            UpdateNotifier.cancel(this)
        }
        permEnabled = NotiListenerService.isEnabled(this)
        notifPermGranted = LauncherBadge.hasNotificationPermission(this)
        batteryExempt = isIgnoringBatteryOptimizations()
        seasonalEvent = currentSeasonalEvent()
        lockAvailability = BiometricGate.checkAvailability(this)
        if (viewModel.settings.value.biometricLockEnabled) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
            if (savedInstanceState == null) {
                viewModel.setLocked(true)
            }
        }
        if (savedInstanceState == null) {
            handleLaunchIntent(intent)
        }

        setContent {
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val locked by viewModel.locked.collectAsStateWithLifecycle()

                LaunchedEffect(settings.biometricLockEnabled) {
                    if (settings.biometricLockEnabled) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        viewModel.setLocked(false)
                        lockError = null
                    }
                }

                LaunchedEffect(locked, lockAvailability) {
                    if (locked && lockAvailability == LockAvailability.READY && !authPromptInFlight) {
                        promptUnlock()
                    }
                }

                LaunchedEffect(locked, pendingInstallApkPath) {
                    val installPath = pendingInstallApkPath
                    if (!locked && !installPath.isNullOrBlank()) {
                        pendingInstallApkPath = null
                        installApkFromPath(installPath)
                    }
                }

            NotispoolTheme(
                themeMode = settings.themeMode,
                lightThemeId = settings.lightThemeId,
                darkThemeId = settings.darkThemeId
            ) {
                val c = SpoolPaletteCurrent
                val themeMeta = SpoolThemeMetaCurrent
                val useDarkBars = themeMeta.isDark

                LaunchedEffect(useDarkBars) {
                    val style = if (useDarkBars) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }

                val tab by viewModel.tab.collectAsStateWithLifecycle()

                val updateColors = UpdateDialogColors(
                    isDark = c.isDark,
                    background = c.bg,
                    surface = c.surface,
                    surfaceVariant = c.surface2,
                    border = c.line,
                    text = c.text,
                    muted = c.muted,
                    accent = c.accent,
                    onAccent = c.onAccent,
                    success = c.mint,
                    onSuccess = SpoolThemeCatalog.pickOn(c.mint),
                    error = c.coral
                )

                var autoUpdateState by remember { mutableStateOf<UpdateDialogState>(UpdateDialogState.Hidden) }
                var autoUpdateJob by remember { mutableStateOf<Job?>(null) }
                var autoUpdateGen by remember { mutableStateOf(0L) }
                var startupUpdateChecked by remember { mutableStateOf(false) }
                LaunchedEffect(locked) {
                    if (locked || startupUpdateChecked) return@LaunchedEffect
                    startupUpdateChecked = true
                    val now = System.currentTimeMillis()
                    val last = viewModel.getLastUpdateCheckMs()
                    if (!UpdateNotifier.shouldCheckForUpdate(now, last, settings.updateNotificationsEnabled)) {
                        return@LaunchedEffect
                    }
                    val res = UpdateChecker.checkForUpdates(BuildConfig.VERSION_NAME)
                    viewModel.setLastUpdateCheckMs(System.currentTimeMillis())
                    if (res is com.notispool.app.util.UpdateOutcome.Available &&
                        viewModel.settings.value.updateNotificationsEnabled
                    ) {
                        autoUpdateState = UpdateDialogState.Available(
                            UpdateCardInfo(
                                latestVersion = res.latestVersion,
                                downloadUrl = res.downloadUrl,
                                releaseNotes = res.releaseNotes,
                                htmlUrl = res.releaseUrl
                            )
                        )
                    }
                }

                // What's new after install (first open on a new version)
                var whatsNewBullets by remember { mutableStateOf<List<String>?>(null) }
                var whatsNewChecked by remember { mutableStateOf(false) }
                LaunchedEffect(locked) {
                    if (locked || whatsNewChecked) return@LaunchedEffect
                    whatsNewChecked = true
                    val p = applicationContext.getSharedPreferences("notispool_prefs", Context.MODE_PRIVATE)
                    val current = BuildConfig.VERSION_NAME
                    val seen = p.getString("last_seen_whats_new_version", null)
                    if (seen == current) return@LaunchedEffect
                    val rawNotes = UpdateChecker.getReleaseNotes(current).getOrNull().orEmpty()
                    val bullets = extractReleaseBullets(rawNotes)
                    p.edit().putString("last_seen_whats_new_version", current).apply()
                    if (bullets.isNotEmpty()) {
                        whatsNewBullets = bullets
                    }
                }

                fun startAutoUpdateDownload(card: UpdateCardInfo) {
                    if (!card.downloadUrl.endsWith(".apk", ignoreCase = true)) {
                        openBrowserUrl(card.htmlUrl.ifBlank { card.downloadUrl })
                        autoUpdateState = UpdateDialogState.Hidden
                        return
                    }
                    val gen = autoUpdateGen + 1L
                    autoUpdateGen = gen
                    autoUpdateJob?.cancel()
                    autoUpdateState = UpdateDialogState.Downloading(card)
                    autoUpdateJob = lifecycleScope.launch {
                        val res = UpdateChecker.downloadApkWithProgress(
                            context = this@MainActivity,
                            downloadUrl = card.downloadUrl
                        ) { done, total ->
                            if (autoUpdateGen == gen && autoUpdateState is UpdateDialogState.Downloading) {
                                autoUpdateState = UpdateDialogState.Downloading(card, done, total)
                            }
                        }
                        if (autoUpdateGen != gen) return@launch
                        res.onSuccess { file ->
                            autoUpdateState = UpdateDialogState.Ready(card, file)
                        }.onFailure { err ->
                            if (err !is CancellationException) {
                                autoUpdateState = UpdateDialogState.Failed(
                                    update = card,
                                    message = err.localizedMessage ?: "Download failed"
                                )
                            }
                        }
                    }
                }

                when (val st = autoUpdateState) {
                    is UpdateDialogState.Available -> UpdateAvailableDialog(
                        currentVersion = BuildConfig.VERSION_NAME,
                        update = st.update,
                        appName = "Notispool",
                        colors = updateColors,
                        onDismiss = { autoUpdateState = UpdateDialogState.Hidden },
                        onDownload = { startAutoUpdateDownload(st.update) }
                    )
                    is UpdateDialogState.Downloading,
                    is UpdateDialogState.Ready,
                    is UpdateDialogState.Failed -> UpdateDownloadDialog(
                        currentVersion = BuildConfig.VERSION_NAME,
                        state = st,
                        appName = "Notispool",
                        colors = updateColors,
                        onCancel = {
                            autoUpdateGen += 1L
                            autoUpdateJob?.cancel()
                            autoUpdateJob = null
                            autoUpdateState = UpdateDialogState.Hidden
                        },
                        onInstall = { apk ->
                            UpdateChecker.installDownloadedApk(this@MainActivity, apk).onFailure { err ->
                                val card = (st as? UpdateDialogState.Ready)?.update ?: return@onFailure
                                autoUpdateState = UpdateDialogState.Failed(
                                    update = card,
                                    message = err.localizedMessage ?: "Installer unavailable"
                                )
                            }
                        },
                        onRetry = {
                            val card = (st as? UpdateDialogState.Failed)?.update ?: return@UpdateDownloadDialog
                            startAutoUpdateDownload(card)
                        },
                        onOpenBrowser = { url ->
                            autoUpdateState = UpdateDialogState.Hidden
                            openBrowserUrl(url)
                        },
                        onDismiss = { autoUpdateState = UpdateDialogState.Hidden }
                    )
                    UpdateDialogState.Hidden -> Unit
                }

                whatsNewBullets?.let { bullets ->
                    WhatsNewDialog(
                        version = BuildConfig.VERSION_NAME,
                        notes = bullets,
                        colors = updateColors,
                        onDismiss = { whatsNewBullets = null }
                    )
                }
                val filter by viewModel.filter.collectAsStateWithLifecycle()
                val appFilter by viewModel.appFilter.collectAsStateWithLifecycle()
                val query by viewModel.query.collectAsStateWithLifecycle()
                val searchOpen by viewModel.searchOpen.collectAsStateWithLifecycle()
                val openThread by viewModel.openThread.collectAsStateWithLifecycle()
                val settingsOpen by viewModel.settingsOpen.collectAsStateWithLifecycle()
                val logsOpen by viewModel.logsOpen.collectAsStateWithLifecycle()
                val chats by viewModel.chats.collectAsStateWithLifecycle()
                val feed by viewModel.feed.collectAsStateWithLifecycle()
                val threadMessages by viewModel.threadMessages.collectAsStateWithLifecycle()
                val totalCount by viewModel.totalCount.collectAsStateWithLifecycle()
                val todayCount by viewModel.todayCount.collectAsStateWithLifecycle()
                val deletedTodayCount by viewModel.deletedTodayCount.collectAsStateWithLifecycle()
                val matchedTodayCount by viewModel.matchedTodayCount.collectAsStateWithLifecycle()
                val mutedTodayCount by viewModel.mutedTodayCount.collectAsStateWithLifecycle()
                val unreadChatCount by viewModel.unreadChatCount.collectAsStateWithLifecycle()
                val unreadFeedCount by viewModel.unreadFeedCount.collectAsStateWithLifecycle()
                val unreadMutedTodayCount by viewModel.unreadMutedTodayCount.collectAsStateWithLifecycle()
                val allManagedApps by viewModel.allManagedApps.collectAsStateWithLifecycle()
                val filteredApps by viewModel.filteredManagedApps.collectAsStateWithLifecycle()
                val enabledAppsCount by viewModel.enabledAppsCount.collectAsStateWithLifecycle()
                val topApps by viewModel.topApps.collectAsStateWithLifecycle()
                val weeklyBars by viewModel.weeklyBars.collectAsStateWithLifecycle()
                val categoryStats by viewModel.categoryStatsToday.collectAsStateWithLifecycle()
                val mutedFeed by viewModel.mutedTodayFeed.collectAsStateWithLifecycle()
                val watchKeywords by viewModel.watchKeywords.collectAsStateWithLifecycle()
                val ignoredWords by viewModel.ignoredWords.collectAsStateWithLifecycle()
                val excludedContacts by viewModel.excludedContacts.collectAsStateWithLifecycle()
                val trashedItems by viewModel.trashedItems.collectAsStateWithLifecycle()
                val trashedCount by viewModel.trashedCount.collectAsStateWithLifecycle()
                val openThreadRule by viewModel.openThreadRule.collectAsStateWithLifecycle()
                val listenerConnected by NotiListenerService.isConnected.collectAsStateWithLifecycle()
                val logEntries by SpoolLogger.entries.collectAsStateWithLifecycle()

                var cachedThread by remember { mutableStateOf<OpenThread?>(null) }
                LaunchedEffect(openThread) {
                    if (openThread != null) cachedThread = openThread
                }
                val hasUnreadInOpenThread = !locked && openThread != null && threadMessages.any { !it.isRead }
                LaunchedEffect(locked, openThread?.threadKey, hasUnreadInOpenThread) {
                    val active = openThread
                    if (!locked && active != null && hasUnreadInOpenThread) {
                        viewModel.markThreadRead(active.threadKey)
                    }
                }

                var pendingNotifPromptAtMs by remember { mutableStateOf(0L) }
                var openSettingsIfSuppressed by remember { mutableStateOf(false) }
                var startupBatteryChainPending by remember { mutableStateOf(false) }

                val notifPermLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    notifPermGranted = granted
                    SpoolLogger.i("Perm", "POST_NOTIFICATIONS granted=$granted")
                    if (granted) {
                        viewModel.refreshSurfaces()
                    } else if (openSettingsIfSuppressed &&
                        System.currentTimeMillis() - pendingNotifPromptAtMs < 350L
                    ) {
                        showSpoolToast("Enable notifications & badges for Notispool", SpoolToastTone.INFO)
                        openAppNotificationSettings()
                    }
                    openSettingsIfSuppressed = false
                    if (startupBatteryChainPending) {
                        startupBatteryChainPending = false
                        if (!isIgnoringBatteryOptimizations()) {
                            requestBatteryExemptionDialog()
                        }
                    }
                }

                val saveJsonLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    if (uri != null) {
                        viewModel.exportVaultJson { json ->
                            lifecycleScope.launch(Dispatchers.IO) {
                                val ok = runCatching {
                                    val out = contentResolver.openOutputStream(uri)
                                        ?: error("Could not open destination stream")
                                    out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                                }.isSuccess
                                withContext(Dispatchers.Main) {
                                    showSpoolToast(
                                        if (ok) "Backup saved" else "Could not save file",
                                        if (ok) SpoolToastTone.SUCCESS else SpoolToastTone.ERROR
                                    )
                                }
                            }
                        }
                    }
                }

                val importFileLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        lifecycleScope.launch(Dispatchers.IO) {
                            val readResult = runCatching {
                                val stream = contentResolver.openInputStream(uri) ?: return@runCatching null
                                stream.use { readStreamBounded(it, MAX_IMPORT_BYTES) }
                            }
                            withContext(Dispatchers.Main) {
                                when {
                                    readResult.exceptionOrNull() is ImportTooLargeException -> {
                                        showSpoolToast("File too large (max 10 MB)", SpoolToastTone.ERROR)
                                    }
                                    readResult.getOrNull().isNullOrBlank() -> {
                                        showSpoolToast("Empty or unreadable file", SpoolToastTone.WARN)
                                    }
                                    else -> {
                                        viewModel.importVaultBackup(readResult.getOrThrow()!!) { imported, skipped, error ->
                                            showImportResultToast(imported, skipped, error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val requestPostNotifIfNeeded: (Boolean) -> Unit = { fromUserTap ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = LauncherBadge.hasNotificationPermission(this@MainActivity)
                        notifPermGranted = granted
                        if (!granted) {
                            viewModel.markNotifPrompted()
                            pendingNotifPromptAtMs = System.currentTimeMillis()
                            openSettingsIfSuppressed = fromUserTap
                            skipNextRelock = true
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                LaunchedEffect(settings.disclosureAccepted, locked) {
                    if (!locked && settings.disclosureAccepted && !startupPermsPrompted) {
                        startupPermsPrompted = true
                        val hasNotif = LauncherBadge.hasNotificationPermission(this@MainActivity)
                        notifPermGranted = hasNotif
                        batteryExempt = isIgnoringBatteryOptimizations()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotif) {
                            viewModel.markNotifPrompted()
                            pendingNotifPromptAtMs = System.currentTimeMillis()
                            openSettingsIfSuppressed = false
                            startupBatteryChainPending = true
                            skipNextRelock = true
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else if (!batteryExempt) {
                            requestBatteryExemptionDialog()
                        }
                    }
                }

                val hasActiveFilter = (tab == VaultTab.THREADS || tab == VaultTab.FEED) &&
                    (filter != VaultFilter.ALL || appFilter != null)

                val shouldInterceptBack = locked || (
                    settings.disclosureAccepted && (
                        logsOpen ||
                            settingsOpen ||
                            openThread != null ||
                            searchOpen ||
                            hasActiveFilter ||
                            tab != VaultTab.THREADS
                        )
                    )
                BackHandler(enabled = shouldInterceptBack) {
                    when {
                        locked -> moveTaskToBack(true)
                        logsOpen -> viewModel.closeLogs()
                        settingsOpen -> viewModel.closeSettings()
                        openThread != null -> viewModel.closeThread()
                        searchOpen -> viewModel.toggleSearch()
                        (tab == VaultTab.THREADS || tab == VaultTab.FEED) && appFilter != null -> viewModel.clearAppFilter()
                        (tab == VaultTab.THREADS || tab == VaultTab.FEED) && filter != VaultFilter.ALL -> viewModel.selectFilter(VaultFilter.ALL)
                        tab != VaultTab.THREADS -> viewModel.selectTab(VaultTab.THREADS)
                    }
                }

                val rootWallpaperMod = if (themeMeta.hasArt) {
                    Modifier.spoolScreenWallpaper(
                        themeId = themeMeta.themeId,
                        baseColor = c.bg,
                        alpha = 1f
                    )
                } else {
                    Modifier
                }

                Box(modifier = Modifier.fillMaxSize().background(c.bg).then(rootWallpaperMod)) {
                    if (locked) {
                        LockOverlay(
                            availability = lockAvailability,
                            errorMessage = lockError,
                            onUnlock = { promptUnlock(forceRetry = true) },
                            onOpenSecuritySettings = ::openSecuritySettings,
                            onDisableWithoutLock = {
                                if (BiometricGate.checkAvailability(this@MainActivity) == LockAvailability.NO_DEVICE_LOCK) {
                                    viewModel.setBiometricLock(false)
                                    viewModel.setLocked(false)
                                    lockError = null
                                    showSpoolToast("App Lock disabled (no screen lock set)", SpoolToastTone.INFO)
                                }
                            }
                        )
                    } else if (!settings.disclosureAccepted) {
                        OnboardingScreen(
                            onAgreeAndEnable = {
                                SpoolLogger.i("Onboarding", "Disclosure accepted")
                                viewModel.acceptDisclosure()
                                openListenerSettings()
                            },
                            onSkip = {
                                SpoolLogger.i("Onboarding", "Disclosure accepted (skipped settings)")
                                viewModel.acceptDisclosure()
                            }
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                            ) {
                                SpoolHeader(
                                    title = "Notispool",
                                    capturePaused = settings.capturePaused,
                                    seasonalEvent = seasonalEvent,
                                    animateSeasonal = !settingsOpen && !logsOpen && openThread == null,
                                    onSearchClick = viewModel::toggleSearch,
                                    onMenuClick = viewModel::openSettings
                                )

                            AnimatedVisibility(
                                visible = searchOpen,
                                enter = expandVertically(tween(170)) + fadeIn(tween(140)),
                                exit = shrinkVertically(tween(150)) + fadeOut(tween(110))
                            ) {
                                SpoolSearchField(
                                    query = query,
                                    placeholder = if (tab == VaultTab.APPS) "Search phone apps..." else "Search...",
                                    onQueryChange = viewModel::updateQuery,
                                    onClear = viewModel::clearQuery
                                )
                            }

                            AnimatedVisibility(
                                visible = tab == VaultTab.THREADS || tab == VaultTab.FEED,
                                enter = expandVertically(tween(150)) + fadeIn(tween(130)),
                                exit = shrinkVertically(tween(130)) + fadeOut(tween(100))
                            ) {
                                SpoolFilterRow(
                                    selected = filter,
                                    activeAppLabel = appFilter?.appLabel,
                                    onClearApp = viewModel::clearAppFilter,
                                    onSelect = viewModel::selectFilter
                                )
                            }

                            val tabs = remember { VaultTab.entries }
                            val pagerState = rememberPagerState(
                                initialPage = tabs.indexOf(tab).coerceAtLeast(0),
                                pageCount = { tabs.size }
                            )

                            LaunchedEffect(tab) {
                                val targetPage = tabs.indexOf(tab)
                                if (targetPage >= 0 && pagerState.currentPage != targetPage) {
                                    pagerState.animateScrollToPage(targetPage)
                                }
                            }

                            LaunchedEffect(pagerState) {
                                snapshotFlow { pagerState.settledPage }
                                    .distinctUntilChanged()
                                    .collect { page ->
                                        val swipedTab = tabs.getOrNull(page) ?: return@collect
                                        if (viewModel.tab.value != swipedTab) {
                                            viewModel.selectTab(swipedTab)
                                        }
                                    }
                            }

                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 0,
                                modifier = Modifier.weight(1f)
                            ) { pageIndex ->
                                when (tabs[pageIndex]) {
                                    VaultTab.THREADS -> ChatsScreen(
                                        chats = chats,
                                        enabledAppsCount = enabledAppsCount,
                                        todayCount = todayCount,
                                        permEnabled = permEnabled,
                                        listenerConnected = listenerConnected,
                                        activeFilter = filter,
                                        isSearching = query.isNotBlank(),
                                        hasAppFilter = appFilter != null,
                                        onEnableClick = ::openListenerSettings,
                                        onChooseApps = { viewModel.selectTab(VaultTab.APPS) },
                                        onOpenFeed = { viewModel.selectTab(VaultTab.FEED) },
                                        onOpenLogs = viewModel::openLogs,
                                        onOpenThread = viewModel::openThread,
                                        onTogglePin = { chat ->
                                            viewModel.setThreadPinned(
                                                chat.threadKey,
                                                chat.packageName,
                                                chat.appLabel,
                                                chat.title,
                                                !chat.isPinned
                                            )
                                        },
                                        onToggleMute = { chat ->
                                            viewModel.setThreadMuted(
                                                chat.threadKey,
                                                chat.packageName,
                                                chat.appLabel,
                                                chat.title,
                                                !chat.isMuted
                                            )
                                        },
                                        onExcludeThread = { chat ->
                                            viewModel.setThreadExcluded(
                                                chat.threadKey,
                                                chat.packageName,
                                                chat.appLabel,
                                                chat.title,
                                                true
                                            )
                                            showSpoolToast("${chat.title} excluded from saving", SpoolToastTone.INFO)
                                        },
                                        onDeleteThread = { chat ->
                                            viewModel.deleteThread(chat.threadKey) { stamp ->
                                                showUndoToast("Moved to Trash") {
                                                    viewModel.undoTrash(stamp)
                                                    showSpoolToast("Chat restored")
                                                }
                                            }
                                        }
                                    )

                                    VaultTab.FEED -> FeedScreen(
                                        items = feed,
                                        activeFilter = filter,
                                        isSearching = query.isNotBlank(),
                                        hasAppFilter = appFilter != null,
                                        onMarkRead = viewModel::markNotificationRead,
                                        onMarkAllRead = viewModel::markIdsRead,
                                        onCopyText = { copyText("Notification", it, "Copied") },
                                        onDeleteItem = { id ->
                                            viewModel.deleteNotification(id) { stamp ->
                                                showUndoToast("Moved to Trash") {
                                                    viewModel.undoTrash(stamp)
                                                    showSpoolToast("Notification restored")
                                                }
                                            }
                                        }
                                    )

                                    VaultTab.APPS -> AppsScreen(
                                        apps = filteredApps,
                                        enabledCount = enabledAppsCount,
                                        totalInstalled = allManagedApps.size,
                                        isSearching = query.isNotBlank(),
                                        onOpenAppHistory = viewModel::openAppHistory,
                                        onToggleSave = viewModel::toggleAppSaveEnabled,
                                        onToggleMute = { pkg, label, muted ->
                                            viewModel.toggleAppDigestMuted(pkg, label, muted)
                                            if (muted) requestPostNotifIfNeeded(true)
                                        },
                                        onToggleDismiss = viewModel::toggleAppDismissFromShade,
                                        onTurnAllOff = {
                                            viewModel.turnAllAppsOff()
                                            showSpoolToast("All apps turned off", SpoolToastTone.INFO)
                                        }
                                    )

                                    VaultTab.DIGEST -> DigestScreen(
                                        todayCount = todayCount,
                                        deletedCount = deletedTodayCount,
                                        mutedTodayCount = mutedTodayCount,
                                        matchedCount = matchedTodayCount,
                                        weeklyBars = weeklyBars,
                                        topApps = topApps,
                                        categoryStats = categoryStats,
                                        mutedFeed = mutedFeed,
                                        enabledApps = remember(allManagedApps) { allManagedApps.filter { it.saveEnabled } },
                                        settings = settings,
                                        onSetDigestTime = { h, m ->
                                            viewModel.setDigestTime(h, m)
                                            requestPostNotifIfNeeded(true)
                                        },
                                        onToggleAppMute = { pkg, label, muted ->
                                            viewModel.toggleAppDigestMuted(pkg, label, muted)
                                            if (muted) requestPostNotifIfNeeded(true)
                                        },
                                        onOpenAppsTab = { viewModel.selectTab(VaultTab.APPS) },
                                        onCopyText = { copyText("Notification", it, "Copied") },
                                        onMarkMutedRead = {
                                            if (viewModel.tab.value == VaultTab.DIGEST) {
                                                viewModel.markMutedTodayRead()
                                            }
                                        }
                                    )
                                }
                            }

                            SpoolBottomBar(
                                selected = tab,
                                unreadChatsBadge = unreadChatCount,
                                unreadFeedBadge = unreadFeedCount,
                                unreadMutedBadge = unreadMutedTodayCount,
                                onSelect = viewModel::selectTab
                            )
                            }
                            if (seasonalEvent != SeasonalEvent.NONE && !settingsOpen && !logsOpen && openThread == null) {
                                SeasonalParticlesOverlay(
                                    event = seasonalEvent,
                                    isDark = c.isDark,
                                    accentColor = c.accent
                                )
                            }
                        }

                        // Slide-over Thread Overlay
                        AnimatedVisibility(
                            visible = openThread != null,
                            enter = slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(170)),
                            exit = slideOutHorizontally(tween(190)) { it / 3 } + fadeOut(tween(150))
                        ) {
                            cachedThread?.let { t ->
                                val pinned = openThreadRule?.pinned ?: false
                                val muted = openThreadRule?.muted ?: false
                                val excluded = openThreadRule?.excluded ?: false
                                ThreadScreen(
                                    thread = t,
                                    messages = threadMessages,
                                    isPinned = pinned,
                                    isMuted = muted,
                                    isExcluded = excluded,
                                    onBack = viewModel::closeThread,
                                    onCopyMessage = { copyText("Message", it, "Copied") },
                                    onTogglePin = {
                                        viewModel.setThreadPinned(t.threadKey, t.packageName, t.appLabel, t.title, !pinned)
                                    },
                                    onToggleMute = {
                                        viewModel.setThreadMuted(t.threadKey, t.packageName, t.appLabel, t.title, !muted)
                                    },
                                    onToggleExclude = {
                                        viewModel.setThreadExcluded(t.threadKey, t.packageName, t.appLabel, t.title, !excluded)
                                        showSpoolToast(
                                            if (!excluded) "${t.title} excluded" else "${t.title} restored",
                                            SpoolToastTone.INFO
                                        )
                                    },
                                    onDeleteMessage = { id ->
                                        viewModel.deleteNotification(id) { stamp ->
                                            showUndoToast("Moved to Trash") {
                                                viewModel.undoTrash(stamp)
                                                showSpoolToast("Message restored")
                                            }
                                        }
                                    },
                                    onDeleteThread = {
                                        viewModel.deleteThread(t.threadKey) { stamp ->
                                            showUndoToast("Moved to Trash") {
                                                viewModel.undoTrash(stamp)
                                                showSpoolToast("Chat restored")
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        // Slide-over Settings Overlay
                        AnimatedVisibility(
                            visible = settingsOpen,
                            enter = slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(170)),
                            exit = slideOutHorizontally(tween(190)) { it / 3 } + fadeOut(tween(150))
                        ) {
                            SettingsScreen(
                                permEnabled = permEnabled,
                                listenerConnected = listenerConnected,
                                notifPermGranted = notifPermGranted,
                                batteryExempt = batteryExempt,
                                logsOpen = logsOpen,
                                totalSaved = totalCount,
                                trashedItems = trashedItems,
                                trashedCount = trashedCount,
                                excludedContacts = excludedContacts,
                                watchKeywords = watchKeywords,
                                ignoredWords = ignoredWords,
                                settings = settings,
                                onBack = viewModel::closeSettings,
                                onShowToast = ::showSpoolToast,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSelectTheme = { spec ->
                                    viewModel.selectTheme(spec.id, spec.dark)
                                },
                                onTogglePause = { paused ->
                                    viewModel.setCapturePaused(paused)
                                    showSpoolToast(
                                        if (paused) "Capture paused" else "Capture resumed",
                                        if (paused) SpoolToastTone.WARN else SpoolToastTone.SUCCESS
                                    )
                                },
                                onToggleBiometric = { enabled ->
                                    val staleInFlight = System.currentTimeMillis() - lastAuthStartMs > 3_000L
                                    if (authPromptInFlight && !staleInFlight) return@SettingsScreen
                                    if (enabled) {
                                        val avail = BiometricGate.checkAvailability(this@MainActivity)
                                        lockAvailability = avail
                                        if (avail == LockAvailability.READY) {
                                            val gen = ++authGeneration
                                            authPromptInFlight = true
                                            lastAuthStartMs = System.currentTimeMillis()
                                            skipNextRelock = true
                                            BiometricGate.authenticate(
                                                activity = this@MainActivity,
                                                title = "Enable App Lock",
                                                subtitle = "Confirm identity to turn on vault lock",
                                                onSuccess = {
                                                    if (gen == authGeneration) authPromptInFlight = false
                                                    skipNextRelock = false
                                                    viewModel.setBiometricLock(true)
                                                    showSpoolToast("App Lock enabled")
                                                },
                                                onError = { code, msg ->
                                                    if (gen == authGeneration) authPromptInFlight = false
                                                    skipNextRelock = false
                                                    if (!isAuthCancelCode(code) && msg.isNotBlank()) {
                                                        showSpoolToast(msg, SpoolToastTone.WARN)
                                                    }
                                                }
                                            )
                                        } else {
                                            showSpoolToast("Set fingerprint or screen lock first", SpoolToastTone.WARN)
                                        }
                                    } else {
                                        val avail = BiometricGate.checkAvailability(this@MainActivity)
                                        lockAvailability = avail
                                        if (avail == LockAvailability.READY) {
                                            val gen = ++authGeneration
                                            authPromptInFlight = true
                                            lastAuthStartMs = System.currentTimeMillis()
                                            skipNextRelock = true
                                            BiometricGate.authenticate(
                                                activity = this@MainActivity,
                                                title = "Disable App Lock",
                                                subtitle = "Confirm identity to turn off vault lock",
                                                onSuccess = {
                                                    if (gen == authGeneration) authPromptInFlight = false
                                                    skipNextRelock = false
                                                    viewModel.setBiometricLock(false)
                                                    viewModel.setLocked(false)
                                                    showSpoolToast("App Lock disabled", SpoolToastTone.INFO)
                                                },
                                                onError = { code, msg ->
                                                    if (gen == authGeneration) authPromptInFlight = false
                                                    skipNextRelock = false
                                                    if (!isAuthCancelCode(code) && msg.isNotBlank()) {
                                                        showSpoolToast(msg, SpoolToastTone.WARN)
                                                    }
                                                }
                                            )
                                        } else {
                                            viewModel.setBiometricLock(false)
                                            viewModel.setLocked(false)
                                            showSpoolToast("App Lock disabled", SpoolToastTone.INFO)
                                        }
                                    }
                                },
                                onToggleKeepAlive = { enabled ->
                                    viewModel.setKeepAliveEnabled(enabled)
                                    if (enabled && permEnabled) KeepAliveService.start(this@MainActivity)
                                    else KeepAliveService.stop(this@MainActivity)
                                },
                                onToggleLauncherBadge = { enabled ->
                                    viewModel.setLauncherBadgeEnabled(enabled)
                                    if (enabled && !notifPermGranted) {
                                        requestPostNotifIfNeeded(true)
                                    }
                                },
                                onToggleWatchAlerts = { enabled ->
                                    viewModel.setWatchAlertsEnabled(enabled)
                                    if (enabled) requestPostNotifIfNeeded(true)
                                },
                                onToggleUpdateNotifications = { enabled ->
                                    viewModel.setUpdateNotificationsEnabled(enabled)
                                    if (enabled) {
                                        UpdateNotifier.schedule(this@MainActivity)
                                        if (!notifPermGranted) {
                                            requestPostNotifIfNeeded(true)
                                        }
                                        showSpoolToast("Auto-update checks enabled (every 12h)")
                                    } else {
                                        UpdateNotifier.cancel(this@MainActivity)
                                        showSpoolToast("Update notifications turned off", SpoolToastTone.INFO)
                                    }
                                },
                                onSetRetentionDays = viewModel::setRetentionDays,
                                onSetDigestTime = { h, m ->
                                    viewModel.setDigestTime(h, m)
                                    requestPostNotifIfNeeded(true)
                                },
                                onExportTxt = {
                                    viewModel.exportVaultTxt { text ->
                                        sharePlainText("Notispool Export (TXT)", text, "Export TXT")
                                    }
                                },
                                onExportJson = {
                                    viewModel.exportVaultJson { json ->
                                        sharePlainText("Notispool Export (JSON)", json, "Export JSON")
                                    }
                                },
                                onSaveJsonFile = {
                                    skipNextRelock = true
                                    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                                    runCatching {
                                        saveJsonLauncher.launch("notispool-backup-$stamp.json")
                                    }.onFailure {
                                        skipNextRelock = false
                                        showSpoolToast("No file picker available", SpoolToastTone.ERROR)
                                    }
                                },
                                onImportFromFile = {
                                    skipNextRelock = true
                                    runCatching {
                                        importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    }.onFailure {
                                        skipNextRelock = false
                                        showSpoolToast("No file picker available", SpoolToastTone.ERROR)
                                    }
                                },
                                onImportFromClipboard = {
                                    importFromClipboard()
                                },
                                onUnexcludeContact = { rule ->
                                    viewModel.setThreadExcluded(
                                        rule.threadKey,
                                        rule.packageName,
                                        rule.appLabel,
                                        rule.title,
                                        false
                                    )
                                    showSpoolToast("${rule.title} restored", SpoolToastTone.SUCCESS)
                                },
                                onAddWatchKeyword = { kw ->
                                    viewModel.addWatchKeyword(kw)
                                    requestPostNotifIfNeeded(true)
                                },
                                onRemoveWatchKeyword = viewModel::removeWatchKeyword,
                                onAddIgnoredWords = viewModel::addIgnoredWords,
                                onRemoveIgnoredWord = viewModel::removeIgnoredWord,
                                onClearHistory = {
                                    viewModel.clearAllHistory()
                                    showSpoolToast("All history cleared", SpoolToastTone.INFO)
                                },
                                onRestoreFromTrash = { id ->
                                    viewModel.restoreFromTrash(id)
                                    showSpoolToast("Restored from Trash")
                                },
                                onDeleteForever = { id ->
                                    viewModel.deleteForever(id)
                                    showSpoolToast("Deleted permanently", SpoolToastTone.INFO)
                                },
                                onEmptyTrash = {
                                    viewModel.emptyTrash()
                                    showSpoolToast("Trash emptied", SpoolToastTone.INFO)
                                },
                                onOpenListenerSettings = ::openListenerSettings,
                                onRebindListener = {
                                    NotiListenerService.forceRebind(this@MainActivity, ignoreCooldown = true)
                                    showSpoolToast("Force rebind triggered", SpoolToastTone.INFO)
                                },
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifPermGranted) {
                                        requestPostNotifIfNeeded(true)
                                    } else {
                                        openAppNotificationSettings()
                                    }
                                },
                                onRequestBatteryExemption = {
                                    if (!isIgnoringBatteryOptimizations()) {
                                        requestBatteryExemptionDialog()
                                    } else {
                                        openBatterySettings()
                                    }
                                },
                                onOpenAutostart = ::openAutostartSettings,
                                onOpenAppInfo = ::openAppInfo,
                                onOpenLogs = viewModel::openLogs,
                                onOpenUrl = ::openBrowserUrl,
                                onReportBug = { openBugReport(listenerConnected) },
                                onShareApp = ::shareApp,
                                onCopyDonation = { label, value ->
                                    copyText(label, value, "$label copied")
                                }
                            )
                        }

                        // Slide-over Logs Overlay
                        AnimatedVisibility(
                            visible = logsOpen,
                            enter = slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(170)),
                            exit = slideOutHorizontally(tween(190)) { it / 3 } + fadeOut(tween(150))
                        ) {
                            LogsScreen(
                                entries = logEntries,
                                permEnabled = permEnabled,
                                listenerConnected = listenerConnected,
                                totalSaved = totalCount,
                                onBack = viewModel::closeLogs,
                                onCopy = { copyLogs(listenerConnected, totalCount) },
                                onShare = { shareLogs(listenerConnected, totalCount) },
                                onClear = SpoolLogger::clear,
                                onRebind = {
                                    NotiListenerService.forceRebind(this@MainActivity, ignoreCooldown = true)
                                    showSpoolToast("Force rebind triggered", SpoolToastTone.INFO)
                                },
                                onOpenAutostart = ::openAutostartSettings,
                                onOpenSettings = ::openListenerSettings,
                                onOpenAppInfo = ::openAppInfo
                            )
                        }
                    }

                    val showingBottomBar = settings.disclosureAccepted &&
                        !locked &&
                        !logsOpen &&
                        !settingsOpen &&
                        openThread == null
                    SpoolToastHost(
                        toast = activeToast,
                        bottomOffset = if (showingBottomBar) 74.dp else 20.dp,
                        onDismiss = { activeToast = null },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        intent ?: return
        val installPath = intent.getStringExtra(EXTRA_INSTALL_UPDATE_PATH)
        if (!installPath.isNullOrBlank()) {
            intent.removeExtra(EXTRA_INSTALL_UPDATE_PATH)
            UpdateNotifier.dismissNotification(this)
            if (viewModel.locked.value) {
                pendingInstallApkPath = installPath
            } else {
                installApkFromPath(installPath)
            }
            return
        }
        val target = intent.getStringExtra(EXTRA_OPEN_TAB) ?: return
        intent.removeExtra(EXTRA_OPEN_TAB)
        viewModel.closeThread()
        viewModel.closeSettings()
        viewModel.closeLogs()
        when (target) {
            "digest" -> viewModel.selectTab(VaultTab.DIGEST)
            "watched" -> viewModel.openWatchedFeed()
            "apps" -> viewModel.selectTab(VaultTab.APPS)
        }
    }

    private fun installApkFromPath(installPath: String) {
        val apkFile = resolveSafeCachedApk(installPath)
        if (apkFile != null) {
            UpdateChecker.installDownloadedApk(this, apkFile).onFailure { err ->
                showSpoolToast(err.localizedMessage ?: "Installer unavailable", SpoolToastTone.ERROR)
            }
        } else {
            showSpoolToast("Update file not found — check for updates", SpoolToastTone.WARN)
        }
    }

    private fun resolveSafeCachedApk(path: String): File? {
        return runCatching {
            val cacheRoot = cacheDir.canonicalFile
            val target = File(path).canonicalFile
            val insideCache = target.path.startsWith(cacheRoot.path + File.separator)
            if (insideCache && target.isFile && target.length() > 0L && target.extension.equals("apk", ignoreCase = true)) {
                target
            } else {
                null
            }
        }.getOrNull()
    }

    override fun onStart() {
        super.onStart()
        skipNextRelock = false
        lockAvailability = BiometricGate.checkAvailability(this)
    }

    override fun onResume() {
        super.onResume()
        skipNextRelock = false
        seasonalEvent = currentSeasonalEvent()
        viewModel.refreshDayBoundary()
        viewModel.refreshInstalledApps()
        refreshListenerState()
    }

    override fun onStop() {
        super.onStop()
        val skip = skipNextRelock
        skipNextRelock = false
        if (viewModel.settings.value.biometricLockEnabled && !isChangingConfigurations && !skip) {
            viewModel.setLocked(true)
            lockError = null
        }
    }

    private fun refreshListenerState() {
        val enabled = NotiListenerService.isEnabled(this)
        permEnabled = enabled
        notifPermGranted = LauncherBadge.hasNotificationPermission(this)
        batteryExempt = isIgnoringBatteryOptimizations()
        val connected = NotiListenerService.isConnected.value
        SpoolLogger.i("State", "permEnabled=$enabled listenerConnected=$connected notifPerm=$notifPermGranted battery=$batteryExempt")
        viewModel.refreshSurfaces()

        if (enabled && viewModel.settings.value.keepAliveEnabled) {
            KeepAliveService.start(this)
        } else {
            KeepAliveService.stop(this)
        }

        if (enabled && !connected) {
            NotiListenerService.requestRebindSafe(this)
        }
    }

    private fun copyText(label: String, text: String, toast: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        showSpoolToast(toast, SpoolToastTone.SUCCESS)
    }

    private fun copyLogs(connected: Boolean, totalSaved: Int) {
        val text = SpoolLogger.exportText(permEnabled, connected, totalSaved)
        copyText("Notispool Logs", text, "Logs copied")
    }

    private fun shareLogs(connected: Boolean, totalSaved: Int) {
        val text = SpoolLogger.exportText(permEnabled, connected, totalSaved)
        sharePlainText("Notispool Diagnostic Logs", text, "Share logs")
    }

    private fun sharePlainText(subject: String, text: String, chooserTitle: String) {
        if (text.toByteArray(Charsets.UTF_8).size > MAX_SHARE_TEXT_BYTES) {
            showSpoolToast("Too large to share — use Save JSON backup", SpoolToastTone.WARN)
            return
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            startActivity(Intent.createChooser(intent, chooserTitle))
        }.onFailure {
            showSpoolToast("Unable to share", SpoolToastTone.ERROR)
        }
    }

    private fun importFromClipboard() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val raw = cm.primaryClip?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(this)
            ?.toString()
            .orEmpty()
        if (raw.isBlank()) {
            showSpoolToast("Clipboard is empty", SpoolToastTone.WARN)
            return
        }
        if (raw.length > MAX_IMPORT_BYTES) {
            showSpoolToast("Clipboard data too large (max 10 MB)", SpoolToastTone.ERROR)
            return
        }
        viewModel.importVaultBackup(raw) { imported, skipped, error ->
            showImportResultToast(imported, skipped, error)
        }
    }

    private fun showImportResultToast(imported: Int, skipped: Int, error: String?) {
        val msg = when {
            error != null -> error
            imported > 0 && skipped > 0 -> "Imported $imported ($skipped duplicates skipped)"
            imported > 0 -> "Imported $imported notifications"
            else -> "All $skipped items already in vault"
        }
        showSpoolToast(msg, if (error != null) SpoolToastTone.ERROR else SpoolToastTone.SUCCESS)
    }

    private fun isAuthCancelCode(code: Int): Boolean =
        code == BiometricPrompt.ERROR_USER_CANCELED ||
            code == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
            code == BiometricPrompt.ERROR_CANCELED

    private fun promptUnlock(forceRetry: Boolean = false) {
        val avail = BiometricGate.checkAvailability(this)
        lockAvailability = avail
        if (avail != LockAvailability.READY) return
        val staleInFlight = forceRetry && (System.currentTimeMillis() - lastAuthStartMs > 3_000L)
        if (authPromptInFlight && !staleInFlight) return
        val gen = ++authGeneration
        authPromptInFlight = true
        lastAuthStartMs = System.currentTimeMillis()
        lockError = null
        BiometricGate.authenticate(
            activity = this,
            onSuccess = {
                if (gen == authGeneration) authPromptInFlight = false
                lockError = null
                viewModel.setLocked(false)
            },
            onError = { code, message ->
                if (gen == authGeneration) authPromptInFlight = false
                if (!isAuthCancelCode(code)) {
                    lockError = message
                }
            }
        )
    }

    private fun openSecuritySettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
        }.onFailure {
            openAppInfo()
        }
    }

    private fun openListenerSettings() {
        SpoolLogger.i("UI", "Opening Notification Listener settings")
        runCatching {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }.onFailure {
            showSpoolToast("Cannot open notification settings", SpoolToastTone.ERROR)
        }
    }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        return runCatching {
            getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(packageName) == true
        }.getOrDefault(false)
    }

    private fun requestBatteryExemptionDialog() {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        skipNextRelock = true
        if (runCatching { startActivity(intent) }.isFailure) {
            skipNextRelock = false
            openBatterySettings()
        }
    }

    private fun openBatterySettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }.onFailure {
            openAppInfo()
        }
    }

    private fun openAppInfo() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        runCatching {
            startActivity(intent)
        }.onFailure {
            showSpoolToast("Cannot open app settings", SpoolToastTone.ERROR)
        }
    }

    private fun openBrowserUrl(url: String) {
        if (!UpdateChecker.isAllowedExternalUrl(url)) {
            showSpoolToast("Blocked untrusted link", SpoolToastTone.ERROR)
            return
        }
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            showSpoolToast("Cannot open link", SpoolToastTone.ERROR)
        }
    }

    private fun openBugReport(listenerConnected: Boolean) {
        val url = UpdateChecker.buildBugReportUrl(
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            permEnabled = permEnabled,
            listenerConnected = listenerConnected
        )
        openBrowserUrl(url)
    }

    private fun shareApp() {
        val text = "Check out Notispool — private local notification & deleted message vault:\n${UpdateChecker.GITHUB_REPO_URL}"
        runCatching {
            sharePlainText("Notispool", text, "Share Notispool")
        }.onFailure {
            showSpoolToast("Unable to share", SpoolToastTone.ERROR)
        }
    }

    private fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        if (runCatching { startActivity(intent) }.isFailure) {
            openAppInfo()
        }
    }

    private fun openAutostartSettings() {
        val candidates = listOf(
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity"),
            ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"),
            ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
            ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")
        )
        for (cn in candidates) {
            val intent = Intent().apply {
                component = cn
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val opened = runCatching { startActivity(intent) }.isSuccess
            if (opened) {
                SpoolLogger.i("UI", "Opened OEM Autostart: ${cn.className}")
                return
            }
        }
        SpoolLogger.w("UI", "OEM Autostart screen not found, opening App Info")
        openAppInfo()
    }

    private class ImportTooLargeException : RuntimeException()

    private fun readStreamBounded(stream: InputStream, maxBytes: Int): String {
        val buffer = ByteArray(8 * 1024)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) throw ImportTooLargeException()
            out.write(buffer, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val EXTRA_INSTALL_UPDATE_PATH = "extra_install_update_path"
        private const val MAX_IMPORT_BYTES = 10 * 1024 * 1024
        private const val MAX_SHARE_TEXT_BYTES = 200 * 1024
        private var startupPermsPrompted = false
    }
}

@Composable
private fun SpoolTraceFingerprintBadge(
    tint: Color,
    bgTint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeSec = remember { mutableFloatStateOf(0f) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var startNanos = -1L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (startNanos < 0L) startNanos = frameNanos
                    timeSec.floatValue = (frameNanos - startNanos) / 1_000_000_000f
                }
            }
        }
    }
    val ridges = remember {
        val paths = listOf(
            Path().apply {
                moveTo(12f, 10f)
                cubicTo(10.9f, 10f, 10f, 10.9f, 10f, 12f)
                cubicTo(10f, 13.02f, 9.9f, 14.51f, 9.74f, 16f)
            },
            Path().apply {
                moveTo(14f, 13.12f)
                cubicTo(14f, 15.5f, 14f, 19.5f, 13f, 22f)
            },
            Path().apply {
                moveTo(17.29f, 21.02f)
                cubicTo(17.41f, 20.42f, 17.72f, 18.72f, 17.79f, 18f)
            },
            Path().apply {
                arcTo(Rect(2f, 2f, 22f, 22f), 180f, 143.13f, forceMoveTo = true)
            },
            Path().apply {
                moveTo(21.8f, 16f)
                cubicTo(22f, 14f, 21.931f, 10.646f, 21.8f, 10f)
            },
            Path().apply {
                moveTo(5f, 19.5f)
                cubicTo(5.5f, 18f, 6f, 15f, 6f, 12f)
                cubicTo(6f, 11.3f, 6.12f, 10.6f, 6.34f, 10f)
            },
            Path().apply {
                moveTo(8.65f, 22f)
                cubicTo(8.86f, 21.34f, 9.1f, 20.68f, 9.22f, 20f)
            },
            Path().apply {
                arcTo(Rect(6f, 6f, 18f, 18f), 240f, 120f, forceMoveTo = true)
                lineTo(18f, 14f)
            }
        )
        paths.map { p ->
            val m = PathMeasure().apply { setPath(p, false) }
            Triple(p, m, m.length)
        }
    }
    val segmentPath = remember { Path() }

    Box(
        modifier = modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(bgTint)
            .border(1.dp, tint.copy(alpha = 0.24f), CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = "Unlock Notispool",
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(36.dp)) {
            val scaleFactor = size.minDimension / 24f
            val period = 2.2f
            val tBase = timeSec.floatValue
            val strokeBase = Stroke(width = 1.95f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            withTransform({
                scale(scaleFactor, scaleFactor, pivot = Offset.Zero)
            }) {
                ridges.forEachIndexed { idx, (fullPath, measure, len) ->
                    if (len <= 0f) return@forEachIndexed
                    val stagger = (idx % 3) * 0.12f
                    val phase = ((tBase - stagger) % period + period) % period / period
                    val startFrac: Float
                    val endFrac: Float
                    val alpha: Float
                    when {
                        phase < 0.45f -> {
                            val u = phase / 0.45f
                            startFrac = 0f
                            endFrac = u * u * (3f - 2f * u)
                            alpha = 0.4f + 0.6f * endFrac
                        }
                        phase < 0.72f -> {
                            startFrac = 0f
                            endFrac = 1f
                            alpha = 1f
                        }
                        else -> {
                            val u = (phase - 0.72f) / 0.28f
                            startFrac = u * u * (3f - 2f * u)
                            endFrac = 1f
                            alpha = 1f - 0.6f * startFrac
                        }
                    }
                    drawPath(
                        path = fullPath,
                        color = tint.copy(alpha = 0.20f),
                        style = strokeBase
                    )
                    segmentPath.reset()
                    if (endFrac > startFrac && measure.getSegment(len * startFrac, len * endFrac, segmentPath, true)) {
                        drawPath(
                            path = segmentPath,
                            color = tint.copy(alpha = alpha),
                            style = strokeBase
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LockOverlay(
    availability: LockAvailability,
    errorMessage: String?,
    onUnlock: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onDisableWithoutLock: () -> Unit
) {
    val c = SpoolPaletteCurrent
    val canRetryUnlock = availability != LockAvailability.NO_DEVICE_LOCK
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .pointerInput(canRetryUnlock, onUnlock) {
                if (canRetryUnlock) {
                    detectTapGestures { onUnlock() }
                }
            }
    ) {
        // Privacy-safe abstract backdrop placeholder cards
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(c.muted.copy(alpha = 0.14f))
            )
            repeat(4) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.surface.copy(alpha = 0.45f))
                        .border(1.dp, c.line.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                )
            }
        }

        // Frosted dimmed scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (c.isDark) Color.Black.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.52f))
        )

        // Bottom floating sheet (#2 Frosted Bottom Sheet + Trace-Draw Fingerprint)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            shape = RoundedCornerShape(24.dp),
            color = c.surface,
            tonalElevation = 0.dp,
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, c.line)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(c.muted.copy(alpha = 0.28f))
                )
                Spacer(Modifier.height(16.dp))
                if (availability == LockAvailability.READY) {
                    SpoolTraceFingerprintBadge(
                        tint = c.accent,
                        bgTint = c.accent.copy(alpha = 0.14f),
                        enabled = true,
                        onClick = onUnlock
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(c.pillActive)
                            .border(1.dp, c.accent.copy(alpha = 0.35f), CircleShape)
                            .clickable(
                                enabled = canRetryUnlock,
                                role = Role.Button,
                                onClickLabel = "Unlock Notispool",
                                onClick = onUnlock
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = c.accent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Unlock Notispool",
                    color = c.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(Modifier.height(4.dp))
                val subtitle = when (availability) {
                    LockAvailability.READY -> errorMessage ?: "Saved notifications are private"
                    LockAvailability.NO_DEVICE_LOCK -> "Screen lock was removed on this device. Set a lock in Security settings or turn off App Lock."
                    LockAvailability.UNAVAILABLE -> errorMessage ?: "Biometric authentication is temporarily unavailable. Tap to retry."
                }
                Text(
                    text = subtitle,
                    color = if (errorMessage != null) c.coral else c.muted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                if (availability == LockAvailability.NO_DEVICE_LOCK) {
                    Button(
                        onClick = onOpenSecuritySettings,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text("Open Security Settings", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = onDisableWithoutLock) {
                        Text("Turn off App Lock", color = c.coral, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                } else {
                    Button(
                        onClick = onUnlock,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text("Unlock with Biometrics", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
