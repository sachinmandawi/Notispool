package com.notispool.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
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

data class ResolvedSpoolTheme(
    val palette: SpoolPalette,
    val scheme: ColorScheme,
    val themeId: String,
    val isDark: Boolean,
    val hasArt: Boolean,
    val displayName: String
)

val DarkPalette: SpoolPalette = SpoolThemeCatalog.defaultFor(dark = true).toSpoolPalette()
val LightPalette: SpoolPalette = SpoolThemeCatalog.defaultFor(dark = false).toSpoolPalette()

val LocalSpoolColors = staticCompositionLocalOf { LightPalette }
val LocalSpoolThemeMeta = staticCompositionLocalOf {
    ResolvedSpoolTheme(
        palette = LightPalette,
        scheme = SpoolThemeCatalog.defaultFor(dark = false).toColorScheme(),
        themeId = SpoolThemeCatalog.LIGHT_DEFAULT,
        isDark = false,
        hasArt = false,
        displayName = "Sakura"
    )
}

val SpoolPaletteCurrent: SpoolPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalSpoolColors.current

val SpoolThemeMetaCurrent: ResolvedSpoolTheme
    @Composable
    @ReadOnlyComposable
    get() = LocalSpoolThemeMeta.current

@Composable
fun resolveSpoolTheme(
    themeMode: ThemeMode,
    lightThemeId: String,
    darkThemeId: String
): ResolvedSpoolTheme {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current

    if (themeMode == ThemeMode.MATERIAL && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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
        return ResolvedSpoolTheme(
            palette = palette,
            scheme = scheme,
            themeId = "material_dynamic",
            isDark = systemDark,
            hasArt = false,
            displayName = "Material You"
        )
    }

    val effectiveDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM, ThemeMode.MATERIAL -> systemDark
    }
    val spec = SpoolThemeCatalog.resolveFor(
        id = if (effectiveDark) darkThemeId else lightThemeId,
        dark = effectiveDark
    )
    return ResolvedSpoolTheme(
        palette = spec.toSpoolPalette(),
        scheme = spec.toColorScheme(),
        themeId = spec.id,
        isDark = spec.dark,
        hasArt = spec.hasArt,
        displayName = spec.name
    )
}

@Composable
fun NotispoolTheme(
    themeMode: ThemeMode,
    lightThemeId: String = SpoolThemeCatalog.LIGHT_DEFAULT,
    darkThemeId: String = SpoolThemeCatalog.DARK_DEFAULT,
    content: @Composable () -> Unit
) {
    val resolved = resolveSpoolTheme(
        themeMode = themeMode,
        lightThemeId = lightThemeId,
        darkThemeId = darkThemeId
    )
    CompositionLocalProvider(
        LocalSpoolColors provides resolved.palette,
        LocalSpoolThemeMeta provides resolved
    ) {
        MaterialTheme(
            colorScheme = resolved.scheme,
            content = content
        )
    }
}
