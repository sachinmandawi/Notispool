package com.notispool.app.ui.components

import android.content.Context
import android.text.format.DateUtils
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
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val avatarPalette = listOf(
    Color(0xFF1A3A32) to SpoolColors.Accent,
    Color(0xFF183142) to SpoolColors.Blue,
    Color(0xFF3A1E2F) to SpoolColors.Pink,
    Color(0xFF282140) to SpoolColors.Purple,
    Color(0xFF352815) to SpoolColors.Amber,
    Color(0xFF3B1E22) to SpoolColors.Red
)

fun formatCompactTime(context: Context, epochMs: Long): String {
    val cal = Calendar.getInstance()
    val todayYear = cal.get(Calendar.YEAR)
    val todayDay = cal.get(Calendar.DAY_OF_YEAR)

    cal.timeInMillis = epochMs
    val itemYear = cal.get(Calendar.YEAR)
    val itemDay = cal.get(Calendar.DAY_OF_YEAR)

    return when {
        itemYear == todayYear && itemDay == todayDay ->
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(epochMs))
        itemYear == todayYear && itemDay == todayDay - 1 -> "Yesterday"
        else -> DateUtils.formatDateTime(
            context,
            epochMs,
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NUMERIC_DATE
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
        itemYear == todayYear && itemDay == todayDay -> "Today"
        itemYear == todayYear && itemDay == todayDay - 1 -> "Yesterday"
        else -> DateUtils.formatDateTime(
            context,
            epochMs,
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
        )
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
fun SpoolLogoMark(size: Dp = 44.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF13242B))
            .border(1.dp, SpoolColors.Accent.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.56f)) {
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
    size: Dp = 48.dp,
    appTag: String? = null
) {
    val (bg, fg) = avatarPalette[abs(seed.hashCode()) % avatarPalette.size]
    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initialsOf(label),
                color = fg,
                fontSize = if (size >= 46.dp) 16.sp else 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (!appTag.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(fg)
                    .border(2.dp, SpoolColors.Bg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = appTag.take(1).uppercase(),
                    color = Color(0xFF06130E),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

/**
 * Clean WhatsApp-inspired top bar: bold brand title + Search + 3-dot (Settings).
 * Live pill & lock button intentionally removed for an uncluttered header.
 */
@Composable
fun SpoolTopBar(
    title: String = "Notispool",
    onSearchClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SpoolColors.Bar)
            .padding(start = 18.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = SpoolColors.Text,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSearchClick()
            }) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = SpoolColors.Text,
                    modifier = Modifier.size(23.dp)
                )
            }
            IconButton(onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onMenuClick()
            }) {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = "Settings",
                    tint = SpoolColors.Text,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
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
            .padding(horizontal = 14.dp)
            .padding(top = 2.dp, bottom = 8.dp)
            .clip(CircleShape)
            .background(SpoolColors.Surface2)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = SpoolColors.Muted, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text("Search...", color = SpoolColors.Muted, fontSize = 14.5.sp)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = SpoolColors.Text, fontSize = 14.5.sp),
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
                contentDescription = "Clear",
                tint = SpoolColors.Muted,
                modifier = Modifier
                    .size(18.dp)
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
            .padding(horizontal = 14.dp)
            .padding(top = 2.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            VaultFilter.ALL to "All",
            VaultFilter.DELETED to "Deleted",
            VaultFilter.STARRED to "Starred"
        ).forEach { (filter, label) ->
            val active = filter == selected
            val bg by animateColorAsState(
                if (active) SpoolColors.PillActive else SpoolColors.Surface2,
                animationSpec = tween(160),
                label = "chipBg"
            )
            val fg by animateColorAsState(
                if (active) SpoolColors.Accent else SpoolColors.Muted,
                animationSpec = tween(160),
                label = "chipFg"
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(bg)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(filter)
                    }
                    .padding(horizontal = 15.dp, vertical = 7.dp)
            ) {
                Text(
                    text = label,
                    color = fg,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun DeletedBadge(text: String = "DELETED") {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(SpoolColors.Red.copy(alpha = 0.16f))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            color = SpoolColors.Red,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp
        )
    }
}

@Composable
fun ChatBubbleContainer(
    isDeleted: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
    val bg = if (isDeleted) Color(0xFF28171B) else SpoolColors.Bubble
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
    ) {
        if (isDeleted) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = Stroke(
                    width = 1.1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
                )
                drawRoundRect(
                    color = SpoolColors.Red.copy(alpha = 0.65f),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = stroke
                )
            }
        }
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            content()
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    actionLabel: String? = null,
    actionTint: Color = SpoolColors.Accent,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(SpoolColors.Surface2),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = SpoolColors.Muted, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = SpoolColors.Muted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SpoolColors.PillActive)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                Text(actionLabel, color = actionTint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * Clean WhatsApp-inspired bottom navigation bar with active green pill behind icon.
 */
@Composable
fun SpoolBottomNavBar(
    selected: VaultTab,
    deletedBadgeCount: Int,
    mutedBadgeCount: Int,
    onSelect: (VaultTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SpoolColors.NavBar)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = SpoolColors.LineSoft, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTabItem(
                label = "Chats",
                icon = if (selected == VaultTab.CHATS) Icons.Rounded.Chat else Icons.Rounded.ChatBubbleOutline,
                active = selected == VaultTab.CHATS,
                badgeColor = if (deletedBadgeCount > 0) SpoolColors.Red else null,
                badgeText = if (deletedBadgeCount > 9) "9+" else if (deletedBadgeCount > 0) "$deletedBadgeCount" else null,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(VaultTab.CHATS)
                }
            )
            NavTabItem(
                label = "Feed",
                icon = if (selected == VaultTab.FEED) Icons.Rounded.Notifications else Icons.Rounded.NotificationsNone,
                active = selected == VaultTab.FEED,
                badgeColor = null,
                badgeText = null,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(VaultTab.FEED)
                }
            )
            NavTabItem(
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

@Composable
private fun NavTabItem(
    label: String,
    icon: ImageVector,
    active: Boolean,
    badgeColor: Color?,
    badgeText: String?,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val pillBg by animateColorAsState(
        targetValue = if (active) SpoolColors.PillActive else Color.Transparent,
        animationSpec = tween(180),
        label = "navPill"
    )
    val iconTint by animateColorAsState(
        targetValue = if (active) SpoolColors.Accent else SpoolColors.Text.copy(alpha = 0.78f),
        animationSpec = tween(160),
        label = "navIcon"
    )

    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .width(62.dp)
                    .height(32.dp)
                    .clip(CircleShape)
                    .background(pillBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(21.dp))
            }
            if (badgeColor != null && badgeText != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-10).dp, y = (-2).dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        color = Color(0xFF04140B),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = if (active) SpoolColors.Text else SpoolColors.Muted,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
        )
    }
}
