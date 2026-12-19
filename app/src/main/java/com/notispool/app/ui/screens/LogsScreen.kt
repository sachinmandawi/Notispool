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
import com.notispool.app.ui.components.HeaderIconButton
import com.notispool.app.ui.theme.SpoolPaletteCurrent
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderIconButton(Icons.Rounded.ArrowBack, "Back", onBack)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Diagnostic logs", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                Text("${entries.size} events", color = c.muted, fontSize = 11.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HeaderIconButton(Icons.Rounded.ContentCopy, "Copy", onCopy)
                HeaderIconButton(Icons.Rounded.Share, "Share", onShare)
                HeaderIconButton(Icons.Rounded.DeleteOutline, "Clear", onClear)
            }
        }
        HorizontalDivider(color = c.lineSoft, thickness = 1.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DiagCell("PERM", if (permEnabled) "ON" else "OFF", if (permEnabled) c.mint else c.coral, Modifier.weight(1f).clickable(onClick = onOpenSettings))
            DiagCell("BIND", if (listenerConnected) "LIVE" else "NO", if (listenerConnected) c.mint else c.amber, Modifier.weight(1f).clickable(onClick = onRebind))
            DiagCell("SAVED", "$totalSaved", c.accent, Modifier.weight(1f))
        }

        if (!permEnabled || !listenerConnected) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiagAction(if (permEnabled) "Force Rebind" else "Enable Access", c.accent, Modifier.weight(1f), if (permEnabled) onRebind else onOpenSettings)
                DiagAction("Autostart", c.cyan, Modifier.weight(1f), onOpenAutostart)
                DiagAction("App Info", c.amber, Modifier.weight(1f), onOpenAppInfo)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(c.surface)
                .border(1.dp, c.line, RoundedCornerShape(18.dp)),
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
                        LogLevel.SAVED -> c.mint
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
private fun DiagCell(label: String, value: String, color: Color, modifier: Modifier) {
    val c = SpoolPaletteCurrent
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = c.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
    }
}

@Composable
private fun DiagAction(label: String, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = SpoolPaletteCurrent
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface)
            .border(1.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = tint, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}
