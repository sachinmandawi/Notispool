package com.notispool.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import com.notispool.app.ui.components.AvatarBadge
import com.notispool.app.ui.components.DeletedBadge
import com.notispool.app.ui.components.EmptyStateView
import com.notispool.app.ui.components.StatTile
import com.notispool.app.ui.components.formatCompactTime
import com.notispool.app.ui.theme.SpoolColors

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
    onOpenDeleted: () -> Unit,
    onOpenDigest: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenThread: (ThreadSummary) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile(todayCount.toString(), "TODAY", SpoolColors.Text, Modifier.weight(1f), onClick = onOpenFeed)
                StatTile(deletedCount.toString(), "DELETED", SpoolColors.Red, Modifier.weight(1f), onClick = onOpenDeleted)
                StatTile(mutedCount.toString(), "MUTED", SpoolColors.Accent, Modifier.weight(1f), onClick = onOpenDigest)
            }
        }

        if (!permEnabled || !listenerConnected) {
            val isWaiting = permEnabled && !listenerConnected
            val tint = if (isWaiting) SpoolColors.Amber else SpoolColors.Red
            item {
                Surface(
                    color = tint.copy(alpha = 0.09f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.32f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = if (isWaiting) onOpenLogs else onEnableClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(tint)
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = if (isWaiting) "Listener not bound yet" else "Notification access is OFF",
                                color = SpoolColors.Text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isWaiting) "Fix" else "Enable",
                                color = tint,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        if (chats.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    title = when {
                        todayCount > 0 -> "$todayCount alerts saved in Feed"
                        permEnabled && listenerConnected -> "Waiting for chat messages"
                        permEnabled -> "Waiting for system bind"
                        else -> "Enable access to start spooling"
                    },
                    actionLabel = if (todayCount > 0) "Open Feed" else "Diagnostic Logs",
                    actionTint = if (todayCount > 0) SpoolColors.Blue else SpoolColors.Muted,
                    onAction = if (todayCount > 0) onOpenFeed else onOpenLogs
                )
            }
        } else {
            items(chats, key = { it.threadKey }) { chat ->
                ChatRowCard(chat = chat, onClick = { onOpenThread(chat) })
            }
        }
    }
}

@Composable
private fun ChatRowCard(chat: ThreadSummary, onClick: () -> Unit) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    Surface(
        color = SpoolColors.Surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (chat.deletedCount > 0) SpoolColors.Red.copy(alpha = 0.22f) else SpoolColors.Line
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarBadge(
                label = chat.title,
                seed = chat.threadKey,
                appTag = chat.appLabel
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = chat.title,
                            color = SpoolColors.Text,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (chat.hasStarred == 1) {
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                tint = SpoolColors.Amber,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatCompactTime(context, chat.lastPostedAt),
                        color = SpoolColors.Muted,
                        fontSize = 11.sp
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (chat.deletedCount > 0) {
                        DeletedBadge(if (chat.deletedCount > 1) "${chat.deletedCount} DEL" else "DELETED")
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = chat.lastText,
                        color = SpoolColors.Muted,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
