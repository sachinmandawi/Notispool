package com.notispool.app.ui.components

import android.content.Context
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.notispool.app.data.prefs.ThemeMode
import com.notispool.app.domain.CategoryClassifier
import com.notispool.app.ui.VaultFilter
import com.notispool.app.ui.VaultTab
import com.notispool.app.ui.theme.SpoolPaletteCurrent
import com.notispool.app.ui.theme.SpoolThemeCatalog
import com.notispool.app.ui.theme.SpoolThemeMetaCurrent
import com.notispool.app.util.AppIconCache
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val tagSeeds = listOf(
    Color(0xFF25D366),
    Color(0xFF53BDEB),
    Color(0xFFFFB84D),
    Color(0xFFF15C6D),
    Color(0xFFB39DFF),
    Color(0xFF2ED5A8)
)

fun accentForSeed(seed: String): Color =
    tagSeeds[(seed.hashCode() and 0x7FFFFFFF) % tagSeeds.size]

/**
 * Blocks unconsumed taps on full-screen overlay screens from leaking through
 * to underlying tabs stacked in the root Box without cancelling child clicks.
 */
fun Modifier.consumeOverlayTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            event.changes.forEach { change ->
                if (!change.isConsumed) change.consume()
            }
        }
    }
}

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

private fun isYesterday(epochMs: Long): Boolean {
    val yest = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val item = Calendar.getInstance().apply { timeInMillis = epochMs }
    return item.get(Calendar.YEAR) == yest.get(Calendar.YEAR) &&
        item.get(Calendar.DAY_OF_YEAR) == yest.get(Calendar.DAY_OF_YEAR)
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
        isYesterday(epochMs) -> "Yesterday"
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
        isYesterday(epochMs) -> "Yesterday"
        else -> DateUtils.formatDateTime(
            context,
            epochMs,
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
        )
    }
}

fun initialsOf(name: String): String {
    val cleanWords = name.trim()
        .split(Regex("\\s+"))
        .mapNotNull { word ->
            val letters = buildString {
                var i = 0
                while (i < word.length) {
                    val cp = word.codePointAt(i)
                    if (Character.isLetterOrDigit(cp)) {
                        appendCodePoint(cp)
                    }
                    i += Character.charCount(cp)
                }
            }
            letters.takeIf { it.isNotEmpty() }
        }
    if (cleanWords.isEmpty()) {
        val trimmed = name.trim()
        return if (trimmed.isEmpty()) "?" else String(Character.toChars(trimmed.codePointAt(0)))
    }
    return if (cleanWords.size == 1) {
        val word = cleanWords[0]
        buildString {
            var i = 0
            var count = 0
            while (i < word.length && count < 2) {
                val cp = word.codePointAt(i)
                appendCodePoint(cp)
                i += Character.charCount(cp)
                count++
            }
        }.uppercase()
    } else {
        val first = String(Character.toChars(cleanWords[0].codePointAt(0)))
        val second = String(Character.toChars(cleanWords[1].codePointAt(0)))
        (first + second).uppercase()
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
 * Compact, geometrically circular notification count badge (sleek pill for 2+ digits).
 */
@Composable
fun CountCircleBadge(
    count: Int,
    backgroundColor: Color,
    contentColor: Color = Color.White,
    size: Dp = 18.dp,
    borderWidth: Dp = 0.dp,
    borderColor: Color = Color.Transparent,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    val text = if (count > 99) "99+" else count.toString()
    val isSingleDigit = text.length == 1
    val textSize = when {
        size <= 16.dp -> 9.sp
        size <= 18.dp -> 9.5.sp
        else -> 10.sp
    }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = size, minHeight = size)
            .clip(CircleShape)
            .background(backgroundColor)
            .then(
                if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, CircleShape)
                else Modifier
            )
            .padding(horizontal = if (isSingleDigit) 2.dp else 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = textSize,
            lineHeight = textSize,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun SpoolEmblem(size: Dp = 46.dp) {
    val c = SpoolPaletteCurrent
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(c.accent, c.mint))),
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
                color = c.onAccent,
                style = Stroke(width = w * 0.17f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawCircle(
                color = c.onAccent,
                radius = w * 0.11f,
                center = Offset(w * 0.86f, h * 0.78f)
            )
        }
    }
}

