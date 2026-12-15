package com.kinetra.app.ui.components

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.kinetra.app.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sophisticated, high-performance athletic flowing background for KINETRA.
 *
 * Visual characteristics:
 * - Prominent, multi-layered organic ribbons and gradient waves flowing across the entire screen:
 *   1. Upper silk wave sweeping behind the greeting & top bar.
 *   2. Dashboard horizon wave billowing directly behind the Total Distance card.
 *   3. Mid-tier kinetic cross ribbon flowing behind Quick Start.
 *   4. Lower athletic surge wave flowing behind Upcoming Events.
 *   5. Bottom navigation ambient swell billowing behind the floating bottom bar.
 * - Luminous hairline crest lines tracing flow contours in soft dusty rose and muted champagne.
 * - Rich ambient radial lighting creating atmospheric depth.
 * - Perfectly balanced contrast so text, stats, and cards remain 100% legible.
 * - Dynamically harmonizes with all active AccentPalette options in Dark and Light mode.
 * - Lightweight Compose Canvas bezier rendering with slow, battery-friendly ambient motion.
 */
@Composable
fun KinetraFlowingBackground(
    modifier: Modifier = Modifier,
    isDark: Boolean = KinetraTheme.colors.isDark,
    palette: AccentPalette = AppearanceManager.settings.collectAsState().value.accentPalette
) {
    val context = LocalContext.current
    val view = LocalView.current

    // Check if the device has reduced animations enabled
    val isReducedMotion = remember(context) {
        if (view.isInEditMode) true
        else runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    // Slow, graceful ambient motion (22-second cycle)
    val transition = rememberInfiniteTransition(label = "flowing_bg_ambient_loop")
    val phase by if (isReducedMotion || view.isInEditMode) {
        remember { mutableFloatStateOf(0f) }
    } else {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "flowing_bg_phase"
        )
    }

    val flowingColors = remember(isDark, palette) {
        resolveFlowingColors(isDark, palette)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // 1. Foundation Layer (Atmospheric Gradient Base)
        if (isDark) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        flowingColors.baseBackground,
                        Color(0xFF090004),
                        Color(0xFF140209)
                    ),
                    startY = 0f,
                    endY = h
                )
            )
        } else {
            drawRect(color = flowingColors.baseBackground)
        }

        // Wave phase offsets for gentle organic undulation
        val dy1 = sin(phase) * 12.dp.toPx()
        val dy2 = cos(phase * 0.85f) * 10.dp.toPx()
        val dy3 = sin(phase * 1.15f + 1.2f) * 14.dp.toPx()
        val dy4 = cos(phase * 0.70f + 2.0f) * 9.dp.toPx()

        // 2. Ambient Radial Lighting (Soft Diffuse Depth)
        // Top right athletic warmth (behind shoe and greeting header)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(flowingColors.ambientGlowPrimary, Color.Transparent),
                center = Offset(w * 0.82f, h * 0.14f),
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = Offset(w * 0.82f, h * 0.14f)
        )

        // Mid-left secondary ambient warmth (behind Total Distance & Quick Start)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(flowingColors.ambientGlowSecondary, Color.Transparent),
                center = Offset(w * 0.14f, h * 0.42f),
                radius = w * 0.75f
            ),
            radius = w * 0.75f,
            center = Offset(w * 0.14f, h * 0.42f)
        )

        // Lower right atmospheric glow (behind Upcoming Events & bottom nav)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(flowingColors.ambientGlowTertiary, Color.Transparent),
                center = Offset(w * 0.72f, h * 0.84f),
                radius = w * 0.70f
            ),
            radius = w * 0.70f,
            center = Offset(w * 0.72f, h * 0.84f)
        )

        // 3. Ribbon 1: Upper Silk Wave (Greeting & Top Bar)
        val topRibbonPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(0f, h * 0.16f + dy1)
            cubicTo(
                w * 0.32f, h * 0.08f + dy2,
                w * 0.68f, h * 0.30f + dy3,
                w, h * 0.20f + dy4
            )
            lineTo(w, 0f)
            close()
        }
        drawPath(
            path = topRibbonPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    flowingColors.ribbonPrimaryStart,
                    flowingColors.ribbonPrimaryEnd,
                    Color.Transparent
                ),
                start = Offset(w * 0.85f, 0f),
                end = Offset(0f, h * 0.26f)
            )
        )

        // 4. Ribbon 2: Dashboard Wave (Directly Behind Total Distance Card)
        val dashboardWavePath = Path().apply {
            moveTo(0f, h * 0.20f + dy3)
            cubicTo(
                w * 0.34f, h * 0.26f + dy1,
                w * 0.72f, h * 0.18f + dy4,
                w, h * 0.38f + dy2
            )
            lineTo(w, h * 0.50f + dy2)
            cubicTo(
                w * 0.66f, h * 0.34f + dy4,
                w * 0.28f, h * 0.42f + dy1,
                0f, h * 0.34f + dy3
            )
            close()
        }
        drawPath(
            path = dashboardWavePath,
            brush = Brush.linearGradient(
                colors = listOf(
                    flowingColors.ribbonSecondaryStart,
                    flowingColors.ribbonSecondaryEnd,
                    Color.Transparent
                ),
                start = Offset(0f, h * 0.22f),
                end = Offset(w, h * 0.46f)
            )
        )

        // 5. Ribbon 3: Mid-Tier Kinetic Cross Ribbon (Behind Quick Start)
        val quickStartWavePath = Path().apply {
            moveTo(w, h * 0.44f + dy4)
            cubicTo(
                w * 0.74f, h * 0.56f + dy2,
                w * 0.30f, h * 0.48f + dy1,
                0f, h * 0.62f + dy3
            )
            lineTo(0f, h * 0.72f + dy3)
            cubicTo(
                w * 0.36f, h * 0.60f + dy1,
                w * 0.78f, h * 0.68f + dy2,
                w, h * 0.56f + dy4
            )
            close()
        }
        drawPath(
            path = quickStartWavePath,
            brush = Brush.linearGradient(
                colors = listOf(
                    flowingColors.ribbonTertiaryStart,
                    flowingColors.ribbonTertiaryEnd,
                    Color.Transparent
                ),
                start = Offset(w, h * 0.45f),
                end = Offset(0f, h * 0.70f)
            )
        )

        // 6. Ribbon 4: Lower Athletic Surge Wave (Behind Upcoming Events)
        val eventsWavePath = Path().apply {
            moveTo(0f, h * 0.66f + dy2)
            cubicTo(
                w * 0.40f, h * 0.62f + dy3,
                w * 0.74f, h * 0.80f + dy1,
                w, h * 0.72f + dy4
            )
            lineTo(w, h * 0.86f + dy4)
            cubicTo(
                w * 0.68f, h * 0.92f + dy1,
                w * 0.28f, h * 0.76f + dy3,
                0f, h * 0.80f + dy2
            )
            close()
        }
        drawPath(
            path = eventsWavePath,
            brush = Brush.linearGradient(
                colors = listOf(
                    flowingColors.ribbonQuaternaryStart,
                    flowingColors.ribbonQuaternaryEnd,
                    Color.Transparent
                ),
                start = Offset(0f, h * 0.66f),
                end = Offset(w, h * 0.86f)
            )
        )

        // 7. Ribbon 5: Bottom Navigation Ambient Swell (Behind Floating Bottom Bar)
        val bottomWavePath = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.78f + dy1)
            cubicTo(
                w * 0.36f, h * 0.86f + dy4,
                w * 0.70f, h * 0.74f + dy2,
                w, h * 0.82f + dy3
            )
            lineTo(w, h)
            close()
        }
        drawPath(
            path = bottomWavePath,
            brush = Brush.linearGradient(
                colors = listOf(
                    flowingColors.ribbonBottomStart,
                    flowingColors.ribbonBottomEnd,
                    Color.Transparent
                ),
                start = Offset(w * 0.20f, h * 0.76f),
                end = Offset(w * 0.85f, h)
            )
        )

        // 8. Luminous Hairline Crest Lines (Silky Highlights)
        // Crest Line 1: Following Top Ribbon Contour
        val crest1Path = Path().apply {
            moveTo(0f, h * 0.16f + dy1)
            cubicTo(
                w * 0.32f, h * 0.08f + dy2,
                w * 0.68f, h * 0.30f + dy3,
                w, h * 0.20f + dy4
            )
        }
        drawPath(
            path = crest1Path,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    flowingColors.crestLine1Start,
                    flowingColors.crestLine1Crest,
                    Color.Transparent
                ),
                start = Offset(0f, h * 0.08f),
                end = Offset(w, h * 0.24f)
            ),
            style = Stroke(
                width = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        )

        // Crest Line 2: Following Dashboard Wave Upper Contour (Highlight under Total Distance Card)
        val crest2Path = Path().apply {
            moveTo(0f, h * 0.20f + dy3)
            cubicTo(
                w * 0.34f, h * 0.26f + dy1,
                w * 0.72f, h * 0.18f + dy4,
                w, h * 0.38f + dy2
            )
        }
        drawPath(
            path = crest2Path,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    flowingColors.crestLine2Crest,
                    flowingColors.crestLine2Start,
                    Color.Transparent
                ),
                start = Offset(0f, h * 0.20f),
                end = Offset(w, h * 0.38f)
            ),
            style = Stroke(
                width = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        )

        // Crest Line 3: Dynamic Accent Ribbon Arc Across Quick Start
        val crest3Path = Path().apply {
            moveTo(w, h * 0.44f + dy4)
            cubicTo(
                w * 0.74f, h * 0.56f + dy2,
                w * 0.30f, h * 0.48f + dy1,
                0f, h * 0.62f + dy3
            )
        }
        drawPath(
            path = crest3Path,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    flowingColors.crestLine3Crest,
                    flowingColors.crestLine3Start,
                    Color.Transparent
                ),
                start = Offset(w, h * 0.46f),
                end = Offset(0f, h * 0.60f)
            ),
            style = Stroke(
                width = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        )

        // Crest Line 4: Lower Screen Contour Arc Behind Upcoming Events & Nav
        val crest4Path = Path().apply {
            moveTo(0f, h * 0.66f + dy2)
            cubicTo(
                w * 0.40f, h * 0.62f + dy3,
                w * 0.74f, h * 0.80f + dy1,
                w, h * 0.72f + dy4
            )
        }
        drawPath(
            path = crest4Path,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    flowingColors.crestLine4Start,
                    flowingColors.crestLine4Crest,
                    Color.Transparent
                ),
                start = Offset(0f, h * 0.64f),
                end = Offset(w, h * 0.76f)
            ),
            style = Stroke(
                width = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        )
    }
}

