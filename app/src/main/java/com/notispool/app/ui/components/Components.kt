package com.notispool.app.ui.components

import android.content.Context
import android.text.format.DateUtils
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.ui.VaultFilter
import com.notispool.app.ui.VaultTab
import com.notispool.app.ui.theme.SpoolColors
import java.util.Calendar
import kotlin.math.abs

private val avatarPalette = listOf(
    Color(0xFF132C22) to SpoolColors.Accent,
    Color(0xFF132433) to SpoolColors.Blue,
    Color(0xFF2D1626) to SpoolColors.Pink,
    Color(0xFF211B33) to SpoolColors.Purple,
    Color(0xFF282012) to SpoolColors.Amber,
    Color(0xFF2E1819) to SpoolColors.Red
)

fun formatCompactTime(context: Context, epochMs: Long): String {
    val now = System.currentTimeMillis()
    val diff = (now - epochMs).coerceAtLeast(0L)
    return when {
        diff < 60_000L -> "now"
        diff < 3_600_000L -> "${diff / 60_000L}m"
        diff < 86_400_000L -> "${diff / 3_600_000L}h"
        else -> DateUtils.formatDateTime(
            context,
            epochMs,
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
        )
    }
}

fun formatDayHeader(context: Context, epochMs: Long): String {
    val cal = Calendar.getInstance()
    val todayYear = cal.get(Calendar.YEAR)
    val todayDay = cal.get(Calendar.DAY_OF_YEAR)

    cal.timeInMillis = epochMs
    val itemYear = cal.get(Calendar.YEAR)
    val itemDay = cal.get(Calendar.DAY_OF_YEAR)

    return when {
        itemYear == todayYear && itemDay == todayDay -> "TODAY"
        itemYear == todayYear && itemDay == todayDay - 1 -> "YESTERDAY"
        else -> DateUtils.formatDateTime(
            context,
            epochMs,
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
        ).uppercase()
    }
}

fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

@Composable
fun SpoolLogoMark(size: Dp = 32.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(Color(0xFF0E131B))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(SpoolColors.Accent.copy(alpha = 0.55f), SpoolColors.Blue.copy(alpha = 0.45f))
                ),
                RoundedCornerShape(size * 0.32f)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.62f)) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.14f, h * 0.80f)
                lineTo(w * 0.14f, h * 0.28f)
                cubicTo(w * 0.14f, h * 0.10f, w * 0.34f, h * 0.08f, w * 0.45f, h * 0.22f)
                lineTo(w * 0.56f, h * 0.38f)
                cubicTo(w * 0.68f, h * 0.54f, w * 0.86f, h * 0.48f, w * 0.86f, h * 0.30f)
                lineTo(w * 0.86f, h * 0.18f)
            }
            drawPath(
                path = path,
                brush = Brush.linearGradient(listOf(SpoolColors.Accent, SpoolColors.Blue)),
                style = Stroke(width = w * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawCircle(
                color = SpoolColors.Accent,
                radius = w * 0.11f,
                center = Offset(w * 0.86f, h * 0.78f)
            )
        }
    }
}

@Composable
fun AvatarBadge(
    label: String,
    seed: String,
    size: Dp = 42.dp,
    appTag: String? = null
) {
    val (bg, fg) = avatarPalette[abs(seed.hashCode()) % avatarPalette.size]
    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(14.dp))
                .background(bg)
                .border(1.dp, fg.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initialsOf(label),
                color = fg,
                fontSize = if (size >= 40.dp) 13.5.sp else 11.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        if (!appTag.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(fg)
                    .border(2.dp, SpoolColors.Surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = appTag.take(1).uppercase(),
                    color = Color.Black,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
fun SpoolTopBar(
    permEnabled: Boolean,
    listenerConnected: Boolean,
    onStatusClick: () -> Unit,
    onSearchClick: () -> Unit,
    onLockClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "alpha"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SpoolLogoMark(32.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Notispool",
                color = SpoolColors.Text,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp
            )
            Spacer(Modifier.width(10.dp))
            val (pillText, pillColor, shouldPulse) = when {
                permEnabled && listenerConnected -> Triple("LIVE", SpoolColors.Accent, true)
                permEnabled -> Triple("WAIT", SpoolColors.Amber, true)
                else -> Triple("OFF", SpoolColors.Red, false)
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(pillColor.copy(alpha = 0.12f))
                    .border(1.dp, pillColor.copy(alpha = 0.34f), CircleShape)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onStatusClick()
                    }
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .alpha(if (shouldPulse) pulse else 1f)
                        .clip(CircleShape)
                        .background(pillColor)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = pillText,
                    color = pillColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallIconButton(Icons.Rounded.Search, "Search") {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSearchClick()
            }
            SmallIconButton(Icons.Rounded.Lock, "Lock") {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onLockClick()
            }
        }
    }
}

@Composable
fun SmallIconButton(icon: ImageVector, contentDesc: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SpoolColors.Surface2)
            .border(1.dp, SpoolColors.Line, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDesc, tint = SpoolColors.Text, modifier = Modifier.size(17.dp))
    }
}

