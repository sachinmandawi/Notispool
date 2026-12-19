package com.notispool.app.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.ThreadSummary
import com.notispool.app.ui.components.SpoolEmptyState
import com.notispool.app.ui.components.SpoolTagPill
import com.notispool.app.ui.components.ThreadAvatar
import com.notispool.app.ui.components.formatCompactTime
import com.notispool.app.ui.theme.SpoolPaletteCurrent

/**
 * Notispool Threads view: squircle cards, hairline bezels, coral deleted strips,
 * message count pills — distinct identity completely separate from messaging clones.
 */
@Composable
fun ChatsScreen(
    chats: List<ThreadSummary>,
    todayCount: Int,
    deletedCount: Int,
    mutedCount: Int,
    permEnabled: Boolean,
    listenerConnected: Boolean,
    onEnableClick: () -> Unit,
    onOpenFeed: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenThread: (ThreadSummary) -> Unit
) {
    val c = SpoolPaletteCurrent
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Compact bento pulse strip
        item(key = "pulse_strip") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PulseCell("$todayCount", "TODAY", c.accent, Modifier.weight(1f))
                PulseCell("$deletedCount", "DELETED", c.coral, Modifier.weight(1f))
                PulseCell("$mutedCount", "MUTED", c.mint, Modifier.weight(1f))
            }
        }

        if (!permEnabled || !listenerConnected) {
            val isWaiting = permEnabled && !listenerConnected
            val tint = if (isWaiting) c.amber else c.coral
            item(key = "banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tint.copy(alpha = 0.12f))
                        .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .clickable(onClick = if (isWaiting) onOpenLogs else onEnableClick)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(tint))
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = if (isWaiting) "Listener waiting to bind" else "Notification access off",
                            color = c.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isWaiting) "Fix" else "Enable", color = tint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (chats.isEmpty()) {
            item(key = "empty") {
                SpoolEmptyState(
                    icon = Icons.Rounded.Forum,
                    title = when {
                        todayCount > 0 -> "$todayCount alerts spooled in Feed"
                        permEnabled && listenerConnected -> "Waiting for incoming threads"
                        permEnabled -> "Waiting for system bind"
                        else -> "Enable access to begin spooling"
                    },
                    actionLabel = if (todayCount > 0) "Open Feed" else "Diagnostic logs",
                    onAction = if (todayCount > 0) onOpenFeed else onOpenLogs
                )
            }
        } else {
            items(chats, key = { it.threadKey }) { chat ->
                SpoolThreadCard(chat = chat, onClick = { onOpenThread(chat) })
            }
        }
    }
}

@Composable
private fun PulseCell(value: String, label: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .border(1.dp, c.line, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = c.dim, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
        Text(value, color = color, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun SpoolThreadCard(chat: ThreadSummary, onClick: () -> Unit) {
    val c = SpoolPaletteCurrent
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val hasDeleted = chat.deletedCount > 0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.surface)
            .border(
                width = 1.dp,
                color = if (hasDeleted) c.coral.copy(alpha = 0.40f) else c.line,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ThreadAvatar(
            label = chat.title,
            seed = chat.threadKey,
            appPackageName = chat.packageName,
            appTag = chat.appLabel,
            size = 46.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(
                        text = chat.title,
                        color = c.text,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (chat.hasStarred == 1) {
                        Spacer(Modifier.width(5.dp))
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = c.amber, modifier = Modifier.size(13.dp))
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatCompactTime(context, chat.lastPostedAt),
                    color = if (hasDeleted) c.coral else c.dim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (hasDeleted) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = c.coral, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = chat.lastText,
                        color = c.muted,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (hasDeleted) {
                    SpoolTagPill("${chat.deletedCount} DEL", c.coral)
                } else {
                    Text(
                        text = "${chat.messageCount}",
                        color = c.dim,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(c.surface2)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
