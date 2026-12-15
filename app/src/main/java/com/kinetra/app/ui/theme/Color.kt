package com.kinetra.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// ==========================================
// OFFICIAL KINETRA BRAND CONSTANTS (Burgundy & Blush)
// ==========================================
val DefaultBurgundy = Color(0xFF85002B)
val DefaultBurgundyDark = Color(0xFF26000D)
val DefaultBurgundyLight = Color(0xFFA31545)
val DefaultBurgundyGlow = Color(0xFFC43862)

val KinetraBlushWhite = Color(0xFFFFF8FA)
val KinetraCardWhite = Color(0xFFFFFFFF)
val KinetraCardBlush = Color(0xFFFFF2F5)
val KinetraBorderPinkGrey = Color(0xFFF2E6E9)
val KinetraBorderPinkSubtle = Color(0xFFF9EEF1)
val KinetraTextBlack = Color(0xFF111111)
val KinetraTextCharcoal = Color(0xFF222222)
val KinetraTextMuted = Color(0xFF777777)
val KinetraTextSubtle = Color(0xFF8E8E93)

// Dynamic brand tokens responding reactively to the active AccentPalette
val KinetraBurgundy: Color get() = KinetraDynamicTokens.colors.accentPrimary
val KinetraBurgundyDark: Color get() = KinetraDynamicTokens.colors.accentSecondary
val KinetraBurgundyLight: Color get() = KinetraDynamicTokens.colors.accentGlow
val KinetraBurgundyGlow: Color get() = KinetraDynamicTokens.colors.accentGlow

// Brand constant aliases for system-wide compatibility
val KinetraMaroon: Color get() = KinetraDynamicTokens.colors.accentPrimary
val KinetraMaroonDark: Color get() = KinetraDynamicTokens.colors.accentSecondary
val KinetraMaroonLight: Color get() = KinetraDynamicTokens.colors.accentGlow
val KinetraMaroonDarkAccent: Color get() = KinetraDynamicTokens.colors.accentSecondary

val KinetraBlack = Color(0xFF0F1015)
val KinetraCharcoal = Color(0xFF1C1E26)
val KinetraOffWhite = KinetraBlushWhite
val KinetraWhite = Color(0xFFFFFFFF)
val KinetraSecondaryGray = KinetraTextMuted
val KinetraBorderLight = KinetraBorderPinkGrey

/**
 * Centralized semantic color palette for KINETRA.
 * Built around the official Deep Maroon (#800020), Matte Black (#0A0A0A),
 * Charcoal (#171717), Off-white (#F7F6F4), and White (#FFFFFF) identity.
 */
@Immutable
data class KinetraColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val cardBackground: Color,
    val cardBackgroundElevated: Color,
    val surfaceGlass: Color,
    val navigationBarBg: Color,
    val buttonBackground: Color,
    val accentTintSurface: Color,
    val canvasGridLine: Color,

    // Borders
    val buttonBorder: Color,
    val cardBorder: Color,
    val cardBorderSubtle: Color,
    val cardBorderBright: Color,
    val cardBorderCyan: Color,

    // Primary & Secondary Brand Accents
    val accentPrimary: Color,
    val accentSecondary: Color,
    val accentText: Color,
    val accentGlow: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val indicatorActive: Color,
    val indicatorInactive: Color,

    // Typography Hierarchy
    val textPrimary: Color,
    val textSecondary: Color,
    val textGray: Color,
    val textMuted: Color,
    val textDim: Color,

    // Restrained Semantic Status Colors
    val athleticGreen: Color,
    val athleticGreenDark: Color,
    val athleticAmber: Color,
    val athleticOrange: Color,
    val athleticRed: Color,
    val athleticPurple: Color
)

/**
 * Builds the complete KINETRA semantic palette for any ThemeMode, AccentPalette, and VisualStyle.
 */
