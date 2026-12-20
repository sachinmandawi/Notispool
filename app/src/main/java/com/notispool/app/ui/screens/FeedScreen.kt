package com.notispool.app.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.NotificationsNone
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
import com.notispool.app.ui.VaultFilter
import com.notispool.app.ui.components.AppIconCircle
import com.notispool.app.ui.components.CategoryDotTag
import com.notispool.app.ui.components.SpoolEmptyState
import com.notispool.app.ui.components.formatCompactTime
import com.notispool.app.ui.components.formatDayHeader
import com.notispool.app.ui.theme.SpoolPaletteCurrent

@Composable
fun FeedScreen(
    items: List<NotificationEntity>,
    activeFilter: VaultFilter,
    isSearching: Boolean,
    hasAppFilter: Boolean,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: (List<Long>) -> Unit,
    onCopyText: (String) -> Unit,
    onDeleteItem: (Long) -> Unit
) {
    val c = SpoolPaletteCurrent
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var expandedId by remember { mutableStateOf<Long?>(null) }

    val unreadCount = remember(items) { items.count { !it.isRead } }
    val grouped = remember(items) {
        items.groupBy { formatDayHeader(context, it.postedAt) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 2.dp, bottom = 16.dp)
    ) {
        if (unreadCount > 0) {
            item(key = "unread_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$unreadCount unread",
                        color = c.muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.pillActive)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onMarkAllRead(items.filter { !it.isRead }.map { it.id })
                            }
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = c.accent, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Mark all read", color = c.accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (items.isEmpty()) {
            item {
                val (title, subtitle) = when {
                    isSearching -> "No matching notifications" to "Try a different search keyword."
                    activeFilter == VaultFilter.WATCHED -> "No keyword matches yet" to "Add words in Settings → Watch keywords."
                    activeFilter == VaultFilter.DELETED -> "No deleted alerts" to "Deleted messages from enabled apps appear here."
                    hasAppFilter -> "No alerts for this app" to "Clear the app filter to view all history."
                    else -> "No notifications here" to "Enable apps from the Apps tab to start saving."
                }
                SpoolEmptyState(
                    icon = Icons.Rounded.NotificationsNone,
                    title = title,
                    subtitle = subtitle
                )
            }
        } else {
            grouped.forEach { (dayLabel, dayItems) ->
                item(key = "hdr_$dayLabel") {
                    Text(
                        text = dayLabel,
                        color = c.muted,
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
                            .background(if (expanded) c.surface else Color.Transparent)
                            .animateContentSize()
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!item.isRead) onMarkRead(item.id)
                                expandedId = if (expanded) null else item.id
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconCircle(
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
                                        color = c.text,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!item.isRead) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(if (item.isDeleted) c.coral else c.accent)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = formatCompactTime(context, item.postedAt),
                                            color = when {
                                                item.isDeleted -> c.coral
                                                !item.isRead -> c.accent
                                                else -> c.muted
                                            },
                                            fontSize = 11.5.sp,
                                            fontWeight = if (!item.isRead) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                                Spacer(Modifier.height(3.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (item.isDeleted) {
                                        Icon(Icons.Rounded.Block, contentDescription = null, tint = c.coral, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(5.dp))
                                    }
                                    Text(
                                        text = item.text,
                                        color = if (expanded) c.text else c.muted,
                                        fontSize = 13.5.sp,
                                        maxLines = if (expanded) Int.MAX_VALUE else 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (item.isMatched || item.category == "finance" || item.category == "promo" || item.category == "social") {
                                    Spacer(Modifier.height(5.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        if (item.isMatched) {
                                            Text(
                                                text = "Keyword",
                                                color = c.amber,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(c.amber.copy(alpha = 0.14f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        CategoryDotTag(item.category)
                                    }
                                }
                                if (expanded) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(item.appLabel, color = c.dim, fontSize = 11.5.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            MiniPill(Icons.Rounded.ContentCopy, "Copy", c.accent) { onCopyText(item.text) }
                                            MiniPill(Icons.Rounded.DeleteOutline, "Delete", c.coral) {
                                                expandedId = null
                                                onDeleteItem(item.id)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(
                            color = c.lineSoft,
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
private fun MiniPill(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = tint, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
