package com.notispool.app.ui.components

import android.content.Context
import android.text.format.DateUtils
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.notispool.app.data.prefs.ThemeMode
import com.notispool.app.domain.CategoryClassifier
import com.notispool.app.ui.VaultFilter
import com.notispool.app.ui.VaultTab
import com.notispool.app.ui.theme.SpoolPaletteCurrent
import com.notispool.app.util.AppIconCache
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val tagSeeds = listOf(
    Color(0xFF7080FF),
    Color(0xFF2ED5A8),
    Color(0xFFFFB84D),
    Color(0xFFFF5D73),
    Color(0xFF3EC6FF),
    Color(0xFFA78BFA)
)

fun accentForSeed(seed: String): Color =
    tagSeeds[abs(seed.hashCode()) % tagSeeds.size]

fun formatExactTime(hour24: Int, minute: Int): String {
    val amPm = if (hour24 < 12) "AM" else "PM"
    val h12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.US, "%d:%02d %s", h12, minute, amPm)
}

fun formatTimeCountdown(hour24: Int, minute: Int): String {
    val now = Calendar.getInstance()
    val next = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour24)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
    }
    val diffMin = ((next.timeInMillis - now.timeInMillis) / 60_000L).coerceAtLeast(1L)
    val h = diffMin / 60L
    val m = diffMin % 60L
    return when {
        h == 0L -> "in ${m}m"
        m == 0L -> "in ${h}h"
        else -> "in ${h}h ${m}m"
    }
}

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
fun rememberAppIcon(packageName: String?): ImageBitmap? {
    val context = LocalContext.current
    var bitmap by remember(packageName) {
        mutableStateOf(packageName?.let { AppIconCache.getCached(it) })
    }
    LaunchedEffect(packageName) {
        if (!packageName.isNullOrBlank() && bitmap == null) {
            bitmap = AppIconCache.load(context, packageName)
        }
    }
    return bitmap
}

/**
 * Distinct Notispool coiled spool monogram emblem.
 */
@Composable
fun SpoolEmblem(size: Dp = 34.dp) {
    val c = SpoolPaletteCurrent
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(
                Brush.linearGradient(listOf(c.accent, c.violet))
            ),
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
                color = Color.White,
                style = Stroke(width = w * 0.17f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawCircle(
                color = Color.White,
                radius = w * 0.11f,
                center = Offset(w * 0.86f, h * 0.78f)
            )
        }
    }
}

/**
 * Crisp custom pill toggle that works identically on Dark, Light, AMOLED & Material themes.
 */