fun buildKinetraColors(
    settings: AppearanceSettings,
    isSystemDark: Boolean
): KinetraColors {
    val isDark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemDark
    }

    val palette = settings.accentPalette
    val style = settings.visualStyle

    val primary = if (isDark) palette.primaryDark else palette.primaryLight
    val secondary = if (isDark) palette.secondaryDark else palette.secondaryLight
    val accentText = if (isDark) palette.secondaryDark else palette.primaryLight
    val onAccent = if (isDark) palette.onPrimaryDark else palette.onPrimaryLight
    val tintContainer = if (isDark) palette.tintContainerDark else palette.tintContainerLight

    val vibrantBoost = when (style) {
        VisualStyle.ENERGETIC_VIBRANT -> 0.14f
        VisualStyle.ROUNDED_SOFT -> 0.04f
        VisualStyle.CLEAN_MINIMAL -> 0.0f
    }

    return if (!isDark) {
        // ==========================================
        // KINETRA LIGHT MODE — Blush White #FFF8FA, White Cards, Burgundy #85002B, Dark Burgundy #26000D
        // ==========================================
        val baseBg = KinetraBlushWhite
        val baseCard = KinetraCardWhite
        val baseElevated = KinetraCardBlush
        val baseBorder = KinetraBorderPinkGrey

        KinetraColors(
            isDark = false,
            background = baseBg,
            surface = tintContainer,
            cardBackground = baseCard,
            cardBackgroundElevated = baseElevated,
            surfaceGlass = Color(0xF5FFF8FA),
            navigationBarBg = KinetraWhite,
            buttonBackground = baseCard,
            accentTintSurface = tintContainer,
            canvasGridLine = Color(0xFFF2E6E9),

            buttonBorder = baseBorder,
            cardBorder = baseBorder,
            cardBorderSubtle = KinetraBorderPinkSubtle,
            cardBorderBright = primary,
            cardBorderCyan = primary,

            accentPrimary = primary,
            accentSecondary = secondary,
            accentText = primary,
            accentGlow = lerp(primary, KinetraWhite, 0.15f),
            accentSoft = tintContainer,
            onAccent = onAccent,
            indicatorActive = primary,
            indicatorInactive = Color(0xFFEBDDE0),

            textPrimary = KinetraTextBlack,
            textSecondary = KinetraTextCharcoal,
            textGray = KinetraTextMuted,
            textMuted = KinetraTextSubtle,
            textDim = Color(0xFF555555),

            athleticGreen = Color(0xFF1F7A4C),
            athleticGreenDark = Color(0xFF165B38),
            athleticAmber = Color(0xFFB4690E),
            athleticOrange = Color(0xFFB8501A),
            athleticRed = Color(0xFFB91C1C),
            athleticPurple = primary
        )
    } else {
        // ==========================================
        // KINETRA DARK MODE — Matte Obsidian #0F1015, Elevated Charcoal #1C1E26, Burgundy #85002B Highlights
        // ==========================================
        val baseBg = KinetraBlack
        val baseCard = Color(0xFF1C1E26)
        val baseElevated = Color(0xFF242732)
        val baseBorder = Color(0xFF2A2D38)

        KinetraColors(
            isDark = true,
            background = baseBg,
            surface = Color(0xFF161820),
            cardBackground = baseCard,
            cardBackgroundElevated = baseElevated,
            surfaceGlass = Color(0xE61C1E26),
            navigationBarBg = Color(0xFF12141A),
            buttonBackground = baseCard,
            accentTintSurface = Color(0xFF26000D),
            canvasGridLine = Color(0xFF242732),

            buttonBorder = baseBorder,
            cardBorder = baseBorder,
            cardBorderSubtle = Color(0xFF1E212B),
            cardBorderBright = accentText,
            cardBorderCyan = accentText,

            accentPrimary = primary,
            accentSecondary = secondary,
            accentText = accentText,
            accentGlow = accentText,
            accentSoft = tintContainer,
            onAccent = onAccent,
            indicatorActive = primary,
            indicatorInactive = Color(0xFF2A2D38),

            textPrimary = KinetraWhite,
            textSecondary = Color(0xFFE4E4E7),
            textGray = Color(0xFFA1A1AA),
            textMuted = Color(0xFF71717A),
            textDim = Color(0xFF9CA3AF),

            athleticGreen = Color(0xFF2EA067),
            athleticGreenDark = Color(0xFF1F7A4C),
            athleticAmber = Color(0xFFD98B2B),
            athleticOrange = Color(0xFFD97236),
            athleticRed = Color(0xFFDC4C4C),
            athleticPurple = accentText
        )
    }
}

/**
 * Reactive global token bridge backed by Compose snapshot state.
 * Keeps every screen synchronized with ThemeMode, AccentPalette, and VisualStyle.
 */
object KinetraDynamicTokens {
    var isSystemDark by mutableStateOf(false)
    var currentSettings by mutableStateOf(AppearanceSettings())
        private set
    var colors by mutableStateOf(buildKinetraColors(AppearanceSettings(), false))
        private set

    fun update(settings: AppearanceSettings, systemDark: Boolean) {
        isSystemDark = systemDark
        currentSettings = settings
        colors = buildKinetraColors(settings, systemDark)
    }
}

// ==========================================
// FIXED HIGH-CONTRAST UTILITY TOKENS
// ==========================================
val PureWhite = KinetraWhite
val PureDark = KinetraBlack

