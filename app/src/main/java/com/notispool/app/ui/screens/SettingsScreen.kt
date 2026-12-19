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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.BuildConfig
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.ui.components.SpoolLogoMark
import com.notispool.app.ui.theme.SpoolColors

/**
 * Dedicated WhatsApp-style Settings screen opened directly from the top-right 3-dot icon.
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
    onCycleRetention: () -> Unit,
    onCycleDigestTime: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onOpenAutostart: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenLogs: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val (statusText, statusColor) = when {
        permEnabled && listenerConnected -> "Active • $totalSaved saved locally" to SpoolColors.Accent
        permEnabled -> "Enabled • Not bound yet" to SpoolColors.Amber
        else -> "Notification access off" to SpoolColors.Red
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
            // Vault status header row (replaces the old header live pill)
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
                    SpoolLogoMark(size = 56.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Notispool Vault",
                            color = SpoolColors.Text,
                            fontSize = 18.sp,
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
                    onCheckedChange = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleBiometric(it)
                    }
                )
            }

            item {
                SettingsActionRow(
                    icon = Icons.Rounded.Schedule,
                    title = "Daily digest time",
                    subtitle = "Delivers muted summary at ${formatSettingHour(settings.digestHour)}",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleDigestTime()
                    }
                )
            }

            item {
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Auto-clean history",
                    subtitle = "Keep unstarred alerts for ${settings.retentionDays} days",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleRetention()
                    }
                )
            }

            item {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = "Keep-alive guard",
                    subtitle = "Prevents HyperOS / OEM background kills",
                    checked = settings.keepAliveEnabled,
                    onCheckedChange = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleKeepAlive(it)
                    }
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
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notification access",
                    subtitle = if (permEnabled) "Allowed in system settings" else "Tap to enable access",
                    onClick = onOpenListenerSettings
                )
            }

            item {
                SettingsActionRow(
                    icon = Icons.Rounded.PlayCircleOutline,
                    title = "Autostart permission",
                    subtitle = "Recommended for Xiaomi, Vivo & Oppo",
                    onClick = onOpenAutostart
                )
            }

            item {
                SettingsActionRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "Battery optimization",
                    subtitle = "Set Notispool to No restrictions",
                    onClick = onOpenBatterySettings
                )
            }

            item {
                SettingsActionRow(
                    icon = Icons.Rounded.BugReport,
                    title = "Diagnostic logs",
                    subtitle = "Inspect events, skips & rebind service",
                    onClick = onOpenLogs
                )
            }

            item {
                Spacer(Modifier.height(28.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "from",
                        color = SpoolColors.Dim,
                        fontSize = 11.sp
                    )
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
                        text = "v${BuildConfig.VERSION_NAME} • 100% Offline • 0 trackers",
                        color = SpoolColors.Dim,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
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
        Icon(icon, contentDescription = null, tint = SpoolColors.Muted, modifier = Modifier.size(23.dp))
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
            Icon(icon, contentDescription = null, tint = SpoolColors.Muted, modifier = Modifier.size(23.dp))
            Spacer(Modifier.width(22.dp))
            Column {
                Text(title, color = SpoolColors.Text, fontSize = 15.5.sp, fontWeight = FontWeight.Normal)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = SpoolColors.Muted, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = SpoolColors.AccentSoft,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = SpoolColors.Surface2,
                uncheckedBorderColor = SpoolColors.Dim
            )
        )
    }
}

private fun formatSettingHour(hour24: Int): String {
    return when {
        hour24 == 0 -> "12:00 AM"
        hour24 < 12 -> "$hour24:00 AM"
        hour24 == 12 -> "12:00 PM"
        else -> "${hour24 - 12}:00 PM"
    }
}
