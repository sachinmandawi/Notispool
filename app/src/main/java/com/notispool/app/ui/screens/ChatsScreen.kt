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
import com.notispool.app.ui.components.AvatarBadge
import com.notispool.app.ui.components.EmptyStateView
import com.notispool.app.ui.components.formatCompactTime
import com.notispool.app.ui.theme.SpoolColors

@Composable
fun ChatsScreen(
    chats: List<ThreadSummary>,
    todayCount: Int,
    permEnabled: Boolean,
    listenerConnected: Boolean,
    onEnableClick: () -> Unit,
    onOpenFeed: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenThread: (ThreadSummary) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 2.dp, bottom = 16.dp)
    ) {
        if (!permEnabled || !listenerConnected) {
            val isWaiting = permEnabled && !listenerConnected
            val tint = if (isWaiting) SpoolColors.Amber else SpoolColors.Red
            item(key = "banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tint.copy(alpha = 0.09f))
                        .clickable(onClick = if (isWaiting) onOpenLogs else onEnableClick)
                        .padding(horizontal = 18.dp, vertical = 11.dp),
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
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (isWaiting) "Listener not bound yet" else "Notification access is off",
                            color = SpoolColors.Text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isWaiting) "Fix" else "Enable",
                            color = tint,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (chats.isEmpty()) {
            item(key = "empty") {
                EmptyStateView(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    title = when {
                        todayCount > 0 -> "$todayCount alerts saved in Feed"
                        permEnabled && listenerConnected -> "Waiting for chat messages"
                        permEnabled -> "Waiting for system bind"
                        else -> "Enable notification access"
                    },
                    actionLabel = if (todayCount > 0) "Open Feed" else "Diagnostic logs",
                    actionTint = SpoolColors.Accent,
                    onAction = if (todayCount > 0) onOpenFeed else onOpenLogs
                )
            }
        } else {
            items(chats, key = { it.threadKey }) { chat ->
                WhatsAppChatRow(chat = chat, onClick = { onOpenThread(chat) })
            }
        }
    }
}

@Composable
private fun WhatsAppChatRow(chat: ThreadSummary, onClick: () -> Unit) {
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
            AvatarBadge(
                label = chat.title,
                seed = chat.threadKey,
                size = 50.dp,
                appTag = chat.appLabel,
                appPackageName = chat.packageName
            )
            Spacer(Modifier.width(14.dp))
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
                            fontSize = 16.sp,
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
                        color = if (hasDeleted) SpoolColors.Red else SpoolColors.Muted,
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (hasDeleted) {
                            Icon(
                                Icons.Rounded.Block,
                                contentDescription = null,
                                tint = SpoolColors.Red,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                        }
                        val preview = buildAnnotatedString {
                            val idx = chat.lastText.indexOf(": ")
                            if (idx in 1..24) {
                                withStyle(SpanStyle(color = SpoolColors.Text.copy(alpha = 0.72f), fontWeight = FontWeight.Medium)) {
                                    append(chat.lastText.substring(0, idx + 2))
                                }
                                append(chat.lastText.substring(idx + 2))
                            } else {
                                append(chat.lastText)
                            }
                        }
                        Text(
                            text = preview,
                            color = SpoolColors.Muted,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (hasDeleted) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SpoolColors.Red)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (chat.deletedCount > 9) "9+" else "${chat.deletedCount}",
                                color = Color(0xFF1A0709),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(
            color = SpoolColors.LineSoft,
            thickness = 0.7.dp,
            modifier = Modifier.padding(start = 80.dp)
        )
    }
}
