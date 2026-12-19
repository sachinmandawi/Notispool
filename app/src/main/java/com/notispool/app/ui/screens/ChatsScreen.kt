package com.notispool.app.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.ThreadSummary
import com.notispool.app.ui.components.ChatAvatar
import com.notispool.app.ui.components.CountCircleBadge
import com.notispool.app.ui.components.SpoolEmptyState
import com.notispool.app.ui.components.formatCompactTime
import com.notispool.app.ui.theme.SpoolPaletteCurrent

/**
 * Clean edge-to-edge chatting-app Chats list with large circular avatars,
 * indented hairline dividers, and readable circular count badges.
 */
@Composable
fun ChatsScreen(
    chats: List<ThreadSummary>,
    enabledAppsCount: Int,
    todayCount: Int,
    permEnabled: Boolean,
    listenerConnected: Boolean,
    onEnableClick: () -> Unit,
    onChooseApps: () -> Unit,
    onOpenFeed: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenThread: (ThreadSummary) -> Unit
) {
    val c = SpoolPaletteCurrent
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 2.dp, bottom = 16.dp)
    ) {
        if (!permEnabled || !listenerConnected) {
            val isWaiting = permEnabled && !listenerConnected
            val tint = if (isWaiting) c.amber else c.coral
            item(key = "banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tint.copy(alpha = 0.1f))
                        .clickable(onClick = if (isWaiting) onOpenLogs else onEnableClick)
                        .padding(horizontal = 18.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(tint))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (isWaiting) "Listener not bound yet" else "Notification access is off",
                            color = c.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isWaiting) "Fix" else "Enable", color = tint, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (chats.isEmpty()) {
            item(key = "empty") {
                when {
                    !permEnabled -> SpoolEmptyState(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = "Enable notification access",
                        subtitle = "Required to save alerts from apps you turn on.",
                        actionLabel = "Enable",
                        onAction = onEnableClick
                    )
                    enabledAppsCount == 0 -> SpoolEmptyState(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = "No apps enabled yet",
                        subtitle = "All apps are OFF by default for privacy.",
                        actionLabel = "Choose apps",
                        onAction = onChooseApps
                    )
                    todayCount > 0 -> SpoolEmptyState(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = "$todayCount alerts in Feed",
                        subtitle = "Chat messages appear grouped here.",
                        actionLabel = "Open Feed",
                        onAction = onOpenFeed
                    )
                    else -> SpoolEmptyState(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = "No chats saved yet",
                        subtitle = "New messages from enabled apps appear here.",
                        actionLabel = "Choose apps",
                        onAction = onChooseApps
                    )
                }
            }
        } else {
            items(chats, key = { it.threadKey }) { chat ->
                ChatListRow(chat = chat, onClick = { onOpenThread(chat) })
            }
        }
    }
}

@Composable
private fun ChatListRow(chat: ThreadSummary, onClick: () -> Unit) {
    val c = SpoolPaletteCurrent
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val hasDeleted = chat.deletedCount > 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChatAvatar(
                label = chat.title,
                seed = chat.threadKey,
                appPackageName = chat.packageName,
                appTag = chat.appLabel,
                size = 52.dp
            )
            Spacer(Modifier.width(14.dp))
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
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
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
                        color = if (hasDeleted) c.coral else c.muted,
                        fontSize = 12.sp,
                        fontWeight = if (hasDeleted) FontWeight.Medium else FontWeight.Normal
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
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = c.coral, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                        }
                        val preview = buildAnnotatedString {
                            val idx = chat.lastText.indexOf(": ")
                            if (idx in 1..24) {
                                withStyle(SpanStyle(color = c.text.copy(alpha = 0.72f), fontWeight = FontWeight.Medium)) {
                                    append(chat.lastText.substring(0, idx + 2))
                                }
                                append(chat.lastText.substring(idx + 2))
                            } else {
                                append(chat.lastText)
                            }
                        }
                        Text(
                            text = preview,
                            color = c.muted,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    CountCircleBadge(
                        count = if (hasDeleted) chat.deletedCount else chat.messageCount,
                        backgroundColor = if (hasDeleted) c.coral else c.surface2,
                        contentColor = if (hasDeleted) Color.White else c.muted,
                        size = 23.dp
                    )
                }
            }
        }
        HorizontalDivider(
            color = c.lineSoft,
            thickness = 0.7.dp,
            modifier = Modifier.padding(start = 82.dp)
        )
    }
}
