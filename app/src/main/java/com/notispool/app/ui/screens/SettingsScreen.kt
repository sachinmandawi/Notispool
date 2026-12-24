package com.notispool.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.BuildConfig
import com.notispool.app.R
import com.notispool.app.data.db.IgnoredWordEntity
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.data.db.ThreadRuleEntity
import com.notispool.app.data.db.WatchKeywordEntity
import com.notispool.app.data.prefs.ThemeMode
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.domain.TrashPolicy
import com.notispool.app.ui.components.ChoicePickerDialog
import com.notispool.app.ui.components.CustomTimePickerDialog
import com.notispool.app.ui.components.SpoolConfirmDialog
import com.notispool.app.ui.components.SpoolDialog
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
import com.sachinmandawi.donate.DonateConfig
import com.sachinmandawi.donate.DonateMethodPresets
import com.sachinmandawi.donate.DonatePalette
import com.sachinmandawi.donate.DonateScreen
import com.sachinmandawi.updater.UpdateAvailableDialog
import com.sachinmandawi.updater.UpdateCardInfo
import com.sachinmandawi.updater.UpdateDialogColors
import com.sachinmandawi.updater.UpdateDialogState
import com.sachinmandawi.updater.UpdateDownloadDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val CLEANBAR_REPO_URL = "https://github.com/sachinmandawi/CleanBar"
private const val NETCORDON_REPO_URL = "https://github.com/sachinmandawi/NetCordon"
private val BmcAccentYellow = Color(0xFFFFDD00)

private enum class SettingsPage(val title: String) {
    MAIN("Settings"),
    PERMISSIONS("Permissions"),
    CAPTURE_PRIVACY("Capture & Privacy"),
    KEYWORDS_SCHEDULE("Keywords & Schedule"),
    THEMES("Themes"),
    BACKUP_DATA("Backup"),
    TRASH_BIN("Trash Bin"),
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
    onToggleUpdateNotifications: (Boolean) -> Unit,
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
    val activeMeta = SpoolThemeMetaCurrent
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current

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
    var updateDialogState by remember { mutableStateOf<UpdateDialogState>(UpdateDialogState.Hidden) }
    var updateDownloadJob by remember { mutableStateOf<Job?>(null) }
    var updateDownloadGen by remember { mutableStateOf(0L) }
    var showReleasesFallback by remember { mutableStateOf(false) }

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
    val mainListState = rememberLazyListState()

    BackHandler(enabled = !logsOpen && activePage != SettingsPage.MAIN) {
        activePage = if (activePage == SettingsPage.TRASH_BIN) {
            SettingsPage.CAPTURE_PRIVACY
        } else {
            SettingsPage.MAIN
        }
    }

