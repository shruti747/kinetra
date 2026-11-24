package com.kinetra.app.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.ui.components.KinetraLogoMark
import com.kinetra.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Official KINETRA Splash Screen matching approved brand reference:
 * - Full-screen matte black background (#0A0A0A)
 * - Decorative abstract deep-maroon (#800020) geometric shapes along upper-left and lower-right edges
 * - Approved minimal geometric K logo prominently in the centre in deep maroon (#800020)
 * - KINETRA wordmark directly underneath in clean white uppercase typography
 * - Balanced spacing with complete group vertically and horizontally centred
 * - Smooth fade-in and gentle scale-up for K, followed by subtle wordmark fade-in
 * - Side visuals frame the center without competing or obstructing logo/wordmark
 */
@Composable
fun KinetraSplashScreen(
    viewModel: SplashViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.startStartupFlow(context)
    }

    // Animation state
    val decorAlpha = remember { Animatable(0f) }
    val emblemAlpha = remember { Animatable(0f) }
    val emblemScale = remember { Animatable(0.86f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkOffsetY = remember { Animatable(10f) }

    LaunchedEffect(Unit) {
        // Atmospheric fade-in for side geometric visuals
        launch {
            decorAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
            )
        }

        // 1. Smooth fade-in and gentle scale-up for the prominent maroon K logo
        launch {
            emblemAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
            )
        }
        launch {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
            )
        }

        // 2. Wordmark appears with a subtle fade-in after the K
        delay(200)

        launch {
            wordmarkAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
            )
        }
        launch {
            wordmarkOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
            )
        }
    }

    KinetraSplashLayout(
        modifier = modifier,
        decorAlpha = decorAlpha.value,
        emblemAlpha = emblemAlpha.value,
        emblemScale = emblemScale.value,
        wordmarkAlpha = wordmarkAlpha.value,
        wordmarkOffsetY = wordmarkOffsetY.value
    )
}

/**
 * Reusable visual layout for the KINETRA Splash Screen.
 * Combines edge abstract geometric accents with the centered logo-and-wordmark lockup.
 */
@Composable
fun KinetraSplashLayout(
    modifier: Modifier = Modifier,
    decorAlpha: Float = 1f,
    emblemAlpha: Float = 1f,
    emblemScale: Float = 1f,
    wordmarkAlpha: Float = 1f,
    wordmarkOffsetY: Float = 0f
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KinetraBlack),
        contentAlignment = Alignment.Center
    ) {
        // Abstract deep-maroon edge visuals (upper-left and lower-right framing)
        KinetraSplashSideDecorations(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = decorAlpha }
        )

        // Center composition: K emblem + KINETRA wordmark
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 1. Prominent minimal geometric K logo in deep maroon (#800020)
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = emblemAlpha
                    scaleX = emblemScale
                    scaleY = emblemScale
                },
                contentAlignment = Alignment.Center
            ) {
                KinetraLogoMark(
                    size = 112.dp,
                    tint = KinetraMaroon
                )
            }

            // Balanced spacing between logo and wordmark
            Spacer(modifier = Modifier.height(24.dp))

            // 2. KINETRA wordmark directly underneath in clean white uppercase typography
            Text(
                text = "KINETRA",
                color = KinetraWhite,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 7.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkAlpha
                    translationY = wordmarkOffsetY
                }
            )
        }
    }
}

/**
 * Renders subtle, abstract deep-maroon geometric accents along the screen edges:
 * - Upper-left corner: soft radial ambient glow + large semi-transparent angled maroon facets entering from the edge
 * - Lower-right corner: matching soft radial ambient glow + large angled maroon facets entering from the edge
 * - Low opacity and soft gradients blend seamlessly into #0A0A0A matte black
 * - Scaled proportionally to screen dimensions; strictly kept out of the center safe zone
 */
