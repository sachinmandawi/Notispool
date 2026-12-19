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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronRight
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
import com.notispool.app.ui.components.SpoolDialog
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
 * Pure ON/OFF App Drawer for all launchable installed apps on the phone.
 * Notification counts are intentionally excluded here so this tab stays clean & focused.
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
    var mode by remember { mutableStateOf("ALL") } // ALL | ON
    var activePkg by remember { mutableStateOf<String?>(null) }
    val selectedApp = remember(apps, activePkg) { apps.firstOrNull { it.packageName == activePkg } }

    val visibleApps = remember(apps, mode) {
        when (mode) {
            "ON" -> apps.filter { it.saveEnabled }.sortedBy { it.appLabel.lowercase() }
            else -> apps.sortedWith(
                compareByDescending<ManagedAppItem> { it.saveEnabled }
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
                        "ON" to "On ($enabledCount)"
                    ).forEach { (key, label) ->
                        val active = mode == key
                        Text(
                            text = label,
                            color = if (active) c.accent else c.muted,
                            fontSize = 12.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) c.pillActive else c.surface2)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    mode = key
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
                if (enabledCount > 0) {
                    Text(
                        text = "Turn all off",
                        color = c.coral,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onTurnAllOff)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (visibleApps.isEmpty()) {
            item(key = "empty") {
                SpoolEmptyState(
                    icon = Icons.Rounded.Apps,
                    title = if (mode == "ON") "No apps turned on" else "Loading apps...",
                    subtitle = if (mode == "ON") "Turn on apps from All to save their notifications." else null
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
                            size = 46.dp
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
                            val (sub, subColor) = when {
                                app.digestMuted -> "Muted to digest" to c.mint
                                app.saveEnabled -> "On" to c.accent
                                else -> "Off" to c.muted
                            }
                            Text(
                                text = sub,
                                color = subColor,
                                fontSize = 12.5.sp,
                                maxLines = 1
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
                        modifier = Modifier.padding(start = 76.dp)
                    )
                }
            }
        }
    }

    selectedApp?.let { app ->
        SpoolDialog(onDismissRequest = { activePkg = null }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconCircle(packageName = app.packageName, label = app.appLabel, size = 32.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = app.appLabel,
                    color = c.text,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp)
            AppRuleToggleRow("Save notifications", app.saveEnabled) {
                onToggleSave(app.packageName, app.appLabel, it)
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.6.dp)
            AppRuleToggleRow("Mute to Daily Digest", app.digestMuted) {
                onToggleMute(app.packageName, app.appLabel, it)
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.6.dp)
            AppRuleToggleRow("Auto-dismiss from bar", app.dismissFromShade) {
                onToggleDismiss(app.packageName, app.appLabel, it)
            }
            if (app.totalCount > 0) {
                HorizontalDivider(color = c.lineSoft, thickness = 0.6.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            activePkg = null
                            onOpenAppHistory(app.packageName, app.appLabel)
                        }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Open saved history", color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                }
            }
            HorizontalDivider(color = c.lineSoft, thickness = 0.7.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { activePkg = null }) {
                    Text("Done", color = c.accent, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AppRuleToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = c.text, fontSize = 14.sp)
        SpoolSwitch(checked = checked, onCheckedChange = onChange)
    }
}
