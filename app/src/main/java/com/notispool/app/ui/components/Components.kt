package com.notispool.app.ui.components

import android.content.Context
import android.text.format.DateUtils
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.ui.VaultFilter
import com.notispool.app.ui.VaultTab
import com.notispool.app.ui.theme.SpoolColors
import kotlin.math.abs

private val avatarPalette = listOf(
    Color(0xFF1B3A2B) to SpoolColors.Accent,
    Color(0xFF182D3D) to SpoolColors.Blue,
    Color(0xFF331B2B) to SpoolColors.Pink,
    Color(0xFF26203A) to SpoolColors.Purple,
    Color(0xFF2B2415) to SpoolColors.Amber,
    Color(0xFF351E1D) to SpoolColors.Red
)

fun formatCompactTime(context: Context, epochMs: Long): String {
    val now = System.currentTimeMillis()
    val diff = (now - epochMs).coerceAtLeast(0L)
    return when {
        diff < 60_000L -> "now"
        diff < 3_600_000L -> "${diff / 60_000L}m"
        diff < 86_400_000L -> "${diff / 3_600_000L}h"
        else -> DateUtils.formatDateTime(
            context,
            epochMs,
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
        )
    }
}

fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

@Composable
fun AvatarBadge(
    label: String,
    seed: String,
    size: Dp = 42.dp,
    appTag: String? = null
) {
    val (bg, fg) = avatarPalette[abs(seed.hashCode()) % avatarPalette.size]
    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(14.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initialsOf(label),
                color = fg,
                fontSize = if (size >= 40.dp) 14.sp else 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        if (!appTag.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(15.dp)
                    .clip(CircleShape)
                    .background(fg)
                    .border(2.dp, SpoolColors.Surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = appTag.take(1).uppercase(),
                    color = Color.Black,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun SpoolTopBar(
    permEnabled: Boolean,
    listenerConnected: Boolean,
    onStatusClick: () -> Unit,
    onSearchClick: () -> Unit,
    onLockClick: () -> Unit
) {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "alpha"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(SpoolColors.Accent, SpoolColors.Blue))),
                contentAlignment = Alignment.Center
            ) {
                Text("N", color = Color(0xFF05120B), fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Notispool",
                color = SpoolColors.Text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp
            )
            Spacer(Modifier.width(10.dp))
            val (pillText, pillColor, shouldPulse) = when {
                permEnabled && listenerConnected -> Triple("LIVE", SpoolColors.Accent, true)
                permEnabled -> Triple("WAIT", SpoolColors.Amber, true)
                else -> Triple("OFF", SpoolColors.Red, false)
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(pillColor.copy(alpha = 0.13f))
                    .border(1.dp, pillColor.copy(alpha = 0.32f), CircleShape)
                    .clickable(onClick = onStatusClick)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .alpha(if (shouldPulse) pulse else 1f)
                        .clip(CircleShape)
                        .background(pillColor)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = pillText,
                    color = pillColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallIconButton(Icons.Rounded.Search, "Search", onSearchClick)
            SmallIconButton(Icons.Rounded.Lock, "Lock", onLockClick)
        }
    }
}

@Composable
fun SmallIconButton(icon: ImageVector, contentDesc: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SpoolColors.Surface2)
            .border(1.dp, SpoolColors.Line, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDesc, tint = SpoolColors.Text, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun FilterChipsRow(selected: VaultFilter, onSelect: (VaultFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            VaultFilter.ALL to "All",
            VaultFilter.DELETED to "Deleted",
            VaultFilter.STARRED to "Starred"
        ).forEach { (filter, label) ->
            val active = filter == selected
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (active) SpoolColors.Text else SpoolColors.Surface)
                    .border(
                        1.dp,
                        if (active) SpoolColors.Text else SpoolColors.Line,
                        CircleShape
                    )
                    .clickable { onSelect(filter) }
                    .padding(horizontal = 13.dp, vertical = 6.dp)
            ) {
                Text(
                    text = label,
                    color = if (active) Color.Black else SpoolColors.Muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun StatTile(value: String, label: String, valueColor: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = SpoolColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SpoolColors.Line)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = valueColor, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(2.dp))
            Text(label, color = SpoolColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
        }
    }
}

@Composable
fun DeletedBadge(text: String = "DELETED") {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(SpoolColors.Red.copy(alpha = 0.16f))
            .border(1.dp, SpoolColors.Red.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            color = SpoolColors.Red,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp
        )
    }
}

@Composable
fun SpoolBottomBar(selected: VaultTab, onSelect: (VaultTab) -> Unit) {
    Surface(
        color = Color(0xFF07080B),
        border = BorderStroke(1.dp, SpoolColors.Line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NavItem("Chats", Icons.Rounded.ChatBubbleOutline, selected == VaultTab.CHATS, Modifier.weight(1f)) {
                onSelect(VaultTab.CHATS)
            }
            NavItem("Feed", Icons.Rounded.NotificationsNone, selected == VaultTab.FEED, Modifier.weight(1f)) {
                onSelect(VaultTab.FEED)
            }
            NavItem("Digest", Icons.Rounded.Schedule, selected == VaultTab.DIGEST, Modifier.weight(1f)) {
                onSelect(VaultTab.DIGEST)
            }
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) SpoolColors.Surface2 else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) SpoolColors.Text else SpoolColors.Muted,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = if (active) SpoolColors.Text else SpoolColors.Muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