/**
 * Resolved gradient colors, ambient glows, and crest highlights for the flowing background.
 */
internal data class FlowingBackgroundColors(
    val baseBackground: Color,
    val ambientGlowPrimary: Color,
    val ambientGlowSecondary: Color,
    val ribbonPrimaryStart: Color,
    val ribbonPrimaryEnd: Color,
    val ribbonSecondaryStart: Color,
    val ribbonSecondaryEnd: Color,
    val ribbonTertiary: Color,
    val crestLine1Start: Color,
    val crestLine1Crest: Color,
    val crestLine2Start: Color,
    val crestLine2Crest: Color,
    // Enhanced fields for rich multi-wave depth
    val ambientGlowTertiary: Color = ambientGlowSecondary,
    val ribbonTertiaryStart: Color = ribbonSecondaryStart,
    val ribbonTertiaryEnd: Color = ribbonSecondaryEnd,
    val ribbonQuaternaryStart: Color = ribbonPrimaryStart,
    val ribbonQuaternaryEnd: Color = ribbonPrimaryEnd,
    val ribbonBottomStart: Color = ribbonTertiary,
    val ribbonBottomEnd: Color = ribbonSecondaryEnd,
    val crestLine3Start: Color = crestLine2Start,
    val crestLine3Crest: Color = crestLine2Crest,
    val crestLine4Start: Color = crestLine1Start,
    val crestLine4Crest: Color = crestLine1Crest
)

