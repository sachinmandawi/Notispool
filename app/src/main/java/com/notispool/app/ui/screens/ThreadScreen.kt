package com.notispool.app.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.ui.OpenThread
import com.notispool.app.ui.components.AvatarBadge
import com.notispool.app.ui.components.formatDayHeader
import com.notispool.app.ui.components.senderColor
import com.notispool.app.ui.theme.SpoolColors
import kotlinx.coroutines.launch
import java.util.Date

private sealed class ThreadRow {
    data class DayPill(val label: String) : ThreadRow()
    data class Msg(val entity: NotificationEntity, val showTail: Boolean) : ThreadRow()
}

private val WaBubbleIncoming = Color(0xFF202C33)
private val WaBubbleDeleted = Color(0xFF2A1A1F)
private val WaTimestamp = Color(0xFF8696A0)
private val WaWallpaperBg = Color(0xFF0B141A)
private val WaWallpaperPattern = Color(0xFF131F26)

@Composable
fun ThreadScreen(
    thread: OpenThread,
    messages: List<NotificationEntity>,
    onBack: () -> Unit,
    onCopyMessage: (String) -> Unit,
    onToggleStar: (Long) -> Unit,
    onDeleteMessage: (Long) -> Unit,
    onDeleteThread: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showConfirmDelete by remember { mutableStateOf(false) }
    var selectedMsg by remember { mutableStateOf<NotificationEntity?>(null) }

    val rows = remember(messages) {
        buildList {
            var lastDay: String? = null
            var lastTimeMs = 0L
            for (msg in messages) {
                val day = formatDayHeader(context, msg.postedAt)
                val isNewDay = day != lastDay
                if (isNewDay) {
                    add(ThreadRow.DayPill(day))
                    lastDay = day
                }
                val showTail = isNewDay || (msg.postedAt - lastTimeMs > 120_000L)
                add(ThreadRow.Msg(msg, showTail))
                lastTimeMs = msg.postedAt
            }
        }
    }

    LaunchedEffect(rows.size) {
        if (rows.isNotEmpty()) {
            listState.scrollToItem(rows.lastIndex)
        }
    }

    val showScrollDown by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 6 && lastVisible < total - 2
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WaWallpaperBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // WhatsApp-style conversation header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpoolColors.Surface)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = SpoolColors.Text)
            }
            AvatarBadge(
                label = thread.title,
                seed = thread.threadKey,
                size = 38.dp,
                appTag = thread.appLabel,
                appPackageName = thread.packageName
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = thread.title,
                    color = SpoolColors.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${thread.appLabel} • ${messages.size} saved",
                    color = SpoolColors.Muted,
                    fontSize = 12.sp
                )
            }
            IconButton(onClick = { showConfirmDelete = true }) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete chat", tint = SpoolColors.Text)
            }
        }
        HorizontalDivider(color = SpoolColors.LineSoft, thickness = 1.dp)

        // Chat canvas with subtle WhatsApp-style dark wallpaper pattern
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            WhatsAppDarkWallpaper(modifier = Modifier.fillMaxSize())

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                item(key = "local_notice") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF182229).copy(alpha = 0.92f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = SpoolColors.Amber, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Saved locally on device • No blue ticks",
                                color = SpoolColors.Amber.copy(alpha = 0.9f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = rows,
                    key = { index, row ->
                        when (row) {
                            is ThreadRow.DayPill -> "day_${row.label}_$index"
                            is ThreadRow.Msg -> "msg_${row.entity.id}"
                        }
                    }
                ) { _, row ->
                    when (row) {
                        is ThreadRow.DayPill -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = row.label,
                                    color = WaTimestamp,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF182229))
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }

                        is ThreadRow.Msg -> {
                            WhatsAppIncomingBubble(
                                message = row.entity,
                                showTail = row.showTail,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedMsg = row.entity
                                },
                                modifier = Modifier.padding(
                                    top = if (row.showTail) 7.dp else 2.5.dp
                                )
                            )
                        }
                    }
                }
            }

            // Floating WhatsApp scroll-to-bottom arrow button
            androidx.compose.animation.AnimatedVisibility(
                visible = showScrollDown,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF202C33))
                        .border(1.dp, SpoolColors.LineBright, CircleShape)
                        .clickable {
                            scope.launch {
                                if (rows.isNotEmpty()) listState.animateScrollToItem(rows.lastIndex)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.KeyboardDoubleArrowDown,
                        contentDescription = "Scroll down",
                        tint = SpoolColors.Muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    // Compact message action dialog (Copy / Star / Delete)
    selectedMsg?.let { msg ->
        AlertDialog(
            onDismissRequest = { selectedMsg = null },
            containerColor = SpoolColors.Surface2,
            titleContentColor = SpoolColors.Text,
            title = {
                Text(
                    text = DateFormat.format("d MMM • h:mm a", Date(msg.postedAt)).toString(),
                    fontSize = 14.sp,
                    color = SpoolColors.Muted,
                    fontWeight = FontWeight.Medium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SheetActionRow(Icons.Rounded.ContentCopy, "Copy message", SpoolColors.Text) {
                        onCopyMessage(msg.text)
                        selectedMsg = null
                    }
                    SheetActionRow(
                        if (msg.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        if (msg.isStarred) "Unstar message" else "Star message",
                        if (msg.isStarred) SpoolColors.Amber else SpoolColors.Text
                    ) {
                        onToggleStar(msg.id)
                        selectedMsg = null
                    }
                    SheetActionRow(Icons.Rounded.DeleteOutline, "Delete message", SpoolColors.Red) {
                        onDeleteMessage(msg.id)
                        selectedMsg = null
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMsg = null }) {
                    Text("Close", color = SpoolColors.Muted)
                }
            }
        )
    }

    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            containerColor = SpoolColors.Surface2,
            titleContentColor = SpoolColors.Text,
            textContentColor = SpoolColors.Muted,
            title = { Text("Delete chat?", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text("Remove all saved messages from ${thread.title}?", fontSize = 14.sp) },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmDelete = false
                    onDeleteThread()
                }) {
                    Text("Delete", color = SpoolColors.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) {
                    Text("Cancel", color = SpoolColors.Accent)
                }
            }
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = tint, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

/**
 * Authentic WhatsApp dark incoming speech bubble with top-left tail & inline bottom-right timestamp.
 */
@Composable
private fun WhatsAppIncomingBubble(
    message: NotificationEntity,
    showTail: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bubbleColor = if (message.isDeleted) WaBubbleDeleted else WaBubbleIncoming
    val timeText = remember(message.postedAt) {
        DateFormat.format("h:mm a", Date(message.postedAt)).toString()
    }

    // Parse "Sender: message" pattern used in group chat notifications
    val (groupSender, bodyText) = remember(message.text) {
        val idx = message.text.indexOf(": ")
        if (idx in 1..28) {
            message.text.substring(0, idx) to message.text.substring(idx + 2)
        } else {
            null to message.text
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 52.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Left speech tail (exactly 8dp wide on first message in cluster, spacer on grouped follow-ups)
        if (showTail) {
            Canvas(modifier = Modifier.size(width = 8.dp, height = 13.dp)) {
                val tail = Path().apply {
                    moveTo(size.width, 0f)
                    lineTo(0f, 0f)
                    quadraticTo(size.width * 0.25f, size.height * 0.35f, size.width, size.height)
                    close()
                }
                drawPath(path = tail, color = bubbleColor)
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }

        val shape = RoundedCornerShape(
            topStart = if (showTail) 0.dp else 10.dp,
            topEnd = 10.dp,
            bottomEnd = 10.dp,
            bottomStart = 10.dp
        )

        Column(
            modifier = Modifier
                .widthIn(min = 84.dp, max = 304.dp)
                .clip(shape)
                .background(bubbleColor)
                .then(
                    if (message.isDeleted) {
                        Modifier.border(0.8.dp, SpoolColors.Red.copy(alpha = 0.45f), shape)
                    } else {
                        Modifier
                    }
                )
                .clickable(onClick = onClick)
                .padding(start = 10.dp, end = 9.dp, top = 6.dp, bottom = 6.dp)
        ) {
            if (groupSender != null) {
                Text(
                    text = groupSender,
                    color = senderColor(groupSender),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(1.dp))
            }

            if (message.isDeleted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 2.dp)
                ) {
                    Icon(
                        Icons.Rounded.Block,
                        contentDescription = null,
                        tint = SpoolColors.Red,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Deleted by sender",
                        color = SpoolColors.Red,
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            InlineTimestampLayout(
                message = {
                    Text(
                        text = bodyText,
                        color = SpoolColors.Text,
                        fontSize = 15.sp,
                        lineHeight = 20.sp
                    )
                },
                meta = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (message.isStarred) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                tint = WaTimestamp,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Text(
                            text = timeText,
                            color = WaTimestamp,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            )
        }
    }
}

/**
 * Places timestamp inline on the bottom-right of short messages, or cleanly below right-aligned for long messages,
 * matching real WhatsApp bubble sizing.
 */
@Composable
private fun InlineTimestampLayout(
    message: @Composable () -> Unit,
    meta: @Composable () -> Unit
) {
    Layout(contents = listOf(message, meta)) { (msgMeasurables, metaMeasurables), constraints ->
        val gapPx = 10.dp.roundToPx()
        val metaPlaceable = metaMeasurables.first().measure(Constraints())
        val maxW = constraints.maxWidth
        val msgPlaceable = msgMeasurables.first().measure(
            constraints.copy(minWidth = 0, maxWidth = maxW)
        )

        val fitsOnOneLine = msgPlaceable.height <= 26.sp.roundToPx() &&
            (msgPlaceable.width + gapPx + metaPlaceable.width) <= maxW

        if (fitsOnOneLine) {
            val totalW = (msgPlaceable.width + gapPx + metaPlaceable.width).coerceAtLeast(constraints.minWidth)
            val totalH = maxOf(msgPlaceable.height, metaPlaceable.height)
            layout(totalW, totalH) {
                msgPlaceable.placeRelative(0, 0)
                metaPlaceable.placeRelative(
                    x = totalW - metaPlaceable.width,
                    y = totalH - metaPlaceable.height
                )
            }
        } else {
            val totalW = maxOf(msgPlaceable.width, metaPlaceable.width).coerceAtLeast(constraints.minWidth)
            val topMetaGap = 2.dp.roundToPx()
            val totalH = msgPlaceable.height + topMetaGap + metaPlaceable.height
            layout(totalW, totalH) {
                msgPlaceable.placeRelative(0, 0)
                metaPlaceable.placeRelative(
                    x = totalW - metaPlaceable.width,
                    y = msgPlaceable.height + topMetaGap
                )
            }
        }
    }
}

/**
 * Subtle WhatsApp-inspired dark wallpaper pattern (zero bitmap/APK bloat).
 */
@Composable
private fun WhatsAppDarkWallpaper(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val step = 36.dp.toPx()
        val cols = (size.width / step).toInt() + 1
        val rows = (size.height / step).toInt() + 1
        for (r in 0..rows) {
            val offsetX = if (r % 2 == 0) 0f else step / 2f
            for (c in 0..cols) {
                val x = c * step + offsetX
                val y = r * step
                when ((r + c) % 4) {
                    0 -> drawCircle(WaWallpaperPattern, radius = 2.2f, center = Offset(x, y))
                    1 -> drawCircle(WaWallpaperPattern, radius = 4.2f, center = Offset(x, y), style = androidx.compose.ui.graphics.drawscope.Stroke(1.1f))
                    2 -> drawLine(WaWallpaperPattern, Offset(x - 3f, y - 3f), Offset(x + 3f, y + 3f), strokeWidth = 1.1f)
                    else -> drawLine(WaWallpaperPattern, Offset(x - 3.5f, y), Offset(x + 3.5f, y), strokeWidth = 1.1f)
                }
            }
        }
    }
}
