package com.notispool.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.ui.theme.SpoolColors
import com.notispool.app.util.LogEntry
import com.notispool.app.util.LogLevel

@Composable
fun LogsScreen(
    entries: List<LogEntry>,
    permEnabled: Boolean,
    listenerConnected: Boolean,
    totalSaved: Int,
    onBack: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onClear: () -> Unit,
    onRebind: () -> Unit,
    onOpenAutostart: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppInfo: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpoolColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpoolColors.Bar)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = SpoolColors.Text)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Diagnostic logs", color = SpoolColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Text("${entries.size} events", color = SpoolColors.Muted, fontSize = 11.5.sp)
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = SpoolColors.Text)
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = SpoolColors.Text)
            }
            IconButton(onClick = onClear) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear", tint = SpoolColors.Text)
            }
        }
        HorizontalDivider(color = SpoolColors.Line, thickness = 1.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DiagPill(
                label = "PERM",
                value = if (permEnabled) "ON" else "OFF",
                color = if (permEnabled) SpoolColors.Accent else SpoolColors.Red,
                modifier = Modifier.weight(1f).clickable(onClick = onOpenSettings)
            )
            DiagPill(
                label = "BIND",
                value = if (listenerConnected) "LIVE" else "NO",
                color = if (listenerConnected) SpoolColors.Accent else SpoolColors.Amber,
                modifier = Modifier.weight(1f).clickable(onClick = onRebind)
            )
            DiagPill(
                label = "SAVED",
                value = totalSaved.toString(),
                color = SpoolColors.Blue,
                modifier = Modifier.weight(1f)
            )
        }

        if (!permEnabled || !listenerConnected) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionChip(
                        label = if (permEnabled) "Force Rebind" else "Enable Access",
                        tint = SpoolColors.Accent,
                        modifier = Modifier.weight(1f),
                        onClick = if (permEnabled) onRebind else onOpenSettings
                    )
                    ActionChip(
                        label = "Autostart",
                        tint = SpoolColors.Blue,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAutostart
                    )
                    ActionChip(
                        label = "App Info",
                        tint = SpoolColors.Amber,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAppInfo
                    )
                }
                Text(
                    text = "HyperOS / MIUI: Autostart ON • Battery No restrictions • Lock in Recents",
                    color = SpoolColors.Muted,
                    fontSize = 10.5.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SpoolColors.Surface)
                .border(1.dp, SpoolColors.Line, RoundedCornerShape(16.dp)),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (entries.isEmpty()) {
                item {
                    Text(
                        text = "No logs yet. Trigger a notification to inspect.",
                        color = SpoolColors.Muted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    val color = when (entry.level) {
                        LogLevel.SAVED -> SpoolColors.Accent
                        LogLevel.WARN -> SpoolColors.Amber
                        LogLevel.ERROR -> SpoolColors.Red
                        LogLevel.INFO -> SpoolColors.Blue
                    }
                    Text(
                        text = entry.formatLine(),
                        color = color,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DiagPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = SpoolColors.Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
        }
    }
}

@Composable
private fun ActionChip(label: String, tint: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SpoolColors.Surface2)
            .border(1.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = tint, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}