@Composable
fun SpoolSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) c.accent else c.surface2,
        animationSpec = tween(180),
        label = "swTrack"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) c.accent else c.line,
        animationSpec = tween(180),
        label = "swBorder"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color.White else c.muted,
        animationSpec = tween(180),
        label = "swThumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swOffset"
    )

    Box(
        modifier = modifier
            .width(46.dp)
            .height(26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.5.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
fun AppIconTile(
    packageName: String,
    label: String,
    size: Dp = 44.dp,
    badgeCount: Int = 0
) {
    val c = SpoolPaletteCurrent
    val iconBitmap = rememberAppIcon(packageName)
    val tint = accentForSeed(packageName)

    Box(modifier = Modifier.size(size + if (badgeCount > 0) 4.dp else 0.dp)) {
        Box(
            modifier = Modifier
                .size(size)
                .align(Alignment.Center)
                .clip(RoundedCornerShape(size * 0.30f))
                .background(if (iconBitmap != null) c.surface2 else tint.copy(alpha = 0.16f))
                .border(1.dp, c.lineSoft, RoundedCornerShape(size * 0.30f)),
            contentAlignment = Alignment.Center
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(size)
                )
            } else {
                Text(
                    text = initialsOf(label),
                    color = tint,
                    fontSize = if (size >= 44.dp) 14.sp else 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(CircleShape)
                    .background(c.accent)
                    .border(1.5.dp, c.surface, CircleShape)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else "$badgeCount",
                    color = c.onAccent,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun ThreadAvatar(
    label: String,
    seed: String,
    appPackageName: String? = null,
    appTag: String? = null,
    size: Dp = 46.dp
) {
    val c = SpoolPaletteCurrent
    val tint = accentForSeed(seed)
    val miniIcon = rememberAppIcon(appPackageName)

    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.32f))
                .background(tint.copy(alpha = if (c.isDark) 0.16f else 0.13f))
                .border(1.dp, tint.copy(alpha = 0.25f), RoundedCornerShape(size * 0.32f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initialsOf(label),
                color = tint,
                fontSize = if (size >= 44.dp) 14.5.sp else 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        if (miniIcon != null || !appTag.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(18.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(c.surface)
                    .border(1.5.dp, c.bg, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (miniIcon != null) {
                    Image(
                        bitmap = miniIcon,
                        contentDescription = appTag,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(15.dp)
                            .clip(RoundedCornerShape(5.dp))
                    )
                } else {
                    Text(
                        text = appTag.orEmpty().take(1).uppercase(),
                        color = tint,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
fun SpoolHeader(
    title: String,
    subtitle: String? = null,
    capturePaused: Boolean = false,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            SpoolEmblem(size = 34.dp)
            Spacer(Modifier.width(11.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        color = c.text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                    if (capturePaused) {
                        Spacer(Modifier.width(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(c.amber.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = null, tint = c.amber, modifier = Modifier.size(10.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("PAUSED", color = c.amber, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = c.muted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeaderIconButton(Icons.Rounded.Search, "Search") {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSearchClick()
            }
            HeaderIconButton(Icons.Rounded.Settings, "Settings") {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSettingsClick()
            }
        }
    }
}

@Composable
fun HeaderIconButton(icon: ImageVector, contentDesc: String, onClick: () -> Unit) {
    val c = SpoolPaletteCurrent
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(c.surface)
            .border(1.dp, c.line, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDesc, tint = c.text, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun SpoolSearchField(
    query: String,
    placeholder: String = "Search threads, apps, keywords...",
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit
) {
    val c = SpoolPaletteCurrent
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .border(1.dp, c.accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(placeholder, color = c.dim, fontSize = 13.5.sp)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = c.text, fontSize = 13.5.sp),
                cursorBrush = SolidColor(c.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Clear",
                tint = c.muted,
                modifier = Modifier
                    .size(17.dp)
                    .clickable(onClick = onClear)
            )
        }
    }
}

@Composable
fun SpoolFilterRow(
    selected: VaultFilter,
    activeAppLabel: String? = null,
    onClearApp: (() -> Unit)? = null,
    onSelect: (VaultFilter) -> Unit
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (activeAppLabel != null && onClearApp != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.accent)
                    .clickable(onClick = onClearApp)
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(activeAppLabel, color = c.onAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.Close, contentDescription = "Clear app", tint = c.onAccent, modifier = Modifier.size(13.dp))
            }
        }
        listOf(
            VaultFilter.ALL to "All",
            VaultFilter.DELETED to "Deleted",
            VaultFilter.STARRED to "Starred",
            VaultFilter.WATCHED to "Watched"
        ).forEach { (filter, label) ->
            val active = filter == selected
            val bg by animateColorAsState(if (active) c.pillActive else c.surface, label = "cfBg")
            val fg by animateColorAsState(
                when {
                    active -> c.accent
                    filter == VaultFilter.DELETED -> c.coral
                    else -> c.muted
                },
                label = "cfFg"
            )
            val stroke = if (active) c.accent.copy(alpha = 0.45f) else c.line
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .border(1.dp, stroke, RoundedCornerShape(12.dp))
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(filter)
                    }
                    .padding(horizontal = 13.dp, vertical = 6.dp)
            ) {
                Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun SpoolTagPill(label: String, tint: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            color = tint,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp
        )
    }
}

@Composable
fun CategoryBadge(category: String) {
    val c = SpoolPaletteCurrent
    val (label, tint) = when (category) {
        CategoryClassifier.FINANCE -> "FIN" to c.mint
        CategoryClassifier.PROMO -> "PROMO" to c.amber
        CategoryClassifier.SOCIAL -> "SOCIAL" to c.cyan
        else -> return
    }
    SpoolTagPill(label, tint)
}

@Composable
fun SpoolEmptyState(
    icon: ImageVector,
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = SpoolPaletteCurrent
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 58.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(c.surface)
                .border(1.dp, c.line, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = c.muted, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = c.muted, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.accent)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                Text(actionLabel, color = c.onAccent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Distinct 4-tab Floating Capsule Dock for Notispool.
 */
@Composable
fun SpoolCapsuleDock(
    selected: VaultTab,
    deletedBadge: Int,
    appsCountBadge: Int,
    mutedBadge: Int,
    onSelect: (VaultTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = if (c.isDark) 20.dp else 12.dp, shape = shape)
                .clip(shape)
                .background(c.dockBg)
                .border(1.dp, c.line, shape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DockCell(
                label = "Threads",
                icon = Icons.Rounded.Forum,
                active = selected == VaultTab.THREADS,
                badge = deletedBadge,
                badgeColor = c.coral,
                modifier = Modifier.weight(1f)
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(VaultTab.THREADS)
            }
            DockCell(
                label = "Feed",
                icon = Icons.Rounded.Stream,
                active = selected == VaultTab.FEED,
                badge = 0,
                badgeColor = c.accent,
                modifier = Modifier.weight(1f)
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(VaultTab.FEED)
            }
            DockCell(
                label = "Apps",
                icon = Icons.Rounded.Apps,
                active = selected == VaultTab.APPS,
                badge = appsCountBadge,
                badgeColor = c.accent,
                modifier = Modifier.weight(1f)
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(VaultTab.APPS)
            }
            DockCell(
                label = "Digest",
                icon = Icons.Rounded.Insights,
                active = selected == VaultTab.DIGEST,
                badge = mutedBadge,
                badgeColor = c.mint,
                modifier = Modifier.weight(1f)
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(VaultTab.DIGEST)
            }
        }
    }
}

@Composable
private fun DockCell(
    label: String,
    icon: ImageVector,
    active: Boolean,
    badge: Int,
    badgeColor: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val c = SpoolPaletteCurrent
    val bg by animateColorAsState(if (active) c.pillActive else Color.Transparent, tween(200), label = "dcBg")
    val fg by animateColorAsState(if (active) c.accent else c.muted, tween(180), label = "dcFg")

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
            if (badge > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 10.dp, y = (-5).dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                        .padding(horizontal = 4.dp, vertical = 0.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badge > 99) "99+" else "$badge",
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = fg,
            fontSize = 10.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/**
 * Modern Custom Exact Time Picker Dialog (Hour + Minute steppers + AM/PM toggle + live countdown).
 * Only custom exact time — zero preset buttons.
 */
@Composable
fun CustomTimePickerDialog(
    initialHour24: Int,
    initialMinute: Int,
    onConfirm: (hour24: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current
    var isPm by remember { mutableStateOf(initialHour24 >= 12) }
    var hour12 by remember {
        mutableIntStateOf(
            when {
                initialHour24 == 0 -> 12
                initialHour24 > 12 -> initialHour24 - 12
                else -> initialHour24
            }
        )
    }
    var minute by remember { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }

    val hour24 = when {
        isPm && hour12 == 12 -> 12
        !isPm && hour12 == 12 -> 0
        isPm -> hour12 + 12
        else -> hour12
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(c.surface)
                .border(1.dp, c.line, RoundedCornerShape(26.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "CUSTOM DIGEST TIME",
                color = c.accent,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = formatTimeCountdown(hour24, minute),
                color = c.muted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TimeStepperColumn(
                    value = String.format(Locale.US, "%02d", hour12),
                    label = "HR",
                    onUp = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        hour12 = if (hour12 >= 12) 1 else hour12 + 1
                    },
                    onDown = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        hour12 = if (hour12 <= 1) 12 else hour12 - 1
                    }
                )
                Text(":", color = c.text, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 14.dp))
                TimeStepperColumn(
                    value = String.format(Locale.US, "%02d", minute),
                    label = "MIN",
                    onUp = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        minute = (minute + 1) % 60
                    },
                    onDown = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        minute = if (minute == 0) 59 else minute - 1
                    }
                )
                Spacer(Modifier.width(4.dp))
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surface2)
                        .border(1.dp, c.line, RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AmPmChip("AM", !isPm) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isPm = false
                    }
                    AmPmChip("PM", isPm) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isPm = true
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            // Fine +/- 5 min helper strip for fast exact selection without presets
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickDeltaPill(Icons.Rounded.Remove, "5m") {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    minute = (minute + 55) % 60
                }
                QuickDeltaPill(Icons.Rounded.Add, "5m") {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    minute = (minute + 5) % 60
                }
            }

            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", color = c.muted, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        onConfirm(hour24, minute)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accent,
                        contentColor = c.onAccent
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Text("Set ${formatExactTime(hour24, minute)}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TimeStepperColumn(
    value: String,
    label: String,
    onUp: () -> Unit,
    onDown: () -> Unit
) {
    val c = SpoolPaletteCurrent
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(68.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.surface2)
                .clickable(onClick = onUp),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Increase $label", tint = c.text, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .width(68.dp)
                .height(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(c.pillActive)
                .border(1.dp, c.accent.copy(alpha = 0.4f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value,
                color = c.text,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .width(68.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.surface2)
                .clickable(onClick = onDown),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Decrease $label", tint = c.text, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = c.dim, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
    }
}

@Composable
private fun AmPmChip(label: String, active: Boolean, onClick: () -> Unit) {
    val c = SpoolPaletteCurrent
    Box(
        modifier = Modifier
            .width(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) c.accent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) c.onAccent else c.muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun QuickDeltaPill(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(c.surface2)
            .border(1.dp, c.line, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = c.muted, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(3.dp))
        Text(label, color = c.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Visual 4-option Theme Mode selector with mini live previews.
 */
@Composable
fun ThemeSelectorRow(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            Triple(ThemeMode.DARK, Color(0xFF0A0B10), Color(0xFF7080FF)),
            Triple(ThemeMode.LIGHT, Color(0xFFF4F6FA), Color(0xFF4B58E8)),
            Triple(ThemeMode.AMOLED, Color(0xFF000000), Color(0xFF7B8AFF)),
            Triple(ThemeMode.MATERIAL, Color(0xFF23302B), Color(0xFF81D8B3))
        ).forEach { (mode, previewBg, previewDot) ->
            val active = mode == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (active) c.pillActive else c.surface2)
                    .border(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) c.accent else c.line,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(mode)
                    }
                    .padding(vertical = 10.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(previewBg)
                        .border(1.dp, previewDot.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(previewDot)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = mode.label,
                    color = if (active) c.accent else c.muted,
                    fontSize = 10.5.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun <T> ChoicePickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val c = SpoolPaletteCurrent
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        titleContentColor = c.text,
        title = { Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { (value, label) ->
                    val active = value == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) c.pillActive else Color.Transparent)
                            .clickable {
                                onSelect(value)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            color = if (active) c.accent else c.text,
                            fontSize = 14.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                        if (active) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = c.muted)
            }
        }
    )
}