/**
 * Crisp custom pill toggle working cleanly on Dark, Light, AMOLED, and Material You.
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
        targetValue = if (checked) c.accent else c.muted.copy(alpha = 0.45f),
        animationSpec = tween(180),
        label = "swBorder"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) c.onAccent else c.muted,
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
fun AppIconCircle(
    packageName: String,
    label: String,
    size: Dp = 46.dp,
    badgeCount: Int = 0
) {
    val c = SpoolPaletteCurrent
    val iconBitmap = rememberAppIcon(packageName)
    val tint = accentForSeed(packageName)

    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(if (iconBitmap != null) c.surface2 else tint.copy(alpha = 0.16f)),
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
                    fontSize = if (size >= 44.dp) 14.5.sp else 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (badgeCount > 0) {
            CountCircleBadge(
                count = badgeCount,
                backgroundColor = c.accent,
                contentColor = c.onAccent,
                size = 16.dp,
                borderWidth = 1.dp,
                borderColor = c.bg,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-2).dp)
            )
        }
    }
}

@Composable
fun ChatAvatar(
    label: String,
    seed: String,
    appPackageName: String? = null,
    appTag: String? = null,
    size: Dp = 50.dp
) {
    val c = SpoolPaletteCurrent
    val tint = accentForSeed(seed)
    val miniIcon = rememberAppIcon(appPackageName)

    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(tint.copy(alpha = if (c.isDark) 0.18f else 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initialsOf(label),
                color = tint,
                fontSize = if (size >= 46.dp) 16.sp else 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (miniIcon != null || !appTag.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(c.bg)
                    .border(1.5.dp, c.bg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (miniIcon != null) {
                    Image(
                        bitmap = miniIcon,
                        contentDescription = appTag,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(15.dp)
                            .clip(CircleShape)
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

/**
 * Clean minimal chatting-app header: bold title + optional seasonal overlay + Search + 3-dot (Settings).
 */
@Composable
fun SpoolHeader(
    title: String = "Notispool",
    capturePaused: Boolean = false,
    seasonalEvent: SeasonalEvent = SeasonalEvent.NONE,
    animateSeasonal: Boolean = true,
    onSearchClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    val c = SpoolPaletteCurrent
    val hasArt = SpoolThemeMetaCurrent.hasArt
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (hasArt) Color.Transparent else c.bar)
            .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
            modifier = Modifier.weight(1f)
        ) {
            Box {
                Text(
                    text = title,
                    color = c.text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.45).sp,
                    maxLines = 1,
                    softWrap = false
                )
                when (seasonalEvent) {
                    SeasonalEvent.CHRISTMAS -> SantaHatOverlay(
                        modifier = Modifier.offset(x = (-7).dp, y = (-8).dp),
                        animate = animateSeasonal
                    )
                    SeasonalEvent.NEW_YEAR -> NewYearSparkleOverlay(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 12.dp, y = (-4).dp),
                        animate = animateSeasonal
                    )
                    SeasonalEvent.REPUBLIC_DAY, SeasonalEvent.NONE -> Unit
                }
            }
            if (seasonalEvent == SeasonalEvent.REPUBLIC_DAY) {
                Spacer(Modifier.width(6.dp))
                WavingFlagOverlay(animate = animateSeasonal)
            }
            if (capturePaused) {
                Spacer(Modifier.width(if (seasonalEvent == SeasonalEvent.NEW_YEAR) 14.dp else 8.dp))
                Text(
                    text = "Paused",
                    color = c.amber,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.amber.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            } else if (seasonalEvent != SeasonalEvent.NONE) {
                Spacer(Modifier.width(if (seasonalEvent == SeasonalEvent.NEW_YEAR) 14.dp else 8.dp))
                SeasonalHeaderPill(event = seasonalEvent, isDark = c.isDark, animate = animateSeasonal)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSearchClick()
                },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = c.text, modifier = Modifier.size(22.dp))
            }
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onMenuClick()
                },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Settings", tint = c.text, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
