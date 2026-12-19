package com.notispool.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.ui.components.AvatarBadge
import com.notispool.app.ui.components.DeletedBadge
import com.notispool.app.ui.components.EmptyStateView
import com.notispool.app.ui.components.formatCompactTime
import com.notispool.app.ui.components.formatDayHeader
import com.notispool.app.ui.theme.SpoolColors

@Composable
fun FeedScreen(
    items: List<NotificationEntity>,
    onToggleStar: (Long) -> Unit,
    onCopyText: (String) -> Unit,
    onDeleteItem: (Long) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var expandedId by remember { mutableStateOf<Long?>(null) }

    val grouped = remember(items) {
        items.groupBy { formatDayHeader(context, it.postedAt) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (items.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.NotificationsNone,
                    title = "Nothing spooled here yet"
                )
            }
        } else {
            grouped.forEach { (dayLabel, dayItems) ->
                item(key = "hdr_$dayLabel") {
                    Text(
                        text = dayLabel,
                        color = SpoolColors.Dim,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp,
                        modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 2.dp)
                    )
                }
                items(dayItems, key = { it.id }) { item ->
                    val expanded = expandedId == item.id
                    Surface(
                        color = SpoolColors.Surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                expanded -> SpoolColors.LineBright
                                item.isDeleted -> SpoolColors.Red.copy(alpha = 0.25f)
                                else -> SpoolColors.Line
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize()
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expandedId = if (expanded) null else item.id
                            }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AvatarBadge(label = item.appLabel, seed = item.packageName)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.title,
                                            color = SpoolColors.Text,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = formatCompactTime(context, item.postedAt),
                                            color = SpoolColors.Muted,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (item.isDeleted) {
                                            DeletedBadge()
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = item.text,
                                            color = if (expanded) SpoolColors.Text else SpoolColors.Muted,
                                            fontSize = 12.5.sp,
                                            maxLines = if (expanded) Int.MAX_VALUE else 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = if (item.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "Star",
                                    tint = if (item.isStarred) SpoolColors.Amber else SpoolColors.Dim,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleStar(item.id)
                                        }
                                )
                            }

                            if (expanded) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.appLabel,
                                        color = SpoolColors.Dim,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MiniActionPill(Icons.Rounded.ContentCopy, "Copy", SpoolColors.Blue) {
                                            onCopyText(item.text)
                                        }
                                        MiniActionPill(Icons.Rounded.DeleteOutline, "Delete", SpoolColors.Red) {
                                            expandedId = null
                                            onDeleteItem(item.id)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