// ==========================================
// DYNAMIC SEMANTIC DESIGN TOKENS
// ==========================================
val BackgroundDark: Color get() = KinetraDynamicTokens.colors.background
val GlowMaroon: Color get() = KinetraDynamicTokens.colors.cardBorderBright.copy(alpha = 0.35f)
val GlowMaroonBright: Color get() = KinetraDynamicTokens.colors.accentText
val GlowBlue: Color get() = GlowMaroon
val GlowBlueBright: Color get() = GlowMaroonBright
val TextWhite: Color get() = KinetraDynamicTokens.colors.textPrimary
val TextGray: Color get() = KinetraDynamicTokens.colors.textGray
val ButtonBackground: Color get() = KinetraDynamicTokens.colors.buttonBackground
val ButtonBorder: Color get() = KinetraDynamicTokens.colors.buttonBorder
val IndicatorActive: Color get() = KinetraDynamicTokens.colors.indicatorActive
val IndicatorInactive: Color get() = KinetraDynamicTokens.colors.indicatorInactive
val OnAccent: Color get() = KinetraDynamicTokens.colors.onAccent
val AccentTintSurface: Color get() = KinetraDynamicTokens.colors.accentTintSurface
val CanvasGridLine: Color get() = KinetraDynamicTokens.colors.canvasGridLine

// Surfaces & Depth
val SurfaceDark: Color get() = KinetraDynamicTokens.colors.surface
val CardBackground: Color get() = KinetraDynamicTokens.colors.cardBackground
val CardBackgroundElevated: Color get() = KinetraDynamicTokens.colors.cardBackgroundElevated
val SurfaceGlass: Color get() = KinetraDynamicTokens.colors.surfaceGlass
val NavigationBarBg: Color get() = KinetraDynamicTokens.colors.navigationBarBg

// Borders & Strokes
val CardBorder: Color get() = KinetraDynamicTokens.colors.cardBorder
val CardBorderSubtle: Color get() = KinetraDynamicTokens.colors.cardBorderSubtle
val CardBorderBright: Color get() = KinetraDynamicTokens.colors.cardBorderBright
val CardBorderAccent: Color get() = KinetraDynamicTokens.colors.cardBorderBright
val CardBorderCyan: Color get() = CardBorderAccent

// Clean Semantic Brand Tokens (Official KINETRA Deep Maroon)
val BrandPrimary: Color get() = KinetraDynamicTokens.colors.accentPrimary
val BrandAccentText: Color get() = KinetraDynamicTokens.colors.accentText
val BrandAccentGlow: Color get() = KinetraDynamicTokens.colors.accentGlow

// Legacy Aliases for backwards compatibility
val ElectricCyan: Color get() = BrandAccentText
val ElectricCyanDark: Color get() = BrandPrimary
val ElectricCyanGlow: Color get() = BrandAccentText
val ElectricBlue: Color get() = BrandPrimary
val ElectricBlueLight: Color get() = BrandAccentGlow

// Athletic Semantic Status Accents
val AthleticGreen: Color get() = KinetraDynamicTokens.colors.athleticGreen
val AthleticGreenDark: Color get() = KinetraDynamicTokens.colors.athleticGreenDark
val AthleticAmber: Color get() = KinetraDynamicTokens.colors.athleticAmber
val AthleticOrange: Color get() = KinetraDynamicTokens.colors.athleticOrange
val AthleticRed: Color get() = KinetraDynamicTokens.colors.athleticRed
val AthleticPurple: Color get() = KinetraDynamicTokens.colors.athleticPurple

// Typography Hierarchy
val TextMuted: Color get() = KinetraDynamicTokens.colors.textMuted
val TextDim: Color get() = KinetraDynamicTokens.colors.textDim
val TextSecondary: Color get() = KinetraDynamicTokens.colors.textSecondary

// Official KINETRA Brand Gradients (Deep Maroon, zero blue/cyan)
val BrushMaroon: Brush
    get() = Brush.horizontalGradient(
        colors = listOf(
            KinetraDynamicTokens.colors.accentPrimary,
            lerp(KinetraDynamicTokens.colors.accentPrimary, KinetraMaroonLight, 0.55f)
        )
    )

val BrushMaroonGradient: Brush
    get() = Brush.horizontalGradient(
        colors = listOf(
            KinetraDynamicTokens.colors.accentPrimary,
            KinetraDynamicTokens.colors.accentSecondary
        )
    )

val BrushElectricBlue: Brush get() = BrushMaroon
val BrushCyanToGreen: Brush get() = BrushMaroonGradient

val BrushFlame: Brush
    get() = Brush.horizontalGradient(
        colors = listOf(AthleticOrange, AthleticAmber)
    )

val BrushDarkCard: Brush
    get() = Brush.verticalGradient(
        colors = listOf(CardBackgroundElevated, CardBackground)
    )

val BrushSoftHero: Brush
    get() = Brush.verticalGradient(
        colors = listOf(
            BrandPrimary.copy(alpha = if (KinetraDynamicTokens.colors.isDark) 0.16f else 0.08f),
            Color.Transparent
        )
    )

val BrushMidnightGlow: Brush
    get() = Brush.radialGradient(
        colors = listOf(
            BrandPrimary.copy(alpha = if (KinetraDynamicTokens.colors.isDark) 0.24f else 0.10f),
            Color.Transparent
        )
    )
