package com.notispool.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Calm dark messaging-inspired palette tailored for Notispool.
 */
object SpoolColors {
    val Bg = Color(0xFF0B141A)
    val Bar = Color(0xFF0B141A)
    val NavBar = Color(0xFF0B141A)
    val Surface = Color(0xFF111B21)
    val Surface2 = Color(0xFF1F2C34)
    val Bubble = Color(0xFF202C33)
    val PillActive = Color(0xFF0F3B2E)
    val Line = Color(0xFF1F2C34)
    val LineSoft = Color(0xFF172229)
    val LineBright = Color(0xFF2A3942)
    val Text = Color(0xFFE9EDEF)
    val Muted = Color(0xFF8696A0)
    val Dim = Color(0xFF667781)
    val Accent = Color(0xFF21C063)
    val AccentSoft = Color(0xFF00A884)
    val Blue = Color(0xFF53BDEB)
    val Red = Color(0xFFF15C6D)
    val Amber = Color(0xFFFFC145)
    val Purple = Color(0xFFB39DFF)
    val Pink = Color(0xFFFF7AA8)
}

private val SpoolDarkScheme = darkColorScheme(
    primary = SpoolColors.Accent,
    secondary = SpoolColors.AccentSoft,
    background = SpoolColors.Bg,
    surface = SpoolColors.Surface,
    surfaceVariant = SpoolColors.Surface2,
    onPrimary = Color(0xFF04140B),
    onBackground = SpoolColors.Text,
    onSurface = SpoolColors.Text,
    onSurfaceVariant = SpoolColors.Muted,
    outline = SpoolColors.Line,
    error = SpoolColors.Red
)

@Composable
fun NotispoolTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SpoolDarkScheme,
        content = content
    )
}
