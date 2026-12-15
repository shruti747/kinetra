 package com.kinetra.app.theme

import androidx.compose.ui.graphics.Color
import com.kinetra.app.ui.components.resolveFlowingColors
import com.kinetra.app.ui.theme.AccentPalette
import com.kinetra.app.ui.theme.AppearanceSettings
import com.kinetra.app.ui.theme.ThemeMode
import com.kinetra.app.ui.theme.VisualStyle
import com.kinetra.app.ui.theme.buildKinetraColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearancePreferencesTest {

    @Test
    fun testAllRestoredPalettesExist() {
        val palettes = AccentPalette.values()
        assertTrue("Should have at least 9 curated palettes", palettes.size >= 9)

        val paletteNames = palettes.map { it.name }
        assertTrue(paletteNames.contains("KINETRA_MAROON"))
        assertTrue(paletteNames.contains("OBSIDIAN_CRIMSON"))
        assertTrue(paletteNames.contains("DEEP_WINE"))
        assertTrue(paletteNames.contains("ELECTRIC_CYAN"))
        assertTrue(paletteNames.contains("OCEAN_BREEZE"))
        assertTrue(paletteNames.contains("FRESH_MINT"))
        assertTrue(paletteNames.contains("SUNSET_GLOW"))
        assertTrue(paletteNames.contains("ATHLETIC_RED"))
        assertTrue(paletteNames.contains("ATHLETIC_PURPLE"))
    }

    @Test
    fun testPreviewSwatchesNonEmpty() {
        for (palette in AccentPalette.values()) {
            assertTrue("Palette ${palette.name} must have preview swatches", palette.previewSwatches.isNotEmpty())
            assertTrue("Palette ${palette.name} must have a display name", palette.displayName.isNotBlank())
            assertTrue("Palette ${palette.name} must have a tagline", palette.tagline.isNotBlank())
        }
    }

    @Test
    fun testBuildKinetraColorsLightMode() {
        val settings = AppearanceSettings(
            themeMode = ThemeMode.LIGHT,
            accentPalette = AccentPalette.KINETRA_MAROON,
            visualStyle = VisualStyle.CLEAN_MINIMAL
        )
        val colors = buildKinetraColors(settings, isSystemDark = false)
        assertEquals(false, colors.isDark)
        assertEquals(AccentPalette.KINETRA_MAROON.primaryLight, colors.accentPrimary)
    }

    @Test
    fun testBuildKinetraColorsDarkMode() {
        val settings = AppearanceSettings(
            themeMode = ThemeMode.DARK,
            accentPalette = AccentPalette.ELECTRIC_CYAN,
            visualStyle = VisualStyle.CLEAN_MINIMAL
        )
        val colors = buildKinetraColors(settings, isSystemDark = false)
        assertEquals(true, colors.isDark)
        assertEquals(AccentPalette.ELECTRIC_CYAN.primaryDark, colors.accentPrimary)
    }

    @Test
    fun testBuildKinetraColorsWithDifferentPalettes() {
        for (palette in AccentPalette.values()) {
            val lightSettings = AppearanceSettings(themeMode = ThemeMode.LIGHT, accentPalette = palette)
            val lightColors = buildKinetraColors(lightSettings, false)
            assertEquals("Light primary for ${palette.name}", palette.primaryLight, lightColors.accentPrimary)

            val darkSettings = AppearanceSettings(themeMode = ThemeMode.DARK, accentPalette = palette)
            val darkColors = buildKinetraColors(darkSettings, false)
            assertEquals("Dark primary for ${palette.name}", palette.primaryDark, darkColors.accentPrimary)
        }
    }

    @Test
    fun testResolveFlowingColorsMaroonDark() {
        val colors = resolveFlowingColors(isDark = true, palette = AccentPalette.KINETRA_MAROON)
        assertEquals(Color(0xFF0F1015), colors.baseBackground)
        assertTrue(colors.ambientGlowPrimary.alpha > 0f)
        assertTrue(colors.ambientGlowSecondary.alpha > 0f)
        assertTrue(colors.ambientGlowTertiary.alpha > 0f)
        assertTrue(colors.ribbonPrimaryStart.alpha > 0.5f)
        assertTrue(colors.ribbonSecondaryStart.alpha > 0.5f)
        assertTrue(colors.ribbonTertiaryStart.alpha > 0.5f)
        assertTrue(colors.ribbonQuaternaryStart.alpha > 0.5f)
        assertTrue(colors.ribbonBottomStart.alpha > 0.5f)
        assertTrue(colors.crestLine1Crest.alpha > 0.5f)
        assertTrue(colors.crestLine2Crest.alpha > 0.5f)
        assertTrue(colors.crestLine3Crest.alpha > 0.5f)
        assertTrue(colors.crestLine4Crest.alpha > 0.5f)
    }

    @Test
    fun testResolveFlowingColorsMaroonLight() {
        val colors = resolveFlowingColors(isDark = false, palette = AccentPalette.KINETRA_MAROON)
        assertEquals(Color(0xFFFFF8FA), colors.baseBackground)
        assertTrue(colors.ambientGlowPrimary.alpha > 0f)
        assertTrue(colors.ribbonPrimaryStart.alpha > 0f)
    }

    @Test
    fun testResolveFlowingColorsAllPalettes() {
        for (palette in AccentPalette.values()) {
            val darkColors = resolveFlowingColors(isDark = true, palette = palette)
            assertNotNull(darkColors.baseBackground)
            assertNotNull(darkColors.ambientGlowPrimary)
            assertNotNull(darkColors.ribbonPrimaryStart)
            assertNotNull(darkColors.crestLine1Crest)

            val lightColors = resolveFlowingColors(isDark = false, palette = palette)
            assertNotNull(lightColors.baseBackground)
            assertNotNull(lightColors.ambientGlowPrimary)
            assertNotNull(lightColors.ribbonPrimaryStart)
            assertNotNull(lightColors.crestLine1Crest)
        }
    }
}
