package com.notispool.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.notispool.app.data.prefs.ThemeMode

data class SpoolPalette(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val pillActive: Color,
    val dockBg: Color,
    val line: Color,
    val lineSoft: Color,
    val text: Color,
    val muted: Color,
    val dim: Color,
    val accent: Color,
    val onAccent: Color,
    val mint: Color,
    val coral: Color,
    val amber: Color,
    val cyan: Color,
    val violet: Color
)

/**
 * Distinct Notispool signature palettes:
 * Electric Indigo + Soft Mint + Warm Coral.
 */
val DarkPalette = SpoolPalette(
    isDark = true,
    bg = Color(0xFF0A0B10),
    surface = Color(0xFF12141D),
    surface2 = Color(0xFF1A1D29),
    pillActive = Color(0xFF212642),
    dockBg = Color(0xF5141722),
    line = Color(0xFF252A3A),
    lineSoft = Color(0xFF1B1F2C),
    text = Color(0xFFF3F5FA),
    muted = Color(0xFF8B93A8),
    dim = Color(0xFF5D657A),
    accent = Color(0xFF7080FF),
    onAccent = Color(0xFFFFFFFF),
    mint = Color(0xFF2ED5A8),
    coral = Color(0xFFFF5D73),
    amber = Color(0xFFFFB84D),
    cyan = Color(0xFF3EC6FF),
    violet = Color(0xFFA78BFA)
)

val LightPalette = SpoolPalette(
    isDark = false,
    bg = Color(0xFFF4F6FA),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFEAEEF6),
    pillActive = Color(0xFFE3E7FF),
    dockBg = Color(0xF5FFFFFF),
    line = Color(0xFFDCE1EC),
    lineSoft = Color(0xFFEAEFF7),
    text = Color(0xFF0F1320),
    muted = Color(0xFF5D667A),
    dim = Color(0xFF8C95A8),
    accent = Color(0xFF4B58E8),
    onAccent = Color(0xFFFFFFFF),
    mint = Color(0xFF11A882),
    coral = Color(0xFFE13A53),
    amber = Color(0xFFD1820C),
    cyan = Color(0xFF0B8AC2),
    violet = Color(0xFF6D4AFF)
)

val AmoledPalette = SpoolPalette(
    isDark = true,
    bg = Color(0xFF000000),
    surface = Color(0xFF0B0C11),
    surface2 = Color(0xFF14161F),
    pillActive = Color(0xFF1F2440),
    dockBg = Color(0xF50C0D14),
    line = Color(0xFF222534),
    lineSoft = Color(0xFF161822),
    text = Color(0xFFF5F7FC),
    muted = Color(0xFF868EA3),
    dim = Color(0xFF555C70),
    accent = Color(0xFF7B8AFF),
    onAccent = Color(0xFFFFFFFF),
    mint = Color(0xFF31DFB1),
    coral = Color(0xFFFF6278),
    amber = Color(0xFFFFBF59),
    cyan = Color(0xFF45CEFF),
    violet = Color(0xFFB39DFF)
)

val LocalSpoolColors = staticCompositionLocalOf { DarkPalette }

val SpoolPaletteCurrent: SpoolPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalSpoolColors.current

@Composable
fun resolvePalette(themeMode: ThemeMode): Pair<SpoolPalette, androidx.compose.material3.ColorScheme> {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current

    return when (themeMode) {
        ThemeMode.DARK -> DarkPalette to darkColorScheme(
            primary = DarkPalette.accent,
            secondary = DarkPalette.mint,
            background = DarkPalette.bg,
            surface = DarkPalette.surface,
            surfaceVariant = DarkPalette.surface2,
            onPrimary = DarkPalette.onAccent,
            onBackground = DarkPalette.text,
            onSurface = DarkPalette.text,
            onSurfaceVariant = DarkPalette.muted,
            outline = DarkPalette.line,
            error = DarkPalette.coral
        )

        ThemeMode.LIGHT -> LightPalette to lightColorScheme(
            primary = LightPalette.accent,
            secondary = LightPalette.mint,
            background = LightPalette.bg,
            surface = LightPalette.surface,
            surfaceVariant = LightPalette.surface2,
            onPrimary = LightPalette.onAccent,
            onBackground = LightPalette.text,
            onSurface = LightPalette.text,
            onSurfaceVariant = LightPalette.muted,
            outline = LightPalette.line,
            error = LightPalette.coral
        )

        ThemeMode.AMOLED -> AmoledPalette to darkColorScheme(
            primary = AmoledPalette.accent,
            secondary = AmoledPalette.mint,
            background = AmoledPalette.bg,
            surface = AmoledPalette.surface,
            surfaceVariant = AmoledPalette.surface2,
            onPrimary = AmoledPalette.onAccent,
            onBackground = AmoledPalette.text,
            onSurface = AmoledPalette.text,
            onSurfaceVariant = AmoledPalette.muted,
            outline = AmoledPalette.line,
            error = AmoledPalette.coral
        )

        ThemeMode.MATERIAL -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val scheme = if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                val palette = SpoolPalette(
                    isDark = systemDark,
                    bg = scheme.background,
                    surface = scheme.surfaceContainerLow,
                    surface2 = scheme.surfaceContainerHigh,
                    pillActive = scheme.primaryContainer,
                    dockBg = scheme.surfaceContainer.copy(alpha = 0.96f),
                    line = scheme.outlineVariant,
                    lineSoft = scheme.outlineVariant.copy(alpha = 0.5f),
                    text = scheme.onSurface,
                    muted = scheme.onSurfaceVariant,
                    dim = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                    accent = scheme.primary,
                    onAccent = scheme.onPrimary,
                    mint = scheme.tertiary,
                    coral = scheme.error,
                    amber = if (systemDark) Color(0xFFFFC145) else Color(0xFFD1820C),
                    cyan = scheme.secondary,
                    violet = scheme.tertiary
                )
                palette to scheme
            } else {
                resolvePalette(if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT)
            }
        }
    }
}

@Composable
fun NotispoolTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val (palette, scheme) = resolvePalette(themeMode)
    CompositionLocalProvider(LocalSpoolColors provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            content = content
        )
    }
}
