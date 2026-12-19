package com.notispool.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.BuildConfig
import com.notispool.app.data.db.IgnoredWordEntity
import com.notispool.app.data.db.ThreadRuleEntity
import com.notispool.app.data.db.WatchKeywordEntity
import com.notispool.app.data.prefs.ThemeMode
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.ui.components.ChoicePickerDialog
import com.notispool.app.ui.components.CustomTimePickerDialog
import com.notispool.app.ui.components.SpoolConfirmDialog
import com.notispool.app.ui.components.SpoolDialog
import com.notispool.app.ui.components.SpoolDialogActionRow
import com.notispool.app.ui.components.SpoolEmblem
import com.notispool.app.ui.components.SpoolSwitch
import com.notispool.app.ui.components.TermFilterEditor
import com.notispool.app.ui.components.ThemeSelectorRow
import com.notispool.app.ui.components.consumeOverlayTouches
import com.notispool.app.ui.components.formatExactTime
import com.notispool.app.ui.theme.SpoolPaletteCurrent

@Composable
fun SettingsScreen(
    permEnabled: Boolean,
    listenerConnected: Boolean,
    notifPermGranted: Boolean,
    totalSaved: Int,
    excludedContacts: List<ThreadRuleEntity>,
    watchKeywords: List<WatchKeywordEntity>,
    ignoredWords: List<IgnoredWordEntity>,
    settings: VaultSettings,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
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
    onOpenAutostart: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenLogs: () -> Unit
) {
    val c = SpoolPaletteCurrent
    var showRetentionPicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showOemSheet by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showExcludedDialog by remember { mutableStateOf(false) }
    var showWatchKeywordsDialog by remember { mutableStateOf(false) }
    var showIgnoredWordsDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val (statusText, statusColor) = when {
        settings.capturePaused -> "Capture paused" to c.amber
        permEnabled && listenerConnected -> "Active • $totalSaved saved locally" to c.accent
        permEnabled -> "Enabled • Rebind needed" to c.amber
        else -> "Notification access off" to c.coral
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .consumeOverlayTouches()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.bar)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = c.text)
            }
            Spacer(Modifier.width(4.dp))
            Text("Settings", color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Medium)
        }
        HorizontalDivider(color = c.lineSoft, thickness = 1.dp)

        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpoolEmblem(size = 54.dp)
                    Spacer(Modifier.width(16.dp))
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
                HorizontalDivider(color = c.lineSoft, thickness = 0.8.dp)
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Text("Theme", color = c.muted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    ThemeSelectorRow(selected = settings.themeMode, onSelect = onSetThemeMode)
                }
                HorizontalDivider(color = c.lineSoft, thickness = 0.8.dp)
            }

            item {
                SettingSwitchItem(Icons.Rounded.PauseCircleOutline, "Pause capture", "Stop recording temporarily", settings.capturePaused, onTogglePause)
            }
            item {
                SettingSwitchItem(Icons.Rounded.Lock, "App lock", "Unlock with fingerprint or PIN", settings.biometricLockEnabled, onToggleBiometric)
            }
            item {
                SettingSwitchItem(
                    Icons.Rounded.MarkChatUnread,
                    "Icon badge count",
                    if (!notifPermGranted) {
                        "Grant notification permission to show unread count"
                    } else {
                        "Show unread count on launcher"
                    },
                    settings.launcherBadgeEnabled && notifPermGranted,
                    onToggleLauncherBadge
                )
            }
            item {
                SettingSwitchItem(Icons.Rounded.NotificationsActive, "Keyword alerts", "Ping instantly on matched keywords", settings.watchAlertsEnabled, onToggleWatchAlerts)
            }
            item {
                SettingSwitchItem(Icons.Rounded.Shield, "Keep-alive guard", "Prevents HyperOS / OEM kills", settings.keepAliveEnabled, onToggleKeepAlive)
            }

            item { HorizontalDivider(color = c.lineSoft, thickness = 0.8.dp, modifier = Modifier.padding(vertical = 4.dp)) }

            item {
                SettingRowItem(
                    Icons.Rounded.Schedule,
                    "Summary time",
                    formatExactTime(settings.digestHour, settings.digestMinute)
                ) { showTimePicker = true }
            }
            item {
                SettingRowItem(
                    Icons.Rounded.DeleteSweep,
                    "Auto-clean",
                    if (settings.retentionDays <= 0) "Never" else "Keep ${settings.retentionDays} days"
                ) { showRetentionPicker = true }
            }
            item {
                SettingRowItem(Icons.Rounded.Tune, "Background setup", "Autostart & battery") { showOemSheet = true }
            }
            item {
                SettingRowItem(Icons.Rounded.FileUpload, "Export vault", "Save JSON file or share TXT") { showExportDialog = true }
            }
            item {
                SettingRowItem(Icons.Rounded.FileDownload, "Import vault", "Restore from JSON or TXT backup") { showImportDialog = true }
            }
            item {
                SettingRowItem(
                    Icons.Rounded.Radar,
                    "Watch keywords",
                    formatTermsSummary(
                        terms = watchKeywords.map { it.keyword },
                        emptyLabel = "None added • Priority alert words"
                    )
                ) { showWatchKeywordsDialog = true }
            }
            item {
                SettingRowItem(
                    Icons.Rounded.Block,
                    "Ignored words",
                    formatTermsSummary(
                        terms = ignoredWords.map { it.word },
                        emptyLabel = "None skipped • Block spam words"
                    )
                ) { showIgnoredWordsDialog = true }
            }
            item {
                SettingRowItem(
                    Icons.Rounded.PersonOff,
                    "Excluded contacts",
                    if (excludedContacts.isEmpty()) "None excluded" else "${excludedContacts.size} blocked from saving"
                ) { showExcludedDialog = true }
            }
            item {
                SettingRowItem(Icons.Rounded.DeleteOutline, "Clear history", "Delete all saved alerts") { showClearDialog = true }
            }
            item {
                SettingRowItem(Icons.Rounded.BugReport, "Diagnostic logs", "Events, skips & force rebind") { onOpenLogs() }
            }

            item {
                Spacer(Modifier.height(24.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("from", color = c.dim, fontSize = 11.sp)
                    Spacer(Modifier.height(2.dp))
                    Text("SACHIN MANDAWI", color = c.text.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("v${BuildConfig.VERSION_NAME} • Offline • 0 trackers", color = c.dim, fontSize = 11.sp, textAlign = TextAlign.Center)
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

    if (showOemSheet) {
        SpoolDialog(onDismissRequest = { showOemSheet = false }) {
            Text(
                text = "Background setup",
                color = c.text,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Enable both on Xiaomi, Vivo, Oppo & Realme so background saving stays active.",
                color = c.muted,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp)
            SpoolDialogActionRow(Icons.Rounded.PlayCircleOutline, "Autostart permission", tint = c.text, iconTint = c.accent) {
                showOemSheet = false
                onOpenAutostart()
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.6.dp)
            SpoolDialogActionRow(Icons.Rounded.BatteryChargingFull, "Battery: No restrictions", tint = c.text, iconTint = c.cyan) {
                showOemSheet = false
                onOpenBatterySettings()
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.6.dp)
            SpoolDialogActionRow(Icons.Rounded.NotificationsActive, "App notifications & badges", tint = c.text, iconTint = c.amber) {
                showOemSheet = false
                onOpenNotificationSettings()
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { showOemSheet = false }) {
                    Text("Done", color = c.accent, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showExportDialog) {
        SpoolDialog(onDismissRequest = { showExportDialog = false }) {
            Text(
                text = "Export vault",
                color = c.text,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
            )
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp)
            SpoolDialogActionRow(Icons.Rounded.FileUpload, "Save JSON backup (.json)", tint = c.text, iconTint = c.accent) {
                showExportDialog = false
                onSaveJsonFile()
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.6.dp)
            SpoolDialogActionRow(Icons.Rounded.FileUpload, "Share as JSON text", tint = c.text, iconTint = c.cyan) {
                showExportDialog = false
                onExportJson()
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.6.dp)
            SpoolDialogActionRow(Icons.Rounded.FileUpload, "Share as Readable TXT", tint = c.text, iconTint = c.muted) {
                showExportDialog = false
                onExportTxt()
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Cancel", color = c.muted, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    if (showImportDialog) {
        SpoolDialog(onDismissRequest = { showImportDialog = false }) {
            Text(
                text = "Import vault",
                color = c.text,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Duplicates are skipped automatically.",
                color = c.muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp)
            SpoolDialogActionRow(Icons.Rounded.FolderOpen, "Import from file (.json / .txt)", tint = c.text, iconTint = c.accent) {
                showImportDialog = false
                onImportFromFile()
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.6.dp)
            SpoolDialogActionRow(Icons.Rounded.ContentPaste, "Paste JSON from clipboard", tint = c.text, iconTint = c.cyan) {
                showImportDialog = false
                onImportFromClipboard()
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel", color = c.muted, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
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
            addButtonFgColor = Color.White,
            suggestions = listOf("good morning", "sale", "promo"),
            onAddTerms = onAddIgnoredWords,
            onRemoveTerm = onRemoveIgnoredWord,
            onDismiss = { showIgnoredWordsDialog = false }
        )
    }

    if (showClearDialog) {
        SpoolConfirmDialog(
            title = "Clear history?",
            message = "Delete all saved notifications from this device?",
            confirmLabel = "Clear all",
            confirmColor = c.coral,
            onConfirm = onClearHistory,
            onDismiss = { showClearDialog = false }
        )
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
private fun SettingRowItem(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = c.muted, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = c.text, fontSize = 15.5.sp)
            Text(subtitle, color = c.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SettingSwitchItem(
    icon: ImageVector,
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
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = c.muted, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(20.dp))
            Column {
                Text(title, color = c.text, fontSize = 15.5.sp)
                Text(subtitle, color = c.muted, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        SpoolSwitch(checked = checked, onCheckedChange = onChange)
    }
}
