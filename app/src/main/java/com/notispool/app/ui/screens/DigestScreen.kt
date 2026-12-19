package com.notispool.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.AppRuleCount
import com.notispool.app.data.db.WatchKeywordEntity
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.ui.components.AppIconCircle
import com.notispool.app.ui.components.CountCircleBadge
import com.notispool.app.ui.components.CustomTimePickerDialog
import com.notispool.app.ui.components.formatExactTime
import com.notispool.app.ui.components.formatTimeCountdown
import com.notispool.app.ui.theme.SpoolPaletteCurrent

data class DayBarStat(val label: String, val count: Int, val isToday: Boolean)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DigestScreen(
    todayCount: Int,
    deletedCount: Int,
    mutedTodayCount: Int,
    matchedCount: Int,
    weeklyBars: List<DayBarStat>,
    topApps: List<AppRuleCount>,
    keywords: List<WatchKeywordEntity>,
    settings: VaultSettings,
    onSetDigestTime: (hour24: Int, minute: Int) -> Unit,
    onAddKeyword: (String) -> Unit,
    onRemoveKeyword: (String) -> Unit,
    onOpenAppHistory: (packageName: String, appLabel: String) -> Unit
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current
    var showTimePicker by remember { mutableStateOf(false) }
    var newKeyword by remember { mutableStateOf("") }

    val timeLabel = formatExactTime(settings.digestHour, settings.digestMinute)
    val countdown = formatTimeCountdown(settings.digestHour, settings.digestMinute)
    val maxBar = remember(weeklyBars) { (weeklyBars.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp)
    ) {
        // Clean flat summary card
        item(key = "hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.surface2)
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
                            color = c.text,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Next summary $countdown • $todayCount saved • $deletedCount del",
                            color = c.muted,
                            fontSize = 12.5.sp
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.pillActive)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showTimePicker = true
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = c.accent, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(timeLabel, color = c.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Clean 7-Day Activity Section
        item(key = "chart") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Last 7 days", color = c.muted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("$matchedCount watched", color = c.amber, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(12.dp))
                Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                    val count = weeklyBars.size.coerceAtLeast(1)
                    val slotW = size.width / count
                    val barW = slotW * 0.42f
                    weeklyBars.forEachIndexed { i, bar ->
                        val ratio = (bar.count.toFloat() / maxBar.toFloat()).coerceIn(0f, 1f)
                        val barH = if (bar.count == 0) 5.dp.toPx() else (size.height * ratio).coerceAtLeast(9.dp.toPx())
                        drawRoundRect(
                            color = if (bar.isToday) c.accent else c.surface2,
                            topLeft = Offset(i * slotW + (slotW - barW) / 2f, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    weeklyBars.forEach { bar ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(
                                text = bar.label,
                                color = if (bar.isToday) c.accent else c.dim,
                                fontSize = 10.5.sp,
                                fontWeight = if (bar.isToday) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.8.dp)
        }

        // Clean Keyword Watchlist
        item(key = "watchlist") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Text("Keyword watchlist", color = c.muted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(c.surface2)
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        if (newKeyword.isEmpty()) {
                            Text("Add word (e.g. refund, parcel)", color = c.dim, fontSize = 13.5.sp)
                        }
                        BasicTextField(
                            value = newKeyword,
                            onValueChange = { newKeyword = it },
                            singleLine = true,
                            textStyle = TextStyle(color = c.text, fontSize = 13.5.sp),
                            cursorBrush = SolidColor(c.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(c.accent)
                            .clickable {
                                if (newKeyword.trim().length >= 2) {
                                    onAddKeyword(newKeyword)
                                    newKeyword = ""
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add", tint = c.onAccent, modifier = Modifier.size(20.dp))
                    }
                }
                if (keywords.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        keywords.forEach { kw ->
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.pillActive)
                                    .clickable { onRemoveKeyword(kw.keyword) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(kw.keyword, color = c.accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.width(5.dp))
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = c.accent, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.8.dp)
        }

        if (topApps.isNotEmpty()) {
            item(key = "hdr_top") {
                Text(
                    text = "Top active today",
                    color = c.muted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 18.dp, top = 14.dp, bottom = 6.dp)
                )
            }
            topApps.forEach { app ->
                item(key = "top_${app.packageName}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAppHistory(app.packageName, app.appLabel) }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconCircle(packageName = app.packageName, label = app.appLabel, size = 40.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = app.appLabel,
                            color = c.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        CountCircleBadge(
                            count = app.todayCount,
                            backgroundColor = if (app.digestMuted) c.mint else c.accent,
                            contentColor = c.onAccent,
                            size = 24.dp
                        )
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
}
