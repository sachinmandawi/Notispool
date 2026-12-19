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
    val wallpaperPattern: Color,
    val bar: Color,
    val surface: Color,
    val surface2: Color,
    val bubble: Color,
    val bubbleDeleted: Color,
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
 * Clean chatting-app palettes across Dark, Light, AMOLED, and Material You.
 */
val DarkPalette = SpoolPalette(
    isDark = true,
    bg = Color(0xFF0B141A),
    wallpaperPattern = Color(0xFF131F26),
    bar = Color(0xFF0B141A),
    surface = Color(0xFF111B21),
    surface2 = Color(0xFF1F2C34),
    bubble = Color(0xFF202C33),
    bubbleDeleted = Color(0xFF2D191E),
    pillActive = Color(0xFF103629),
    dockBg = Color(0xFF0B141A),
    line = Color(0xFF223039),
    lineSoft = Color(0xFF182229),
    text = Color(0xFFE9EDEF),
    muted = Color(0xFF8696A0),
    dim = Color(0xFF667781),
    accent = Color(0xFF25D366),
    onAccent = Color(0xFF041A0C),
    mint = Color(0xFF00A884),
    coral = Color(0xFFF15C6D),
    amber = Color(0xFFFFC145),
    cyan = Color(0xFF53BDEB),
    violet = Color(0xFFB39DFF)
)

val LightPalette = SpoolPalette(
    isDark = false,
    bg = Color(0xFFFFFFFF),
    wallpaperPattern = Color(0xFFEAECEF),
    bar = Color(0xFFFFFFFF),
    surface = Color(0xFFF7F8FA),
    surface2 = Color(0xFFEDEFF2),
    bubble = Color(0xFFF0F2F5),
    bubbleDeleted = Color(0xFFFCECEF),
    pillActive = Color(0xFFD8FDD2),
    dockBg = Color(0xFFFFFFFF),
    line = Color(0xFFE2E5EA),
    lineSoft = Color(0xFFECEEF1),
    text = Color(0xFF111B21),
    muted = Color(0xFF54656F),
    dim = Color(0xFF7D8E98),
    accent = Color(0xFF1DAA61),
    onAccent = Color(0xFFFFFFFF),
    mint = Color(0xFF008069),
    coral = Color(0xFFD9304E),
    amber = Color(0xFFC97B08),
    cyan = Color(0xFF027EB5),
    violet = Color(0xFF6D4AFF)
)

val AmoledPalette = SpoolPalette(
    isDark = true,
    bg = Color(0xFF000000),
    wallpaperPattern = Color(0xFF0E1318),
    bar = Color(0xFF000000),
    surface = Color(0xFF0A0E12),
    surface2 = Color(0xFF151C22),
    bubble = Color(0xFF182026),
    bubbleDeleted = Color(0xFF281318),
    pillActive = Color(0xFF0E3323),
    dockBg = Color(0xFF000000),
    line = Color(0xFF1E272E),
    lineSoft = Color(0xFF12181D),
    text = Color(0xFFF2F5F7),
    muted = Color(0xFF83929B),
    dim = Color(0xFF5E6D76),
    accent = Color(0xFF25D366),
    onAccent = Color(0xFF03170A),
    mint = Color(0xFF00C090),
    coral = Color(0xFFFF5C72),
    amber = Color(0xFFFFC145),
    cyan = Color(0xFF53BDEB),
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
                    wallpaperPattern = scheme.surfaceContainerHighest.copy(alpha = 0.45f),
                    bar = scheme.background,
                    surface = scheme.surfaceContainerLow,
                    surface2 = scheme.surfaceContainerHigh,
                    bubble = scheme.surfaceContainerHigh,
                    bubbleDeleted = scheme.errorContainer.copy(alpha = if (systemDark) 0.42f else 0.7f),
                    pillActive = scheme.primaryContainer,
                    dockBg = scheme.surfaceContainer,
                    line = scheme.outlineVariant,
                    lineSoft = scheme.outlineVariant.copy(alpha = 0.55f),
                    text = scheme.onSurface,
                    muted = scheme.onSurfaceVariant,
                    dim = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                    accent = scheme.primary,
                    onAccent = scheme.onPrimary,
                    mint = scheme.tertiary,
                    coral = scheme.error,
                    amber = if (systemDark) Color(0xFFFFC145) else Color(0xFFC97B08),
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