    val backdrop = spoolTintedInsetBg()
    val settingsWallpaperMod = if (activeMeta.hasArt) {
        Modifier.spoolScreenWallpaper(themeId = activeMeta.themeId, baseColor = backdrop, alpha = 1f)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdrop)
            .then(settingsWallpaperMod)
            .consumeOverlayTouches()
    ) {
        AnimatedContent(
            targetState = activePage,
            transitionSpec = {
                val forward = targetState != SettingsPage.MAIN &&
                    !(initialState == SettingsPage.TRASH_BIN && targetState == SettingsPage.CAPTURE_PRIVACY)
                if (forward) {
                    (slideInHorizontally(tween(200)) { it / 4 } + fadeIn(tween(170))) togetherWith
                        (slideOutHorizontally(tween(170)) { -it / 6 } + fadeOut(tween(130)))
                } else {
                    (slideInHorizontally(tween(200)) { -it / 6 } + fadeIn(tween(170))) togetherWith
                        (slideOutHorizontally(tween(170)) { it / 4 } + fadeOut(tween(130)))
                }
            },
            label = "settingsPage",
            modifier = Modifier.fillMaxSize()
        ) { page ->
            if (page == SettingsPage.DONATE) {
                val donatePalette = remember(c, activeMeta.hasArt, backdrop) {
                    DonatePalette(
                        isDark = c.isDark,
                        background = if (activeMeta.hasArt) Color.Transparent else backdrop,
                        surface = c.surface,
                        border = c.lineSoft,
                        text = c.text,
                        muted = c.muted,
                        chevron = c.dim,
                        accent = c.accent,
                        violet = c.violet,
                        amber = c.amber,
                        cyan = c.cyan,
                        mint = c.mint,
                        cardAlpha = if (activeMeta.hasArt) 0.90f else 1f
                    )
                }
                val donateConfig = remember {
                    DonateConfig(
                        appName = "Notispool",
                        buyMeACoffeeUrl = UpdateChecker.BUY_ME_A_COFFEE_URL,
                        displayUrl = UpdateChecker.BUY_ME_A_COFFEE_DISPLAY,
                        title = "Support Notispool",
                        description = "100% local, open-source & ad-free. If the app helps you recover messages, a coffee keeps updates coming.",
                        ctaLabel = "Buy me a coffee",
                        paymentMethodsLine = "Cards · Apple Pay · Google Pay  •  Always optional",
                        githubRepoUrl = UpdateChecker.GITHUB_REPO_URL,
                        starSubtitle = "Helps others discover Notispool",
                        shareSubtitle = "Tell a friend who misses deleted chats",
                        bugReportSubtitle = "Send feedback & device info",
                        showSupportLinkCard = true,
                        otherMethods = listOf(
                            DonateMethodPresets.upi(UpdateChecker.UPI_ID, R.drawable.ic_upi),
                            DonateMethodPresets.binancePay(UpdateChecker.BINANCE_UID, R.drawable.ic_binance)
                        )
                    )
                }
                DonateScreen(
                    config = donateConfig,
                    coffeeIconRes = R.drawable.ic_buymeacoffee,
                    onBack = { activePage = SettingsPage.MAIN },
                    onOpenUrl = onOpenUrl,
                    onCopyLink = { url -> onCopyDonation("Support link", url) },
                    onCopyMethod = onCopyDonation,
                    onShareApp = onShareApp,
                    onReportBug = onReportBug,
                    palette = donatePalette,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    // CleanBar-style floating circle back button + bold page title
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpoolCircleBackButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                activePage = when (page) {
                                    SettingsPage.MAIN -> {
                                        onBack()
                                        return@SpoolCircleBackButton
                                    }
                                    SettingsPage.TRASH_BIN -> SettingsPage.CAPTURE_PRIVACY
                                    else -> SettingsPage.MAIN
                                }
                            }
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = page.title,
                            color = c.text,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (page) {
                            SettingsPage.MAIN -> {
                                val grantedCount = listOf(permEnabled, notifPermGranted, batteryExempt).count { it }
                                val allGranted = grantedCount == 3
                                val permColor = if (allGranted) c.mint else c.amber
                                val permBg = spoolIconTintBg(permColor, c.isDark)

                                LazyColumn(
                                    state = mainListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Permissions summary entry (opens clean toggle subpage)
                                    item(key = "permissions") {
                                        SpoolGroupCard {
                                            SpoolSettingsActionRow(
                                                icon = Icons.Rounded.Shield,
                                                iconBg = permBg,
                                                iconTint = permColor,
                                                title = "Permissions",
                                                trailingContent = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(999.dp))
                                                                .background(permBg)
                                                                .padding(horizontal = 8.5.dp, vertical = 3.5.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(6.dp)
                                                                    .clip(CircleShape)
                                                                    .background(permColor)
                                                            )
                                                            Text(
                                                                text = "$grantedCount/3",
                                                                color = permColor,
                                                                fontSize = 10.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1
                                                            )
                                                        }
                                                        SettingsChevronTrailing()
                                                    }
                                                },
                                                onClick = { activePage = SettingsPage.PERMISSIONS }
                                            )
                                        }
                                    }

                                    // Core preference subpages
                                    item(key = "preferences") {
                                        SpoolGroupCard {
                                            SpoolSettingsActionRow(
                                                icon = Icons.Rounded.Lock,
                                                iconBg = spoolIconTintBg(c.cyan, c.isDark),
                                                iconTint = c.cyan,
                                                title = "Capture & Privacy",
                                                badgeText = when {
                                                    settings.capturePaused -> "Paused"
                                                    trashedCount > 0 -> "$trashedCount in trash"
                                                    else -> null
                                                },
                                                badgeTint = c.amber,
                                                showChevron = true,
                                                onClick = { activePage = SettingsPage.CAPTURE_PRIVACY }
                                            )
                                            SpoolGroupDivider()
                                            SpoolSettingsActionRow(
                                                icon = Icons.Rounded.Schedule,
                                                iconBg = spoolIconTintBg(c.amber, c.isDark),
                                                iconTint = c.amber,
                                                title = "Keywords & Schedule",
                                                showChevron = true,
                                                onClick = { activePage = SettingsPage.KEYWORDS_SCHEDULE }
                                            )
                                            SpoolGroupDivider()
                                            SpoolSettingsActionRow(
                                                icon = Icons.Rounded.Palette,
                                                iconBg = spoolIconTintBg(c.accent, c.isDark),
                                                iconTint = c.accent,
                                                title = "Themes",
                                                showChevron = true,
                                                onClick = { activePage = SettingsPage.THEMES }
                                            )
                                            SpoolGroupDivider()
                                            SpoolSettingsActionRow(
                                                icon = Icons.Rounded.Backup,
                                                iconBg = spoolIconTintBg(c.mint, c.isDark),
                                                iconTint = c.mint,
                                                title = "Backup",
                                                showChevron = true,
                                                onClick = { activePage = SettingsPage.BACKUP_DATA }
                                            )
                                        }
                                    }

                                    // Diagnostic Logs & Clear History
                                    item(key = "logs_clear") {
                                        SpoolGroupCard {
                                            SpoolSettingsActionRow(
                                                icon = Icons.Rounded.BugReport,
                                                iconBg = spoolIconTintBg(c.accent, c.isDark),
                                                iconTint = c.accent,
                                                title = "Diagnostic Logs",
                                                showChevron = true,
                                                onClick = onOpenLogs
                                            )
                                            SpoolGroupDivider()
                                            SpoolSettingsActionRow(
                                                icon = Icons.Rounded.DeleteOutline,
                                                iconBg = spoolIconTintBg(c.coral, c.isDark),
                                                iconTint = c.coral,
                                                title = "Clear History",
                                                showChevron = true,
                                                onClick = { showClearDialog = true }
                                            )
                                        }
                                    }

                                    // Donate card (CleanBar warm gradient card)
                                    item(key = "donate") {
                                        val donateCardBg = spoolCardBg()
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        colors = listOf(
                                                            BmcAccentYellow.copy(alpha = if (c.isDark) 0.11f else 0.16f),
                                                            donateCardBg
                                                        )
                                                    )
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = BmcAccentYellow.copy(alpha = if (c.isDark) 0.24f else 0.38f),
                                                    shape = RoundedCornerShape(20.dp)
                                                )
                                        ) {
                                            SpoolSettingsActionRow(
                                                drawableId = R.drawable.ic_buymeacoffee,
                                                useRawDrawable = true,
                                                iconBg = BmcAccentYellow,
                                                title = "Donate",
                                                showChevron = true,
                                                onClick = { activePage = SettingsPage.DONATE }
                                            )
                                        }
                                    }

                                    // More apps (CleanBar & NetCordon)
                                    item(key = "more_apps") {
                                        Column {
                                            SpoolSectionTitle("More apps")
                                            SpoolGroupCard {
                                                SpoolSettingsActionRow(
                                                    drawableId = R.drawable.ic_cleanbar_promo,
                                                    useRawDrawable = true,
                                                    rawDrawableSize = 36.dp,
                                                    iconBg = Color.Transparent,
                                                    title = "CleanBar",
                                                    subtitle = "1-tap status bar hider via Shizuku",
                                                    trailingContent = { SettingsExternalTrailing() },
                                                    onClick = { onOpenUrl(CLEANBAR_REPO_URL) }
                                                )
                                                SpoolGroupDivider()
                                                SpoolSettingsActionRow(
                                                    drawableId = R.drawable.ic_netcordon_promo,
                                                    useRawDrawable = true,
                                                    rawDrawableSize = 36.dp,
                                                    iconBg = Color.Transparent,
                                                    title = "NetCordon",
                                                    subtitle = "Rootless firewall via Shizuku",
                                                    trailingContent = { SettingsExternalTrailing() },
                                                    onClick = { onOpenUrl(NETCORDON_REPO_URL) }
                                                )
                                            }
                                        }
                                    }

                                    // About (Check for Updates + Update Notifications + Share + GitHub + Report Bug)
                                    item(key = "about") {
                                        SpoolGroupCard {
                                                SpoolSettingsActionRow(
                                                    icon = Icons.Rounded.SystemUpdate,
                                                    iconBg = spoolIconTintBg(c.accent, c.isDark),
                                                    iconTint = c.accent,
                                                    title = "Check for Updates",
                                                    trailingContent = {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(8.dp))
                                                                    .background(c.surface2)
                                                                    .border(1.dp, c.line, RoundedCornerShape(8.dp))
                                                                    .padding(horizontal = 7.5.dp, vertical = 2.5.dp)
                                                            ) {
                                                                Text(
                                                                    text = "v${BuildConfig.VERSION_NAME.removePrefix("v").removePrefix("V")}",
                                                                    color = c.muted,
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    maxLines = 1
                                                                )
                                                            }
                                                            if (checkingUpdate) {
                                                                CircularProgressIndicator(
                                                                    color = c.accent,
                                                                    strokeWidth = 2.dp,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            } else {
                                                                SettingsChevronTrailing()
                                                            }
                                                        }
                                                    },
                                                    onClick = {
                                                        if (checkingUpdate) return@SpoolSettingsActionRow
                                                        checkingUpdate = true
                                                        scope.launch {
                                                            val outcome = UpdateChecker.checkForUpdates(BuildConfig.VERSION_NAME)
                                                            checkingUpdate = false
                                                            when (outcome) {
                                                                is UpdateOutcome.Available -> updateDialogState = UpdateDialogState.Available(
                                                                    UpdateCardInfo(
                                                                        latestVersion = outcome.latestVersion,
                                                                        downloadUrl = outcome.downloadUrl,
                                                                        releaseNotes = outcome.releaseNotes,
                                                                        htmlUrl = outcome.releaseUrl
                                                                    )
                                                                )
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
                                                SpoolGroupDivider()
                                                SpoolSettingsSwitchRow(
                                                    icon = Icons.Rounded.Notifications,
                                                    iconBg = spoolIconTintBg(c.mint, c.isDark),
                                                    iconTint = c.mint,
                                                    title = "Update Notifications",
                                                    subtitle = "Auto-check every 12h",
                                                    checked = settings.updateNotificationsEnabled,
                                                    activeTrackColor = c.mint,
                                                    onCheckedChange = onToggleUpdateNotifications
                                                )
                                                SpoolGroupDivider()
                                                SpoolSettingsActionRow(
                                                    icon = Icons.Rounded.Share,
                                                    iconBg = spoolIconTintBg(c.violet, c.isDark),
                                                    iconTint = c.violet,
                                                    title = "Share App",
                                                    showChevron = true,
                                                    onClick = onShareApp
                                                )
                                                SpoolGroupDivider()
                                                SpoolSettingsActionRow(
                                                    icon = Icons.Rounded.Code,
                                                    iconBg = spoolIconTintBg(c.mint, c.isDark),
                                                    iconTint = c.mint,
                                                    title = "GitHub",
                                                    trailingContent = { SettingsExternalTrailing() },
                                                    onClick = { onOpenUrl(UpdateChecker.GITHUB_REPO_URL) }
                                                )
                                                SpoolGroupDivider()
                                                SpoolSettingsActionRow(
                                                    icon = Icons.Rounded.BugReport,
                                                    iconBg = spoolIconTintBg(c.amber, c.isDark),
                                                    iconTint = c.amber,
                                                    title = "Report Bug",
                                                    trailingContent = { SettingsExternalTrailing() },
                                                    onClick = onReportBug
                                                )
                                            }
                                    }
                                }
                            }

                            SettingsPage.CAPTURE_PRIVACY -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    item(key = "sub_capture") {
                                        Column {
                                            SpoolSectionTitle("Capture")
                                            SpoolGroupCard {
                                                SpoolSettingsSwitchRow(
                                                    icon = Icons.Rounded.PauseCircleOutline,
                                                    iconBg = spoolIconTintBg(c.amber, c.isDark),
                                                    iconTint = c.amber,
                                                    title = "Pause capture",
                                                    checked = settings.capturePaused,
                                                    activeTrackColor = c.amber,
                                                    onCheckedChange = onTogglePause
                                                )
                                                SpoolGroupDivider()
                                                SpoolSettingsSwitchRow(
                                                    icon = Icons.Rounded.MarkChatUnread,
                                                    iconBg = spoolIconTintBg(c.accent, c.isDark),
                                                    iconTint = c.accent,
                                                    title = "Icon badge count",
                                                    checked = settings.launcherBadgeEnabled && notifPermGranted,
                                                    onCheckedChange = onToggleLauncherBadge
                                                )
                                                SpoolGroupDivider()
                                                SpoolSettingsSwitchRow(
                                                    icon = Icons.Rounded.Shield,
                                                    iconBg = spoolIconTintBg(c.mint, c.isDark),
                                                    iconTint = c.mint,
                                                    title = "Keep-alive guard",
                                                    checked = settings.keepAliveEnabled,
                                                    activeTrackColor = c.mint,
                                                    onCheckedChange = onToggleKeepAlive
                                                )
                                                SpoolGroupDivider()
                                                SpoolSettingsActionRow(
                                                    icon = Icons.Rounded.DeleteSweep,
                                                    iconBg = spoolIconTintBg(c.cyan, c.isDark),
                                                    iconTint = c.cyan,
                                                    title = "Auto-clean",
                                                    subtitle = if (settings.retentionDays <= 0) "Never delete old alerts" else "Keep ${settings.retentionDays} days",
                                                    showChevron = true,
                                                    onClick = { showRetentionPicker = true }
                                                )
                                                SpoolGroupDivider()
                                                SpoolSettingsActionRow(
                                                    icon = Icons.Rounded.RestoreFromTrash,
                                                    iconBg = spoolIconTintBg(if (trashedCount > 0) c.amber else c.muted, c.isDark),
                                                    iconTint = if (trashedCount > 0) c.amber else c.muted,
                                                    title = "Trash Bin",
                                                    subtitle = if (trashedCount == 0) {
                                                        "Empty • Kept for 7 days"
                                                    } else {
                                                        "$trashedCount items • Auto-deletes after 7 days"
                                                    },
                                                    badgeText = if (trashedCount > 0) "$trashedCount" else null,
                                                    badgeTint = c.amber,
                                                    showChevron = true,
                                                    onClick = { activePage = SettingsPage.TRASH_BIN }
                                                )
                                            }
                                        }
                                    }

                                    item(key = "sub_privacy") {
                                        Column {
                                            SpoolSectionTitle("Privacy")
                                            SpoolGroupCard {
                                                SpoolSettingsSwitchRow(
                                                    icon = Icons.Rounded.Lock,
                                                    iconBg = spoolIconTintBg(c.cyan, c.isDark),
                                                    iconTint = c.cyan,
                                                    title = "App Lock",
                                                    checked = settings.biometricLockEnabled,
                                                    onCheckedChange = onToggleBiometric
                                                )
                                                SpoolGroupDivider()
                                                SpoolSettingsActionRow(
                                                    icon = Icons.Rounded.PersonOff,
                                                    iconBg = spoolIconTintBg(c.coral, c.isDark),
                                                    iconTint = c.coral,
                                                    title = "Excluded contacts",
                                                    badgeText = if (excludedContacts.isNotEmpty()) "${excludedContacts.size}" else null,
                                                    badgeTint = c.coral,
                                                    showChevron = true,
                                                    onClick = { showExcludedDialog = true }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            SettingsPage.KEYWORDS_SCHEDULE -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    item(key = "sub_keywords") {
                                        Column {
                                            SpoolSectionTitle("Keywords")
                                            SpoolGroupCard {
                                                SpoolSettingsSwitchRow(
                                                    icon = Icons.Rounded.NotificationsActive,
                                                    iconBg = spoolIconTintBg(c.amber, c.isDark),
                                                    iconTint = c.amber,
                                                    title = "Keyword alerts",
                                                    checked = settings.watchAlertsEnabled,
                                                    onCheckedChange = onToggleWatchAlerts
                                                )
                                                SpoolGroupDivider()
                                                SpoolSettingsActionRow(
                                                    icon = Icons.Rounded.Radar,
                                                    iconBg = spoolIconTintBg(c.accent, c.isDark),
                                                    iconTint = c.accent,
                                                    title = "Watch keywords",
                                                    badgeText = if (watchKeywords.isNotEmpty()) "${watchKeywords.size}" else null,
                                                    badgeTint = c.accent,
                                                    showChevron = true,
                                                    onClick = { showWatchKeywordsDialog = true }
                                                )
                                                SpoolGroupDivider()
                                                SpoolSettingsActionRow(
                                                    icon = Icons.Rounded.Block,
                                                    iconBg = spoolIconTintBg(c.coral, c.isDark),
                                                    iconTint = c.coral,
                                                    title = "Ignored words",
                                                    badgeText = if (ignoredWords.isNotEmpty()) "${ignoredWords.size}" else null,
                                                    badgeTint = c.coral,
                                                    showChevron = true,
                                                    onClick = { showIgnoredWordsDialog = true }
                                                )
                                            }
                                        }
                                    }

                                    item(key = "sub_schedule") {
                                        Column {
                                            SpoolSectionTitle("Schedule")
                                            SpoolGroupCard {
                                                SpoolSettingsActionRow(
                                                    icon = Icons.Rounded.Schedule,
                                                    iconBg = spoolIconTintBg(c.cyan, c.isDark),
                                                    iconTint = c.cyan,
                                                    title = "Daily Summary time",
                                                    badgeText = formatExactTime(settings.digestHour, settings.digestMinute),
                                                    badgeTint = c.accent,
                                                    showChevron = true,
                                                    onClick = { showTimePicker = true }
                                                )
                                            }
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
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "perm_toggles") {
                            SpoolGroupCard {
                                val listenerColor = if (permEnabled) c.mint else c.amber
                                SpoolSettingsSwitchRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    iconBg = spoolIconTintBg(listenerColor, c.isDark),
                                    iconTint = listenerColor,
                                    title = "Notification Access",
                                    subtitle = "Required to save alerts locally",
                                    checked = permEnabled,
                                    activeTrackColor = c.mint,
                                    onCheckedChange = { onOpenListenerSettings() }
                                )
                                if (permEnabled && !listenerConnected) {
                                    SpoolGroupDivider()
                                    SpoolSettingsActionRow(
                                        icon = Icons.Rounded.Sync,
                                        iconBg = spoolIconTintBg(c.amber, c.isDark),
                                        iconTint = c.amber,
                                        title = "Reconnect listener",
                                        subtitle = "Force rebind notification service",
                                        showChevron = true,
                                        onClick = onRebindListener
                                    )
                                }
                                SpoolGroupDivider()
                                val notifColor = if (notifPermGranted) c.mint else c.amber
                                SpoolSettingsSwitchRow(
                                    icon = Icons.Rounded.MarkChatUnread,
                                    iconBg = spoolIconTintBg(notifColor, c.isDark),
                                    iconTint = notifColor,
                                    title = "Post Notifications",
                                    subtitle = "Badge count & keyword alerts",
                                    checked = notifPermGranted,
                                    activeTrackColor = c.mint,
                                    onCheckedChange = { onRequestNotificationPermission() }
                                )
                                SpoolGroupDivider()
                                val batteryColor = if (batteryExempt) c.mint else c.amber
                                SpoolSettingsSwitchRow(
                                    icon = Icons.Rounded.BatteryChargingFull,
                                    iconBg = spoolIconTintBg(batteryColor, c.isDark),
                                    iconTint = batteryColor,
                                    title = "Battery Optimization",
                                    subtitle = "Keep listener alive in background",
                                    checked = batteryExempt,
                                    activeTrackColor = c.mint,
                                    onCheckedChange = { onRequestBatteryExemption() }
                                )
                            }
                        }

                        item(key = "perm_oem") {
                            Column {
                                SpoolSectionTitle("Device & OEM")
                                SpoolGroupCard {
                                    SpoolSettingsActionRow(
                                        icon = Icons.Rounded.PlayCircleOutline,
                                        iconBg = spoolIconTintBg(c.cyan, c.isDark),
                                        iconTint = c.cyan,
                                        title = "Autostart Permission",
                                        subtitle = "Xiaomi, Vivo, Oppo & Realme",
                                        trailingContent = { SettingsExternalTrailing() },
                                        onClick = onOpenAutostart
                                    )
                                    SpoolGroupDivider()
                                    SpoolSettingsActionRow(
                                        icon = Icons.Rounded.Tune,
                                        iconBg = spoolIconTintBg(c.muted, c.isDark),
                                        iconTint = c.muted,
                                        title = "App Info",
                                        subtitle = "Restricted settings & special access",
                                        trailingContent = { SettingsExternalTrailing() },
                                        onClick = onOpenAppInfo
                                    )
                                }
                            }
                        }
                    }
                }

                SettingsPage.BACKUP_DATA -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Primary Export / Import JSON card matching CleanBar BackupScreen
                        item(key = "backup_primary") {
                            SpoolGroupCard {
                                SpoolSettingsActionRow(
                                    icon = Icons.Rounded.FileUpload,
                                    iconBg = spoolIconTintBg(c.mint, c.isDark),
                                    iconTint = c.mint,
                                    title = "Export Backup",
                                    subtitle = "Save vault to a JSON file",
                                    showChevron = true,
                                    onClick = onSaveJsonFile
                                )
                                SpoolGroupDivider()
                                SpoolSettingsActionRow(
                                    icon = Icons.Rounded.FileDownload,
                                    iconBg = spoolIconTintBg(c.amber, c.isDark),
                                    iconTint = c.amber,
                                    title = "Import Backup",
                                    subtitle = "Restore vault from a JSON file",
                                    showChevron = true,
                                    onClick = onImportFromFile
                                )
                            }
                        }

                        // Share & clipboard helpers
                        item(key = "backup_extra") {
                            Column {
                                SpoolSectionTitle("More options")
                                SpoolGroupCard {
                                    SpoolSettingsActionRow(
                                        icon = Icons.Rounded.Share,
                                        iconBg = spoolIconTintBg(c.cyan, c.isDark),
                                        iconTint = c.cyan,
                                        title = "Share JSON Text",
                                        subtitle = "Structured backup for re-import",
                                        showChevron = true,
                                        onClick = onExportJson
                                    )
                                    SpoolGroupDivider()
                                    SpoolSettingsActionRow(
                                        icon = Icons.Rounded.Share,
                                        iconBg = spoolIconTintBg(c.muted, c.isDark),
                                        iconTint = c.muted,
                                        title = "Share Readable TXT",
                                        subtitle = "Human-readable log summary",
                                        showChevron = true,
                                        onClick = onExportTxt
                                    )
                                    SpoolGroupDivider()
                                    SpoolSettingsActionRow(
                                        icon = Icons.Rounded.ContentPaste,
                                        iconBg = spoolIconTintBg(c.accent, c.isDark),
                                        iconTint = c.accent,
                                        title = "Paste JSON",
                                        subtitle = "Restore copied vault JSON",
                                        showChevron = true,
                                        onClick = onImportFromClipboard
                                    )
                                }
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
                                    .background(spoolCardBg()),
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
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "trash_header") {
                                SpoolGroupCard {
                                    SpoolSettingsActionRow(
                                        icon = Icons.Rounded.DeleteSweep,
                                        iconBg = spoolIconTintBg(c.coral, c.isDark),
                                        iconTint = c.coral,
                                        title = "Empty Trash",
                                        subtitle = "Permanently remove all $trashedCount items",
                                        showChevron = true,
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
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(spoolCardBg())
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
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
                                        SpoolSettingsBadge(text = expiryText, tint = c.amber)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = item.text,
                                        color = c.muted,
                                        fontSize = 12.sp,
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
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(spoolIconTintBg(c.accent, c.isDark))
                                                    .clickable { onRestoreFromTrash(item.id) }
                                                    .padding(horizontal = 11.dp, vertical = 4.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(spoolIconTintBg(c.coral, c.isDark))
                                                    .clickable { deleteForeverTargetId = item.id },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteForever,
                                                    contentDescription = "Delete forever",
                                                    tint = c.coral,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsPage.DONATE -> Unit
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
        SpoolDialog(
            onDismissRequest = { showExcludedDialog = false },
            maxWidth = 268.dp
        ) {
            Text(
                text = "Excluded contacts",
                color = c.text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                textAlign = TextAlign.Center
            )
            HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp)
            if (excludedContacts.isEmpty()) {
                Text(
                    text = "No excluded contacts. Long-press any chat to exclude it.",
                    color = c.muted,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 4.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                ) {
                    items(excludedContacts, key = { it.threadKey }) { rule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.title,
                                    color = c.text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = rule.appLabel,
                                    color = c.muted,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Restore",
                                color = c.accent,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(spoolIconTintBg(c.accent, c.isDark))
                                    .clickable { onUnexcludeContact(rule) }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        HorizontalDivider(color = c.lineSoft, thickness = 0.6.dp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { showExcludedDialog = false },
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.accent,
                    contentColor = c.onAccent
                ),
                shape = RoundedCornerShape(9.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
            ) {
                Text("Done", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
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
            icon = Icons.Rounded.DeleteOutline,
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
            icon = Icons.Rounded.DeleteForever,
            onConfirm = { onDeleteForever(targetId) },
            onDismiss = { deleteForeverTargetId = null }
        )
    }

    if (showEmptyTrashDialog) {
        SpoolConfirmDialog(
            title = "Empty Trash?",
            message = "Permanently delete all $trashedCount items in Trash? This cannot be undone.",
            confirmLabel = "Empty",
            confirmColor = c.coral,
            icon = Icons.Rounded.DeleteSweep,
            onConfirm = onEmptyTrash,
            onDismiss = { showEmptyTrashDialog = false }
        )
    }

    fun startSettingsUpdateDownload(card: UpdateCardInfo) {
        if (!card.downloadUrl.endsWith(".apk", ignoreCase = true)) {
            onOpenUrl(card.htmlUrl.ifBlank { card.downloadUrl })
            updateDialogState = UpdateDialogState.Hidden
            return
        }
        val gen = updateDownloadGen + 1L
        updateDownloadGen = gen
        updateDownloadJob?.cancel()
        updateDialogState = UpdateDialogState.Downloading(card)
        updateDownloadJob = scope.launch {
            val res = UpdateChecker.downloadApkWithProgress(
                context = ctx,
                downloadUrl = card.downloadUrl
            ) { done, total ->
                if (updateDownloadGen == gen && updateDialogState is UpdateDialogState.Downloading) {
                    updateDialogState = UpdateDialogState.Downloading(card, done, total)
                }
            }
            if (updateDownloadGen != gen) return@launch
            res.onSuccess { file ->
                updateDialogState = UpdateDialogState.Ready(card, file)
            }.onFailure { err ->
                if (err !is CancellationException) {
                    updateDialogState = UpdateDialogState.Failed(
                        update = card,
                        message = err.localizedMessage ?: "Download failed"
                    )
                }
            }
        }
    }

    when (val st = updateDialogState) {
        is UpdateDialogState.Available -> UpdateAvailableDialog(
            currentVersion = BuildConfig.VERSION_NAME,
            update = st.update,
            appName = "Notispool",
            colors = updateColors,
            onDismiss = { updateDialogState = UpdateDialogState.Hidden },
            onDownload = { startSettingsUpdateDownload(st.update) }
        )
        is UpdateDialogState.Downloading,
        is UpdateDialogState.Ready,
        is UpdateDialogState.Failed -> UpdateDownloadDialog(
            currentVersion = BuildConfig.VERSION_NAME,
            state = st,
            appName = "Notispool",
            colors = updateColors,
            onCancel = {
                updateDownloadGen += 1L
                updateDownloadJob?.cancel()
                updateDownloadJob = null
                updateDialogState = UpdateDialogState.Hidden
            },
            onInstall = { apk ->
                UpdateChecker.installDownloadedApk(ctx, apk).onFailure { err ->
                    val card = (st as? UpdateDialogState.Ready)?.update ?: return@onFailure
                    updateDialogState = UpdateDialogState.Failed(
                        update = card,
                        message = err.localizedMessage ?: "Installer unavailable"
                    )
                }
            },
            onRetry = {
                val card = (st as? UpdateDialogState.Failed)?.update ?: return@UpdateDownloadDialog
                startSettingsUpdateDownload(card)
            },
            onOpenBrowser = { url ->
                updateDialogState = UpdateDialogState.Hidden
                onOpenUrl(url)
            },
            onDismiss = { updateDialogState = UpdateDialogState.Hidden }
        )
        UpdateDialogState.Hidden -> Unit
    }

    if (showReleasesFallback) {
        SpoolConfirmDialog(
            title = "No public release",
            message = "The repository may be private or no GitHub Release is published yet. Open GitHub Releases in your browser?",
            confirmLabel = "Open",
            confirmColor = c.accent,
            icon = Icons.Rounded.SystemUpdate,
            onConfirm = { onOpenUrl(UpdateChecker.GITHUB_RELEASES_URL) },
            onDismiss = { showReleasesFallback = false }
        )
    }
}

@Composable
private fun spoolCardBg(): Color {
    val c = SpoolPaletteCurrent
    return if (SpoolThemeMetaCurrent.hasArt) c.surface.copy(alpha = 0.90f) else c.surface
}

@Composable
private fun spoolTintedInsetBg(): Color {
    val c = SpoolPaletteCurrent
    return if (c.isDark) {
        lerp(c.bg, Color.Black, 0.28f)
    } else {
        lerp(c.bg, c.line, 0.42f)
    }
}

private fun spoolIconTintBg(color: Color, isDark: Boolean): Color =
    color.copy(alpha = if (isDark) 0.16f else 0.13f)

@Composable
private fun SpoolCircleBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SpoolPaletteCurrent
    val cardBg = spoolCardBg()
    val backInteraction = remember { MutableInteractionSource() }
    val isBackPressed by backInteraction.collectIsPressedAsState()
    val backScale by animateFloatAsState(
        targetValue = if (isBackPressed) 0.88f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "settingsBackScale"
    )

    Box(
        modifier = modifier
            .size(38.dp)
            .scale(backScale)
            .clip(CircleShape)
            .background(cardBg)
            .border(1.dp, c.line, CircleShape)
            .clickable(
                interactionSource = backInteraction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            tint = c.text,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SpoolSectionTitle(title: String) {
    Text(
        text = title.uppercase(),
        color = SpoolPaletteCurrent.muted,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp)
    )
}

@Composable
private fun SpoolGroupCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(spoolCardBg()),
        content = content
    )
}

@Composable
private fun SpoolGroupDivider(
    startPadding: Dp = 62.dp,
    endPadding: Dp = 14.dp
) {
    HorizontalDivider(
        color = SpoolPaletteCurrent.lineSoft,
        thickness = 0.8.dp,
        modifier = Modifier.padding(start = startPadding, end = endPadding)
    )
}

@Composable
private fun SpoolSettingsBadge(text: String, tint: Color) {
    val c = SpoolPaletteCurrent
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(spoolIconTintBg(tint, c.isDark))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingsChevronTrailing() {
    Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = SpoolPaletteCurrent.muted,
        modifier = Modifier.size(18.dp)
    )
}

@Composable
private fun SettingsExternalTrailing() {
    Icon(
        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
        contentDescription = null,
        tint = SpoolPaletteCurrent.muted,
        modifier = Modifier.size(16.dp)
    )
}

@Composable
private fun SpoolSettingsSwitchRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    activeTrackColor: Color = SpoolPaletteCurrent.accent,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = c.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = c.muted,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (activeTrackColor == c.accent) c.onAccent else SpoolThemeCatalog.pickOn(activeTrackColor),
                checkedTrackColor = activeTrackColor,
                uncheckedThumbColor = c.muted,
                uncheckedTrackColor = c.surface2,
                uncheckedBorderColor = c.line
            )
        )
    }
}

@Composable
private fun SpoolSettingsActionRow(
    icon: ImageVector? = null,
    drawableId: Int? = null,
    iconBg: Color,
    iconTint: Color = Color.Unspecified,
    useRawDrawable: Boolean = false,
    rawDrawableSize: Dp = 20.dp,
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeTint: Color = SpoolPaletteCurrent.accent,
    showChevron: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                if (drawableId != null) {
                    if (useRawDrawable) {
                        Image(
                            painter = painterResource(id = drawableId),
                            contentDescription = null,
                            modifier = Modifier.size(rawDrawableSize)
                        )
                    } else {
                        Icon(
                            painter = painterResource(id = drawableId),
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = c.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = c.muted,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!badgeText.isNullOrBlank()) {
                SpoolSettingsBadge(text = badgeText, tint = badgeTint)
            }
            if (trailingContent != null) {
                trailingContent()
            } else if (showChevron) {
                SettingsChevronTrailing()
            }
        }
    }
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
    SpoolDialog(
        onDismissRequest = onDismiss,
        maxWidth = 268.dp
    ) {
        Text(
            text = title,
            color = c.text,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = subtitle,
            color = c.muted,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState())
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
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(
                containerColor = c.accent,
                contentColor = c.onAccent
            ),
            shape = RoundedCornerShape(9.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        ) {
            Text("Done", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
