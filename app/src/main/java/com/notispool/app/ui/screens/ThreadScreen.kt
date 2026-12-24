package com.notispool.app.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.notispool.app.ui.components.ChatAvatar
import com.notispool.app.ui.components.SpoolConfirmDialog
import com.notispool.app.ui.components.accentForSeed
import com.notispool.app.ui.components.consumeOverlayTouches
import com.notispool.app.ui.components.formatDayHeader
import com.notispool.app.ui.theme.SpoolPaletteCurrent
import com.notispool.app.ui.theme.SpoolThemeMetaCurrent
import com.notispool.app.ui.theme.spoolScreenWallpaper
import kotlinx.coroutines.launch
import java.util.Date

private sealed class ThreadRow {
    data class DayPill(val label: String) : ThreadRow()
    data class Msg(val entity: NotificationEntity, val showTail: Boolean) : ThreadRow()
}

/**
 * Authentic chatting-app thread screen with speech-tail bubbles, adaptive wallpaper,
 * and a compact WhatsApp-style floating popup menu anchored directly to the tapped bubble.
 */
@Composable
fun ThreadScreen(
    thread: OpenThread,
    messages: List<NotificationEntity>,
    isPinned: Boolean,
    isMuted: Boolean,
    isExcluded: Boolean,
    onBack: () -> Unit,
    onCopyMessage: (String) -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleExclude: () -> Unit,
    onDeleteMessage: (Long) -> Unit,
    onDeleteThread: () -> Unit
) {
    val c = SpoolPaletteCurrent
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showTopMenu by remember { mutableStateOf(false) }
    var showConfirmExclude by remember { mutableStateOf(false) }
    var showConfirmDelete by remember { mutableStateOf(false) }
    var menuMsgId by remember { mutableStateOf<Long?>(null) }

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

    val lastMsgId = (rows.lastOrNull() as? ThreadRow.Msg)?.entity?.id
    LaunchedEffect(thread.threadKey) {
        if (rows.isNotEmpty()) listState.scrollToItem(rows.lastIndex)
    }
    LaunchedEffect(lastMsgId) {
        if (rows.isNotEmpty() && lastMsgId != null) {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            if (lastVisible >= rows.lastIndex - 3 || listState.layoutInfo.totalItemsCount <= 1) {
                listState.scrollToItem(rows.lastIndex)
            }
        }
    }

    val showScrollDown by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 6 && lastVisible < total - 2
        }
    }

    val themeMeta = SpoolThemeMetaCurrent
    val threadWallpaperMod = if (themeMeta.hasArt) {
        Modifier.spoolScreenWallpaper(
            themeId = themeMeta.themeId,
            baseColor = c.bg,
            alpha = 1f
        )
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .then(threadWallpaperMod)
            .consumeOverlayTouches()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (themeMeta.hasArt) Color.Transparent else c.surface)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = c.text)
            }
            ChatAvatar(
                label = thread.title,
                seed = thread.threadKey,
                appPackageName = thread.packageName,
                appTag = thread.appLabel,
                size = 39.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = thread.title,
                    color = c.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val statusTags = buildList {
                    add("${thread.appLabel} • ${messages.size} saved")
                    if (isPinned) add("Pinned")
                    if (isMuted) add("Muted")
                    if (isExcluded) add("Excluded")
                }.joinToString(" • ")
                Text(
                    text = statusTags,
                    color = if (isExcluded) c.amber else c.muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { showTopMenu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Chat options", tint = c.text)
                }
                DropdownMenu(
                    expanded = showTopMenu,
                    onDismissRequest = { showTopMenu = false },
                    shape = RoundedCornerShape(14.dp),
                    containerColor = c.surface,
                    border = BorderStroke(1.dp, c.line),
                    modifier = Modifier.widthIn(min = 148.dp)
                ) {
                    DropdownMenuItem(
                        text = { Text(if (isPinned) "Unpin chat" else "Pin chat", color = c.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = if (isPinned) c.accent else c.muted,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp),
                        onClick = {
                            showTopMenu = false
                            onTogglePin()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isMuted) "Unmute alerts" else "Mute alerts", color = c.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) },
                        leadingIcon = {
                            Icon(
                                if (isMuted) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                contentDescription = null,
                                tint = c.muted,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp),
                        onClick = {
                            showTopMenu = false
                            onToggleMute()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (isExcluded) "Include contact" else "Exclude contact",
                                color = if (isExcluded) c.accent else c.amber,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.PersonOff,
                                contentDescription = null,
                                tint = if (isExcluded) c.accent else c.amber,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp),
                        onClick = {
                            showTopMenu = false
                            if (isExcluded) onToggleExclude() else showConfirmExclude = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete chat", color = c.coral, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = c.coral,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp),
                        onClick = {
                            showTopMenu = false
                            showConfirmDelete = true
                        }
                    )
                }
            }
        }
        HorizontalDivider(
            color = if (themeMeta.hasArt) c.lineSoft.copy(alpha = 0.4f) else c.lineSoft,
            thickness = 1.dp
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (!themeMeta.hasArt) {
                ChatWallpaperPattern(patternColor = c.wallpaperPattern, modifier = Modifier.fillMaxSize())
            }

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
                                .background(c.surface.copy(alpha = 0.94f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.amber, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Saved offline • Read without blue ticks",
                                color = c.amber,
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
                                    color = c.muted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(c.surface)
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }

                        is ThreadRow.Msg -> {
                            val msg = row.entity
                            val isSelected = menuMsgId == msg.id
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isSelected) c.accent.copy(alpha = 0.14f) else Color.Transparent)
                                    .padding(horizontal = 2.dp, vertical = if (row.showTail) 3.dp else 1.5.dp)
                            ) {
                                Box {
                                    IncomingChatBubble(
                                        message = msg,
                                        showTail = row.showTail,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            menuMsgId = msg.id
                                        }
                                    )
                                    // Ultra-compact CleanBar-style floating context popup anchored to bubble
                                    DropdownMenu(
                                        expanded = isSelected,
                                        onDismissRequest = { menuMsgId = null },
                                        shape = RoundedCornerShape(14.dp),
                                        containerColor = c.surface,
                                        border = BorderStroke(1.dp, c.line),
                                        modifier = Modifier.widthIn(min = 132.dp)
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Copy", color = c.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.ContentCopy,
                                                    contentDescription = null,
                                                    tint = c.muted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            modifier = Modifier.height(36.dp),
                                            onClick = {
                                                menuMsgId = null
                                                onCopyMessage(msg.text)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete", color = c.coral, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = c.coral,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            modifier = Modifier.height(36.dp),
                                            onClick = {
                                                menuMsgId = null
                                                onDeleteMessage(msg.id)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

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
                        .background(c.surface2)
                        .border(1.dp, c.line, CircleShape)
                        .clickable {
                            scope.launch {
                                if (rows.isNotEmpty()) listState.animateScrollToItem(rows.lastIndex)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.KeyboardDoubleArrowDown, contentDescription = "Bottom", tint = c.muted, modifier = Modifier.size(20.dp))
                }
            }
        }
    }

    if (showConfirmExclude) {
        SpoolConfirmDialog(
            title = "Exclude contact?",
            message = "Stop saving new notifications from ${thread.title}? You can restore anytime in Settings.",
            confirmLabel = "Exclude",
            confirmColor = c.amber,
            icon = Icons.Rounded.PersonOff,
            onConfirm = onToggleExclude,
            onDismiss = { showConfirmExclude = false }
        )
    }

    if (showConfirmDelete) {
        SpoolConfirmDialog(
            title = "Delete chat?",
            message = "Remove all saved messages from ${thread.title}?",
            confirmLabel = "Delete",
            icon = Icons.Rounded.DeleteOutline,
            onConfirm = onDeleteThread,
            onDismiss = { showConfirmDelete = false }
        )
    }
}

@Composable
private fun IncomingChatBubble(
    message: NotificationEntity,
    showTail: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SpoolPaletteCurrent
    val bubbleColor = if (message.isDeleted) c.bubbleDeleted else c.bubble
    val timeText = remember(message.postedAt) {
        DateFormat.format("h:mm a", Date(message.postedAt)).toString()
    }
    val (groupSender, bodyText) = remember(message.text) {
        val idx = message.text.indexOf(": ")
        if (idx in 1..28) message.text.substring(0, idx) to message.text.substring(idx + 2)
        else null to message.text
    }

    Row(
        modifier = modifier.padding(end = 52.dp),
        verticalAlignment = Alignment.Top
    ) {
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
                .widthIn(min = 84.dp, max = 308.dp)
                .clip(shape)
                .background(bubbleColor)
                .then(
                    if (message.isDeleted) Modifier.border(0.8.dp, c.coral.copy(alpha = 0.45f), shape)
                    else Modifier
                )
                .clickable(onClick = onClick)
                .padding(start = 10.dp, end = 9.dp, top = 6.dp, bottom = 6.dp)
        ) {
            if (groupSender != null) {
                Text(
                    text = groupSender,
                    color = accentForSeed(groupSender),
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
                    Icon(Icons.Rounded.Block, contentDescription = null, tint = c.coral, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Deleted by sender",
                        color = c.coral,
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            InlineMetaLayout(
                message = {
                    Text(
                        text = bodyText,
                        color = c.text,
                        fontSize = 15.sp,
                        lineHeight = 20.sp
                    )
                },
                meta = {
                    Text(text = timeText, color = c.muted, fontSize = 11.sp, maxLines = 1)
                }
            )
        }
    }
}

@Composable
private fun InlineMetaLayout(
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
                metaPlaceable.placeRelative(totalW - metaPlaceable.width, totalH - metaPlaceable.height)
            }
        } else {
            val totalW = maxOf(msgPlaceable.width, metaPlaceable.width).coerceAtLeast(constraints.minWidth)
            val topGap = 2.dp.roundToPx()
            val totalH = msgPlaceable.height + topGap + metaPlaceable.height
            layout(totalW, totalH) {
                msgPlaceable.placeRelative(0, 0)
                metaPlaceable.placeRelative(totalW - metaPlaceable.width, msgPlaceable.height + topGap)
            }
        }
    }
}

@Composable
private fun ChatWallpaperPattern(patternColor: Color, modifier: Modifier = Modifier) {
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
                    0 -> drawCircle(patternColor, radius = 2.2f, center = Offset(x, y))
                    1 -> drawCircle(patternColor, radius = 4.2f, center = Offset(x, y), style = Stroke(1.1f))
                    2 -> drawLine(patternColor, Offset(x - 3f, y - 3f), Offset(x + 3f, y + 3f), strokeWidth = 1.1f)
                    else -> drawLine(patternColor, Offset(x - 3.5f, y), Offset(x + 3.5f, y), strokeWidth = 1.1f)
                }
            }
        }
    }
}
