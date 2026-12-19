package com.notispool.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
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
import com.notispool.app.ui.components.AppIconTile
import com.notispool.app.ui.components.CustomTimePickerDialog
import com.notispool.app.ui.components.formatExactTime
import com.notispool.app.ui.components.formatTimeCountdown
import com.notispool.app.ui.theme.SpoolPaletteCurrent

data class DayBarStat(val label: String, val count: Int, val isToday: Boolean)

/**
 * Advanced Digest & Insights screen:
 * Custom Exact Time hero card + 7-Day Activity Chart + Top Apps breakdown + Keyword Watchlist.
 */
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
    val maxApp = remember(topApps) { (topApps.maxOfOrNull { it.todayCount } ?: 1).coerceAtLeast(1) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Digest Card (only custom exact time picker)
        item(key = "hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(listOf(c.accent, c.violet))
                    )
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DAILY DIGEST",
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showTimePicker = true
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = timeLabel,
                            color = androidx.compose.ui.graphics.Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "$mutedTodayCount silenced",
                    color = androidx.compose.ui.graphics.Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp
                )
                Text(
                    text = "Next summary $countdown • $todayCount saved • $deletedCount deleted",
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp
                )
            }
        }

        // 7-Day Activity Chart
        item(key = "chart") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.surface)
                    .border(1.dp, c.line, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("7-Day Activity", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("$matchedCount watched", color = c.amber, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(14.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                ) {
                    val count = weeklyBars.size.coerceAtLeast(1)
                    val slotW = size.width / count
                    val barW = slotW * 0.48f
                    weeklyBars.forEachIndexed { i, bar ->
                        val ratio = (bar.count.toFloat() / maxBar.toFloat()).coerceIn(0f, 1f)
                        val barH = if (bar.count == 0) 6.dp.toPx() else (size.height * ratio).coerceAtLeast(10.dp.toPx())
                        val x = i * slotW + (slotW - barW) / 2f
                        val y = size.height - barH
                        drawRoundRect(
                            color = if (bar.isToday) c.accent else c.surface2,
                            topLeft = Offset(x, y),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    weeklyBars.forEach { bar ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = bar.label,
                                color = if (bar.isToday) c.accent else c.dim,
                                fontSize = 10.sp,
                                fontWeight = if (bar.isToday) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Keyword Watchlist Card
        item(key = "watchlist") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.surface)
                    .border(1.dp, c.line, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Text("Keyword Watchlist", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Instant priority alert even if the app is muted", color = c.muted, fontSize = 11.5.sp)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(13.dp))
                            .background(c.surface2)
                            .border(1.dp, c.line, RoundedCornerShape(13.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (newKeyword.isEmpty()) {
                            Text("e.g. interview, refund, parcel", color = c.dim, fontSize = 13.sp)
                        }
                        BasicTextField(
                            value = newKeyword,
                            onValueChange = { newKeyword = it },
                            singleLine = true,
                            textStyle = TextStyle(color = c.text, fontSize = 13.sp),
                            cursorBrush = SolidColor(c.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(c.accent)
                            .clickable {
                                if (newKeyword.trim().length >= 2) {
                                    onAddKeyword(newKeyword)
                                    newKeyword = ""
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add keyword", tint = c.onAccent, modifier = Modifier.size(20.dp))
                    }
                }
                if (keywords.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        keywords.forEach { kw ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(c.amber.copy(alpha = 0.14f))
                                    .border(1.dp, c.amber.copy(alpha = 0.35f), RoundedCornerShape(11.dp))
                                    .clickable { onRemoveKeyword(kw.keyword) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(kw.keyword, color = c.amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(5.dp))
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = c.amber, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }
        }

        // Top Noisy Apps Breakdown
        if (topApps.isNotEmpty()) {
            item(key = "top_apps") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(c.surface)
                        .border(1.dp, c.line, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Top Active Apps Today", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    topApps.forEach { app ->
                        val ratio = (app.todayCount.toFloat() / maxApp.toFloat()).coerceIn(0.05f, 1f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAppHistory(app.packageName, app.appLabel) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconTile(packageName = app.packageName, label = app.appLabel, size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(app.appLabel, color = c.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${app.todayCount}", color = c.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(c.surface2)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .height(5.dp)
                                            .clip(CircleShape)
                                            .background(if (app.digestMuted) c.mint else c.accent)
                                    )
                                }
                            }
                        }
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
