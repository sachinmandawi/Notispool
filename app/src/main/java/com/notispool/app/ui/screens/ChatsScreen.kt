package com.notispool.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.ThreadSummary
import com.notispool.app.ui.components.AvatarBadge
import com.notispool.app.ui.components.DeletedBadge
import com.notispool.app.ui.components.StatTile
import com.notispool.app.ui.components.formatCompactTime
import com.notispool.app.ui.theme.SpoolColors

@Composable
fun ChatsScreen(
    chats: List<ThreadSummary>,
    todayCount: Int,
    deletedCount: Int,
    mutedCount: Int,
    listenerActive: Boolean,
    onEnableClick: () -> Unit,
    onOpenThread: (ThreadSummary) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile(todayCount.toString(), "TODAY", SpoolColors.Text, Modifier.weight(1f))
                StatTile(deletedCount.toString(), "DELETED", SpoolColors.Red, Modifier.weight(1f))
                StatTile(mutedCount.toString(), "MUTED", SpoolColors.Accent, Modifier.weight(1f))
            }
        }

        if (!listenerActive) {
            item {
                Surface(
                    color = SpoolColors.Red.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SpoolColors.Red.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onEnableClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Notification access is OFF", color = SpoolColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Enable", color = SpoolColors.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (chats.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (listenerActive) "Waiting for chat notifications" else "Enable access to start spooling",
                        color = SpoolColors.Muted,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            items(chats, key = { it.threadKey }) { chat ->
                ChatRowCard(chat = chat, onClick = { onOpenThread(chat) })
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun ChatRowCard(chat: ThreadSummary, onClick: () -> Unit) {
    val context = LocalContext.current
    Surface(
        color = SpoolColors.Surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SpoolColors.Line),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
                    Text(
                        text = chat.title,
                        color = SpoolColors.Text,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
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
                        DeletedBadge()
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