internal fun resolveFlowingColors(
    isDark: Boolean,
    palette: AccentPalette
): FlowingBackgroundColors {
    return if (isDark) {
        when (palette) {
            AccentPalette.KINETRA_MAROON -> FlowingBackgroundColors(
                baseBackground = Color(0xFF0F1015),
                ambientGlowPrimary = Color(0xFF85002B).copy(alpha = 0.46f),
                ambientGlowSecondary = Color(0xFF660021).copy(alpha = 0.38f),
                ambientGlowTertiary = Color(0xFF7A0027).copy(alpha = 0.36f),
                ribbonPrimaryStart = Color(0xFF85002B).copy(alpha = 0.68f),
                ribbonPrimaryEnd = Color(0xFF26000D).copy(alpha = 0.30f),
                ribbonSecondaryStart = Color(0xFF750026).copy(alpha = 0.62f),
                ribbonSecondaryEnd = Color(0xFF1E020A).copy(alpha = 0.25f),
                ribbonTertiary = Color(0xFF52001A).copy(alpha = 0.45f),
                ribbonTertiaryStart = Color(0xFF5E001B).copy(alpha = 0.58f),
                ribbonTertiaryEnd = Color(0xFF160107).copy(alpha = 0.20f),
                ribbonQuaternaryStart = Color(0xFF7E0028).copy(alpha = 0.60f),
                ribbonQuaternaryEnd = Color(0xFF1E020A).copy(alpha = 0.24f),
                ribbonBottomStart = Color(0xFF52001A).copy(alpha = 0.52f),
                ribbonBottomEnd = Color(0xFF20000A).copy(alpha = 0.22f),
                crestLine1Start = Color(0xFFD47A90).copy(alpha = 0.20f),
                crestLine1Crest = Color(0xFFE898AB).copy(alpha = 0.78f),
                crestLine2Start = Color(0xFFB85D3B).copy(alpha = 0.16f),
                crestLine2Crest = Color(0xFFF2C2CD).copy(alpha = 0.72f),
                crestLine3Start = Color(0xFFD47A90).copy(alpha = 0.15f),
                crestLine3Crest = Color(0xFFD47A90).copy(alpha = 0.65f),
                crestLine4Start = Color(0xFFF2C2CD).copy(alpha = 0.18f),
                crestLine4Crest = Color(0xFFF7D2DA).copy(alpha = 0.62f)
            )
            AccentPalette.OBSIDIAN_CRIMSON -> FlowingBackgroundColors(
                baseBackground = Color(0xFF0F1015),
                ambientGlowPrimary = Color(0xFF3B3F4E).copy(alpha = 0.45f),
                ambientGlowSecondary = Color(0xFF85002B).copy(alpha = 0.35f),
                ambientGlowTertiary = Color(0xFF2A2D38).copy(alpha = 0.32f),
                ribbonPrimaryStart = Color(0xFF383C4C).copy(alpha = 0.60f),
                ribbonPrimaryEnd = Color(0xFF161820).copy(alpha = 0.26f),
                ribbonSecondaryStart = Color(0xFF85002B).copy(alpha = 0.55f),
                ribbonSecondaryEnd = Color(0xFF1F060F).copy(alpha = 0.22f),
                ribbonTertiary = Color(0xFF2B2E3A).copy(alpha = 0.40f),
                ribbonTertiaryStart = Color(0xFF282B37).copy(alpha = 0.52f),
                ribbonTertiaryEnd = Color(0xFF101218).copy(alpha = 0.18f),
                ribbonQuaternaryStart = Color(0xFF6B0E2A).copy(alpha = 0.56f),
                ribbonQuaternaryEnd = Color(0xFF1A050B).copy(alpha = 0.22f),
                ribbonBottomStart = Color(0xFF323644).copy(alpha = 0.48f),
                ribbonBottomEnd = Color(0xFF13151B).copy(alpha = 0.20f),
                crestLine1Start = Color(0xFF8E8E93).copy(alpha = 0.20f),
                crestLine1Crest = Color(0xFFD47A90).copy(alpha = 0.70f),
                crestLine2Start = Color(0xFF71717A).copy(alpha = 0.16f),
                crestLine2Crest = Color(0xFFA1A1AA).copy(alpha = 0.65f),
                crestLine3Start = Color(0xFF71717A).copy(alpha = 0.15f),
                crestLine3Crest = Color(0xFFD47A90).copy(alpha = 0.60f),
                crestLine4Start = Color(0xFFA1A1AA).copy(alpha = 0.16f),
                crestLine4Crest = Color(0xFFE4E4E7).copy(alpha = 0.60f)
            )
            AccentPalette.DEEP_WINE -> FlowingBackgroundColors(
                baseBackground = Color(0xFF0F1015),
                ambientGlowPrimary = Color(0xFF6E001B).copy(alpha = 0.46f),
                ambientGlowSecondary = Color(0xFF85002B).copy(alpha = 0.38f),
                ambientGlowTertiary = Color(0xFF4C0013).copy(alpha = 0.36f),
                ribbonPrimaryStart = Color(0xFF6E001B).copy(alpha = 0.68f),
                ribbonPrimaryEnd = Color(0xFF26000D).copy(alpha = 0.30f),
                ribbonSecondaryStart = Color(0xFF4C0013).copy(alpha = 0.60f),
                ribbonSecondaryEnd = Color(0xFF160106).copy(alpha = 0.22f),
                ribbonTertiary = Color(0xFF550319).copy(alpha = 0.44f),
                ribbonTertiaryStart = Color(0xFF550319).copy(alpha = 0.56f),
                ribbonTertiaryEnd = Color(0xFF140005).copy(alpha = 0.18f),
                ribbonQuaternaryStart = Color(0xFF7D0328).copy(alpha = 0.62f),
                ribbonQuaternaryEnd = Color(0xFF1A0108).copy(alpha = 0.24f),
                ribbonBottomStart = Color(0xFF460012).copy(alpha = 0.50f),
                ribbonBottomEnd = Color(0xFF1A0007).copy(alpha = 0.22f),
                crestLine1Start = Color(0xFFC45872).copy(alpha = 0.20f),
                crestLine1Crest = Color(0xFFD65A75).copy(alpha = 0.75f),
                crestLine2Start = Color(0xFF9E1B3B).copy(alpha = 0.16f),
                crestLine2Crest = Color(0xFFE5879E).copy(alpha = 0.70f),
                crestLine3Start = Color(0xFF9E1B3B).copy(alpha = 0.15f),
                crestLine3Crest = Color(0xFFC45872).copy(alpha = 0.64f),
                crestLine4Start = Color(0xFFE5879E).copy(alpha = 0.18f),
                crestLine4Crest = Color(0xFFF3B4C5).copy(alpha = 0.62f)
            )
            AccentPalette.ELECTRIC_CYAN -> FlowingBackgroundColors(
                baseBackground = Color(0xFF0A0F14),
                ambientGlowPrimary = Color(0xFF00E5FF).copy(alpha = 0.38f),
                ambientGlowSecondary = Color(0xFF0077B6).copy(alpha = 0.32f),
                ambientGlowTertiary = Color(0xFF0284C7).copy(alpha = 0.30f),
                ribbonPrimaryStart = Color(0xFF00B4D8).copy(alpha = 0.55f),
                ribbonPrimaryEnd = Color(0xFF021B2A).copy(alpha = 0.26f),
                ribbonSecondaryStart = Color(0xFF00587A).copy(alpha = 0.52f),
                ribbonSecondaryEnd = Color(0xFF020E17).copy(alpha = 0.20f),
                ribbonTertiary = Color(0xFF033552).copy(alpha = 0.40f),
                ribbonTertiaryStart = Color(0xFF0077B6).copy(alpha = 0.50f),
                ribbonTertiaryEnd = Color(0xFF02131F).copy(alpha = 0.18f),
                ribbonQuaternaryStart = Color(0xFF0284C7).copy(alpha = 0.54f),
                ribbonQuaternaryEnd = Color(0xFF032235).copy(alpha = 0.22f),
                ribbonBottomStart = Color(0xFF004968).copy(alpha = 0.46f),
                ribbonBottomEnd = Color(0xFF021524).copy(alpha = 0.20f),
                crestLine1Start = Color(0xFF38BDF8).copy(alpha = 0.20f),
                crestLine1Crest = Color(0xFF00E5FF).copy(alpha = 0.75f),
                crestLine2Start = Color(0xFF0284C7).copy(alpha = 0.16f),
                crestLine2Crest = Color(0xFF7DD3FC).copy(alpha = 0.70f),
                crestLine3Start = Color(0xFF0284C7).copy(alpha = 0.15f),
                crestLine3Crest = Color(0xFF38BDF8).copy(alpha = 0.65f),
                crestLine4Start = Color(0xFF7DD3FC).copy(alpha = 0.18f),
                crestLine4Crest = Color(0xFFBAE6FD).copy(alpha = 0.62f)
            )
            AccentPalette.OCEAN_BREEZE -> FlowingBackgroundColors(
                baseBackground = Color(0xFF090E16),
                ambientGlowPrimary = Color(0xFF0284C7).copy(alpha = 0.38f),
                ambientGlowSecondary = Color(0xFF0369A1).copy(alpha = 0.32f),
                ambientGlowTertiary = Color(0xFF075985).copy(alpha = 0.30f),
                ribbonPrimaryStart = Color(0xFF0369A1).copy(alpha = 0.55f),
                ribbonPrimaryEnd = Color(0xFF031E33).copy(alpha = 0.26f),
                ribbonSecondaryStart = Color(0xFF075985).copy(alpha = 0.50f),
                ribbonSecondaryEnd = Color(0xFF02101C).copy(alpha = 0.20f),
                ribbonTertiary = Color(0xFF042B4B).copy(alpha = 0.40f),
                ribbonTertiaryStart = Color(0xFF0284C7).copy(alpha = 0.50f),
                ribbonTertiaryEnd = Color(0xFF021729).copy(alpha = 0.18f),
                ribbonQuaternaryStart = Color(0xFF0369A1).copy(alpha = 0.52f),
                ribbonQuaternaryEnd = Color(0xFF032138).copy(alpha = 0.22f),
                ribbonBottomStart = Color(0xFF075985).copy(alpha = 0.46f),
                ribbonBottomEnd = Color(0xFF021220).copy(alpha = 0.20f),
                crestLine1Start = Color(0xFF0284C7).copy(alpha = 0.20f),
                crestLine1Crest = Color(0xFF38BDF8).copy(alpha = 0.72f),
                crestLine2Start = Color(0xFF0369A1).copy(alpha = 0.16f),
                crestLine2Crest = Color(0xFF60A5FA).copy(alpha = 0.68f),
                crestLine3Start = Color(0xFF0369A1).copy(alpha = 0.15f),
                crestLine3Crest = Color(0xFF38BDF8).copy(alpha = 0.62f),
                crestLine4Start = Color(0xFF60A5FA).copy(alpha = 0.18f),
                crestLine4Crest = Color(0xFF93C5FD).copy(alpha = 0.60f)
            )
            AccentPalette.FRESH_MINT -> FlowingBackgroundColors(
                baseBackground = Color(0xFF09120E),
                ambientGlowPrimary = Color(0xFF10B981).copy(alpha = 0.38f),
                ambientGlowSecondary = Color(0xFF059669).copy(alpha = 0.32f),
                ambientGlowTertiary = Color(0xFF047857).copy(alpha = 0.30f),
                ribbonPrimaryStart = Color(0xFF10B981).copy(alpha = 0.55f),
                ribbonPrimaryEnd = Color(0xFF042013).copy(alpha = 0.26f),
                ribbonSecondaryStart = Color(0xFF065F46).copy(alpha = 0.50f),
                ribbonSecondaryEnd = Color(0xFF02140B).copy(alpha = 0.20f),
                ribbonTertiary = Color(0xFF064E3B).copy(alpha = 0.40f),
                ribbonTertiaryStart = Color(0xFF059669).copy(alpha = 0.50f),
                ribbonTertiaryEnd = Color(0xFF02170D).copy(alpha = 0.18f),
                ribbonQuaternaryStart = Color(0xFF059669).copy(alpha = 0.52f),
                ribbonQuaternaryEnd = Color(0xFF032616).copy(alpha = 0.22f),
                ribbonBottomStart = Color(0xFF047857).copy(alpha = 0.46f),
                ribbonBottomEnd = Color(0xFF02140B).copy(alpha = 0.20f),
                crestLine1Start = Color(0xFF34D399).copy(alpha = 0.20f),
                crestLine1Crest = Color(0xFF10B981).copy(alpha = 0.72f),
                crestLine2Start = Color(0xFF059669).copy(alpha = 0.16f),
                crestLine2Crest = Color(0xFF6EE7B7).copy(alpha = 0.68f),
                crestLine3Start = Color(0xFF059669).copy(alpha = 0.15f),
                crestLine3Crest = Color(0xFF34D399).copy(alpha = 0.62f),
                crestLine4Start = Color(0xFF6EE7B7).copy(alpha = 0.18f),
                crestLine4Crest = Color(0xFFA7F3D0).copy(alpha = 0.60f)
            )
            AccentPalette.SUNSET_GLOW -> FlowingBackgroundColors(
                baseBackground = Color(0xFF120B08),
                ambientGlowPrimary = Color(0xFFFF6B00).copy(alpha = 0.40f),
                ambientGlowSecondary = Color(0xFFC2410C).copy(alpha = 0.34f),
                ambientGlowTertiary = Color(0xFF9A3412).copy(alpha = 0.32f),
                ribbonPrimaryStart = Color(0xFFFF6B00).copy(alpha = 0.58f),
                ribbonPrimaryEnd = Color(0xFF251208).copy(alpha = 0.26f),
                ribbonSecondaryStart = Color(0xFF9A3412).copy(alpha = 0.52f),
                ribbonSecondaryEnd = Color(0xFF170A04).copy(alpha = 0.20f),
                ribbonTertiary = Color(0xFF7C2D12).copy(alpha = 0.42f),
                ribbonTertiaryStart = Color(0xFFC2410C).copy(alpha = 0.52f),
                ribbonTertiaryEnd = Color(0xFF1B0B04).copy(alpha = 0.18f),
                ribbonQuaternaryStart = Color(0xFFEA580C).copy(alpha = 0.54f),
                ribbonQuaternaryEnd = Color(0xFF261006).copy(alpha = 0.22f),
                ribbonBottomStart = Color(0xFF882C0E).copy(alpha = 0.48f),
                ribbonBottomEnd = Color(0xFF180A04).copy(alpha = 0.20f),
                crestLine1Start = Color(0xFFFBBF24).copy(alpha = 0.20f),
                crestLine1Crest = Color(0xFFFF6B00).copy(alpha = 0.74f),
                crestLine2Start = Color(0xFFEA580C).copy(alpha = 0.16f),
                crestLine2Crest = Color(0xFFFDBA74).copy(alpha = 0.70f),
                crestLine3Start = Color(0xFFEA580C).copy(alpha = 0.15f),
                crestLine3Crest = Color(0xFFFBBF24).copy(alpha = 0.64f),
                crestLine4Start = Color(0xFFFDBA74).copy(alpha = 0.18f),
                crestLine4Crest = Color(0xFFFED7AA).copy(alpha = 0.62f)
            )
            AccentPalette.ATHLETIC_RED -> FlowingBackgroundColors(
                baseBackground = Color(0xFF120808),
                ambientGlowPrimary = Color(0xFFEF4444).copy(alpha = 0.40f),
                ambientGlowSecondary = Color(0xFFB91C1C).copy(alpha = 0.34f),
                ambientGlowTertiary = Color(0xFF991B1B).copy(alpha = 0.32f),
                ribbonPrimaryStart = Color(0xFFEF4444).copy(alpha = 0.58f),
                ribbonPrimaryEnd = Color(0xFF260505).copy(alpha = 0.26f),
                ribbonSecondaryStart = Color(0xFF991B1B).copy(alpha = 0.52f),
                ribbonSecondaryEnd = Color(0xFF170202).copy(alpha = 0.20f),
                ribbonTertiary = Color(0xFF7F1D1D).copy(alpha = 0.42f),
                ribbonTertiaryStart = Color(0xFFB91C1C).copy(alpha = 0.52f),
                ribbonTertiaryEnd = Color(0xFF1B0303).copy(alpha = 0.18f),
                ribbonQuaternaryStart = Color(0xFFDC2626).copy(alpha = 0.55f),
                ribbonQuaternaryEnd = Color(0xFF270505).copy(alpha = 0.22f),
                ribbonBottomStart = Color(0xFF8B1818).copy(alpha = 0.48f),
                ribbonBottomEnd = Color(0xFF190303).copy(alpha = 0.20f),
                crestLine1Start = Color(0xFFF87171).copy(alpha = 0.20f),
                crestLine1Crest = Color(0xFFEF4444).copy(alpha = 0.74f),
                crestLine2Start = Color(0xFFDC2626).copy(alpha = 0.16f),
                crestLine2Crest = Color(0xFFFCA5A5).copy(alpha = 0.70f),
                crestLine3Start = Color(0xFFDC2626).copy(alpha = 0.15f),
                crestLine3Crest = Color(0xFFF87171).copy(alpha = 0.64f),
                crestLine4Start = Color(0xFFFCA5A5).copy(alpha = 0.18f),
                crestLine4Crest = Color(0xFFFECACA).copy(alpha = 0.62f)
            )
            AccentPalette.ATHLETIC_PURPLE -> FlowingBackgroundColors(
                baseBackground = Color(0xFF0F0A15),
                ambientGlowPrimary = Color(0xFF8B5CF6).copy(alpha = 0.40f),
                ambientGlowSecondary = Color(0xFF6D28D9).copy(alpha = 0.34f),
                ambientGlowTertiary = Color(0xFF5B21B6).copy(alpha = 0.32f),
                ribbonPrimaryStart = Color(0xFF8B5CF6).copy(alpha = 0.58f),
                ribbonPrimaryEnd = Color(0xFF18082A).copy(alpha = 0.26f),
                ribbonSecondaryStart = Color(0xFF5B21B6).copy(alpha = 0.52f),
                ribbonSecondaryEnd = Color(0xFF0E041A).copy(alpha = 0.20f),
                ribbonTertiary = Color(0xFF4C1D95).copy(alpha = 0.42f),
                ribbonTertiaryStart = Color(0xFF6D28D9).copy(alpha = 0.52f),
                ribbonTertiaryEnd = Color(0xFF130524).copy(alpha = 0.18f),
                ribbonQuaternaryStart = Color(0xFF7C3AED).copy(alpha = 0.55f),
                ribbonQuaternaryEnd = Color(0xFF1E0935).copy(alpha = 0.22f),
                ribbonBottomStart = Color(0xFF521C9E).copy(alpha = 0.48f),
                ribbonBottomEnd = Color(0xFF10031F).copy(alpha = 0.20f),
                crestLine1Start = Color(0xFFA78BFA).copy(alpha = 0.20f),
                crestLine1Crest = Color(0xFF8B5CF6).copy(alpha = 0.74f),
                crestLine2Start = Color(0xFF7C3AED).copy(alpha = 0.16f),
                crestLine2Crest = Color(0xFFDDD6FE).copy(alpha = 0.70f),
                crestLine3Start = Color(0xFF7C3AED).copy(alpha = 0.15f),
                crestLine3Crest = Color(0xFFA78BFA).copy(alpha = 0.64f),
                crestLine4Start = Color(0xFFDDD6FE).copy(alpha = 0.18f),
                crestLine4Crest = Color(0xFFEDE9FE).copy(alpha = 0.62f)
            )
        }
    } else {
        // Light Mode: soft warm gradients, muted champagne, dusty rose, and soft blush
        when (palette) {
            AccentPalette.KINETRA_MAROON, AccentPalette.DEEP_WINE, AccentPalette.OBSIDIAN_CRIMSON -> FlowingBackgroundColors(
                baseBackground = Color(0xFFFFF8FA),
                ambientGlowPrimary = Color(0xFFFCE8ED).copy(alpha = 0.75f),
                ambientGlowSecondary = Color(0xFFF8EFE8).copy(alpha = 0.55f),
                ambientGlowTertiary = Color(0xFFF9E4E8).copy(alpha = 0.50f),
                ribbonPrimaryStart = Color(0xFFFDECEF).copy(alpha = 0.80f),
                ribbonPrimaryEnd = Color(0xFFFFF5F7).copy(alpha = 0.35f),
                ribbonSecondaryStart = Color(0xFFF7EFE8).copy(alpha = 0.65f),
                ribbonSecondaryEnd = Color(0xFFFFF9F5).copy(alpha = 0.25f),
                ribbonTertiary = Color(0xFFF9E4E8).copy(alpha = 0.50f),
                ribbonTertiaryStart = Color(0xFFF5E4E9).copy(alpha = 0.60f),
                ribbonTertiaryEnd = Color(0xFFFFF8FA).copy(alpha = 0.22f),
                ribbonQuaternaryStart = Color(0xFFFDE8EC).copy(alpha = 0.68f),
                ribbonQuaternaryEnd = Color(0xFFFFF5F8).copy(alpha = 0.28f),
                ribbonBottomStart = Color(0xFFF8E8EC).copy(alpha = 0.58f),
                ribbonBottomEnd = Color(0xFFFFF8FA).copy(alpha = 0.25f),
                crestLine1Start = Color(0xFFD694A4).copy(alpha = 0.15f),
                crestLine1Crest = Color(0xFFD694A4).copy(alpha = 0.55f),
                crestLine2Start = Color(0xFFD8A89A).copy(alpha = 0.12f),
                crestLine2Crest = Color(0xFFE5B4C0).copy(alpha = 0.50f),
                crestLine3Start = Color(0xFFD8A89A).copy(alpha = 0.10f),
                crestLine3Crest = Color(0xFFD694A4).copy(alpha = 0.46f),
                crestLine4Start = Color(0xFFE5B4C0).copy(alpha = 0.14f),
                crestLine4Crest = Color(0xFFEDB8C4).copy(alpha = 0.48f)
            )
            AccentPalette.ELECTRIC_CYAN, AccentPalette.OCEAN_BREEZE -> FlowingBackgroundColors(
                baseBackground = Color(0xFFF7FAFC),
                ambientGlowPrimary = Color(0xFFE0F2FE).copy(alpha = 0.70f),
                ambientGlowSecondary = Color(0xFFF0F9FF).copy(alpha = 0.50f),
                ambientGlowTertiary = Color(0xFFE0F7FA).copy(alpha = 0.45f),
                ribbonPrimaryStart = Color(0xFFE0F7FA).copy(alpha = 0.72f),
                ribbonPrimaryEnd = Color(0xFFF0FDF4).copy(alpha = 0.30f),
                ribbonSecondaryStart = Color(0xFFE0F2FE).copy(alpha = 0.58f),
                ribbonSecondaryEnd = Color(0xFFF8FAFC).copy(alpha = 0.20f),
                ribbonTertiary = Color(0xFFCCF2F7).copy(alpha = 0.45f),
                ribbonTertiaryStart = Color(0xFFD8F3F8).copy(alpha = 0.55f),
                ribbonTertiaryEnd = Color(0xFFF4FBFD).copy(alpha = 0.20f),
                ribbonQuaternaryStart = Color(0xFFE0F2FE).copy(alpha = 0.60f),
                ribbonQuaternaryEnd = Color(0xFFF7FAFC).copy(alpha = 0.25f),
                ribbonBottomStart = Color(0xFFD2EFF7).copy(alpha = 0.52f),
                ribbonBottomEnd = Color(0xFFF7FAFC).copy(alpha = 0.22f),
                crestLine1Start = Color(0xFF38BDF8).copy(alpha = 0.15f),
                crestLine1Crest = Color(0xFF00B4D8).copy(alpha = 0.50f),
                crestLine2Start = Color(0xFF7DD3FC).copy(alpha = 0.12f),
                crestLine2Crest = Color(0xFF38BDF8).copy(alpha = 0.45f),
                crestLine3Start = Color(0xFF7DD3FC).copy(alpha = 0.10f),
                crestLine3Crest = Color(0xFF0284C7).copy(alpha = 0.42f),
                crestLine4Start = Color(0xFF38BDF8).copy(alpha = 0.12f),
                crestLine4Crest = Color(0xFF67E8F9).copy(alpha = 0.46f)
            )
            AccentPalette.FRESH_MINT -> FlowingBackgroundColors(
                baseBackground = Color(0xFFF7FAF8),
                ambientGlowPrimary = Color(0xFFD1FAE5).copy(alpha = 0.65f),
                ambientGlowSecondary = Color(0xFFECFDF5).copy(alpha = 0.48f),
                ambientGlowTertiary = Color(0xFFD8F7E8).copy(alpha = 0.42f),
                ribbonPrimaryStart = Color(0xFFE8F5E9).copy(alpha = 0.72f),
                ribbonPrimaryEnd = Color(0xFFF7FCF9).copy(alpha = 0.30f),
                ribbonSecondaryStart = Color(0xFFD1FAE5).copy(alpha = 0.58f),
                ribbonSecondaryEnd = Color(0xFFF7FAF8).copy(alpha = 0.20f),
                ribbonTertiary = Color(0xFFC8E6C9).copy(alpha = 0.45f),
                ribbonTertiaryStart = Color(0xFFDEF7EC).copy(alpha = 0.54f),
                ribbonTertiaryEnd = Color(0xFFF6FCF9).copy(alpha = 0.20f),
                ribbonQuaternaryStart = Color(0xFFE8F5E9).copy(alpha = 0.62f),
                ribbonQuaternaryEnd = Color(0xFFF7FAF8).copy(alpha = 0.25f),
                ribbonBottomStart = Color(0xFFC6EED9).copy(alpha = 0.52f),
                ribbonBottomEnd = Color(0xFFF7FAF8).copy(alpha = 0.22f),
                crestLine1Start = Color(0xFF34D399).copy(alpha = 0.15f),
                crestLine1Crest = Color(0xFF10B981).copy(alpha = 0.48f),
                crestLine2Start = Color(0xFF6EE7B7).copy(alpha = 0.12f),
                crestLine2Crest = Color(0xFF34D399).copy(alpha = 0.44f),
                crestLine3Start = Color(0xFF6EE7B7).copy(alpha = 0.10f),
                crestLine3Crest = Color(0xFF059669).copy(alpha = 0.42f),
                crestLine4Start = Color(0xFF34D399).copy(alpha = 0.14f),
                crestLine4Crest = Color(0xFFA7F3D0).copy(alpha = 0.46f)
            )
            AccentPalette.SUNSET_GLOW -> FlowingBackgroundColors(
                baseBackground = Color(0xFFFAF7F5),
                ambientGlowPrimary = Color(0xFFFFEDD5).copy(alpha = 0.70f),
                ambientGlowSecondary = Color(0xFFFFF7ED).copy(alpha = 0.52f),
                ambientGlowTertiary = Color(0xFFFFE7D1).copy(alpha = 0.46f),
                ribbonPrimaryStart = Color(0xFFFFF3E0).copy(alpha = 0.75f),
                ribbonPrimaryEnd = Color(0xFFFAF7F5).copy(alpha = 0.30f),
                ribbonSecondaryStart = Color(0xFFFFEDD5).copy(alpha = 0.58f),
                ribbonSecondaryEnd = Color(0xFFFFF7ED).copy(alpha = 0.20f),
                ribbonTertiary = Color(0xFFFFE0B2).copy(alpha = 0.45f),
                ribbonTertiaryStart = Color(0xFFFEEDDB).copy(alpha = 0.55f),
                ribbonTertiaryEnd = Color(0xFFFAF7F5).copy(alpha = 0.20f),
                ribbonQuaternaryStart = Color(0xFFFFF1DC).copy(alpha = 0.62f),
                ribbonQuaternaryEnd = Color(0xFFFAF7F5).copy(alpha = 0.25f),
                ribbonBottomStart = Color(0xFFFFDCBE).copy(alpha = 0.52f),
                ribbonBottomEnd = Color(0xFFFAF7F5).copy(alpha = 0.22f),
                crestLine1Start = Color(0xFFFDBA74).copy(alpha = 0.15f),
                crestLine1Crest = Color(0xFFEA580C).copy(alpha = 0.48f),
                crestLine2Start = Color(0xFFFED7AA).copy(alpha = 0.12f),
                crestLine2Crest = Color(0xFFF97316).copy(alpha = 0.44f),
                crestLine3Start = Color(0xFFFED7AA).copy(alpha = 0.10f),
                crestLine3Crest = Color(0xFFEA580C).copy(alpha = 0.42f),
                crestLine4Start = Color(0xFFFDBA74).copy(alpha = 0.14f),
                crestLine4Crest = Color(0xFFFFC085).copy(alpha = 0.46f)
            )
            AccentPalette.ATHLETIC_RED -> FlowingBackgroundColors(
                baseBackground = Color(0xFFFAF6F6),
                ambientGlowPrimary = Color(0xFFFEE2E2).copy(alpha = 0.70f),
                ambientGlowSecondary = Color(0xFFFEF2F2).copy(alpha = 0.52f),
                ambientGlowTertiary = Color(0xFFFED8D8).copy(alpha = 0.46f),
                ribbonPrimaryStart = Color(0xFFFFEBEE).copy(alpha = 0.75f),
                ribbonPrimaryEnd = Color(0xFFFAF6F6).copy(alpha = 0.30f),
                ribbonSecondaryStart = Color(0xFFFEE2E2).copy(alpha = 0.58f),
                ribbonSecondaryEnd = Color(0xFFFEF2F2).copy(alpha = 0.20f),
                ribbonTertiary = Color(0xFFFFCDD2).copy(alpha = 0.45f),
                ribbonTertiaryStart = Color(0xFFFDE8E8).copy(alpha = 0.55f),
                ribbonTertiaryEnd = Color(0xFFFAF6F6).copy(alpha = 0.20f),
                ribbonQuaternaryStart = Color(0xFFFFE8E8).copy(alpha = 0.62f),
                ribbonQuaternaryEnd = Color(0xFFFAF6F6).copy(alpha = 0.25f),
                ribbonBottomStart = Color(0xFFFDC5C5).copy(alpha = 0.52f),
                ribbonBottomEnd = Color(0xFFFAF6F6).copy(alpha = 0.22f),
                crestLine1Start = Color(0xFFFCA5A5).copy(alpha = 0.15f),
                crestLine1Crest = Color(0xFFDC2626).copy(alpha = 0.48f),
                crestLine2Start = Color(0xFFFECACA).copy(alpha = 0.12f),
                crestLine2Crest = Color(0xFFEF4444).copy(alpha = 0.44f),
                crestLine3Start = Color(0xFFFECACA).copy(alpha = 0.10f),
                crestLine3Crest = Color(0xFFDC2626).copy(alpha = 0.42f),
                crestLine4Start = Color(0xFFFCA5A5).copy(alpha = 0.14f),
                crestLine4Crest = Color(0xFFFFB3B3).copy(alpha = 0.46f)
            )
            AccentPalette.ATHLETIC_PURPLE -> FlowingBackgroundColors(
                baseBackground = Color(0xFFF9F7FA),
                ambientGlowPrimary = Color(0xFFEDE9FE).copy(alpha = 0.70f),
                ambientGlowSecondary = Color(0xFFF5F3FF).copy(alpha = 0.52f),
                ambientGlowTertiary = Color(0xFFE5DFFE).copy(alpha = 0.46f),
                ribbonPrimaryStart = Color(0xFFF3E8FF).copy(alpha = 0.75f),
                ribbonPrimaryEnd = Color(0xFFF9F7FA).copy(alpha = 0.30f),
                ribbonSecondaryStart = Color(0xFFEDE9FE).copy(alpha = 0.58f),
                ribbonSecondaryEnd = Color(0xFFF5F3FF).copy(alpha = 0.20f),
                ribbonTertiary = Color(0xFFE9D5FF).copy(alpha = 0.45f),
                ribbonTertiaryStart = Color(0xFFEFE6FD).copy(alpha = 0.55f),
                ribbonTertiaryEnd = Color(0xFFF9F7FA).copy(alpha = 0.20f),
                ribbonQuaternaryStart = Color(0xFFF2E6FE).copy(alpha = 0.62f),
                ribbonQuaternaryEnd = Color(0xFFF9F7FA).copy(alpha = 0.25f),
                ribbonBottomStart = Color(0xFFDFCEFD).copy(alpha = 0.52f),
                ribbonBottomEnd = Color(0xFFF9F7FA).copy(alpha = 0.22f),
                crestLine1Start = Color(0xFFC4B5FD).copy(alpha = 0.15f),
                crestLine1Crest = Color(0xFF7C3AED).copy(alpha = 0.48f),
                crestLine2Start = Color(0xFFDDD6FE).copy(alpha = 0.12f),
                crestLine2Crest = Color(0xFF8B5CF6).copy(alpha = 0.44f),
                crestLine3Start = Color(0xFFDDD6FE).copy(alpha = 0.10f),
                crestLine3Crest = Color(0xFF7C3AED).copy(alpha = 0.42f),
                crestLine4Start = Color(0xFFC4B5FD).copy(alpha = 0.14f),
                crestLine4Crest = Color(0xFFD6C8FE).copy(alpha = 0.46f)
            )
        }
    }
}
