package com.notispool.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.notispool.app.ui.VaultFilter
import com.notispool.app.ui.components.ChatAvatar
import com.notispool.app.ui.components.CountCircleBadge
import com.notispool.app.ui.components.SpoolConfirmDialog
import com.notispool.app.ui.components.SpoolDialog
import com.notispool.app.ui.components.SpoolDialogActionRow
import com.notispool.app.ui.components.SpoolEmptyState
import com.notispool.app.ui.components.formatCompactTime
import com.notispool.app.ui.theme.SpoolPaletteCurrent
import com.notispool.app.ui.theme.SpoolThemeCatalog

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
    activeFilter: VaultFilter,
    isSearching: Boolean,
    hasAppFilter: Boolean,
    onEnableClick: () -> Unit,
    onChooseApps: () -> Unit,
    onOpenFeed: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenThread: (ThreadSummary) -> Unit,
    onTogglePin: (ThreadSummary) -> Unit,
    onToggleMute: (ThreadSummary) -> Unit,
    onExcludeThread: (ThreadSummary) -> Unit,
    onDeleteThread: (ThreadSummary) -> Unit
) {
    val c = SpoolPaletteCurrent
    var actionTarget by remember { mutableStateOf<ThreadSummary?>(null) }
    var excludeConfirmTarget by remember { mutableStateOf<ThreadSummary?>(null) }
    var deleteConfirmTarget by remember { mutableStateOf<ThreadSummary?>(null) }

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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    ) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(tint))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (isWaiting) "Listener not bound yet" else "Notification access is off",
                            color = c.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                    isSearching -> SpoolEmptyState(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = "No matching chats",
                        subtitle = "Try another name, app, or message keyword."
                    )
                    activeFilter == VaultFilter.DELETED -> SpoolEmptyState(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = "No deleted chats",
                        subtitle = "Chats with unsent or deleted messages appear here."
                    )
                    hasAppFilter -> SpoolEmptyState(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = "No chats for this app",
                        subtitle = "Clear the app filter to see all saved chats."
                    )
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
                ChatListRow(
                    chat = chat,
                    onClick = { onOpenThread(chat) },
                    onLongClick = { actionTarget = chat }
                )
            }
        }
    }

    actionTarget?.let { chat ->
        SpoolDialog(onDismissRequest = { actionTarget = null }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChatAvatar(
                    label = chat.title,
                    seed = chat.threadKey,
                    appPackageName = chat.packageName,
                    appTag = chat.appLabel,
                    size = 30.dp
                )
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chat.title,
                        color = c.text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(text = chat.appLabel, color = c.muted, fontSize = 10.5.sp, maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp)
            Spacer(Modifier.height(4.dp))
            SpoolDialogActionRow(
                icon = Icons.Rounded.PushPin,
                label = if (chat.isPinned) "Unpin chat" else "Pin chat",
                tint = c.text,
                iconTint = if (chat.isPinned) c.accent else c.muted
            ) {
                actionTarget = null
                onTogglePin(chat)
            }
            SpoolDialogActionRow(
                icon = if (chat.isMuted) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                label = if (chat.isMuted) "Unmute notifications" else "Mute notifications",
                tint = c.text,
                iconTint = c.muted
            ) {
                actionTarget = null
                onToggleMute(chat)
            }
            SpoolDialogActionRow(
                icon = Icons.Rounded.PersonOff,
                label = "Exclude from saving",
                tint = c.amber,
                iconTint = c.amber
            ) {
                actionTarget = null
                excludeConfirmTarget = chat
            }
            SpoolDialogActionRow(
                icon = Icons.Rounded.DeleteOutline,
                label = "Delete chat",
                tint = c.coral,
                iconTint = c.coral
            ) {
                actionTarget = null
                deleteConfirmTarget = chat
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { actionTarget = null },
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
                Text("Cancel", fontSize = 11.5.sp, maxLines = 1)
            }
        }
    }

    excludeConfirmTarget?.let { chat ->
        SpoolConfirmDialog(
            title = "Exclude contact?",
            message = "Stop saving new notifications from ${chat.title}? You can restore anytime in Settings.",
            confirmLabel = "Exclude",
            confirmColor = c.amber,
            icon = Icons.Rounded.PersonOff,
            onConfirm = { onExcludeThread(chat) },
            onDismiss = { excludeConfirmTarget = null }
        )
    }

    deleteConfirmTarget?.let { chat ->
        SpoolConfirmDialog(
            title = "Delete chat?",
            message = "Remove all saved messages from ${chat.title}?",
            confirmLabel = "Delete",
            icon = Icons.Rounded.DeleteOutline,
            onConfirm = { onDeleteThread(chat) },
            onDismiss = { deleteConfirmTarget = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatListRow(
    chat: ThreadSummary,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val c = SpoolPaletteCurrent
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val hasDeleted = chat.deletedCount > 0
    val hasUnread = chat.unreadCount > 0
    val hasUnreadDeleted = chat.unreadDeletedCount > 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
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
                    Text(
                        text = chat.title,
                        color = c.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatCompactTime(context, chat.lastPostedAt),
                        color = when {
                            chat.isMuted -> c.muted
                            hasUnreadDeleted -> c.coral
                            hasUnread -> c.accent
                            else -> c.muted
                        },
                        fontSize = 12.sp,
                        fontWeight = if (hasUnread && !chat.isMuted) FontWeight.SemiBold else FontWeight.Normal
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
                            color = if (hasUnread) c.text.copy(alpha = 0.88f) else c.muted,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (chat.isMuted) {
                            Icon(Icons.Rounded.VolumeOff, contentDescription = "Muted", tint = c.dim, modifier = Modifier.size(14.dp))
                        }
                        if (chat.isPinned) {
                            Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = c.muted, modifier = Modifier.size(13.dp))
                        }
                        if (hasUnread) {
                            CountCircleBadge(
                                count = chat.unreadCount,
                                backgroundColor = when {
                                    hasUnreadDeleted -> c.coral
                                    chat.isMuted -> c.surface2
                                    else -> c.accent
                                },
                                contentColor = when {
                                    hasUnreadDeleted -> SpoolThemeCatalog.pickOn(c.coral)
                                    chat.isMuted -> c.muted
                                    else -> c.onAccent
                                },
                                size = 18.dp
                            )
                        }
                    }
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
