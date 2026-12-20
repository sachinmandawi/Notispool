package com.notispool.app.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.BuildConfig
import com.notispool.app.data.db.IgnoredWordEntity
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.data.db.ThreadRuleEntity
import com.notispool.app.data.db.WatchKeywordEntity
import com.notispool.app.domain.TrashPolicy
import com.notispool.app.data.prefs.ThemeMode
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.ui.components.ChoicePickerDialog
import com.notispool.app.ui.components.CustomTimePickerDialog
import com.notispool.app.ui.components.SpoolConfirmDialog
import com.notispool.app.ui.components.SpoolDialog
import com.notispool.app.ui.components.SpoolEmblem
import com.notispool.app.ui.components.SpoolSwitch
import com.notispool.app.ui.components.SpoolToastTone
import com.notispool.app.ui.components.TermFilterEditor
import com.notispool.app.ui.components.consumeOverlayTouches
import com.notispool.app.ui.components.formatExactTime
import com.notispool.app.ui.theme.SpoolPaletteCurrent
import com.notispool.app.ui.theme.SpoolThemeCatalog
import com.notispool.app.ui.theme.SpoolThemeMetaCurrent
import com.notispool.app.ui.theme.SpoolThemeSpec
import com.notispool.app.ui.theme.spoolScreenWallpaper
import com.notispool.app.util.UpdateChecker
import com.notispool.app.util.UpdateOutcome
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SettingsPage(val title: String) {
    MAIN("Settings"),
    THEMES("Themes"),
    PERMISSIONS("Permissions"),
    BACKUP_DATA("Backup & Data"),
    TRASH_BIN("Trash Bin"),
    SYSTEM_LOGS("System & Logs"),
    DONATE("Donate")
}

