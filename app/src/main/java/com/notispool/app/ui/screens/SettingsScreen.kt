package com.notispool.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.ChevronRight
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
import com.notispool.app.ui.components.HeaderIconButton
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
        permEnabled && listenerConnected -> "Active • $totalSaved saved locally" to c.mint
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderIconButton(Icons.Rounded.ArrowBack, "Back", onBack)
            Spacer(Modifier.width(12.dp))
            Text("Settings", color = c.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Vault Status Card
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(c.surface)
                        .border(1.dp, c.line, RoundedCornerShape(22.dp))
                        .clickable {
                            if (permEnabled && !listenerConnected) onOpenLogs()
                            else onOpenListenerSettings()
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpoolEmblem(size = 48.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notispool Vault", color = c.text, fontSize = 16.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(statusColor))
                            Spacer(Modifier.width(6.dp))
                            Text(statusText, color = statusColor, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.dim)
                }
            }

            // 4-Theme Visual Picker
            item {
                SectionCard("APPEARANCE") {
                    ThemeSelectorRow(
                        selected = settings.themeMode,
                        onSelect = onSetThemeMode
                    )
                }
            }

            // Privacy & Capture Group
            item {
                SectionCard("PRIVACY & CAPTURE") {
                    GroupedSwitch(
                        icon = Icons.Rounded.PauseCircleOutline,
                        title = "Pause capture",
                        subtitle = "Temporarily stop recording alerts",
                        checked = settings.capturePaused,
                        onChange = onTogglePause
                    )
                    CardDivider()
                    GroupedSwitch(
                        icon = Icons.Rounded.Lock,
                        title = "App lock",
                        subtitle = "Fingerprint or device PIN",
                        checked = settings.biometricLockEnabled,
                        onChange = onToggleBiometric
                    )
                    CardDivider()
                    GroupedSwitch(
                        icon = Icons.Rounded.MarkChatUnread,
                        title = "App icon badge count",
                        subtitle = "Shows today's count on launcher",
                        checked = settings.launcherBadgeEnabled,
                        onChange = onToggleLauncherBadge
                    )
                    CardDivider()
                    GroupedSwitch(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Watchlist priority alerts",
                        subtitle = "Ping instantly on matched keywords",
                        checked = settings.watchAlertsEnabled,
                        onChange = onToggleWatchAlerts
                    )
                }
            }

            // Digest & Reliability Group
            item {
                SectionCard("DIGEST & SYSTEM") {
                    GroupedNav(
                        icon = Icons.Rounded.Schedule,
                        title = "Digest time",
                        value = formatExactTime(settings.digestHour, settings.digestMinute),
                        onClick = { showTimePicker = true }
                    )
                    CardDivider()
                    GroupedNav(
                        icon = Icons.Rounded.DeleteSweep,
                        title = "Auto-clean",
                        value = if (settings.retentionDays <= 0) "Never" else "${settings.retentionDays}d",
                        onClick = { showRetentionPicker = true }
                    )
                    CardDivider()
                    GroupedSwitch(
                        icon = Icons.Rounded.Shield,
                        title = "Keep-alive guard",
                        subtitle = "Prevents HyperOS / OEM kills",
                        checked = settings.keepAliveEnabled,
                        onChange = onToggleKeepAlive
                    )
                    CardDivider()
                    GroupedNav(
                        icon = Icons.Rounded.Tune,
                        title = "Background setup",
                        value = "OEM",
                        onClick = { showOemSheet = true }
                    )
                    CardDivider()
                    GroupedNav(
                        icon = Icons.Rounded.FileUpload,
                        title = "Export vault",
                        value = "TXT / JSON",
                        onClick = { showExportDialog = true }
                    )
                    CardDivider()
                    GroupedNav(
                        icon = Icons.Rounded.DeleteOutline,
                        title = "Clear history",
                        value = "Manage",
                        valueColor = c.coral,
                        onClick = { showClearDialog = true }
                    )
                    CardDivider()
                    GroupedNav(
                        icon = Icons.Rounded.BugReport,
                        title = "Diagnostic logs",
                        value = "View",
                        onClick = onOpenLogs
                    )
                }
            }

            item {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "SACHIN MANDAWI",
                        color = c.muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Notispool v${BuildConfig.VERSION_NAME} • Offline • 0 trackers",
                        color = c.dim,
                        fontSize = 10.5.sp,
                        textAlign = TextAlign.Center
                    )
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
            containerColor = c.surface,
            titleContentColor = c.text,
            title = { Text("Background setup", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enable both on Xiaomi, Vivo, Oppo & Realme so background saving never stops.",
                        color = c.muted,
                        fontSize = 12.5.sp
                    )
                    DialogRowButton(Icons.Rounded.PlayCircleOutline, "Autostart permission", c.accent) {
                        showOemSheet = false
                        onOpenAutostart()
                    }
                    DialogRowButton(Icons.Rounded.BatteryChargingFull, "Battery: No restrictions", c.mint) {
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
            containerColor = c.surface,
            titleContentColor = c.text,
            title = { Text("Export vault", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DialogRowButton(Icons.Rounded.FileUpload, "Export as Readable TXT", c.accent) {
                        showExportDialog = false
                        onExportTxt()
                    }
                    DialogRowButton(Icons.Rounded.FileUpload, "Export as Structured JSON", c.mint) {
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
            containerColor = c.surface,
            titleContentColor = c.text,
            title = { Text("Clear history?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DialogRowButton(Icons.Rounded.DeleteSweep, "Clear unstarred only", c.amber) {
                        showClearDialog = false
                        onClearHistory(false)
                    }
                    DialogRowButton(Icons.Rounded.DeleteOutline, "Wipe all saved items", c.coral) {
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
private fun SectionCard(header: String, content: @Composable () -> Unit) {
    val c = SpoolPaletteCurrent
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = header,
            color = c.dim,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(start = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(c.surface)
                .border(1.dp, c.line, RoundedCornerShape(22.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun CardDivider() {
    val c = SpoolPaletteCurrent
    HorizontalDivider(color = c.lineSoft, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
private fun GroupedSwitch(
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
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = c.muted, fontSize = 11.5.sp)
            }
        }
        Spacer(Modifier.width(10.dp))
        SpoolSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun GroupedNav(
    icon: ImageVector,
    title: String,
    value: String,
    valueColor: Color? = null,
    onClick: () -> Unit
) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = valueColor ?: c.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.dim, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun DialogRowButton(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(c.surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = tint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
