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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.BuildConfig
import com.notispool.app.data.prefs.ThemeMode
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.ui.components.ChoicePickerDialog
import com.notispool.app.ui.components.CustomTimePickerDialog
import com.notispool.app.ui.components.SpoolEmblem
import com.notispool.app.ui.components.SpoolSwitch
import com.notispool.app.ui.components.ThemeSelectorRow
import com.notispool.app.ui.components.formatExactTime
import com.notispool.app.ui.theme.SpoolPaletteCurrent

@Composable
fun SettingsScreen(
    permEnabled: Boolean,
    listenerConnected: Boolean,
    totalSaved: Int,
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
    onClearHistory: (Boolean) -> Unit,
    onOpenListenerSettings: () -> Unit,
    onOpenAutostart: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenLogs: () -> Unit
) {
    val c = SpoolPaletteCurrent
    var showRetentionPicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showOemSheet by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val (statusText, statusColor) = when {
        settings.capturePaused -> "Capture paused" to c.amber
        permEnabled && listenerConnected -> "Active • $totalSaved saved locally" to c.accent
        permEnabled -> "Enabled • Tap to fix bind" to c.amber
        else -> "Access off • Tap to enable" to c.coral
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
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
                        .clickable {
                            if (permEnabled && !listenerConnected) onOpenLogs()
                            else onOpenListenerSettings()
                        }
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
                SettingSwitchItem(Icons.Rounded.MarkChatUnread, "Icon badge count", "Show today's count on launcher", settings.launcherBadgeEnabled, onToggleLauncherBadge)
            }
            item {
                SettingSwitchItem(Icons.Rounded.NotificationsActive, "Watchlist alerts", "Ping instantly on matched keywords", settings.watchAlertsEnabled, onToggleWatchAlerts)
            }
            item {
                SettingSwitchItem(Icons.Rounded.Shield, "Keep-alive guard", "Prevents HyperOS / OEM kills", settings.keepAliveEnabled, onToggleKeepAlive)
            }

            item { HorizontalDivider(color = c.lineSoft, thickness = 0.8.dp, modifier = Modifier.padding(vertical = 4.dp)) }

            item {
                SettingRowItem(
                    Icons.Rounded.Schedule,
                    "Digest time",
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
                SettingRowItem(Icons.Rounded.FileUpload, "Export vault", "Share TXT or JSON offline") { showExportDialog = true }
            }
            item {
                SettingRowItem(Icons.Rounded.DeleteOutline, "Clear history", "Unstarred or wipe all") { showClearDialog = true }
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
        AlertDialog(
            onDismissRequest = { showOemSheet = false },
            containerColor = c.surface2,
            titleContentColor = c.text,
            title = { Text("Background setup", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enable both on Xiaomi, Vivo, Oppo & Realme so background saving never stops.", color = c.muted, fontSize = 13.sp)
                    SheetBtn(Icons.Rounded.PlayCircleOutline, "Autostart permission", c.accent) {
                        showOemSheet = false
                        onOpenAutostart()
                    }
                    SheetBtn(Icons.Rounded.BatteryChargingFull, "Battery: No restrictions", c.cyan) {
                        showOemSheet = false
                        onOpenBatterySettings()
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showOemSheet = false }) { Text("Done", color = c.muted) } }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = c.surface2,
            titleContentColor = c.text,
            title = { Text("Export vault", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SheetBtn(Icons.Rounded.FileUpload, "Export as Readable TXT", c.accent) {
                        showExportDialog = false
                        onExportTxt()
                    }
                    SheetBtn(Icons.Rounded.FileUpload, "Export as Structured JSON", c.cyan) {
                        showExportDialog = false
                        onExportJson()
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showExportDialog = false }) { Text("Cancel", color = c.muted) } }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = c.surface2,
            titleContentColor = c.text,
            title = { Text("Clear history?", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SheetBtn(Icons.Rounded.DeleteSweep, "Clear unstarred only", c.amber) {
                        showClearDialog = false
                        onClearHistory(false)
                    }
                    SheetBtn(Icons.Rounded.DeleteOutline, "Wipe all saved items", c.coral) {
                        showClearDialog = false
                        onClearHistory(true)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showClearDialog = false }) { Text("Cancel", color = c.muted) } }
        )
    }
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
            Text(subtitle, color = c.muted, fontSize = 13.sp)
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

@Composable
private fun SheetBtn(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = tint, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
    }
}
