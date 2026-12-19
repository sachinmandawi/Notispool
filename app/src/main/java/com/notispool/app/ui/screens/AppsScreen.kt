package com.notispool.app.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.AppRuleCount
import com.notispool.app.ui.components.AppIconTile
import com.notispool.app.ui.components.SpoolEmptyState
import com.notispool.app.ui.components.SpoolSwitch
import com.notispool.app.ui.components.SpoolTagPill
import com.notispool.app.ui.theme.SpoolPaletteCurrent

/**
 * In-app App Drawer showing exact notification count badges per app,
 * quick filter jump to that app's saved history, and granular rules:
 * Save ON/OFF · Digest Mute ON/OFF · Auto-dismiss from shade ON/OFF.
 */
@Composable
fun AppsScreen(
    apps: List<AppRuleCount>,
    onOpenAppHistory: (packageName: String, appLabel: String) -> Unit,
    onToggleSave: (String, Boolean) -> Unit,
    onToggleMute: (String, Boolean) -> Unit,
    onToggleDismiss: (String, Boolean) -> Unit
) {
    val c = SpoolPaletteCurrent
    val haptics = LocalHapticFeedback.current
    var sortBy by remember { mutableStateOf("COUNT") } // COUNT | NAME | MUTED
    var expandedPkg by remember { mutableStateOf<String?>(null) }

    val sorted = remember(apps, sortBy) {
        when (sortBy) {
            "NAME" -> apps.sortedBy { it.appLabel.lowercase() }
            "MUTED" -> apps.sortedWith(compareByDescending<AppRuleCount> { it.digestMuted }.thenByDescending { it.totalCount })
            else -> apps.sortedWith(compareByDescending<AppRuleCount> { it.todayCount }.thenByDescending { it.totalCount })
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item(key = "sort_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${apps.size} apps tracked",
                    color = c.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("COUNT" to "Active", "NAME" to "A–Z", "MUTED" to "Muted").forEach { (key, label) ->
                        val active = sortBy == key
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) c.pillActive else c.surface)
                                .border(1.dp, if (active) c.accent.copy(alpha = 0.45f) else c.line, RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    sortBy = key
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(label, color = if (active) c.accent else c.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (sorted.isEmpty()) {
            item(key = "empty") {
                SpoolEmptyState(
                    icon = Icons.Rounded.Apps,
                    title = "Apps with notification counts appear here automatically"
                )
            }
        } else {
            items(sorted, key = { it.packageName }) { app ->
                val expanded = expandedPkg == app.packageName
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.surface)
                        .border(
                            1.dp,
                            when {
                                !app.saveEnabled -> c.coral.copy(alpha = 0.35f)
                                expanded -> c.accent.copy(alpha = 0.45f)
                                else -> c.line
                            },
                            RoundedCornerShape(20.dp)
                        )
                        .animateContentSize()
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            expandedPkg = if (expanded) null else app.packageName
                        }
                        .padding(13.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIconTile(
                            packageName = app.packageName,
                            label = app.appLabel,
                            size = 46.dp,
                            badgeCount = app.todayCount
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appLabel,
                                color = c.text,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "${app.totalCount} total",
                                    color = c.muted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                if (app.deletedCount > 0) {
                                    SpoolTagPill("${app.deletedCount} DEL", c.coral)
                                }
                                if (app.digestMuted) {
                                    SpoolTagPill("MUTED", c.mint)
                                }
                                if (!app.saveEnabled) {
                                    SpoolTagPill("BLOCKED", c.coral)
                                }
                            }
                        }
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Rules",
                            tint = c.muted,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    if (expanded) {
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = c.lineSoft, thickness = 1.dp)
                        Spacer(Modifier.height(10.dp))

                        AppRuleToggle("Save notifications", app.saveEnabled) {
                            onToggleSave(app.packageName, it)
                        }
                        Spacer(Modifier.height(8.dp))
                        AppRuleToggle("Mute to Daily Digest", app.digestMuted) {
                            onToggleMute(app.packageName, it)
                        }
                        Spacer(Modifier.height(8.dp))
                        AppRuleToggle("Auto-dismiss from status bar", app.dismissFromShade) {
                            onToggleDismiss(app.packageName, it)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(c.pillActive)
                                .clickable { onOpenAppHistory(app.packageName, app.appLabel) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "View ${app.totalCount} saved alerts",
                                color = c.accent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRuleToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = c.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        SpoolSwitch(checked = checked, onCheckedChange = onChange)
    }
}
