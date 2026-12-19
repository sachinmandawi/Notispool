package com.notispool.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.AppRuleCount
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.ui.components.AppIconAvatar
import com.notispool.app.ui.components.ChoicePickerDialog
import com.notispool.app.ui.components.EmptyStateView
import com.notispool.app.ui.components.SpoolSwitch
import com.notispool.app.ui.components.formatDigestHour
import com.notispool.app.ui.theme.SpoolColors

/**
 * Clean Digest screen: zero duplicate counters, real app icons, crisp SpoolSwitch toggles,
 * and an interactive Digest Time picker dialog.
 */
@Composable
fun DigestScreen(
    todayCount: Int,
    deletedCount: Int,
    mutedTodayCount: Int,
    appRules: List<AppRuleCount>,
    settings: VaultSettings,
    onToggleMute: (String, Boolean) -> Unit,
    onSetDigestHour: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val timeLabel = formatDigestHour(settings.digestHour)
    var showTimePicker by remember { mutableStateOf(false) }

    val targetRatio = if (todayCount > 0) (mutedTodayCount.toFloat() / todayCount.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedRatio by animateFloatAsState(
        targetValue = if (mutedTodayCount > 0) targetRatio.coerceAtLeast(0.05f) else 0f,
        animationSpec = tween(320),
        label = "digestBar"
    )
    val mutedAppsCount = remember(appRules) { appRules.count { it.digestMuted } }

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
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (deletedCount > 0) {
                                "$todayCount saved today • $deletedCount deleted"
                            } else {
                                "$todayCount saved today"
                            },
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
                                showTimePicker = true
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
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
                            .fillMaxWidth(animatedRatio)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(SpoolColors.Accent)
                    )
                }
            }
        }

        item(key = "hdr_apps") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Apps",
                    color = SpoolColors.Muted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (mutedAppsCount > 0) {
                    Text(
                        text = "$mutedAppsCount bundled",
                        color = SpoolColors.Accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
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
                        AppIconAvatar(
                            packageName = rule.packageName,
                            label = rule.appLabel,
                            size = 44.dp
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rule.appLabel,
                                color = SpoolColors.Text,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (rule.digestMuted) {
                                    "Muted until $timeLabel • ${rule.todayCount}"
                                } else {
                                    "${rule.todayCount} today"
                                },
                                color = if (rule.digestMuted) SpoolColors.Accent else SpoolColors.Muted,
                                fontSize = 12.5.sp
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        SpoolSwitch(
                            checked = rule.digestMuted,
                            onCheckedChange = { onToggleMute(rule.packageName, it) }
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

    if (showTimePicker) {
        ChoicePickerDialog(
            title = "Digest delivery time",
            options = listOf(9, 13, 18, 20, 21, 22).map { it to formatDigestHour(it) },
            selected = settings.digestHour,
            onSelect = onSetDigestHour,
            onDismiss = { showTimePicker = false }
        )
    }
}