fun SpoolSearchField(
    query: String,
    placeholder: String = "Search...",
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit
) {
    val c = SpoolPaletteCurrent
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(top = 2.dp, bottom = 8.dp)
            .clip(CircleShape)
            .background(c.surface2)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = c.muted, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(placeholder, color = c.muted, fontSize = 14.5.sp)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = c.text, fontSize = 14.5.sp),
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
                    .size(18.dp)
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
            .padding(horizontal = 14.dp)
            .padding(top = 2.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (activeAppLabel != null && onClearApp != null) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.accent)
                    .clickable(onClick = onClearApp)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(activeAppLabel, color = c.onAccent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.Close, contentDescription = "Clear app", tint = c.onAccent, modifier = Modifier.size(14.dp))
            }
        }
        listOf(
            VaultFilter.ALL to "All",
            VaultFilter.DELETED to "Deleted",
            VaultFilter.WATCHED to "Keywords"
        ).forEach { (filter, label) ->
            val active = filter == selected
            val bg by animateColorAsState(if (active) c.pillActive else c.surface2, tween(160), label = "fBg")
            val fg by animateColorAsState(if (active) c.accent else c.muted, tween(160), label = "fFg")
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
fun CategoryDotTag(category: String) {
    val c = SpoolPaletteCurrent
    val (label, tint) = when (category) {
        CategoryClassifier.FINANCE -> "Finance" to c.accent
        CategoryClassifier.PROMO -> "Promo" to c.amber
        CategoryClassifier.SOCIAL -> "Social" to c.cyan
        else -> return
    }
    Text(
        text = label,
        color = tint,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}

@Composable
fun SpoolEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = SpoolPaletteCurrent
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp, horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .background(c.surface2),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = c.muted, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = c.text, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = c.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.pillActive)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(actionLabel, color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * Clean flat chatting-app bottom bar with rounded active pill and readable circular badges.
 */
@Composable
fun SpoolBottomBar(
    selected: VaultTab,
    unreadChatsBadge: Int,
    unreadFeedBadge: Int,
    unreadMutedBadge: Int,
    onSelect: (VaultTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SpoolPaletteCurrent
    val hasArt = SpoolThemeMetaCurrent.hasArt
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (hasArt) c.dockBg.copy(alpha = 0.28f) else c.dockBg)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(
            color = if (hasArt) c.lineSoft.copy(alpha = 0.35f) else c.lineSoft,
            thickness = 0.8.dp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavCell(
                label = "Chats",
                icon = if (selected == VaultTab.THREADS) Icons.Rounded.Chat else Icons.Rounded.ChatBubbleOutline,
                active = selected == VaultTab.THREADS,
                badge = unreadChatsBadge,
                badgeColor = c.accent,
                badgeTextColor = c.onAccent,
                modifier = Modifier.weight(1f)
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(VaultTab.THREADS)
            }
            BottomNavCell(
                label = "Feed",
                icon = if (selected == VaultTab.FEED) Icons.Rounded.Notifications else Icons.Rounded.NotificationsNone,
                active = selected == VaultTab.FEED,
                badge = unreadFeedBadge,
                badgeColor = c.accent,
                badgeTextColor = c.onAccent,
                modifier = Modifier.weight(1f)
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(VaultTab.FEED)
            }
            BottomNavCell(
                label = "Apps",
                icon = if (selected == VaultTab.APPS) Icons.Rounded.Apps else Icons.Rounded.GridView,
                active = selected == VaultTab.APPS,
                badge = 0,
                badgeColor = c.accent,
                badgeTextColor = c.onAccent,
                modifier = Modifier.weight(1f)
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(VaultTab.APPS)
            }
            BottomNavCell(
                label = "Summary",
                icon = Icons.Rounded.Schedule,
                active = selected == VaultTab.DIGEST,
                badge = unreadMutedBadge,
                badgeColor = c.mint,
                badgeTextColor = SpoolThemeCatalog.pickOn(c.mint),
                modifier = Modifier.weight(1f)
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(VaultTab.DIGEST)
            }
        }
    }
}

@Composable
private fun BottomNavCell(
    label: String,
    icon: ImageVector,
    active: Boolean,
    badge: Int,
    badgeColor: Color,
    badgeTextColor: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val c = SpoolPaletteCurrent
    val pillBg by animateColorAsState(if (active) c.pillActive else Color.Transparent, tween(170), label = "bnBg")
    val iconTint by animateColorAsState(if (active) c.accent else c.text.copy(alpha = 0.78f), tween(150), label = "bnFg")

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
                    .width(58.dp)
                    .height(32.dp)
                    .clip(CircleShape)
                    .background(pillBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(21.dp))
            }
            if (badge > 0) {
                CountCircleBadge(
                    count = badge,
                    backgroundColor = badgeColor,
                    contentColor = badgeTextColor,
                    size = 16.dp,
                    borderWidth = 1.dp,
                    borderColor = c.dockBg,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-8).dp, y = (-2).dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = if (active) c.text else c.muted,
            fontSize = 11.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/**
 * Ultra-compact CleanBar-style Exact Time Picker Dialog.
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
    var isPm by remember(initialHour24, initialMinute) { mutableStateOf(initialHour24 >= 12) }
    var hour12 by remember(initialHour24, initialMinute) {
        mutableIntStateOf(
            when {
                initialHour24 == 0 -> 12
                initialHour24 > 12 -> initialHour24 - 12
                else -> initialHour24
            }
        )
    }
    var minute by remember(initialHour24, initialMinute) { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }

    val hour24 = when {
        isPm && hour12 == 12 -> 12
        !isPm && hour12 == 12 -> 0
        isPm -> hour12 + 12
        else -> hour12
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 248.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(c.surface)
                .border(1.dp, c.line, RoundedCornerShape(18.dp))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(c.accent.copy(alpha = if (c.isDark) 0.16f else 0.13f))
                    .border(1.dp, c.accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = c.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = "Summary time",
                color = c.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(c.accent.copy(alpha = if (c.isDark) 0.16f else 0.13f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = formatTimeCountdown(hour24, minute),
                    color = c.accent,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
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
                Text(":", color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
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
                Spacer(Modifier.width(1.dp))
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(c.surface2)
                        .padding(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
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

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.surface2,
                        contentColor = c.muted
                    ),
                    border = BorderStroke(1.dp, c.line),
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                ) {
                    Text("Cancel", fontSize = 11.5.sp, maxLines = 1)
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
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(32.dp)
                ) {
                    Text("Set ${formatExactTime(hour24, minute)}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun TimeStepperColumn(value: String, label: String, onUp: () -> Unit, onDown: () -> Unit) {
    val c = SpoolPaletteCurrent
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(c.surface2)
                .clickable(onClick = onUp),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Increase $label", tint = c.text, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(c.pillActive),
            contentAlignment = Alignment.Center
        ) {
            Text(value, color = c.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(c.surface2)
                .clickable(onClick = onDown),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Decrease $label", tint = c.text, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun AmPmChip(label: String, active: Boolean, onClick: () -> Unit) {
    val c = SpoolPaletteCurrent
    Box(
        modifier = Modifier
            .width(36.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (active) c.accent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (active) c.onAccent else c.muted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ThemeSelectorRow(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current

    data class ThemeOption(
        val mode: ThemeMode,
        val icon: ImageVector,
        val chipBg: Color,
        val iconTint: Color,
        val chipStroke: Color
    )

    val options = listOf(
        ThemeOption(ThemeMode.SYSTEM, Icons.Rounded.BrightnessAuto, c.surface2, c.muted, c.line),
        ThemeOption(ThemeMode.LIGHT, Icons.Rounded.LightMode, Color(0xFFF5F7FA), Color(0xFFE69500), Color(0xFFD5DCE4)),
        ThemeOption(ThemeMode.DARK, Icons.Rounded.DarkMode, Color(0xFF142029), Color(0xFF8AB4F8), Color(0xFF283A47)),
        ThemeOption(ThemeMode.MATERIAL, Icons.Rounded.Palette, c.pillActive, c.accent, c.accent.copy(alpha = 0.45f))
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { opt ->
            val active = opt.mode == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (active) c.pillActive else c.surface2)
                    .border(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) c.accent else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(opt.mode)
                    }
                    .padding(vertical = 11.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(opt.chipBg)
                        .border(1.dp, if (active) c.accent.copy(alpha = 0.65f) else opt.chipStroke, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = opt.icon,
                        contentDescription = opt.mode.label,
                        tint = opt.iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    text = opt.mode.label,
                    color = if (active) c.accent else c.muted,
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Ultra-compact CleanBar-style dialog container used consistently across every screen.
 */
@Composable
fun SpoolDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 240.dp,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = SpoolPaletteCurrent
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(c.surface)
                .border(1.dp, c.line, RoundedCornerShape(18.dp))
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun SpoolDialogActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = SpoolPaletteCurrent.text,
    iconTint: Color = tint,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, color = tint, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun SpoolConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    confirmColor: Color = SpoolPaletteCurrent.coral,
    icon: ImageVector = Icons.Rounded.WarningAmber,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = SpoolPaletteCurrent
    SpoolDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(confirmColor.copy(alpha = if (c.isDark) 0.16f else 0.13f))
                    .border(1.dp, confirmColor.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = confirmColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                color = c.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp)
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = message,
                    color = c.muted,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.surface2,
                        contentColor = c.muted
                    ),
                    border = BorderStroke(1.dp, c.line),
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                ) {
                    Text("Cancel", fontSize = 11.5.sp, maxLines = 1)
                }
                Button(
                    onClick = {
                        onConfirm()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = confirmColor,
                        contentColor = SpoolThemeCatalog.pickOn(confirmColor)
                    ),
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .height(32.dp)
                ) {
                    Text(confirmLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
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
    SpoolDialog(onDismissRequest = onDismiss) {
        Text(
            text = title,
            color = c.text,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            textAlign = TextAlign.Center
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { (value, label) ->
                val active = value == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) c.pillActive else c.surface2.copy(alpha = 0.55f))
                        .clickable {
                            onSelect(value)
                            onDismiss()
                        }
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        color = if (active) c.accent else c.text,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                    if (active) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = c.accent, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(
                containerColor = c.surface2,
                contentColor = c.muted
            ),
            border = BorderStroke(1.dp, c.line),
            shape = RoundedCornerShape(9.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        ) {
            Text("Close", fontSize = 11.5.sp, maxLines = 1)
        }
    }
}

/**
 * Shared input + removable chip editor for watch keywords and ignore/blocklist phrases.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TermFilterEditor(
    placeholder: String,
    terms: List<String>,
    chipBgColor: Color,
    chipFgColor: Color,
    onAddTerms: (String) -> Unit,
    onRemoveTerm: (String) -> Unit,
    modifier: Modifier = Modifier,
    addButtonBgColor: Color = chipFgColor,
    addButtonFgColor: Color = SpoolPaletteCurrent.onAccent,
    suggestions: List<String> = emptyList()
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current
    var draft by remember { mutableStateOf("") }
    var draftHint by remember { mutableStateOf<String?>(null) }

    fun submitDraft() {
        val parsed = CategoryClassifier.parseTerms(draft)
        if (parsed.isNotEmpty()) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onAddTerms(draft)
            draft = ""
            draftHint = null
        } else if (draft.isNotBlank()) {
            draftHint = "Enter at least 2 characters"
        }
    }

    val missingSuggestions = remember(suggestions, terms) {
        val existing = terms.map { it.lowercase() }.toSet()
        suggestions.filter { it.lowercase() !in existing }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.surface2)
                    .padding(horizontal = 11.dp, vertical = 8.dp)
            ) {
                if (draft.isEmpty()) {
                    Text(placeholder, color = c.dim, fontSize = 11.5.sp, maxLines = 1)
                }
                BasicTextField(
                    value = draft,
                    onValueChange = {
                        draft = it
                        draftHint = null
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = c.text, fontSize = 11.5.sp),
                    cursorBrush = SolidColor(addButtonBgColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitDraft() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(addButtonBgColor)
                    .clickable(onClick = ::submitDraft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add", tint = addButtonFgColor, modifier = Modifier.size(17.dp))
            }
        }
        draftHint?.let { hint ->
            Spacer(Modifier.height(4.dp))
            Text(
                text = hint,
                color = c.amber,
                fontSize = 10.sp,
                modifier = Modifier.padding(start = 6.dp)
            )
        }

        if (missingSuggestions.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                missingSuggestions.forEach { preset ->
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.surface2)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddTerms(preset)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = c.muted, modifier = Modifier.size(11.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(preset, color = c.muted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        if (terms.isNotEmpty()) {
            Spacer(Modifier.height(9.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                terms.forEach { term ->
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(chipBgColor)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRemoveTerm(term)
                            }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(term, color = chipFgColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = chipFgColor, modifier = Modifier.size(11.dp))
                    }
                }
            }
        }
    }
}

enum class SpoolToastTone { SUCCESS, INFO, WARN, ERROR }

data class SpoolToastData(
    val id: Long,
    val message: String,
    val tone: SpoolToastTone = SpoolToastTone.SUCCESS,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val durationMs: Long = 2_000L
)

/**
 * Compact custom floating toast pill without the Android system app launcher icon.
 */
@Composable
fun SpoolToastHost(
    toast: SpoolToastData?,
    bottomOffset: Dp,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SpoolPaletteCurrent
    LaunchedEffect(toast?.id) {
        if (toast != null) {
            delay(toast.durationMs)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = toast != null,
        enter = fadeIn(tween(150)) + slideInVertically(tween(170)) { it / 2 },
        exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { it / 2 },
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = bottomOffset)
    ) {
        toast?.let { data ->
            val (icon, tint) = when (data.tone) {
                SpoolToastTone.SUCCESS -> Icons.Rounded.CheckCircle to c.accent
                SpoolToastTone.INFO -> Icons.Rounded.Info to c.cyan
                SpoolToastTone.WARN -> Icons.Rounded.WarningAmber to c.amber
                SpoolToastTone.ERROR -> Icons.Rounded.ErrorOutline to c.coral
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.surface2)
                    .border(0.8.dp, c.line, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = data.message,
                    color = c.text,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (data.actionLabel != null && data.onAction != null) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = data.actionLabel,
                        color = c.accent,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.pillActive)
                            .clickable {
                                onDismiss()
                                data.onAction.invoke()
                            }
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
