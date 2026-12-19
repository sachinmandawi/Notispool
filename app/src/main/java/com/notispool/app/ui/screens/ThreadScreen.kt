package com.notispool.app.ui.screens

import android.text.format.DateFormat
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.ui.OpenThread
import com.notispool.app.ui.components.AvatarBadge
import com.notispool.app.ui.components.ChatBubbleContainer
import com.notispool.app.ui.components.DeletedBadge
import com.notispool.app.ui.components.formatDayHeader
import com.notispool.app.ui.theme.SpoolColors
import java.util.Date

@Composable
fun ThreadScreen(
    thread: OpenThread,
    messages: List<NotificationEntity>,
    onBack: () -> Unit,
    onCopyMessage: (String) -> Unit,
    onDeleteThread: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var showConfirmDelete by remember { mutableStateOf(false) }

    val grouped = remember(messages) {
        messages.groupBy { formatDayHeader(context, it.postedAt) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpoolColors.Bg)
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
            AvatarBadge(label = thread.title, seed = thread.threadKey, size = 38.dp, appTag = thread.appLabel)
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
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete thread", tint = SpoolColors.Text)
            }
        }
        HorizontalDivider(color = SpoolColors.LineSoft, thickness = 1.dp)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            grouped.forEach { (dayLabel, dayMsgs) ->
                item(key = "day_$dayLabel") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dayLabel,
                            color = SpoolColors.Muted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF182229))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
                items(dayMsgs, key = { it.id }) { msg ->
                    ChatBubbleContainer(
                        isDeleted = msg.isDeleted,
                        modifier = Modifier
                            .widthIn(min = 96.dp, max = 308.dp)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCopyMessage(msg.text)
                            }
                    ) {
                        Column {
                            Text(
                                text = msg.text,
                                color = SpoolColors.Text,
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.align(Alignment.End),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (msg.isDeleted) {
                                    DeletedBadge("DELETED")
                                }
                                Text(
                                    text = DateFormat.format("h:mm a", Date(msg.postedAt)).toString(),
                                    color = SpoolColors.Muted,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Subtle privacy footer bar (replaces message composer)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpoolColors.Surface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SpoolColors.Surface2)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = SpoolColors.Accent, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Saved locally • Tap bubble to copy",
                    color = SpoolColors.Muted,
                    fontSize = 12.sp
                )
            }
        }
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