@Composable
fun SettingsScreen(
    permEnabled: Boolean,
    listenerConnected: Boolean,
    notifPermGranted: Boolean,
    batteryExempt: Boolean,
    logsOpen: Boolean,
    totalSaved: Int,
    trashedItems: List<NotificationEntity>,
    trashedCount: Int,
    excludedContacts: List<ThreadRuleEntity>,
    watchKeywords: List<WatchKeywordEntity>,
    ignoredWords: List<IgnoredWordEntity>,
    settings: VaultSettings,
    onBack: () -> Unit,
    onShowToast: (String, SpoolToastTone) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSelectTheme: (SpoolThemeSpec) -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleKeepAlive: (Boolean) -> Unit,
    onToggleLauncherBadge: (Boolean) -> Unit,
    onToggleWatchAlerts: (Boolean) -> Unit,
    onSetRetentionDays: (Int) -> Unit,
    onSetDigestTime: (Int, Int) -> Unit,
    onExportTxt: () -> Unit,
    onExportJson: () -> Unit,
    onSaveJsonFile: () -> Unit,
    onImportFromFile: () -> Unit,
    onImportFromClipboard: () -> Unit,
    onUnexcludeContact: (ThreadRuleEntity) -> Unit,
    onAddWatchKeyword: (String) -> Unit,
    onRemoveWatchKeyword: (String) -> Unit,
    onAddIgnoredWords: (String) -> Unit,
    onRemoveIgnoredWord: (String) -> Unit,
    onClearHistory: () -> Unit,
    onRestoreFromTrash: (Long) -> Unit,
    onDeleteForever: (Long) -> Unit,
    onEmptyTrash: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onRebindListener: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onOpenAutostart: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onReportBug: () -> Unit,
    onShareApp: () -> Unit,
    onCopyDonation: (label: String, value: String) -> Unit
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var activePage by remember { mutableStateOf(SettingsPage.MAIN) }
    var showRetentionPicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showExcludedDialog by remember { mutableStateOf(false) }
    var showWatchKeywordsDialog by remember { mutableStateOf(false) }
    var showIgnoredWordsDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showEmptyTrashDialog by remember { mutableStateOf(false) }
    var deleteForeverTargetId by remember { mutableStateOf<Long?>(null) }

    var checkingUpdate by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<UpdateOutcome.Available?>(null) }
    var showReleasesFallback by remember { mutableStateOf(false) }

    BackHandler(enabled = !logsOpen && activePage != SettingsPage.MAIN) {
        activePage = if (activePage == SettingsPage.TRASH_BIN) SettingsPage.BACKUP_DATA else SettingsPage.MAIN
    }

    val (statusText, statusColor) = when {
        settings.capturePaused -> "Capture paused" to c.amber
        permEnabled && listenerConnected -> "Active • $totalSaved saved locally" to c.accent
        permEnabled -> "Enabled • Rebind needed" to c.amber
        else -> "Notification access off" to c.coral
    }

    val activeMeta = SpoolThemeMetaCurrent
    val settingsWallpaperMod = if (activeMeta.hasArt) {
        Modifier.spoolScreenWallpaper(themeId = activeMeta.themeId, baseColor = c.bg, alpha = 1f)
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .then(settingsWallpaperMod)
            .consumeOverlayTouches()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (activeMeta.hasArt) Color.Transparent else c.bar)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    activePage = when (activePage) {
                        SettingsPage.MAIN -> {
                            onBack()
                            return@IconButton
                        }
                        SettingsPage.TRASH_BIN -> SettingsPage.BACKUP_DATA
                        else -> SettingsPage.MAIN
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = c.text)
            }
            Spacer(Modifier.width(4.dp))
            Text(activePage.title, color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Medium)
        }
        HorizontalDivider(
            color = if (activeMeta.hasArt) c.lineSoft.copy(alpha = 0.4f) else c.lineSoft,
            thickness = 1.dp
        )

        AnimatedContent(
            targetState = activePage,
            transitionSpec = {
                val forward = targetState != SettingsPage.MAIN &&
                    !(initialState == SettingsPage.TRASH_BIN && targetState == SettingsPage.BACKUP_DATA)
                if (forward) {
                    (slideInHorizontally(tween(200)) { it / 4 } + fadeIn(tween(170))) togetherWith
                        (slideOutHorizontally(tween(170)) { -it / 6 } + fadeOut(tween(130)))
                } else {
                    (slideInHorizontally(tween(200)) { -it / 6 } + fadeIn(tween(170))) togetherWith
                        (slideOutHorizontally(tween(170)) { it / 4 } + fadeOut(tween(130)))
                }
            },
            label = "settingsPage",
            modifier = Modifier.weight(1f)
        ) { page ->
            when (page) {
                SettingsPage.MAIN -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SpoolEmblem(size = 52.dp)
                                Spacer(Modifier.width(15.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Notispool", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(3.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(statusColor))
                                        Spacer(Modifier.width(7.dp))
                                        Text(statusText, color = statusColor, fontSize = 13.sp)
                                    }
                                }
                            }
                        }

                        item {
                            val grantedCount = listOf(permEnabled, notifPermGranted, batteryExempt).count { it }
                            val allGranted = grantedCount == 3
                            CategoryLabel("PERMISSIONS")
                            CategoryGroupCard {
                                SettingActionRow(
                                    icon = Icons.Rounded.Security,
                                    iconTint = if (allGranted) c.accent else c.amber,
                                    title = "All Permissions",
                                    subtitle = "Listener access, notifications, battery & autostart",
                                    trailing = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            PermissionStatusBadge(
                                                granted = allGranted,
                                                activeLabel = "All set",
                                                missingLabel = "$grantedCount/3 active"
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            ChevronTrailing()
                                        }
                                    },
                                    onClick = { activePage = SettingsPage.PERMISSIONS }
                                )
                            }
                        }

                        item {
                            val activeMeta = SpoolThemeMetaCurrent
                            val themeSubtitle = when (settings.themeMode) {
                                ThemeMode.SYSTEM -> {
                                    val lName = SpoolThemeCatalog.find(settings.lightThemeId)?.name ?: "Light"
                                    val dName = SpoolThemeCatalog.find(settings.darkThemeId)?.name ?: "Dark"
                                    "Auto • $lName / $dName"
                                }
                                ThemeMode.MATERIAL -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    "Material You • Dynamic colors"
                                } else {
                                    "Auto (Android 12+ for dynamic)"
                                }
                                ThemeMode.LIGHT -> "Light • ${activeMeta.displayName}"
                                ThemeMode.DARK -> "Dark • ${activeMeta.displayName}"
                            }
                            CategoryLabel("APPEARANCE")
                            CategoryGroupCard {
                                SettingActionRow(
                                    icon = Icons.Rounded.Palette,
                                    iconTint = c.accent,
                                    title = "Themes",
                                    subtitle = themeSubtitle,
                                    trailing = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(c.bg)
                                                    .border(2.dp, c.accent, CircleShape)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            ChevronTrailing()
                                        }
                                    },
                                    onClick = { activePage = SettingsPage.THEMES }
                                )
                            }
                        }

                        item {
                            CategoryLabel("CAPTURE & PRIVACY")
                            CategoryGroupCard {
                                SettingSwitchRow(
                                    icon = Icons.Rounded.PauseCircleOutline,
                                    iconTint = c.amber,
                                    title = "Pause capture",
                                    subtitle = "Stop recording temporarily",
                                    checked = settings.capturePaused,
                                    onChange = onTogglePause
                                )
                                GroupDivider()
                                SettingSwitchRow(
                                    icon = Icons.Rounded.Lock,
                                    iconTint = c.cyan,
                                    title = "App lock",
                                    subtitle = "Unlock with fingerprint or PIN",
                                    checked = settings.biometricLockEnabled,
                                    onChange = onToggleBiometric
                                )
                                GroupDivider()
                                SettingSwitchRow(
                                    icon = Icons.Rounded.MarkChatUnread,
                                    iconTint = c.accent,
                                    title = "Icon badge count",
                                    subtitle = if (!notifPermGranted) {
                                        "Grant notification permission to show unread count"
                                    } else {
                                        "Show unread count on launcher"
                                    },
                                    checked = settings.launcherBadgeEnabled && notifPermGranted,
                                    onChange = onToggleLauncherBadge
                                )
                                GroupDivider()
                                SettingSwitchRow(
                                    icon = Icons.Rounded.Shield,
                                    iconTint = c.mint,
                                    title = "Keep-alive guard",
                                    subtitle = "Prevents HyperOS / OEM kills",
                                    checked = settings.keepAliveEnabled,
                                    onChange = onToggleKeepAlive
                                )
                            }
                        }

                        item {
                            CategoryLabel("KEYWORDS & SCHEDULE")
                            CategoryGroupCard {
                                SettingSwitchRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    iconTint = c.amber,
                                    title = "Keyword alerts",
                                    subtitle = "Ping instantly on matched keywords",
                                    checked = settings.watchAlertsEnabled,
                                    onChange = onToggleWatchAlerts
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.Radar,
                                    iconTint = c.accent,
                                    title = "Watch keywords",
                                    subtitle = formatTermsSummary(
                                        terms = watchKeywords.map { it.keyword },
                                        emptyLabel = "None added • Priority alert words"
                                    ),
                                    trailing = { ChevronTrailing() },
                                    onClick = { showWatchKeywordsDialog = true }
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.Block,
                                    iconTint = c.coral,
                                    title = "Ignored words",
                                    subtitle = formatTermsSummary(
                                        terms = ignoredWords.map { it.word },
                                        emptyLabel = "None skipped • Block spam words"
                                    ),
                                    trailing = { ChevronTrailing() },
                                    onClick = { showIgnoredWordsDialog = true }
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.PersonOff,
                                    iconTint = c.coral,
                                    title = "Excluded contacts",
                                    subtitle = if (excludedContacts.isEmpty()) "None excluded" else "${excludedContacts.size} blocked from saving",
                                    trailing = { ChevronTrailing() },
                                    onClick = { showExcludedDialog = true }
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.Schedule,
                                    iconTint = c.cyan,
                                    title = "Summary time",
                                    subtitle = "Daily digest schedule",
                                    trailing = {
                                        Text(
                                            text = formatExactTime(settings.digestHour, settings.digestMinute),
                                            color = c.accent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(c.pillActive)
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    },
                                    onClick = { showTimePicker = true }
                                )
                            }
                        }

                        item {
                            CategoryLabel("VAULT & SYSTEM")
                            CategoryGroupCard {
                                SettingActionRow(
                                    icon = Icons.Rounded.Storage,
                                    iconTint = c.cyan,
                                    title = "Backup & Data",
                                    subtitle = if (trashedCount > 0) {
                                        "Export, import, auto-clean & trash ($trashedCount)"
                                    } else {
                                        "Export, import, auto-clean & trash"
                                    },
                                    trailing = { ChevronTrailing() },
                                    onClick = { activePage = SettingsPage.BACKUP_DATA }
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.Tune,
                                    iconTint = c.mint,
                                    title = "System & Logs",
                                    subtitle = "Autostart, battery & diagnostic logs",
                                    trailing = { ChevronTrailing() },
                                    onClick = { activePage = SettingsPage.SYSTEM_LOGS }
                                )
                            }
                        }

                        item {
                            CategoryLabel("SUPPORT & LINKS")
                            CategoryGroupCard {
                                SettingActionRow(
                                    icon = Icons.Rounded.Favorite,
                                    iconTint = c.coral,
                                    title = "Donate",
                                    subtitle = "UPI & Binance Pay • Tap to copy",
                                    trailing = { ChevronTrailing() },
                                    onClick = { activePage = SettingsPage.DONATE }
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.SystemUpdate,
                                    iconTint = c.cyan,
                                    title = "Check for Updates",
                                    subtitle = "Check GitHub releases",
                                    trailing = {
                                        if (checkingUpdate) {
                                            CircularProgressIndicator(
                                                color = c.accent,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "v${BuildConfig.VERSION_NAME}",
                                                color = c.muted,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    },
                                    onClick = {
                                        if (checkingUpdate) return@SettingActionRow
                                        checkingUpdate = true
                                        scope.launch {
                                            val outcome = UpdateChecker.checkForUpdates(BuildConfig.VERSION_NAME)
                                            checkingUpdate = false
                                            when (outcome) {
                                                is UpdateOutcome.Available -> availableUpdate = outcome
                                                is UpdateOutcome.UpToDate -> {
                                                    onShowToast(
                                                        "Notispool v${outcome.version} is up to date",
                                                        SpoolToastTone.SUCCESS
                                                    )
                                                }
                                                UpdateOutcome.NoPublicRelease -> showReleasesFallback = true
                                                is UpdateOutcome.Error -> {
                                                    onShowToast(
                                                        "Update check failed: ${outcome.message}",
                                                        SpoolToastTone.ERROR
                                                    )
                                                }
                                            }
                                        }
                                    }
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.Code,
                                    iconTint = c.accent,
                                    title = "GitHub",
                                    subtitle = "sachinmandawi/Notispool",
                                    trailing = { ExternalTrailing() },
                                    onClick = { onOpenUrl(UpdateChecker.GITHUB_REPO_URL) }
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.BugReport,
                                    iconTint = c.amber,
                                    title = "Report Bug",
                                    subtitle = "Create a GitHub issue with device info",
                                    trailing = { ExternalTrailing() },
                                    onClick = onReportBug
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.Share,
                                    iconTint = c.violet,
                                    title = "Share App",
                                    subtitle = "Share Notispool with friends",
                                    trailing = {
                                        Icon(
                                            Icons.Rounded.Share,
                                            contentDescription = null,
                                            tint = c.muted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    onClick = onShareApp
                                )
                            }
                        }
                    }
                }

                SettingsPage.THEMES -> {
                    ThemesGalleryContent(
                        themeMode = settings.themeMode,
                        lightThemeId = settings.lightThemeId,
                        darkThemeId = settings.darkThemeId,
                        onSetThemeMode = onSetThemeMode,
                        onSelectTheme = onSelectTheme
                    )
                }

                SettingsPage.PERMISSIONS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp)
                    ) {
                        item {
                            CategoryLabel("APP PERMISSIONS")
                            CategoryGroupCard {
                                SettingActionRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    iconTint = if (permEnabled) c.accent else c.coral,
                                    title = "Notification Access",
                                    subtitle = "Core listener to save alerts locally",
                                    trailing = {
                                        PermissionStatusBadge(
                                            granted = permEnabled,
                                            activeLabel = "Allowed",
                                            missingLabel = "Enable"
                                        )
                                    },
                                    onClick = onOpenListenerSettings
                                )
                                if (permEnabled && !listenerConnected) {
                                    GroupDivider()
                                    SettingActionRow(
                                        icon = Icons.Rounded.Sync,
                                        iconTint = c.amber,
                                        title = "Reconnect listener",
                                        subtitle = "Force rebind notification service",
                                        trailing = { ChevronTrailing() },
                                        onClick = onRebindListener
                                    )
                                }
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.MarkChatUnread,
                                    iconTint = if (notifPermGranted) c.accent else c.amber,
                                    title = "Post Notifications",
                                    subtitle = "Launcher badge count & keyword alerts",
                                    trailing = {
                                        PermissionStatusBadge(
                                            granted = notifPermGranted,
                                            activeLabel = "Allowed",
                                            missingLabel = "Allow"
                                        )
                                    },
                                    onClick = onRequestNotificationPermission
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.BatteryChargingFull,
                                    iconTint = if (batteryExempt) c.accent else c.amber,
                                    title = "Battery Unrestricted",
                                    subtitle = "Allow background saving without OS kill",
                                    trailing = {
                                        PermissionStatusBadge(
                                            granted = batteryExempt,
                                            activeLabel = "Allowed",
                                            missingLabel = "Allow"
                                        )
                                    },
                                    onClick = onRequestBatteryExemption
                                )
                            }
                        }

                        item {
                            CategoryLabel("DEVICE & OEM ACCESS")
                            CategoryGroupCard {
                                SettingActionRow(
                                    icon = Icons.Rounded.PlayCircleOutline,
                                    iconTint = c.cyan,
                                    title = "Autostart Permission",
                                    subtitle = "Required on Xiaomi, Vivo, Oppo & Realme",
                                    trailing = { ExternalTrailing() },
                                    onClick = onOpenAutostart
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.Tune,
                                    iconTint = c.muted,
                                    title = "App Info & Restricted Settings",
                                    subtitle = "Allow restricted settings & special access",
                                    trailing = { ExternalTrailing() },
                                    onClick = onOpenAppInfo
                                )
                            }
                        }
                    }
                }

                SettingsPage.BACKUP_DATA -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp)
                    ) {
                        item {
                            CategoryLabel("RETENTION")
                            CategoryGroupCard {
                                SettingActionRow(
                                    icon = Icons.Rounded.DeleteSweep,
                                    iconTint = c.cyan,
                                    title = "Auto-clean",
                                    subtitle = if (settings.retentionDays <= 0) "Never delete old alerts" else "Keep ${settings.retentionDays} days",
                                    trailing = { ChevronTrailing() },
                                    onClick = { showRetentionPicker = true }
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.RestoreFromTrash,
                                    iconTint = if (trashedCount > 0) c.amber else c.muted,
                                    title = "Trash Bin",
                                    subtitle = if (trashedCount == 0) {
                                        "Empty • Deleted items kept for 7 days"
                                    } else {
                                        "$trashedCount items • Auto-deletes after 7 days"
                                    },
                                    trailing = { ChevronTrailing() },
                                    onClick = { activePage = SettingsPage.TRASH_BIN }
                                )
                            }
                        }

                        item {
                            CategoryLabel("EXPORT VAULT")
                            CategoryGroupCard {
                                SettingActionRow(
                                    icon = Icons.Rounded.FileUpload,
                                    iconTint = c.accent,
                                    title = "Save JSON backup (.json)",
                                    subtitle = "Latest 2,000 active alerts to storage",
                                    trailing = { ChevronTrailing() },
                                    onClick = onSaveJsonFile
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.FileUpload,
                                    iconTint = c.cyan,
                                    title = "Share as JSON text",
                                    subtitle = "Structured backup for re-import",
                                    trailing = { ChevronTrailing() },
                                    onClick = onExportJson
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.FileUpload,
                                    iconTint = c.muted,
                                    title = "Share as Readable TXT",
                                    subtitle = "Human-readable log summary",
                                    trailing = { ChevronTrailing() },
                                    onClick = onExportTxt
                                )
                            }
                        }

                        item {
                            CategoryLabel("IMPORT VAULT")
                            CategoryGroupCard {
                                SettingActionRow(
                                    icon = Icons.Rounded.FolderOpen,
                                    iconTint = c.accent,
                                    title = "Import from file (.json / .txt)",
                                    subtitle = "Duplicates are skipped automatically",
                                    trailing = { ChevronTrailing() },
                                    onClick = onImportFromFile
                                )
                                GroupDivider()
                                SettingActionRow(
                                    icon = Icons.Rounded.ContentPaste,
                                    iconTint = c.cyan,
                                    title = "Paste JSON from clipboard",
                                    subtitle = "Restore copied vault JSON",
                                    trailing = { ChevronTrailing() },
                                    onClick = onImportFromClipboard
                                )
                            }
                        }

                        item {
                            CategoryLabel("DANGER ZONE")
                            CategoryGroupCard {
                                SettingActionRow(
                                    icon = Icons.Rounded.DeleteOutline,
                                    iconTint = c.coral,
                                    titleColor = c.coral,
                                    title = "Clear history",
                                    subtitle = if (trashedCount > 0) {
                                        "Permanently delete $totalSaved saved + $trashedCount Trash"
                                    } else {
                                        "Delete all $totalSaved saved alerts from this device"
                                    },
                                    onClick = { showClearDialog = true }
                                )
                            }
                        }
                    }
                }

                SettingsPage.TRASH_BIN -> {
                    val nowMs = System.currentTimeMillis()
                    val dateFmt = remember { SimpleDateFormat("dd MMM, h:mm a", Locale.US) }
                    if (trashedItems.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(c.surface.copy(alpha = if (activeMeta.hasArt) 0.88f else 1f))
                                    .border(0.8.dp, c.lineSoft, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestoreFromTrash,
                                    contentDescription = null,
                                    tint = c.muted,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text("Trash is empty", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Deleted chats and alerts stay here for 7 days so you can restore them.",
                                color = c.muted,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "trash_header") {
                                CategoryGroupCard {
                                    SettingActionRow(
                                        icon = Icons.Rounded.DeleteSweep,
                                        iconTint = c.coral,
                                        titleColor = c.coral,
                                        title = "Empty Trash",
                                        subtitle = "Permanently remove all $trashedCount items",
                                        onClick = { showEmptyTrashDialog = true }
                                    )
                                }
                            }
                            items(trashedItems, key = { it.id }) { item ->
                                val trashedAt = item.trashedAt ?: nowMs
                                val expiryText = TrashPolicy.expiryLabel(trashedAt, nowMs)
                                val postedLabel = dateFmt.format(Date(item.postedAt))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (activeMeta.hasArt) c.surface.copy(alpha = 0.88f) else c.surface)
                                        .border(
                                            0.8.dp,
                                            if (activeMeta.hasArt) c.lineSoft.copy(alpha = 0.65f) else c.lineSoft,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .padding(horizontal = 14.dp, vertical = 11.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${item.appLabel} • ${item.title}",
                                            color = c.text,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = expiryText,
                                            color = c.amber,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(c.amber.copy(alpha = 0.14f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = item.text,
                                        color = c.muted,
                                        fontSize = 12.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = postedLabel,
                                            color = c.dim,
                                            fontSize = 11.sp
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Restore",
                                                color = c.accent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(c.pillActive)
                                                    .clickable { onRestoreFromTrash(item.id) }
                                                    .padding(horizontal = 11.dp, vertical = 5.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(c.coral.copy(alpha = 0.12f))
                                                    .clickable { deleteForeverTargetId = item.id },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteForever,
                                                    contentDescription = "Delete forever",
                                                    tint = c.coral,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsPage.SYSTEM_LOGS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp)
                    ) {
                        item {
                            CategoryLabel("SERVICE STATUS")
                            CategoryGroupCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatusChipCell(
                                        label = "Access",
                                        value = if (permEnabled) "ON" else "OFF",
                                        color = if (permEnabled) c.accent else c.coral,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusChipCell(
                                        label = "Listener",
                                        value = if (listenerConnected) "LIVE" else "WAIT",
                                        color = if (listenerConnected) c.accent else c.amber,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusChipCell(
                                        label = "Badges",
                                        value = if (notifPermGranted) "ON" else "OFF",
                                        color = if (notifPermGranted) c.cyan else c.amber,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusChipCell(
                                        label = "Battery",
                                        value = if (batteryExempt) "OK" else "OPT",
                                        color = if (batteryExempt) c.accent else c.amber,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        item {
                            CategoryLabel("TROUBLESHOOTING")
                            CategoryGroupCard {
                                SettingActionRow(
                                    icon = Icons.Rounded.BugReport,
                                    iconTint = c.cyan,
                                    title = "Diagnostic logs",
                                    subtitle = "View events, skips & force rebind",
                                    trailing = { ChevronTrailing() },
                                    onClick = onOpenLogs
                                )
                                if (permEnabled && !listenerConnected) {
                                    GroupDivider()
                                    SettingActionRow(
                                        icon = Icons.Rounded.Sync,
                                        iconTint = c.amber,
                                        title = "Reconnect listener",
                                        subtitle = "Force rebind notification service",
                                        trailing = { ChevronTrailing() },
                                        onClick = onRebindListener
                                    )
                                }
                            }
                        }
                    }
                }

                SettingsPage.DONATE -> {
                    var copiedKey by remember { mutableStateOf<String?>(null) }
                    LaunchedEffect(copiedKey) {
                        if (copiedKey != null) {
                            delay(1600L)
                            copiedKey = null
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
                    ) {
                        item {
                            CategoryGroupCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(c.coral.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Favorite,
                                            contentDescription = null,
                                            tint = c.coral,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            "Support Notispool",
                                            color = c.text,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            "Ad-free & local-first. Tap any ID below to copy.",
                                            color = c.muted,
                                            fontSize = 12.5.sp,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            CategoryLabel("SUPPORT CHANNELS")
                            CategoryGroupCard {
                                DonationCopyRow(
                                    icon = Icons.Rounded.Payments,
                                    iconTint = c.accent,
                                    title = "UPI • ${UpdateChecker.UPI_ID}",
                                    subtitle = "Tap to copy UPI ID",
                                    copied = copiedKey == "upi",
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        copiedKey = "upi"
                                        onCopyDonation("UPI ID", UpdateChecker.UPI_ID)
                                    }
                                )
                                GroupDivider()
                                DonationCopyRow(
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    iconTint = c.amber,
                                    title = "Binance • ${UpdateChecker.BINANCE_UID}",
                                    subtitle = "Tap to copy Binance UID",
                                    copied = copiedKey == "binance",
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        copiedKey = "binance"
                                        onCopyDonation("Binance UID", UpdateChecker.BINANCE_UID)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        CustomTimePickerDialog(
            initialHour24 = settings.digestHour,
            initialMinute = settings.digestMinute,
            onConfirm = onSetDigestTime,
            onDismiss = { showTimePicker = false }
        )
    }

    if (showRetentionPicker) {
        ChoicePickerDialog(
            title = "Auto-clean history",
            options = listOf(7 to "7 days", 14 to "14 days", 30 to "30 days", 90 to "90 days", 0 to "Never auto-clean"),
            selected = settings.retentionDays,
            onSelect = onSetRetentionDays,
            onDismiss = { showRetentionPicker = false }
        )
    }

    if (showExcludedDialog) {
        SpoolDialog(onDismissRequest = { showExcludedDialog = false }) {
            Text(
                text = "Excluded contacts",
                color = c.text,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
            )
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp)
            if (excludedContacts.isEmpty()) {
                Text(
                    text = "No excluded contacts. Long-press any chat to exclude it.",
                    color = c.muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(excludedContacts, key = { it.threadKey }) { rule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.title,
                                    color = c.text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(text = rule.appLabel, color = c.muted, fontSize = 11.5.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Restore",
                                color = c.accent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.pillActive)
                                    .clickable { onUnexcludeContact(rule) }
                                    .padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }
                        HorizontalDivider(color = c.lineSoft, thickness = 0.6.dp)
                    }
                }
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { showExcludedDialog = false }) {
                    Text("Done", color = c.accent, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showWatchKeywordsDialog) {
        TermFilterDialog(
            title = "Watch keywords",
            subtitle = "Get priority alerts even when an app is muted.",
            placeholder = "e.g. refund, parcel, interview",
            terms = watchKeywords.map { it.keyword },
            chipBgColor = c.pillActive,
            chipFgColor = c.accent,
            addButtonFgColor = c.onAccent,
            onAddTerms = onAddWatchKeyword,
            onRemoveTerm = onRemoveWatchKeyword,
            onDismiss = { showWatchKeywordsDialog = false }
        )
    }

    if (showIgnoredWordsDialog) {
        TermFilterDialog(
            title = "Ignored words",
            subtitle = "Notifications matching these words are skipped before saving.",
            placeholder = "e.g. good morning, sale, promo",
            terms = ignoredWords.map { it.word },
            chipBgColor = c.coral.copy(alpha = 0.14f),
            chipFgColor = c.coral,
            addButtonFgColor = SpoolThemeCatalog.pickOn(c.coral),
            suggestions = listOf("good morning", "sale", "promo"),
            onAddTerms = onAddIgnoredWords,
            onRemoveTerm = onRemoveIgnoredWord,
            onDismiss = { showIgnoredWordsDialog = false }
        )
    }

    if (showClearDialog) {
        SpoolConfirmDialog(
            title = "Clear history?",
            message = if (trashedCount > 0) {
                "Permanently delete all $totalSaved saved alerts and $trashedCount Trash Bin items from this device? Logs will also be cleared."
            } else {
                "Permanently delete all $totalSaved saved notifications and diagnostic logs from this device?"
            },
            confirmLabel = "Clear all",
            confirmColor = c.coral,
            onConfirm = onClearHistory,
            onDismiss = { showClearDialog = false }
        )
    }

    deleteForeverTargetId?.let { targetId ->
        SpoolConfirmDialog(
            title = "Delete permanently?",
            message = "Remove this item from Trash forever? This cannot be undone.",
            confirmLabel = "Delete",
            confirmColor = c.coral,
            onConfirm = { onDeleteForever(targetId) },
            onDismiss = { deleteForeverTargetId = null }
        )
    }

    if (showEmptyTrashDialog) {
        SpoolConfirmDialog(
            title = "Empty Trash?",
            message = "Permanently delete all $trashedCount items in Trash? This cannot be undone.",
            confirmLabel = "Empty Trash",
            confirmColor = c.coral,
            onConfirm = onEmptyTrash,
            onDismiss = { showEmptyTrashDialog = false }
        )
    }

    availableUpdate?.let { update ->
        SpoolConfirmDialog(
            title = "Update available • ${update.latestVersion}",
            message = update.releaseNotes.ifBlank {
                "A newer version of Notispool is available on GitHub Releases."
            },
            confirmLabel = "Download",
            confirmColor = c.accent,
            onConfirm = { onOpenUrl(update.downloadUrl) },
            onDismiss = { availableUpdate = null }
        )
    }

    if (showReleasesFallback) {
        SpoolConfirmDialog(
            title = "No public release found",
            message = "The repository may be private or no GitHub Release is published yet. Open GitHub Releases in your browser?",
            confirmLabel = "Open Releases",
            confirmColor = c.accent,
            onConfirm = { onOpenUrl(UpdateChecker.GITHUB_RELEASES_URL) },
            onDismiss = { showReleasesFallback = false }
        )
    }
}

@Composable
private fun CategoryLabel(text: String) {
    val c = SpoolPaletteCurrent
    Text(
        text = text,
        color = c.muted,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 7.dp)
    )
}

@Composable
private fun CategoryGroupCard(content: @Composable ColumnScope.() -> Unit) {
    val c = SpoolPaletteCurrent
    val hasArt = SpoolThemeMetaCurrent.hasArt
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (hasArt) c.surface.copy(alpha = 0.88f) else c.surface)
            .border(0.8.dp, if (hasArt) c.lineSoft.copy(alpha = 0.65f) else c.lineSoft, RoundedCornerShape(16.dp)),
        content = content
    )
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(color = SpoolPaletteCurrent.lineSoft, thickness = 0.6.dp, modifier = Modifier.padding(start = 62.dp))
}

@Composable
private fun ChevronTrailing() {
    Icon(
        Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = SpoolPaletteCurrent.dim,
        modifier = Modifier.size(19.dp)
    )
}

@Composable
private fun ExternalTrailing() {
    Icon(
        Icons.AutoMirrored.Rounded.OpenInNew,
        contentDescription = null,
        tint = SpoolPaletteCurrent.muted,
        modifier = Modifier.size(16.dp)
    )
}

@Composable
private fun PermissionStatusBadge(granted: Boolean, activeLabel: String, missingLabel: String) {
    val c = SpoolPaletteCurrent
    val bg = if (granted) c.pillActive else c.amber.copy(alpha = 0.16f)
    val fg = if (granted) c.accent else c.amber
    Text(
        text = if (granted) activeLabel else missingLabel,
        color = fg,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    )
}

@Composable
private fun StatusChipCell(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val c = SpoolPaletteCurrent
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface2)
            .padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = color, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        Text(label, color = c.muted, fontSize = 11.sp)
    }
}

@Composable
private fun DonationCopyRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    copied: Boolean,
    onClick: () -> Unit
) {
    val c = SpoolPaletteCurrent
    SettingActionRow(
        icon = icon,
        iconTint = iconTint,
        title = title,
        subtitle = if (copied) "Copied to clipboard" else subtitle,
        trailing = {
            Icon(
                imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                contentDescription = "Copy",
                tint = if (copied) c.accent else c.muted,
                modifier = Modifier.size(17.dp)
            )
        },
        onClick = onClick
    )
}

@Composable
private fun TermFilterDialog(
    title: String,
    subtitle: String,
    placeholder: String,
    terms: List<String>,
    chipBgColor: Color,
    chipFgColor: Color,
    addButtonFgColor: Color,
    onAddTerms: (String) -> Unit,
    onRemoveTerm: (String) -> Unit,
    onDismiss: () -> Unit,
    suggestions: List<String> = emptyList()
) {
    val c = SpoolPaletteCurrent
    SpoolDialog(onDismissRequest = onDismiss) {
        Text(
            text = title,
            color = c.text,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            color = c.muted,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 280.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 2.dp)
        ) {
            TermFilterEditor(
                placeholder = placeholder,
                terms = terms,
                chipBgColor = chipBgColor,
                chipFgColor = chipFgColor,
                addButtonFgColor = addButtonFgColor,
                suggestions = suggestions,
                onAddTerms = onAddTerms,
                onRemoveTerm = onRemoveTerm
            )
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onDismiss) {
                Text("Done", color = c.accent, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun formatTermsSummary(terms: List<String>, emptyLabel: String): String {
    if (terms.isEmpty()) return emptyLabel
    return "${terms.size} • ${terms.joinToString(", ")}"
}

@Composable
private fun RowIconBadge(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SettingActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    titleColor: Color = SpoolPaletteCurrent.text,
    trailing: (@Composable () -> Unit)? = null
) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RowIconBadge(icon = icon, tint = iconTint)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = titleColor, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = c.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            RowIconBadge(icon = icon, tint = iconTint)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, color = c.text, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, color = c.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(10.dp))
        SpoolSwitch(checked = checked, onCheckedChange = onChange)
    }
}
