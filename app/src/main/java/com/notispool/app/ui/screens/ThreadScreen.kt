package com.notispool.app.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.ui.OpenThread
import com.notispool.app.ui.components.HeaderIconButton
import com.notispool.app.ui.components.SpoolTagPill
import com.notispool.app.ui.components.ThreadAvatar
import com.notispool.app.ui.components.accentForSeed
import com.notispool.app.ui.components.formatDayHeader
import com.notispool.app.ui.theme.SpoolPaletteCurrent
import kotlinx.coroutines.launch
import java.util.Date

private sealed class SpoolTimelineItem {
    data class DayChip(val label: String) : SpoolTimelineItem()
    data class Entry(val entity: NotificationEntity, val isFirst: Boolean, val isLast: Boolean) : SpoolTimelineItem()
}

/**
 * Unique Notispool "Spool Timeline" thread viewer:
 * vertical thread rail connecting message cards on the left with coral deleted accents,
 * inline metadata, group sender badges, and quick Copy/Star/Delete actions.
 */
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
    val c = SpoolPaletteCurrent
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showConfirmDelete by remember { mutableStateOf(false) }
    var selectedMsg by remember { mutableStateOf<NotificationEntity?>(null) }

    val items = remember(messages) {
        buildList {
            var lastDay: String? = null
            messages.forEachIndexed { idx, msg ->
                val day = formatDayHeader(context, msg.postedAt)
                if (day != lastDay) {
                    add(SpoolTimelineItem.DayChip(day))
                    lastDay = day
                }
                val isFirst = idx == 0 || formatDayHeader(context, messages[idx - 1].postedAt) != day
                val isLast = idx == messages.lastIndex || formatDayHeader(context, messages[idx + 1].postedAt) != day
                add(SpoolTimelineItem.Entry(msg, isFirst, isLast))
            }
        }
    }

    LaunchedEffect(items.size) {
        if (items.isNotEmpty()) listState.scrollToItem(items.lastIndex)
    }

    val showJump by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 5 && lastVisible < total - 2
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderIconButton(Icons.Rounded.ArrowBack, "Back", onBack)
            Spacer(Modifier.width(12.dp))
            ThreadAvatar(
                label = thread.title,
                seed = thread.threadKey,
                appPackageName = thread.packageName,
                appTag = thread.appLabel,
                size = 40.dp
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = thread.title,
                    color = c.text,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${thread.appLabel} • ${messages.size} spooled",
                    color = c.muted,
                    fontSize = 11.5.sp
                )
            }
            HeaderIconButton(Icons.Rounded.DeleteOutline, "Delete thread") {
                showConfirmDelete = true
            }
        }
        HorizontalDivider(color = c.lineSoft, thickness = 1.dp)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                itemsIndexed(
                    items = items,
                    key = { idx, item ->
                        when (item) {
                            is SpoolTimelineItem.DayChip -> "day_${item.label}_$idx"
                            is SpoolTimelineItem.Entry -> "e_${item.entity.id}"
                        }
                    }
                ) { _, item ->
                    when (item) {
                        is SpoolTimelineItem.DayChip -> {
                            Text(
                                text = item.label,
                                color = c.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.1.sp,
                                modifier = Modifier.padding(top = 10.dp, bottom = 8.dp, start = 28.dp)
                            )
                        }

                        is SpoolTimelineItem.Entry -> {
                            val msg = item.entity
                            val dotColor = when {
                                msg.isDeleted -> c.coral
                                msg.isMatched -> c.amber
                                msg.isStarred -> c.mint
                                else -> c.accent
                            }
                            val (sender, body) = remember(msg.text) {
                                val idx = msg.text.indexOf(": ")
                                if (idx in 1..26) msg.text.substring(0, idx) to msg.text.substring(idx + 2)
                                else null to msg.text
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                // Left vertical spool rail
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .fillMaxHeight()
                                            .background(c.line)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 16.dp)
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(2.dp, c.bg, CircleShape)
                                    )
                                }

                                Spacer(Modifier.width(8.dp))

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = 9.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (msg.isDeleted) c.coral.copy(alpha = 0.08f) else c.surface)
                                        .border(
                                            1.dp,
                                            if (msg.isDeleted) c.coral.copy(alpha = 0.45f) else c.line,
                                            RoundedCornerShape(18.dp)
                                        )
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedMsg = msg
                                        }
                                        .padding(13.dp)
                                ) {
                                    if (sender != null) {
                                        Text(
                                            text = sender,
                                            color = accentForSeed(sender),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Spacer(Modifier.height(2.dp))
                                    }
                                    Text(
                                        text = body,
                                        color = c.text,
                                        fontSize = 14.5.sp,
                                        lineHeight = 20.sp
                                    )
                                    Spacer(Modifier.height(7.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (msg.isDeleted) {
                                                Icon(Icons.Rounded.Block, contentDescription = null, tint = c.coral, modifier = Modifier.size(12.dp))
                                                SpoolTagPill("DELETED", c.coral)
                                            }
                                            if (msg.isMatched) {
                                                SpoolTagPill("WATCH", c.amber)
                                            }
                                            if (msg.isStarred) {
                                                Icon(Icons.Rounded.Star, contentDescription = null, tint = c.amber, modifier = Modifier.size(13.dp))
                                            }
                                        }
                                        Text(
                                            text = DateFormat.format("h:mm a", Date(msg.postedAt)).toString(),
                                            color = c.dim,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showJump,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(c.accent)
                        .clickable {
                            scope.launch {
                                if (items.isNotEmpty()) listState.animateScrollToItem(items.lastIndex)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Latest", tint = c.onAccent, modifier = Modifier.size(22.dp))
                }
            }
        }
    }

    selectedMsg?.let { msg ->
        AlertDialog(
            onDismissRequest = { selectedMsg = null },
            containerColor = c.surface,
            titleContentColor = c.text,
            title = {
                Text(
                    text = DateFormat.format("d MMM • h:mm a", Date(msg.postedAt)).toString(),
                    fontSize = 13.sp,
                    color = c.muted
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ActionDialogRow(Icons.Rounded.ContentCopy, "Copy text", c.text) {
                        onCopyMessage(msg.text)
                        selectedMsg = null
                    }
                    ActionDialogRow(
                        if (msg.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        if (msg.isStarred) "Remove star" else "Star message",
                        if (msg.isStarred) c.amber else c.text
                    ) {
                        onToggleStar(msg.id)
                        selectedMsg = null
                    }
                    ActionDialogRow(Icons.Rounded.DeleteOutline, "Delete message", c.coral) {
                        onDeleteMessage(msg.id)
                        selectedMsg = null
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMsg = null }) {
                    Text("Close", color = c.muted)
                }
            }
        )
    }

    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            containerColor = c.surface,
            titleContentColor = c.text,
            textContentColor = c.muted,
            title = { Text("Delete thread?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove all saved messages from ${thread.title}?") },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmDelete = false
                    onDeleteThread()
                }) { Text("Delete", color = c.coral, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) { Text("Cancel", color = c.muted) }
            }
        )
    }
}

@Composable
private fun ActionDialogRow(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = tint, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
