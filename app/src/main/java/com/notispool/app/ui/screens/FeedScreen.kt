package com.notispool.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Stream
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
import com.notispool.app.ui.components.AppIconTile
import com.notispool.app.ui.components.CategoryBadge
import com.notispool.app.ui.components.SpoolEmptyState
import com.notispool.app.ui.components.SpoolTagPill
import com.notispool.app.ui.components.formatCompactTime
import com.notispool.app.ui.components.formatDayHeader
import com.notispool.app.ui.theme.SpoolPaletteCurrent

@Composable
fun FeedScreen(
    items: List<NotificationEntity>,
    onToggleStar: (Long) -> Unit,
    onCopyText: (String) -> Unit,
    onDeleteItem: (Long) -> Unit
) {
    val c = SpoolPaletteCurrent
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var expandedId by remember { mutableStateOf<Long?>(null) }

    val grouped = remember(items) {
        items.groupBy { formatDayHeader(context, it.postedAt) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (items.isEmpty()) {
            item {
                SpoolEmptyState(
                    icon = Icons.Rounded.Stream,
                    title = "No matching notifications"
                )
            }
        } else {
            grouped.forEach { (dayLabel, dayItems) ->
                item(key = "hdr_$dayLabel") {
                    Text(
                        text = dayLabel,
                        color = c.dim,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 2.dp)
                    )
                }
                items(dayItems, key = { it.id }) { item ->
                    val expanded = expandedId == item.id
                    val stroke = when {
                        item.isMatched -> c.amber.copy(alpha = 0.5f)
                        item.isDeleted -> c.coral.copy(alpha = 0.45f)
                        expanded -> c.accent.copy(alpha = 0.5f)
                        else -> c.line
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.surface)
                            .border(1.dp, stroke, RoundedCornerShape(18.dp))
                            .animateContentSize()
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expandedId = if (expanded) null else item.id
                            }
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIconTile(
                                packageName = item.packageName,
                                label = item.appLabel,
                                size = 42.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        color = c.text,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = formatCompactTime(context, item.postedAt),
                                        color = if (item.isDeleted) c.coral else c.dim,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (item.isDeleted) {
                                        Icon(Icons.Rounded.Block, contentDescription = null, tint = c.coral, modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = item.text,
                                        color = if (expanded) c.text else c.muted,
                                        fontSize = 12.5.sp,
                                        maxLines = if (expanded) Int.MAX_VALUE else 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (item.isMatched || item.category == "finance" || item.category == "promo" || item.category == "social") {
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        if (item.isMatched) SpoolTagPill("WATCH", c.amber)
                                        CategoryBadge(item.category)
                                    }
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = if (item.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "Star",
                                tint = if (item.isStarred) c.amber else c.dim,
                                modifier = Modifier
                                    .size(21.dp)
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
                                Text(item.appLabel, color = c.dim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FeedActionChip(Icons.Rounded.ContentCopy, "Copy", c.accent) {
                                        onCopyText(item.text)
                                    }
                                    FeedActionChip(Icons.Rounded.DeleteOutline, "Delete", c.coral) {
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

@Composable
private fun FeedActionChip(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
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
        Text(label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
