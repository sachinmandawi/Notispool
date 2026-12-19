package com.notispool.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.AppRuleCount
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.data.db.WatchKeywordEntity
import com.notispool.app.data.prefs.VaultSettings
import com.notispool.app.domain.CategoryClassifier
import com.notispool.app.ui.components.AppIconCircle
import com.notispool.app.ui.components.CountCircleBadge
import com.notispool.app.ui.components.CustomTimePickerDialog
import com.notispool.app.ui.components.SpoolEmptyState
import com.notispool.app.ui.components.SpoolSwitch
import com.notispool.app.ui.components.formatCompactTime
import com.notispool.app.ui.components.formatExactTime
import com.notispool.app.ui.components.formatTimeCountdown
import com.notispool.app.ui.theme.SpoolPaletteCurrent
import java.util.Calendar

data class DayBarStat(val label: String, val count: Int, val isToday: Boolean)
data class CategoryStat(val category: String, val count: Int)

private enum class DigestSection(val label: String) {
    BRIEFING("Briefing"),
    TRENDS("Trends"),
    WATCHLIST("Watchlist")
}

/**
 * Redesigned Digest screen built around 3 clean modes:
 * - Briefing: schedule ring, category mix bar, actual silenced alerts + quick mute controls
 * - Trends: interactive 7-day bar chart + top active apps
 * - Watchlist: keyword radar + matched alert feed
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
    categoryStats: List<CategoryStat>,
    mutedFeed: List<NotificationEntity>,
    matchedFeed: List<NotificationEntity>,
    enabledApps: List<ManagedAppItem>,
    keywords: List<WatchKeywordEntity>,
    settings: VaultSettings,
    onSetDigestTime: (hour24: Int, minute: Int) -> Unit,
    onToggleAppMute: (packageName: String, appLabel: String, muted: Boolean) -> Unit,
    onAddKeyword: (String) -> Unit,
    onRemoveKeyword: (String) -> Unit,
    onOpenAllFeed: () -> Unit,
    onOpenDeletedChats: () -> Unit,
    onOpenAppsTab: () -> Unit,
    onOpenAppHistory: (packageName: String, appLabel: String) -> Unit,
    onCopyText: (String) -> Unit,
    onMarkMutedRead: () -> Unit
) {
    val c = SpoolPaletteCurrent
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var section by remember { mutableStateOf(DigestSection.BRIEFING) }
    var showTimePicker by remember { mutableStateOf(false) }
    var newKeyword by remember { mutableStateOf("") }
    var selectedBarIdx by remember(weeklyBars) {
        mutableIntStateOf((weeklyBars.lastIndex).coerceAtLeast(0))
    }

    LaunchedEffect(section, mutedFeed.size) {
        if (section == DigestSection.BRIEFING && mutedFeed.any { !it.isRead }) {
            onMarkMutedRead()
        }
    }

    val timeLabel = formatExactTime(settings.digestHour, settings.digestMinute)
    val countdown = formatTimeCountdown(settings.digestHour, settings.digestMinute)
    val dayProgress = remember(settings.digestHour, settings.digestMinute) {
        computeCycleProgress(settings.digestHour, settings.digestMinute)
    }
    val maxBar = remember(weeklyBars) { (weeklyBars.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1) }
    val maxApp = remember(topApps) { (topApps.maxOfOrNull { it.todayCount } ?: 1).coerceAtLeast(1) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
    ) {
        // 1. Briefing Hero Card
        item(key = "briefing_hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surface)
                    .border(0.8.dp, c.lineSoft, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ScheduleProgressRing(
                        progress = dayProgress,
                        ringTrackColor = c.surface2,
                        ringFillColor = c.accent,
                        modifier = Modifier.clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showTimePicker = true
                        }
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (mutedTodayCount > 0) "$mutedTodayCount silenced today" else "Daily Briefing",
                            color = c.text,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Summary $countdown",
                            color = c.muted,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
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
                        Text(
                            text = timeLabel,
                            color = c.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surface2.copy(alpha = 0.7f))
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroStatCell("$todayCount", "Saved", c.text, Modifier.weight(1f), onOpenAllFeed)
                    HeroStatDivider()
                    HeroStatCell("$deletedCount", "Deleted", c.coral, Modifier.weight(1f), onOpenDeletedChats)
                    HeroStatDivider()
                    HeroStatCell("$mutedTodayCount", "Muted", c.mint, Modifier.weight(1f)) {
                        section = DigestSection.BRIEFING
                    }
                    HeroStatDivider()
                    HeroStatCell("$matchedCount", "Watched", c.amber, Modifier.weight(1f)) {
                        section = DigestSection.WATCHLIST
                    }
                }
            }
        }

        // 2. Clean 3-Mode Segmented Control
        item(key = "segmented_control") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clip(CircleShape)
                    .background(c.surface2)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DigestSection.entries.forEach { tabItem ->
                    val active = section == tabItem
                    val bg by animateColorAsState(if (active) c.pillActive else Color.Transparent, tween(170), label = "segBg")
                    val fg by animateColorAsState(if (active) c.accent else c.muted, tween(170), label = "segFg")
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(bg)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                section = tabItem
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tabItem.label,
                            color = fg,
                            fontSize = 12.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 3. Mode-Specific Content
        when (section) {
            DigestSection.BRIEFING -> {
                if (categoryStats.isNotEmpty()) {
                    item(key = "cat_mix") {
                        CategoryMixSection(stats = categoryStats)
                    }
                }

                if (mutedFeed.isNotEmpty()) {
                    item(key = "hdr_muted_feed") {
                        SectionLabel(
                            title = "Silenced today (${mutedFeed.size})",
                            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 4.dp)
                        )
                    }
                    items(mutedFeed, key = { "mf_${it.id}" }) { item ->
                        DigestAlertRow(
                            item = item,
                            timeStr = formatCompactTime(context, item.postedAt),
                            onClick = { onCopyText(item.text) }
                        )
                    }
                }

                item(key = "hdr_quick_mute") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionLabel(title = "Mute to digest")
                        Text(
                            text = "Manage apps",
                            color = c.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable(onClick = onOpenAppsTab)
                        )
                    }
                }

                if (enabledApps.isEmpty()) {
                    item(key = "no_enabled_apps") {
                        SpoolEmptyState(
                            icon = Icons.Rounded.Apps,
                            title = "No apps enabled yet",
                            subtitle = "Turn on apps in Apps tab to include or mute them here.",
                            actionLabel = "Open Apps",
                            onAction = onOpenAppsTab
                        )
                    }
                } else {
                    items(enabledApps, key = { "qm_${it.packageName}" }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleAppMute(app.packageName, app.appLabel, !app.digestMuted) }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconCircle(packageName = app.packageName, label = app.appLabel, size = 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appLabel,
                                    color = c.text,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (app.digestMuted) "Bundled until $timeLabel" else "Live notifications",
                                    color = if (app.digestMuted) c.mint else c.muted,
                                    fontSize = 12.sp
                                )
                            }
                            SpoolSwitch(
                                checked = app.digestMuted,
                                onCheckedChange = { onToggleAppMute(app.packageName, app.appLabel, it) }
                            )
                        }
                        HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp, modifier = Modifier.padding(start = 70.dp))
                    }
                }
            }

            DigestSection.TRENDS -> {
                item(key = "weekly_chart") {
                    val activeBar = weeklyBars.getOrNull(selectedBarIdx)
                    val weekTotal = remember(weeklyBars) { weeklyBars.sumOf { it.count } }
                    val avgPerDay = remember(weekTotal) { (weekTotal / 7f) }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.surface)
                            .border(0.8.dp, c.lineSoft, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("7-day activity", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = String.format(java.util.Locale.US, "%.1f avg/day • %d total", avgPerDay, weekTotal),
                                    color = c.muted,
                                    fontSize = 12.sp
                                )
                            }
                            if (activeBar != null) {
                                Text(
                                    text = "${activeBar.label}: ${activeBar.count}",
                                    color = c.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(c.pillActive)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            weeklyBars.forEachIndexed { idx, bar ->
                                val isSelected = idx == selectedBarIdx
                                val ratio = (bar.count.toFloat() / maxBar.toFloat()).coerceIn(0f, 1f)
                                val barHeight = if (bar.count == 0) 5.dp else (68f * ratio).dp.coerceAtLeast(10.dp)
                                val barColor = when {
                                    isSelected -> c.accent
                                    bar.isToday -> c.mint.copy(alpha = 0.7f)
                                    else -> c.surface2
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedBarIdx = idx
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    if (bar.count > 0) {
                                        Text(
                                            text = if (bar.count > 99) "99+" else "${bar.count}",
                                            color = if (isSelected) c.accent else c.muted,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(4.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(20.dp)
                                            .height(barHeight)
                                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                            .background(barColor)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = bar.label,
                                        color = if (isSelected) c.accent else c.dim,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "hdr_top_apps") {
                    SectionLabel(
                        title = "Most active today",
                        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 6.dp)
                    )
                }

                if (topApps.isEmpty()) {
                    item(key = "no_top_apps") {
                        SpoolEmptyState(
                            icon = Icons.Rounded.NotificationsOff,
                            title = "No activity recorded today"
                        )
                    }
                } else {
                    items(topApps, key = { "top_${it.packageName}" }) { app ->
                        val ratio = (app.todayCount.toFloat() / maxApp.toFloat()).coerceIn(0.08f, 1f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAppHistory(app.packageName, app.appLabel) }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconCircle(packageName = app.packageName, label = app.appLabel, size = 42.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appLabel,
                                    color = c.text,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(c.surface2)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(if (app.digestMuted) c.mint else c.accent)
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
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

            DigestSection.WATCHLIST -> {
                item(key = "watch_composer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.surface)
                            .border(0.8.dp, c.lineSoft, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text("Keyword radar", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text("Get instant priority alerts even when an app is muted.", color = c.muted, fontSize = 12.sp)
                        Spacer(Modifier.height(12.dp))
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
                                    Text("e.g. refund, parcel, interview", color = c.dim, fontSize = 13.5.sp)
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
                            Spacer(Modifier.height(12.dp))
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
                }

                item(key = "hdr_matched") {
                    SectionLabel(
                        title = "Matched alerts (${matchedFeed.size})",
                        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp)
                    )
                }

                if (matchedFeed.isEmpty()) {
                    item(key = "no_matched") {
                        SpoolEmptyState(
                            icon = Icons.Rounded.Radar,
                            title = if (keywords.isEmpty()) "No keywords added" else "No matches yet",
                            subtitle = "Alerts matching your watched words appear here."
                        )
                    }
                } else {
                    items(matchedFeed, key = { "mw_${it.id}" }) { item ->
                        DigestAlertRow(
                            item = item,
                            timeStr = formatCompactTime(context, item.postedAt),
                            onClick = { onCopyText(item.text) }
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

@Composable
private fun ScheduleProgressRing(
    progress: Float,
    ringTrackColor: Color,
    ringFillColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(46.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(46.dp)) {
            val strokePx = 4.dp.toPx()
            drawArc(
                color = ringTrackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringFillColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0.05f, 1f),
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Icon(
            Icons.Rounded.Schedule,
            contentDescription = null,
            tint = ringFillColor,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun HeroStatCell(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val c = SpoolPaletteCurrent
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(label, color = c.muted, fontSize = 11.sp)
    }
}

@Composable
private fun HeroStatDivider() {
    val c = SpoolPaletteCurrent
    Box(modifier = Modifier.width(1.dp).height(24.dp).background(c.line))
}

@Composable
private fun SectionLabel(title: String, modifier: Modifier = Modifier) {
    val c = SpoolPaletteCurrent
    Text(
        text = title,
        color = c.muted,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryMixSection(stats: List<CategoryStat>) {
    val c = SpoolPaletteCurrent
    val total = remember(stats) { stats.sumOf { it.count }.coerceAtLeast(1) }

    fun colorFor(cat: String): Pair<String, Color> = when (cat) {
        CategoryClassifier.CHAT -> "Chats" to c.accent
        CategoryClassifier.FINANCE -> "Finance" to c.cyan
        CategoryClassifier.SOCIAL -> "Social" to c.violet
        CategoryClassifier.PROMO -> "Promo" to c.amber
        else -> "Other" to c.muted
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .border(0.8.dp, c.lineSoft, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text("Today's mix", color = c.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(c.surface2),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            stats.forEach { stat ->
                val (_, col) = colorFor(stat.category)
                val w = (stat.count.toFloat() / total.toFloat()).coerceAtLeast(0.04f)
                Box(
                    modifier = Modifier
                        .weight(w)
                        .height(6.dp)
                        .background(col)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            stats.forEach { stat ->
                val (label, col) = colorFor(stat.category)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(col))
                    Spacer(Modifier.width(5.dp))
                    Text("$label ${stat.count}", color = c.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun DigestAlertRow(
    item: NotificationEntity,
    timeStr: String,
    onClick: () -> Unit
) {
    val c = SpoolPaletteCurrent
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconCircle(packageName = item.packageName, label = item.appLabel, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title,
                        color = c.text,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(timeStr, color = c.muted, fontSize = 11.sp)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.text,
                    color = c.muted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp, modifier = Modifier.padding(start = 70.dp))
    }
}

private fun computeCycleProgress(targetHour: Int, targetMinute: Int): Float {
    val now = Calendar.getInstance()
    val next = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, targetHour)
        set(Calendar.MINUTE, targetMinute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
    }
    val remainingMs = (next.timeInMillis - now.timeInMillis).coerceIn(0L, 86_400_000L)
    return (1f - (remainingMs.toFloat() / 86_400_000f)).coerceIn(0.05f, 1f)
}
