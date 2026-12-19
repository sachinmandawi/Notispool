package com.notispool.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SpoolColors {
    val Bg = Color(0xFF000000)
    val Surface = Color(0xFF0C0E13)
    val Surface2 = Color(0xFF151922)
    val SurfaceGlass = Color(0xF010131A)
    val Line = Color(0xFF212633)
    val LineSoft = Color(0xFF181C26)
    val LineBright = Color(0xFF323A4D)
    val Text = Color(0xFFF4F6FA)
    val Muted = Color(0xFF7E879A)
    val Dim = Color(0xFF535B6E)
    val Accent = Color(0xFF3DDC84)
    val Blue = Color(0xFF529CCA)
    val Red = Color(0xFFFF5C6C)
    val Amber = Color(0xFFF5B942)
    val Purple = Color(0xFF9B7DFF)
    val Pink = Color(0xFFFF6EA8)
}

private val SpoolDarkScheme = darkColorScheme(
    primary = SpoolColors.Accent,
    secondary = SpoolColors.Blue,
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
