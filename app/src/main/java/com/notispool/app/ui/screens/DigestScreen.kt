package com.notispool.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.BuildConfig
import com.notispool.app.data.db.AppRuleCount
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.ui.components.AvatarBadge
import com.notispool.app.ui.theme.SpoolColors

@Composable
fun DigestScreen(
    todayCount: Int,
    mutedTodayCount: Int,
    appRules: List<AppRuleCount>,
    settings: VaultSettings,
    onToggleMute: (String, Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleKeepAlive: (Boolean) -> Unit,
    onCycleRetention: () -> Unit,
    onCycleDigestTime: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenAutostart: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val timeLabel = formatDigestHour(settings.digestHour)
    val ratio = if (todayCount > 0) (mutedTodayCount.toFloat() / todayCount.toFloat()).coerceIn(0f, 1f) else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF10212B), Color(0xFF0E131B), SpoolColors.Surface)
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(SpoolColors.Blue.copy(alpha = 0.45f), SpoolColors.Accent.copy(alpha = 0.25f))
                        ),
                        RoundedCornerShape(24.dp)
                    )
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DAILY DIGEST",
                            color = SpoolColors.Blue,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp
                        )
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SpoolColors.Blue.copy(alpha = 0.14f))
                                .border(1.dp, SpoolColors.Blue.copy(alpha = 0.35f), CircleShape)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCycleDigestTime()
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = SpoolColors.Blue, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(timeLabel, color = SpoolColors.Blue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "$mutedTodayCount silenced",
                        color = SpoolColors.Text,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Out of $todayCount saved today",
                        color = SpoolColors.Muted,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1D2636))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (mutedTodayCount > 0) ratio.coerceAtLeast(0.06f) else 0f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(SpoolColors.Accent, SpoolColors.Blue)))
                        )
                    }
                }
            }
        }

        if (appRules.isNotEmpty()) {
            item {
                Text(
                    text = "NOISY APPS",
                    color = SpoolColors.Dim,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                )
            }
            items(appRules, key = { it.packageName }) { rule ->
                Surface(
                    color = SpoolColors.Surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (rule.digestMuted) SpoolColors.Accent.copy(alpha = 0.25f) else SpoolColors.Line),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarBadge(label = rule.appLabel, seed = rule.packageName, size = 36.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.appLabel, color = SpoolColors.Text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (rule.digestMuted) "Bundled to $timeLabel • ${rule.todayCount}" else "${rule.todayCount} today",
                                color = if (rule.digestMuted) SpoolColors.Accent else SpoolColors.Muted,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = rule.digestMuted,
                            onCheckedChange = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleMute(rule.packageName, it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = SpoolColors.Accent,
                                checkedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFF252B38),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "SETTINGS",
                color = SpoolColors.Dim,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.9.sp,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp)
            )
        }

        item {
            Surface(
                color = SpoolColors.Surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, SpoolColors.Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    GroupedValueRow("Auto-clean history", "${settings.retentionDays} days", onCycleRetention)
                    RowDivider()
                    GroupedSwitchRow("Biometric lock", "Fingerprint / PIN", settings.biometricLockEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleBiometric(it)
                    }
                    RowDivider()
                    GroupedSwitchRow("Keep-alive guard", "Prevents OEM kill", settings.keepAliveEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleKeepAlive(it)
                    }
                    RowDivider()
                    GroupedValueRow("Autostart", "Open", onOpenAutostart)
                    RowDivider()
                    GroupedValueRow("Battery saver", "No restrictions", onOpenBatterySettings)
                    RowDivider()
                    GroupedValueRow("Diagnostic logs", "Inspect", onOpenLogs)
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Notispool v${BuildConfig.VERSION_NAME} • Offline • 0 trackers",
                    color = SpoolColors.Dim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        color = SpoolColors.LineSoft,
        thickness = 1.dp,
        modifier = Modifier.padding(horizontal = 14.dp)
    )
}

@Composable
private fun GroupedValueRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = SpoolColors.Text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = SpoolColors.Blue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(2.dp))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SpoolColors.Dim, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun GroupedSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(title, color = SpoolColors.Text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = SpoolColors.Dim, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = SpoolColors.Accent,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFF252B38),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

private fun formatDigestHour(hour24: Int): String {
    return when {
        hour24 == 0 -> "12:00 AM"
        hour24 < 12 -> "$hour24:00 AM"
        hour24 == 12 -> "12:00 PM"
        else -> "${hour24 - 12}:00 PM"
    }
}
