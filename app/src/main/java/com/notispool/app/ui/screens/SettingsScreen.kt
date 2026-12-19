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
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.ui.components.ChoicePickerDialog
import com.notispool.app.ui.components.SpoolLogoMark
import com.notispool.app.ui.components.SpoolSwitch
import com.notispool.app.ui.components.formatDigestHour
import com.notispool.app.ui.theme.SpoolColors

/**
 * Lean WhatsApp-style Settings screen: zero redundant rows, proper picker dialogs,
 * crisp SpoolSwitch toggles, offline export, and consolidated OEM setup sheet.
 */
@Composable
fun SettingsScreen(
    permEnabled: Boolean,
    listenerConnected: Boolean,
    totalSaved: Int,
    settings: VaultSettings,
    onBack: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleKeepAlive: (Boolean) -> Unit,
    onSetRetentionDays: (Int) -> Unit,
    onSetDigestHour: (Int) -> Unit,
    onExportVault: () -> Unit,
    onClearHistory: (Boolean) -> Unit,
    onOpenListenerSettings: () -> Unit,
    onOpenAutostart: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenLogs: () -> Unit
) {
    var showRetentionPicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showOemSheet by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val (statusText, statusColor) = when {
        permEnabled && listenerConnected -> "Active • $totalSaved saved locally" to SpoolColors.Accent
        permEnabled -> "Enabled • Tap to fix bind" to SpoolColors.Amber
        else -> "Access off • Tap to enable" to SpoolColors.Red
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpoolColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpoolColors.Bar)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = SpoolColors.Text)
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Settings",
                color = SpoolColors.Text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium
            )
        }
        HorizontalDivider(color = SpoolColors.LineSoft, thickness = 1.dp)

        LazyColumn(modifier = Modifier.weight(1f)) {
            // Live Vault Status Card (handles Notification Access directly — no duplicate row)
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
                    SpoolLogoMark(size = 54.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Notispool Vault",
                            color = SpoolColors.Text,
                            fontSize = 17.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(statusText, color = statusColor, fontSize = 13.sp)
                        }
                    }
                }
                HorizontalDivider(color = SpoolColors.LineSoft, thickness = 1.dp)
            }

            item {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Lock,
                    title = "App lock",
                    subtitle = "Unlock with fingerprint or PIN",
                    checked = settings.biometricLockEnabled,
                    onCheckedChange = onToggleBiometric
                )
            }

            item {
                val retentionText = if (settings.retentionDays <= 0) "Keep forever" else "Keep ${settings.retentionDays} days"
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Auto-clean",
                    subtitle = "$retentionText (starred stays safe)",
                    onClick = { showRetentionPicker = true }
                )
            }

            item {
                SettingsActionRow(
                    icon = Icons.Rounded.FileUpload,
                    title = "Export vault",
                    subtitle = "Share saved history as text (offline)",
                    onClick = onExportVault
                )
            }

            item {
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = "Clear history",
                    subtitle = "Remove unstarred or wipe everything",
                    onClick = { showClearDialog = true }
                )
            }

            item {
                HorizontalDivider(
                    color = SpoolColors.LineSoft,
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            item {
                SettingsActionRow(
                    icon = Icons.Rounded.Schedule,
                    title = "Digest time",
                    subtitle = "Daily summary at ${formatDigestHour(settings.digestHour)}",
                    onClick = { showTimePicker = true }
                )
            }

            item {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = "Keep-alive guard",
                    subtitle = "Prevents HyperOS / OEM kills",
                    checked = settings.keepAliveEnabled,
                    onCheckedChange = onToggleKeepAlive
                )
            }

            item {
                SettingsActionRow(
                    icon = Icons.Rounded.Tune,
                    title = "Background setup",
                    subtitle = "Autostart & battery restrictions",
                    onClick = { showOemSheet = true }
                )
            }

            item {
                SettingsActionRow(
                    icon = Icons.Rounded.BugReport,
                    title = "Diagnostic logs",
                    subtitle = "Events, skips & force rebind",
                    onClick = onOpenLogs
                )
            }

            item {
                Spacer(Modifier.height(26.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("from", color = SpoolColors.Dim, fontSize = 11.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "SACHIN MANDAWI",
                        color = SpoolColors.Text.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} • Offline • 0 trackers",
                        color = SpoolColors.Dim,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (showRetentionPicker) {
        ChoicePickerDialog(
            title = "Auto-clean history",
            options = listOf(
                7 to "7 days",
                14 to "14 days",
                30 to "30 days",
                90 to "90 days",
                0 to "Never auto-clean"
            ),
            selected = settings.retentionDays,
            onSelect = onSetRetentionDays,
            onDismiss = { showRetentionPicker = false }
        )
    }

    if (showTimePicker) {
        ChoicePickerDialog(
            title = "Digest delivery time",
            options = listOf(9, 13, 18, 20, 21, 22).map { it to formatDigestHour(it) },
            selected = settings.digestHour,
            onSelect = onSetDigestHour,
            onDismiss = { showTimePicker = false }
        )
    }

    if (showOemSheet) {
        AlertDialog(
            onDismissRequest = { showOemSheet = false },
            containerColor = SpoolColors.Surface2,
            titleContentColor = SpoolColors.Text,
            title = { Text("Background setup", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "For Xiaomi, Vivo, Oppo & Realme phones, enable both so notifications never stop saving.",
                        color = SpoolColors.Muted,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    SheetOptionRow(Icons.Rounded.PlayCircleOutline, "Autostart permission", SpoolColors.Accent) {
                        showOemSheet = false
                        onOpenAutostart()
                    }
                    SheetOptionRow(Icons.Rounded.BatteryChargingFull, "Battery: No restrictions", SpoolColors.Blue) {
                        showOemSheet = false
                        onOpenBatterySettings()
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOemSheet = false }) {
                    Text("Done", color = SpoolColors.Muted)
                }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = SpoolColors.Surface2,
            titleContentColor = SpoolColors.Text,
            title = { Text("Clear history?", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SheetOptionRow(Icons.Rounded.DeleteSweep, "Clear unstarred only", SpoolColors.Amber) {
                        showClearDialog = false
                        onClearHistory(false)
                    }
                    SheetOptionRow(Icons.Rounded.DeleteOutline, "Wipe all saved items", SpoolColors.Red) {
                        showClearDialog = false
                        onClearHistory(true)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = SpoolColors.Muted)
                }
            }
        )
    }
}

@Composable
private fun SheetOptionRow(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SpoolColors.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = tint, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = SpoolColors.Muted, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = SpoolColors.Text, fontSize = 15.5.sp, fontWeight = FontWeight.Normal)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = SpoolColors.Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = SpoolColors.Muted, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(22.dp))
            Column {
                Text(title, color = SpoolColors.Text, fontSize = 15.5.sp, fontWeight = FontWeight.Normal)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = SpoolColors.Muted, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        SpoolSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