@Composable
fun SpoolSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(SpoolColors.Surface)
            .border(1.dp, SpoolColors.LineBright, RoundedCornerShape(15.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = SpoolColors.Muted, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text("Search sender, app, or text...", color = SpoolColors.Dim, fontSize = 13.sp)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = SpoolColors.Text, fontSize = 13.sp),
                cursorBrush = SolidColor(SpoolColors.Accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        }
        if (query.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Clear search",
                tint = SpoolColors.Muted,
                modifier = Modifier
                    .size(17.dp)
                    .clickable(onClick = onClear)
            )
        }
    }
}

@Composable
fun FilterChipsRow(selected: VaultFilter, onSelect: (VaultFilter) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            VaultFilter.ALL to "All",
            VaultFilter.DELETED to "Deleted",
            VaultFilter.STARRED to "Starred"
        ).forEach { (filter, label) ->
            val active = filter == selected
            val bg by animateColorAsState(
                if (active) SpoolColors.Text else SpoolColors.Surface,
                label = "chipBg"
            )
            val fg by animateColorAsState(
                if (active) Color.Black else SpoolColors.Muted,
                label = "chipFg"
            )
            val borderCol = if (active) SpoolColors.Text else if (filter == VaultFilter.DELETED) {
                SpoolColors.Red.copy(alpha = 0.28f)
            } else {
                SpoolColors.Line
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(bg)
                    .border(1.dp, borderCol, CircleShape)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(filter)
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = label,
                    color = fg,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun StatTile(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        modifier = modifier.then(
            if (onClick != null) {
                Modifier.clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            } else {
                Modifier
            }
        ),
        color = SpoolColors.Surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, valueColor.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = valueColor, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp)
            Spacer(Modifier.height(2.dp))
            Text(label, color = SpoolColors.Muted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
        }
    }
}

@Composable
fun DeletedBadge(text: String = "DELETED") {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(SpoolColors.Red.copy(alpha = 0.15f))
            .border(1.dp, SpoolColors.Red.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            color = SpoolColors.Red,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp
        )
    }
}

@Composable
fun DashedBubbleContainer(
    isDeleted: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 6.dp)
    val bg = if (isDeleted) SpoolColors.Red.copy(alpha = 0.08f) else SpoolColors.Surface2
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
    ) {
        if (isDeleted) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
                drawRoundRect(
                    color = SpoolColors.Red.copy(alpha = 0.6f),
                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                    style = stroke
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(1.dp, SpoolColors.Line, shape)
            )
        }
        Box(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
            content()
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    actionLabel: String? = null,
    actionTint: Color = SpoolColors.Blue,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 52.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SpoolColors.Surface)
                .border(1.dp, SpoolColors.Line, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = SpoolColors.Muted, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = SpoolColors.Muted, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(actionTint.copy(alpha = 0.12f))
                    .border(1.dp, actionTint.copy(alpha = 0.35f), CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(actionLabel, color = actionTint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FloatingSpoolDock(
    selected: VaultTab,
    deletedBadgeCount: Int,
    mutedBadgeCount: Int,
    onSelect: (VaultTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val dockShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 18.dp,
                    shape = dockShape,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(dockShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF5151923), Color(0xF50B0D12))
                    )
                )
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(SpoolColors.LineBright, SpoolColors.LineSoft)
                    ),
                    dockShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DockTabItem(
                    label = "Chats",
                    icon = Icons.Rounded.ChatBubbleOutline,
                    active = selected == VaultTab.CHATS,
                    badgeColor = if (deletedBadgeCount > 0) SpoolColors.Red else null,
                    badgeText = if (deletedBadgeCount > 9) "9+" else if (deletedBadgeCount > 0) "$deletedBadgeCount" else null,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(VaultTab.CHATS)
                    }
                )
                DockTabItem(
                    label = "Feed",
                    icon = Icons.Rounded.NotificationsNone,
                    active = selected == VaultTab.FEED,
                    badgeColor = null,
                    badgeText = null,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(VaultTab.FEED)
                    }
                )
                DockTabItem(
                    label = "Digest",
                    icon = Icons.Rounded.Schedule,
                    active = selected == VaultTab.DIGEST,
                    badgeColor = if (mutedBadgeCount > 0) SpoolColors.Accent else null,
                    badgeText = if (mutedBadgeCount > 9) "9+" else if (mutedBadgeCount > 0) "$mutedBadgeCount" else null,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(VaultTab.DIGEST)
                    }
                )
            }
        }
    }
}

@Composable
private fun DockTabItem(
    label: String,
    icon: ImageVector,
    active: Boolean,
    badgeColor: Color?,
    badgeText: String?,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (active) 1f else 0.94f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dockScale"
    )
    val pillBg by animateColorAsState(
        targetValue = if (active) SpoolColors.Accent.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(220),
        label = "dockBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (active) SpoolColors.Accent else SpoolColors.Muted,
        animationSpec = tween(200),
        label = "dockTint"
    )
    val textTint by animateColorAsState(
        targetValue = if (active) SpoolColors.Text else SpoolColors.Muted,
        animationSpec = tween(200),
        label = "dockText"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(22.dp))
            .background(pillBg)
            .then(
                if (active) {
                    Modifier.border(1.dp, SpoolColors.Accent.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(20.dp))
                if (badgeColor != null && badgeText != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 9.dp, y = (-4).dp)
                            .clip(CircleShape)
                            .background(badgeColor)
                            .padding(horizontal = 4.dp, vertical = 0.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badgeText,
                            color = Color.Black,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                color = textTint,
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 0.1.sp
            )
        }
    }
}