@Composable
fun KinetraSplashSideDecorations(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // -------------------------------------------------------------
        // UPPER-LEFT CORNER ACCENTS
        // -------------------------------------------------------------

        // 1. Soft radial ambient maroon glow from top-left
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x38800020), // Deep maroon ~22% opacity
                    Color(0x184A0012), // Darker maroon ~9% opacity
                    Color(0x000A0A0A)  // Transparent matte black
                ),
                center = Offset(0f, 0f),
                radius = w * 0.72f
            ),
            center = Offset(0f, 0f),
            radius = w * 0.72f
        )

        // 2. Large semi-transparent angled geometric facet entering from top-left
        val upperLeftFacetPath = Path().apply {
            moveTo(-w * 0.08f, -h * 0.04f)
            lineTo(w * 0.52f, 0f)
            lineTo(w * 0.26f, h * 0.19f)
            lineTo(0f, h * 0.33f)
            lineTo(-w * 0.08f, h * 0.22f)
            close()
        }
        drawPath(
            path = upperLeftFacetPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0x40800020), // Deep maroon ~25% opacity
                    Color(0x224A0012), // Darker maroon ~13% opacity
                    Color(0x000A0A0A)  // Transparent matte black
                ),
                start = Offset(0f, 0f),
                end = Offset(w * 0.38f, h * 0.24f)
            )
        )

        // 3. Secondary subtle angled slice along top-left edge
        val upperLeftAccentPath = Path().apply {
            moveTo(-w * 0.05f, h * 0.08f)
            lineTo(w * 0.36f, 0f)
            lineTo(w * 0.44f, 0f)
            lineTo(0f, h * 0.22f)
            close()
        }
        drawPath(
            path = upperLeftAccentPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0x26800020), // ~15% opacity
                    Color(0x0F4A0012), // ~6% opacity
                    Color(0x000A0A0A)
                ),
                start = Offset(0f, 0f),
                end = Offset(w * 0.35f, h * 0.18f)
            )
        )

        // -------------------------------------------------------------
        // LOWER-RIGHT CORNER ACCENTS
        // -------------------------------------------------------------

        // 4. Soft radial ambient maroon glow from bottom-right
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x38800020), // Deep maroon ~22% opacity
                    Color(0x184A0012), // Darker maroon ~9% opacity
                    Color(0x000A0A0A)  // Transparent matte black
                ),
                center = Offset(w, h),
                radius = w * 0.72f
            ),
            center = Offset(w, h),
            radius = w * 0.72f
        )

        // 5. Large matching semi-transparent angled geometric facet entering from bottom-right
        val lowerRightFacetPath = Path().apply {
            moveTo(w * 1.08f, h * 1.04f)
            lineTo(w * 0.48f, h)
            lineTo(w * 0.74f, h * 0.81f)
            lineTo(w, h * 0.67f)
            lineTo(w * 1.08f, h * 0.78f)
            close()
        }
        drawPath(
            path = lowerRightFacetPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0x40800020), // Deep maroon ~25% opacity
                    Color(0x2238000E), // Darker maroon ~13% opacity
                    Color(0x000A0A0A)  // Transparent matte black
                ),
                start = Offset(w, h),
                end = Offset(w * 0.62f, h * 0.76f)
            )
        )

        // 6. Secondary subtle angled slice along bottom-right edge
        val lowerRightAccentPath = Path().apply {
            moveTo(w * 1.05f, h * 0.92f)
            lineTo(w * 0.64f, h)
            lineTo(w * 0.56f, h)
            lineTo(w, h * 0.78f)
            close()
        }
        drawPath(
            path = lowerRightAccentPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0x26800020), // ~15% opacity
                    Color(0x0F38000E), // ~6% opacity
                    Color(0x000A0A0A)
                ),
                start = Offset(w, h),
                end = Offset(w * 0.65f, h * 0.82f)
            )
        )
    }
}

@Preview(showBackground = true, name = "KINETRA Splash Reference Preview")
@Composable
private fun KinetraSplashPreview() {
    KinetraSplashLayout()
}

/** Backward-compatibility alias for previous references */
@Deprecated(
    message = "Use KinetraSplashScreen instead",
    replaceWith = ReplaceWith("KinetraSplashScreen(viewModel = viewModel)")
)
@Composable
fun KinetraAnimatedSplashScreen(
    onAnimationComplete: () -> Unit
) {
    KinetraSplashLayout()
}
