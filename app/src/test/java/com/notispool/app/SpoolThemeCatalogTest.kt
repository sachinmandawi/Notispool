package com.notispool.app

import com.notispool.app.ui.theme.SpoolThemeCatalog
import com.notispool.app.ui.theme.themeHasArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpoolThemeCatalogTest {

    @Test
    fun includesAllAntiGemAndNotispoolThemesWithoutDuplicates() {
        assertEquals(16, SpoolThemeCatalog.lightThemes.size)
        assertEquals(31, SpoolThemeCatalog.darkThemes.size)
        assertEquals(47, SpoolThemeCatalog.all.size)

        val uniqueIds = SpoolThemeCatalog.all.map { it.id }.toSet()
        assertEquals(SpoolThemeCatalog.all.size, uniqueIds.size)
        assertTrue(SpoolThemeCatalog.lightThemes.all { !it.dark })
        assertTrue(SpoolThemeCatalog.darkThemes.all { it.dark })
    }

    @Test
    fun allIllustratedWorldThemesHaveProceduralArtwork() {
        val artThemes = SpoolThemeCatalog.all.filter { it.hasArt }
        assertEquals(18, artThemes.size)
        artThemes.forEach { spec ->
            assertTrue("Missing art renderer for ${spec.id}", themeHasArt(spec.id))
        }
    }

    @Test
    fun resolvesKeyAntiGemIdsAndDefaultsSafely() {
        val requiredIds = listOf(
            "spool_light", "spool_dark", "spool_amoled",
            "antigem_light", "antigem_dark", "discord", "obsidian",
            "starry_night", "nebula", "moonlit_lake", "ocean_dusk",
            "firefly_forest", "dune_night", "neon_skyline", "deep_sea",
            "ember_peaks", "winter_night", "twilight_peaks",
            "mountain_mist", "sunny_sky", "green_meadow", "seaside",
            "desert_dawn", "lavender_fields", "autumn_leaves",
            "lavender", "sky", "sakura", "mint", "linen", "paper", "solarized_light",
            "midnight_aurora", "graphite", "midnight", "high_contrast",
            "mocha", "neon_city", "aurora", "nord", "dracula", "velvet",
            "ocean", "ember", "forest", "sunset", "solarized_dark"
        )
        requiredIds.forEach { id ->
            assertNotNull("Missing theme $id", SpoolThemeCatalog.find(id))
        }

        // Sakura is the default light theme.
        assertEquals("sakura", SpoolThemeCatalog.LIGHT_DEFAULT)
        assertEquals("sakura", SpoolThemeCatalog.defaultFor(dark = false).id)
        assertTrue(SpoolThemeCatalog.defaultFor(dark = false).isDefault)

        // Cross-side fallback guarantees dark lookup never returns a light theme.
        assertTrue(SpoolThemeCatalog.resolveFor("sakura", dark = true).dark)
        assertTrue(!SpoolThemeCatalog.resolveFor("dracula", dark = false).dark)
    }

    @Test
    fun everyThemeHasReadableOnAccentContrast() {
        SpoolThemeCatalog.all.forEach { spec ->
            val palette = spec.toSpoolPalette()
            val ratio = SpoolThemeCatalog.contrast(palette.accent, palette.onAccent)
            assertTrue(
                "Low accent contrast on ${spec.id}: $ratio",
                ratio >= 3.0f
            )
        }
    }
}
