package com.notispool.app.ui.screens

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
import com.notispool.app.ui.components.consumeOverlayTouches
import com.notispool.app.ui.theme.SpoolPaletteCurrent
import com.notispool.app.ui.theme.SpoolThemeMetaCurrent
import com.notispool.app.ui.theme.spoolScreenWallpaper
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
    val c = SpoolPaletteCurrent
    val themeMeta = SpoolThemeMetaCurrent
    val logsWallpaperMod = if (themeMeta.hasArt) {
        Modifier.spoolScreenWallpaper(themeId = themeMeta.themeId, baseColor = c.bg, alpha = 1f)
    } else {
        Modifier
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .then(logsWallpaperMod)
            .consumeOverlayTouches()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (themeMeta.hasArt) Color.Transparent else c.bar)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = c.text)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Diagnostic logs", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Text("${entries.size} events", color = c.muted, fontSize = 11.5.sp)
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = c.text)
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = c.text)
            }
            IconButton(onClick = onClear) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear", tint = c.text)
            }
        }
        HorizontalDivider(color = c.lineSoft, thickness = 1.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DiagPill("PERM", if (permEnabled) "ON" else "OFF", if (permEnabled) c.accent else c.coral, Modifier.weight(1f))
            DiagPill("BIND", if (listenerConnected) "LIVE" else "NO", if (listenerConnected) c.accent else c.amber, Modifier.weight(1f))
            DiagPill("SAVED", "$totalSaved", c.cyan, Modifier.weight(1f))
        }

        if (!permEnabled || !listenerConnected) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiagBtn(if (permEnabled) "Force Rebind" else "Enable Access", c.accent, Modifier.weight(1f), if (permEnabled) onRebind else onOpenSettings)
                DiagBtn("Autostart", c.cyan, Modifier.weight(1f), onOpenAutostart)
                DiagBtn("App Info", c.amber, Modifier.weight(1f), onOpenAppInfo)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (themeMeta.hasArt) c.surface.copy(alpha = 0.86f) else c.surface)
                .border(1.dp, c.line, RoundedCornerShape(14.dp)),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (entries.isEmpty()) {
                item {
                    Text(
                        text = "No log entries yet.",
                        color = c.muted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    val col = when (entry.level) {
                        LogLevel.SAVED -> c.accent
                        LogLevel.WARN -> c.amber
                        LogLevel.ERROR -> c.coral
                        LogLevel.INFO -> c.cyan
                    }
                    Text(
                        text = entry.formatLine(),
                        color = col,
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
private fun DiagPill(label: String, value: String, color: Color, modifier: Modifier) {
    val c = SpoolPaletteCurrent
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(label, color = c.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DiagBtn(label: String, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = SpoolPaletteCurrent
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(c.surface2)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = tint, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
