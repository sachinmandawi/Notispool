package com.notispool.app.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.notispool.app.security.BiometricGate
import com.notispool.app.service.KeepAliveService
import com.notispool.app.service.NotiListenerService
import com.notispool.app.ui.components.FilterChipsRow
import com.notispool.app.ui.components.FloatingSpoolDock
import com.notispool.app.ui.components.SpoolSearchBar
import com.notispool.app.ui.components.SpoolTopBar
import com.notispool.app.ui.screens.ChatsScreen
import com.notispool.app.ui.screens.DigestScreen
import com.notispool.app.ui.screens.FeedScreen
import com.notispool.app.ui.screens.LogsScreen
import com.notispool.app.ui.screens.OnboardingScreen
import com.notispool.app.ui.screens.ThreadScreen
import com.notispool.app.ui.theme.NotispoolTheme
import com.notispool.app.ui.theme.SpoolColors
import com.notispool.app.util.SpoolLogger
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var permEnabled by mutableStateOf(false)
    private var locked by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )

        if (intent?.getStringExtra(EXTRA_OPEN_TAB) == "digest") {
            viewModel.selectTab(VaultTab.DIGEST)
        }
        permEnabled = NotiListenerService.isEnabled(this)
        locked = viewModel.settings.value.biometricLockEnabled && BiometricGate.canAuthenticate(this)

        setContent {
            NotispoolTheme {
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val tab by viewModel.tab.collectAsStateWithLifecycle()
                val filter by viewModel.filter.collectAsStateWithLifecycle()
                val query by viewModel.query.collectAsStateWithLifecycle()
                val searchOpen by viewModel.searchOpen.collectAsStateWithLifecycle()
                val openThread by viewModel.openThread.collectAsStateWithLifecycle()
                val logsOpen by viewModel.logsOpen.collectAsStateWithLifecycle()
                val chats by viewModel.chats.collectAsStateWithLifecycle()
                val feed by viewModel.feed.collectAsStateWithLifecycle()
                val threadMessages by viewModel.threadMessages.collectAsStateWithLifecycle()
                val totalCount by viewModel.totalCount.collectAsStateWithLifecycle()
                val todayCount by viewModel.todayCount.collectAsStateWithLifecycle()
                val deletedCount by viewModel.deletedCount.collectAsStateWithLifecycle()
                val mutedTodayCount by viewModel.mutedTodayCount.collectAsStateWithLifecycle()
                val appRules by viewModel.appRules.collectAsStateWithLifecycle()
                val listenerConnected by NotiListenerService.isConnected.collectAsStateWithLifecycle()
                val logEntries by SpoolLogger.entries.collectAsStateWithLifecycle()

                var cachedThread by remember { mutableStateOf<OpenThread?>(null) }
                LaunchedEffect(openThread) {
                    if (openThread != null) cachedThread = openThread
                }

                val notifPermLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    SpoolLogger.i("Perm", "POST_NOTIFICATIONS granted=$granted")
                }

                // Single deterministic back-navigation hierarchy
                val shouldInterceptBack = settings.disclosureAccepted && (
                    locked ||
                        logsOpen ||
                        openThread != null ||
                        searchOpen ||
                        (tab != VaultTab.DIGEST && filter != VaultFilter.ALL) ||
                        tab != VaultTab.CHATS
                    )
                BackHandler(enabled = shouldInterceptBack) {
                    when {
                        locked -> moveTaskToBack(true)
                        logsOpen -> viewModel.closeLogs()
                        openThread != null -> viewModel.closeThread()
                        searchOpen -> viewModel.toggleSearch()
                        tab != VaultTab.DIGEST && filter != VaultFilter.ALL -> viewModel.selectFilter(VaultFilter.ALL)
                        tab != VaultTab.CHATS -> viewModel.selectTab(VaultTab.CHATS)
                    }
                }

                Box(modifier = Modifier.fillMaxSize().background(SpoolColors.Bg)) {
                    if (!settings.disclosureAccepted) {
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
                        // Main Workspace with Floating Dock
                        Box(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                            ) {
                                SpoolTopBar(
                                    permEnabled = permEnabled,
                                    listenerConnected = listenerConnected,
                                    onStatusClick = {
                                        if (permEnabled && listenerConnected) viewModel.openLogs()
                                        else if (permEnabled) NotiListenerService.forceRebind(this@MainActivity, ignoreCooldown = true).also {
                                            viewModel.openLogs()
                                        }
                                        else openListenerSettings()
                                    },
                                    onSearchClick = viewModel::toggleSearch,
                                    onLockClick = { triggerLock() }
                                )

                                AnimatedVisibility(
                                    visible = searchOpen,
                                    enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
                                ) {
                                    SpoolSearchBar(
                                        query = query,
                                        onQueryChange = viewModel::updateQuery,
                                        onClear = viewModel::clearQuery
                                    )
                                }

                                AnimatedVisibility(
                                    visible = tab != VaultTab.DIGEST,
                                    enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                                    exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
                                ) {
                                    FilterChipsRow(selected = filter, onSelect = viewModel::selectFilter)
                                }

                                AnimatedContent(
                                    targetState = tab,
                                    transitionSpec = {
                                        fadeIn(tween(200)) togetherWith fadeOut(tween(160))
                                    },
                                    label = "tabSwitch",
                                    modifier = Modifier.weight(1f)
                                ) { currentTab ->
                                    when (currentTab) {
                                        VaultTab.CHATS -> ChatsScreen(
                                            chats = chats,
                                            todayCount = todayCount,
                                            deletedCount = deletedCount,
                                            mutedCount = mutedTodayCount,
                                            permEnabled = permEnabled,
                                            listenerConnected = listenerConnected,
                                            onEnableClick = ::openListenerSettings,
                                            onOpenFeed = { viewModel.selectTab(VaultTab.FEED) },
                                            onOpenDeleted = viewModel::openDeletedChats,
                                            onOpenDigest = { viewModel.selectTab(VaultTab.DIGEST) },
                                            onOpenLogs = viewModel::openLogs,
                                            onOpenThread = viewModel::openThread
                                        )

                                        VaultTab.FEED -> FeedScreen(
                                            items = feed,
                                            onToggleStar = viewModel::toggleStar,
                                            onCopyText = { copyText("Notification", it, "Copied") },
                                            onDeleteItem = viewModel::deleteNotification
                                        )

                                        VaultTab.DIGEST -> DigestScreen(
                                            todayCount = todayCount,
                                            mutedTodayCount = mutedTodayCount,
                                            appRules = appRules,
                                            settings = settings,
                                            onToggleMute = { pkg, muted ->
                                                viewModel.toggleAppDigestMuted(pkg, muted)
                                                if (muted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    val granted = ContextCompat.checkSelfPermission(
                                                        this@MainActivity,
                                                        Manifest.permission.POST_NOTIFICATIONS
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (!granted) {
                                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                    }
                                                }
                                            },
                                            onToggleBiometric = { enabled ->
                                                if (!enabled || BiometricGate.canAuthenticate(this@MainActivity)) {
                                                    viewModel.setBiometricLock(enabled)
                                                }
                                            },
                                            onToggleKeepAlive = { enabled ->
                                                viewModel.setKeepAliveEnabled(enabled)
                                                if (enabled && permEnabled) KeepAliveService.start(this@MainActivity)
                                                else KeepAliveService.stop(this@MainActivity)
                                            },
                                            onCycleRetention = viewModel::cycleRetentionDays,
                                            onCycleDigestTime = viewModel::cycleDigestTime,
                                            onOpenLogs = viewModel::openLogs,
                                            onOpenAutostart = ::openAutostartSettings,
                                            onOpenBatterySettings = ::openBatterySettings
                                        )
                                    }
                                }
                            }

                            // Subtle bottom fade scrim so cards glide cleanly under the floating dock
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                androidx.compose.ui.graphics.Color.Transparent,
                                                SpoolColors.Bg.copy(alpha = 0.86f),
                                                SpoolColors.Bg
                                            )
                                        )
                                    )
                            )

                            FloatingSpoolDock(
                                selected = tab,
                                deletedBadgeCount = deletedCount,
                                mutedBadgeCount = mutedTodayCount,
                                onSelect = viewModel::selectTab,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }

                        // Slide-over Thread Overlay
                        AnimatedVisibility(
                            visible = openThread != null,
                            enter = slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(180)),
                            exit = slideOutHorizontally(tween(200)) { it / 3 } + fadeOut(tween(160))
                        ) {
                            cachedThread?.let { t ->
                                ThreadScreen(
                                    thread = t,
                                    messages = threadMessages,
                                    onBack = viewModel::closeThread,
                                    onCopyMessage = { copyText("Message", it, "Copied") },
                                    onDeleteThread = { viewModel.deleteThread(t.threadKey) }
                                )
                            }
                        }

                        // Slide-over Logs Overlay
                        AnimatedVisibility(
                            visible = logsOpen,
                            enter = slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(180)),
                            exit = slideOutHorizontally(tween(200)) { it / 3 } + fadeOut(tween(160))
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
                                    Toast.makeText(this@MainActivity, "Force rebind triggered", Toast.LENGTH_SHORT).show()
                                },
                                onOpenAutostart = ::openAutostartSettings,
                                onOpenSettings = ::openListenerSettings,
                                onOpenAppInfo = ::openAppInfo
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = locked,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(180))
                    ) {
                        LockOverlay(onUnlock = ::promptUnlock)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshListenerState()
    }

    private fun refreshListenerState() {
        val enabled = NotiListenerService.isEnabled(this)
        permEnabled = enabled
        val connected = NotiListenerService.isConnected.value
        SpoolLogger.i("State", "permEnabled=$enabled listenerConnected=$connected")

        if (enabled && viewModel.settings.value.keepAliveEnabled) {
            KeepAliveService.start(this)
        } else {
            KeepAliveService.stop(this)
        }

        if (enabled && !connected) {
            NotiListenerService.requestRebindSafe(this)
            lifecycleScope.launch {
                delay(1200L)
                if (!NotiListenerService.isConnected.value && NotiListenerService.isEnabled(this@MainActivity)) {
                    NotiListenerService.forceRebind(this@MainActivity)
                }
            }
        }
    }

    private fun copyText(label: String, text: String, toast: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(this, toast, Toast.LENGTH_SHORT).show()
    }

    private fun copyLogs(connected: Boolean, totalSaved: Int) {
        val text = SpoolLogger.exportText(permEnabled, connected, totalSaved)
        copyText("Notispool Logs", text, "Logs copied")
    }

    private fun shareLogs(connected: Boolean, totalSaved: Int) {
        val text = SpoolLogger.exportText(permEnabled, connected, totalSaved)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Notispool Diagnostic Logs")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "Share logs"))
    }

    private fun triggerLock() {
        if (BiometricGate.canAuthenticate(this)) {
            locked = true
            promptUnlock()
        } else {
            Toast.makeText(this, "Set device lock first", Toast.LENGTH_SHORT).show()
        }
    }

    private fun promptUnlock() {
        BiometricGate.authenticate(
            activity = this,
            onSuccess = { locked = false },
            onError = { /* Keep locked until verified */ }
        )
    }

    private fun openListenerSettings() {
        SpoolLogger.i("UI", "Opening Notification Listener settings")
        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    private fun openBatterySettings() {
        startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    private fun openAppInfo() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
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

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}

@Composable
private fun LockOverlay(onUnlock: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpoolColors.Bg.copy(alpha = 0.96f))
            .clickable(onClick = onUnlock),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(SpoolColors.Accent.copy(alpha = 0.1f))
                .border(1.5.dp, SpoolColors.Accent.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Fingerprint,
                contentDescription = "Unlock",
                tint = SpoolColors.Accent,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text("Vault Locked", color = SpoolColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("Tap to unlock", color = SpoolColors.Muted, fontSize = 12.5.sp)
    }
}
