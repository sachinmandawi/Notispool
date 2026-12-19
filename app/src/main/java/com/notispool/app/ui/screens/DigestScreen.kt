package com.notispool.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.AppRuleCount
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.ui.components.AvatarBadge
import com.notispool.app.ui.components.EmptyStateView
import com.notispool.app.ui.theme.SpoolColors

/**
 * Digest overview tab: compact daily summary counts + noisy app mute list.
 * All app settings live inside the dedicated SettingsScreen (top-right 3-dot icon).
 */
@Composable
fun DigestScreen(
    todayCount: Int,
    deletedCount: Int,
    mutedTodayCount: Int,
    appRules: List<AppRuleCount>,
    settings: VaultSettings,
    onToggleMute: (String, Boolean) -> Unit,
    onCycleDigestTime: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val timeLabel = formatDigestHour(settings.digestHour)
    val ratio = if (todayCount > 0) (mutedTodayCount.toFloat() / todayCount.toFloat()).coerceIn(0f, 1f) else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 16.dp)
    ) {
        item(key = "hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(SpoolColors.Surface2)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "$mutedTodayCount silenced",
                            color = SpoolColors.Text,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Daily summary at $timeLabel",
                            color = SpoolColors.Muted,
                            fontSize = 12.5.sp
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SpoolColors.PillActive)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCycleDigestTime()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = SpoolColors.Accent, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(timeLabel, color = SpoolColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(SpoolColors.Bg)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (mutedTodayCount > 0) ratio.coerceAtLeast(0.06f) else 0f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(SpoolColors.Accent)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniStat("$todayCount", "Today", SpoolColors.Text)
                    MiniStat("$deletedCount", "Deleted", SpoolColors.Red)
                    MiniStat("$mutedTodayCount", "Muted", SpoolColors.Accent)
                }
            }
        }

        item(key = "hdr_apps") {
            Text(
                text = "Apps",
                color = SpoolColors.Muted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 18.dp, top = 14.dp, bottom = 4.dp)
            )
        }

        if (appRules.isEmpty()) {
            item(key = "empty_apps") {
                EmptyStateView(
                    icon = Icons.Rounded.Schedule,
                    title = "Apps appear here as alerts arrive"
                )
            }
        } else {
            items(appRules, key = { it.packageName }) { rule ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleMute(rule.packageName, !rule.digestMuted)
                            }
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarBadge(label = rule.appLabel, seed = rule.packageName, size = 44.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.appLabel, color = SpoolColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text(
                                text = if (rule.digestMuted) "Muted to $timeLabel • ${rule.todayCount}" else "${rule.todayCount} today",
                                color = if (rule.digestMuted) SpoolColors.Accent else SpoolColors.Muted,
                                fontSize = 12.5.sp
                            )
                        }
                        Switch(
                            checked = rule.digestMuted,
                            onCheckedChange = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleMute(rule.packageName, it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = SpoolColors.AccentSoft,
                                checkedThumbColor = Color.White,
                                uncheckedTrackColor = SpoolColors.Surface2,
                                uncheckedBorderColor = SpoolColors.Dim
                            )
                        )
                    }
                    HorizontalDivider(
                        color = SpoolColors.LineSoft,
                        thickness = 0.7.dp,
                        modifier = Modifier.padding(start = 74.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStat(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(label, color = SpoolColors.Muted, fontSize = 11.sp)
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
