package com.notispool.app.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.ui.components.AppIconCircle
import com.notispool.app.ui.components.CountCircleBadge
import com.notispool.app.ui.components.SpoolEmptyState
import com.notispool.app.ui.components.SpoolSwitch
import com.notispool.app.ui.theme.SpoolPaletteCurrent

data class ManagedAppItem(
    val packageName: String,
    val appLabel: String,
    val saveEnabled: Boolean,
    val digestMuted: Boolean,
    val dismissFromShade: Boolean,
    val todayCount: Int,
    val totalCount: Int,
    val deletedCount: Int
)

/**
 * Full phone App Drawer: lists ALL launchable installed apps.
 * Every app starts OFF by default — users manually toggle ON the ones they want saved.
 * Clean circular notification count badge sits clearly beside the toggle.
 */
@Composable
fun AppsScreen(
    apps: List<ManagedAppItem>,
    enabledCount: Int,
    totalInstalled: Int,
    onOpenAppHistory: (packageName: String, appLabel: String) -> Unit,
    onToggleSave: (packageName: String, appLabel: String, enabled: Boolean) -> Unit,
    onToggleMute: (packageName: String, appLabel: String, muted: Boolean) -> Unit,
    onToggleDismiss: (packageName: String, appLabel: String, dismiss: Boolean) -> Unit,
    onTurnAllOff: () -> Unit
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current
    var mode by remember { mutableStateOf("ALL") } // ALL | ON | ACTIVE
    var activePkg by remember { mutableStateOf<String?>(null) }
    val selectedApp = remember(apps, activePkg) { apps.firstOrNull { it.packageName == activePkg } }

    val visibleApps = remember(apps, mode) {
        when (mode) {
            "ON" -> apps.filter { it.saveEnabled }.sortedByDescending { it.todayCount }
            "ACTIVE" -> apps.filter { it.totalCount > 0 }.sortedByDescending { it.todayCount }
            else -> apps.sortedWith(
                compareByDescending<ManagedAppItem> { it.saveEnabled }
                    .thenByDescending { it.todayCount }
                    .thenBy { it.appLabel.lowercase() }
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 2.dp, bottom = 16.dp)
    ) {
        item(key = "filter_strip") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "ALL" to "All ($totalInstalled)",
                        "ON" to "On ($enabledCount)",
                        "ACTIVE" to "Saved"
                    ).forEach { (key, label) ->
                        val active = mode == key
                        Text(
                            text = label,
                            color = if (active) c.accent else c.muted,
                            fontSize = 12.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) c.pillActive else c.surface2)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    mode = key
                                }
                                .padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                }
                if (enabledCount > 0) {
                    Text(
                        text = "All off",
                        color = c.coral,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onTurnAllOff)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (visibleApps.isEmpty()) {
            item(key = "empty") {
                SpoolEmptyState(
                    icon = Icons.Rounded.Apps,
                    title = when (mode) {
                        "ON" -> "No apps turned on"
                        "ACTIVE" -> "No saved alerts yet"
                        else -> "Loading apps..."
                    },
                    subtitle = if (mode == "ON") "Toggle ON apps from All to capture notifications." else null
                )
            }
        } else {
            items(visibleApps, key = { it.packageName }) { app ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activePkg = app.packageName
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconCircle(
                            packageName = app.packageName,
                            label = app.appLabel,
                            size = 48.dp
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appLabel,
                                color = c.text,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            val sub = when {
                                app.digestMuted -> "On • Muted to digest"
                                app.saveEnabled -> if (app.totalCount > 0) "Saving • ${app.totalCount} total" else "Saving enabled"
                                app.totalCount > 0 -> "Off • ${app.totalCount} saved before"
                                else -> "Off"
                            }
                            Text(
                                text = sub,
                                color = if (app.saveEnabled) c.accent else c.muted,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Large crisp circular notification count badge
                        if (app.todayCount > 0 || app.deletedCount > 0) {
                            Spacer(Modifier.width(8.dp))
                            CountCircleBadge(
                                count = if (app.todayCount > 0) app.todayCount else app.deletedCount,
                                backgroundColor = if (app.deletedCount > 0 && app.todayCount == 0) c.coral else c.accent,
                                contentColor = c.onAccent,
                                size = 25.dp
                            )
                        }

                        Spacer(Modifier.width(12.dp))
                        SpoolSwitch(
                            checked = app.saveEnabled,
                            onCheckedChange = { onToggleSave(app.packageName, app.appLabel, it) }
                        )
                    }
                    HorizontalDivider(
                        color = c.lineSoft,
                        thickness = 0.7.dp,
                        modifier = Modifier.padding(start = 78.dp)
                    )
                }
            }
        }
    }

    selectedApp?.let { app ->
        AlertDialog(
            onDismissRequest = { activePkg = null },
            containerColor = c.surface,
            titleContentColor = c.text,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconCircle(packageName = app.packageName, label = app.appLabel, size = 38.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(app.appLabel, fontSize = 16.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${app.todayCount} today • ${app.totalCount} total", color = c.muted, fontSize = 12.sp)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DialogSwitchRow("Save notifications", app.saveEnabled) {
                        onToggleSave(app.packageName, app.appLabel, it)
                    }
                    DialogSwitchRow("Mute to Daily Digest", app.digestMuted) {
                        onToggleMute(app.packageName, app.appLabel, it)
                    }
                    DialogSwitchRow("Auto-dismiss from bar", app.dismissFromShade) {
                        onToggleDismiss(app.packageName, app.appLabel, it)
                    }
                    if (app.totalCount > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.pillActive)
                                .clickable {
                                    activePkg = null
                                    onOpenAppHistory(app.packageName, app.appLabel)
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("View ${app.totalCount} saved alerts", color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activePkg = null }) {
                    Text("Done", color = c.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun DialogSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = c.text, fontSize = 14.sp)
        SpoolSwitch(checked = checked, onCheckedChange = onChange)
    }
}
