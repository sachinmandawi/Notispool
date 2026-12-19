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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.AppRuleCount
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.ui.components.AvatarBadge
import com.notispool.app.ui.theme.SpoolColors

@Composable
fun DigestScreen(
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
    val timeLabel = formatDigestHour(settings.digestHour)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF131C2E), SpoolColors.Surface)))
                    .border(1.dp, Color(0xFF263654), RoundedCornerShape(22.dp))
                    .padding(18.dp)
            ) {
                Column {
                    Text(
                        text = "DAILY DIGEST • $timeLabel",
                        color = SpoolColors.Blue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "$mutedTodayCount alerts silenced",
                        color = SpoolColors.Text,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Toggle noisy apps below to bundle them.",
                        color = SpoolColors.Muted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (appRules.isNotEmpty()) {
            item {
                Text(
                    text = "APPS",
                    color = SpoolColors.Muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(start = 6.dp, top = 6.dp)
                )
            }
            items(appRules, key = { it.packageName }) { rule ->
                Surface(
                    color = SpoolColors.Surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SpoolColors.Line),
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
                                text = if (rule.digestMuted) "Muted • ${rule.todayCount} today" else "${rule.todayCount} today",
                                color = if (rule.digestMuted) SpoolColors.Accent else SpoolColors.Muted,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = rule.digestMuted,
                            onCheckedChange = { onToggleMute(rule.packageName, it) },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = SpoolColors.Accent,
                                checkedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFF2A2F3D),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "VAULT",
                color = SpoolColors.Muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(start = 6.dp, top = 8.dp)
            )
        }

        item {
            SettingPillRow("Digest time", timeLabel, onCycleDigestTime)
        }
        item {
            SettingPillRow("Auto-clean history", "${settings.retentionDays} days", onCycleRetention)
        }
        item {
            Surface(
                color = SpoolColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SpoolColors.Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Biometric lock", color = SpoolColors.Text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = settings.biometricLockEnabled,
                        onCheckedChange = onToggleBiometric,
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = SpoolColors.Accent,
                            checkedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFF2A2F3D),
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            }
        }
        item {
            Surface(
                color = SpoolColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SpoolColors.Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Keep-alive guard", color = SpoolColors.Text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("Prevents OEM background kill", color = SpoolColors.Muted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = settings.keepAliveEnabled,
                        onCheckedChange = onToggleKeepAlive,
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = SpoolColors.Accent,
                            checkedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFF2A2F3D),
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            }
        }
        item {
            SettingPillRow("Autostart permission", "Open", onOpenAutostart)
        }
        item {
            SettingPillRow("Keep alive (Battery)", "Open", onOpenBatterySettings)
        }
        item {
            SettingPillRow("Diagnostic logs", "View", onOpenLogs)
        }
        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun SettingPillRow(title: String, value: String, onClick: () -> Unit) {
    Surface(
        color = SpoolColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SpoolColors.Line),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, color = SpoolColors.Text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(value, color = SpoolColors.Blue, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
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
