package com.notispool.app.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.ui.components.AppIconAvatar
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
        contentPadding = PaddingValues(top = 2.dp, bottom = 16.dp)
    ) {
        if (items.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.NotificationsNone,
                    title = "No notifications yet"
                )
            }
        } else {
            grouped.forEach { (dayLabel, dayItems) ->
                item(key = "hdr_$dayLabel") {
                    Text(
                        text = dayLabel,
                        color = SpoolColors.Muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 18.dp, top = 12.dp, bottom = 4.dp)
                    )
                }
                items(dayItems, key = { it.id }) { item ->
                    val expanded = expandedId == item.id
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (expanded) SpoolColors.Surface else Color.Transparent)
                            .animateContentSize()
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expandedId = if (expanded) null else item.id
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconAvatar(
                                packageName = item.packageName,
                                label = item.appLabel,
                                size = 46.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        color = SpoolColors.Text,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = formatCompactTime(context, item.postedAt),
                                        color = if (item.isDeleted) SpoolColors.Red else SpoolColors.Muted,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (item.isDeleted) {
                                        Icon(
                                            Icons.Rounded.Block,
                                            contentDescription = null,
                                            tint = SpoolColors.Red,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                    }
                                    Text(
                                        text = item.text,
                                        color = if (expanded) SpoolColors.Text else SpoolColors.Muted,
                                        fontSize = 13.5.sp,
                                        maxLines = if (expanded) Int.MAX_VALUE else 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (expanded) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(item.appLabel, color = SpoolColors.Dim, fontSize = 11.5.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            MiniActionPill(Icons.Rounded.ContentCopy, "Copy", SpoolColors.Accent) {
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
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = if (item.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "Star",
                                tint = if (item.isStarred) SpoolColors.Amber else SpoolColors.Dim,
                                modifier = Modifier
                                    .size(21.dp)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleStar(item.id)
                                    }
                            )
                        }
                        HorizontalDivider(
                            color = SpoolColors.LineSoft,
                            thickness = 0.7.dp,
                            modifier = Modifier.padding(start = 76.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniActionPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = tint, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
