package com.kinetra.app.ui.home

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.kinetra.app.ui.theme.KinetraTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin kinematics for Walk, Run, and Cycle character animations.
 * Uses continuous [0f..1f] -> [0..2π] trigonometric cycles so phase 0 == phase 1 with zero jumps.
 */
object QuickStartKinematics {
    const val WALK_CYCLE_MS = 1000
    const val RUN_CYCLE_MS = 540
    const val CYCLE_PEDAL_MS = 780

    data class Joint2D(val x: Float, val y: Float)

    data class WalkRunPose(
        val torsoLeanRad: Float,
        val bounceYFraction: Float,
        val leftHipAngleRad: Float,
        val leftKneeBendRad: Float,
        val rightHipAngleRad: Float,
        val rightKneeBendRad: Float,
        val leftShoulderAngleRad: Float,
        val rightShoulderAngleRad: Float,
        val elbowBendRad: Float
    )

    fun walkPose(phase: Float): WalkRunPose {
        val theta = phase * 2f * PI.toFloat()
        val swing = sin(theta)
        val leftKnee = (0.18f + 0.38f * maxOf(0f, swing))
        val rightKnee = (0.18f + 0.38f * maxOf(0f, -swing))
        return WalkRunPose(
            torsoLeanRad = Math.toRadians(6.0).toFloat(),
            bounceYFraction = -0.04f * abs(swing),
            leftHipAngleRad = Math.toRadians(30.0 * swing).toFloat(),
            leftKneeBendRad = leftKnee,
            rightHipAngleRad = Math.toRadians(-30.0 * swing).toFloat(),
            rightKneeBendRad = rightKnee,
            leftShoulderAngleRad = Math.toRadians(-24.0 * swing).toFloat(),
            rightShoulderAngleRad = Math.toRadians(24.0 * swing).toFloat(),
            elbowBendRad = Math.toRadians(22.0).toFloat()
        )
    }

    fun runPose(phase: Float): WalkRunPose {
        val theta = phase * 2f * PI.toFloat()
        val swing = sin(theta)
        // Brief airborne lift twice per cycle at peak stride extension
        val airborne = -0.095f * (swing * swing)
        val leftKnee = (0.45f + 0.72f * maxOf(0f, swing))
        val rightKnee = (0.45f + 0.72f * maxOf(0f, -swing))
        return WalkRunPose(
            torsoLeanRad = Math.toRadians(18.0).toFloat(),
            bounceYFraction = airborne,
            leftHipAngleRad = Math.toRadians(50.0 * swing).toFloat(),
            leftKneeBendRad = leftKnee,
            rightHipAngleRad = Math.toRadians(-50.0 * swing).toFloat(),
            rightKneeBendRad = rightKnee,
            leftShoulderAngleRad = Math.toRadians(-46.0 * swing).toFloat(),
            rightShoulderAngleRad = Math.toRadians(46.0 * swing).toFloat(),
            elbowBendRad = Math.toRadians(82.0).toFloat()
        )
    }

    fun pedalPoint(crankX: Float, crankY: Float, crankRadius: Float, angleRad: Float): Joint2D {
        return Joint2D(
            x = crankX + crankRadius * cos(angleRad),
            y = crankY + crankRadius * sin(angleRad)
        )
    }

    /**
     * Solves 2-bone knee joint position between hip and pedal target so the foot stays
     * locked onto the rotating pedal throughout the 360-degree crank cycle.
     */
    fun solveKneeJoint(
        hip: Joint2D,
        pedal: Joint2D,
        thighLen: Float,
        shinLen: Float
    ): Joint2D {
        val dx = pedal.x - hip.x
        val dy = pedal.y - hip.y
        val dist = sqrt(dx * dx + dy * dy).coerceIn(0.001f, (thighLen + shinLen) * 0.995f)
        val baseAngle = kotlin.math.atan2(dy, dx)
        val cosAlpha = ((thighLen * thighLen + dist * dist - shinLen * shinLen) / (2f * thighLen * dist))
            .coerceIn(-1f, 1f)
        val alpha = acos(cosAlpha)
        // Knee bends forward (+x direction) relative to hip->pedal vector
        val kneeAngle = baseAngle - alpha
        return Joint2D(
            x = hip.x + thighLen * cos(kneeAngle),
            y = hip.y + thighLen * sin(kneeAngle)
        )
    }
}

@Composable
private fun rememberLifecycleAwarePhase(durationMs: Int): State<Float> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val reduceMotion = remember {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    if (!isResumed || reduceMotion) {
        return remember { mutableStateOf(0.15f) }
    }

    val transition = rememberInfiniteTransition(label = "quick_start_char_$durationMs")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase_$durationMs"
    )
}

@Composable
fun AnimatedWalkingCharacter(modifier: Modifier = Modifier) {
    val phaseState = rememberLifecycleAwarePhase(QuickStartKinematics.WALK_CYCLE_MS)
    val isDark = KinetraTheme.colors.isDark
    val primaryColor = if (isDark) Color(0xFFD81B53) else Color(0xFF85002B)
    val secondaryColor = if (isDark) Color(0xFFFF7AA2) else Color(0xFFD6456B)
    val glowColor = Color(0xFF85002B).copy(alpha = if (isDark) 0.34f else 0.20f)

    Canvas(modifier = modifier.size(46.dp)) {
        val phase = phaseState.value
        val pose = QuickStartKinematics.walkPose(phase)
        drawGlowAndGround(glowColor)
        drawBipedCharacter(
            pose = pose,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
            isRunning = false,
            phase = phase
        )
    }
}

@Composable
fun AnimatedRunningCharacter(modifier: Modifier = Modifier) {
    val phaseState = rememberLifecycleAwarePhase(QuickStartKinematics.RUN_CYCLE_MS)
    val isDark = KinetraTheme.colors.isDark
    val primaryColor = if (isDark) Color(0xFFE01E5A) else Color(0xFF85002B)
    val secondaryColor = if (isDark) Color(0xFFFF85AA) else Color(0xFFD6456B)
    val glowColor = Color(0xFF85002B).copy(alpha = if (isDark) 0.38f else 0.22f)

    Canvas(modifier = modifier.size(46.dp)) {
        val phase = phaseState.value
        val pose = QuickStartKinematics.runPose(phase)
        drawGlowAndGround(glowColor)
        drawBipedCharacter(
            pose = pose,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
            isRunning = true,
            phase = phase
        )
    }
}

@Composable
fun AnimatedCyclingCharacter(modifier: Modifier = Modifier) {
    val phaseState = rememberLifecycleAwarePhase(QuickStartKinematics.CYCLE_PEDAL_MS)
    val isDark = KinetraTheme.colors.isDark
    val primaryColor = if (isDark) Color(0xFFD81B53) else Color(0xFF85002B)
    val secondaryColor = if (isDark) Color(0xFFFF7AA2) else Color(0xFFD6456B)
    val frameColor = if (isDark) Color(0xFFE6E8F0) else Color(0xFF2D313E)
    val glowColor = Color(0xFF85002B).copy(alpha = if (isDark) 0.34f else 0.20f)

    Canvas(modifier = modifier.size(46.dp)) {
        val phase = phaseState.value
        val w = size.width
        val h = size.height
        val crankAngle = phase * 2f * PI.toFloat()

        drawGlowAndGround(glowColor)

        val groundY = h * 0.86f
        val wheelRadius = w * 0.19f
        val rearWheel = Offset(w * 0.25f, groundY - wheelRadius)
        val frontWheel = Offset(w * 0.77f, groundY - wheelRadius)
        val crank = Offset(w * 0.47f, groundY - wheelRadius * 0.92f)
        val seat = Offset(w * 0.37f, h * 0.48f)
        val stemTop = Offset(w * 0.67f, h * 0.42f)
        val handlebar = Offset(w * 0.72f, h * 0.42f)

        // Draw rotating wheels + spokes
        drawWheel(rearWheel, wheelRadius, crankAngle, primaryColor, secondaryColor)
        drawWheel(frontWheel, wheelRadius, crankAngle, primaryColor, secondaryColor)

        // Stable bicycle frame
        val frameStroke = w * 0.045f
        drawLine(frameColor, rearWheel, crank, strokeWidth = frameStroke, cap = StrokeCap.Round)
        drawLine(frameColor, crank, seat, strokeWidth = frameStroke, cap = StrokeCap.Round)
        drawLine(frameColor, seat, stemTop, strokeWidth = frameStroke, cap = StrokeCap.Round)
        drawLine(frameColor, crank, stemTop, strokeWidth = frameStroke, cap = StrokeCap.Round)
        drawLine(frameColor, frontWheel, stemTop, strokeWidth = frameStroke, cap = StrokeCap.Round)
        drawLine(frameColor, stemTop, handlebar, strokeWidth = frameStroke, cap = StrokeCap.Round)
        drawLine(
            frameColor,
            Offset(seat.x - w * 0.05f, seat.y),
            Offset(seat.x + w * 0.05f, seat.y),
            strokeWidth = frameStroke * 1.15f,
            cap = StrokeCap.Round
        )

        val hip = QuickStartKinematics.Joint2D(seat.x, seat.y - h * 0.03f)
        val crankRadius = w * 0.11f
        val thighLen = h * 0.22f
        val shinLen = h * 0.22f

        val farPedal = QuickStartKinematics.pedalPoint(crank.x, crank.y, crankRadius, crankAngle + PI.toFloat())
        val farKnee = QuickStartKinematics.solveKneeJoint(hip, farPedal, thighLen, shinLen)
        val nearPedal = QuickStartKinematics.pedalPoint(crank.x, crank.y, crankRadius, crankAngle)
        val nearKnee = QuickStartKinematics.solveKneeJoint(hip, nearPedal, thighLen, shinLen)

        // Subtle upper body cadence movement
        val upperSway = sin(crankAngle * 2f) * h * 0.012f
        val shoulder = Offset(w * 0.51f, h * 0.28f + upperSway)
        val headCenter = Offset(w * 0.56f, h * 0.17f + upperSway)

        val limbStroke = w * 0.062f
        // Far leg + crank arm
        drawLine(secondaryColor, Offset(crank.x, crank.y), Offset(farPedal.x, farPedal.y), strokeWidth = w * 0.035f, cap = StrokeCap.Round)
        drawLine(secondaryColor, Offset(hip.x, hip.y), Offset(farKnee.x, farKnee.y), strokeWidth = limbStroke, cap = StrokeCap.Round)
        drawLine(secondaryColor, Offset(farKnee.x, farKnee.y), Offset(farPedal.x, farPedal.y), strokeWidth = limbStroke, cap = StrokeCap.Round)

        // Torso & head
        drawLine(primaryColor, Offset(hip.x, hip.y), shoulder, strokeWidth = limbStroke * 1.15f, cap = StrokeCap.Round)
        drawCircle(primaryColor, radius = w * 0.085f, center = headCenter)

        // Arm reaching to handlebars
        val elbow = Offset((shoulder.x + handlebar.x) * 0.5f - w * 0.02f, (shoulder.y + handlebar.y) * 0.5f + h * 0.03f)
        drawLine(primaryColor, shoulder, elbow, strokeWidth = limbStroke * 0.9f, cap = StrokeCap.Round)
        drawLine(primaryColor, elbow, handlebar, strokeWidth = limbStroke * 0.9f, cap = StrokeCap.Round)

        // Near leg + crank arm
        drawLine(primaryColor, Offset(crank.x, crank.y), Offset(nearPedal.x, nearPedal.y), strokeWidth = w * 0.038f, cap = StrokeCap.Round)
        drawLine(primaryColor, Offset(hip.x, hip.y), Offset(nearKnee.x, nearKnee.y), strokeWidth = limbStroke, cap = StrokeCap.Round)
        drawLine(primaryColor, Offset(nearKnee.x, nearKnee.y), Offset(nearPedal.x, nearPedal.y), strokeWidth = limbStroke, cap = StrokeCap.Round)
        drawCircle(secondaryColor, radius = w * 0.04f, center = crank)
    }
}

private fun DrawScope.drawGlowAndGround(glowColor: Color) {
    val w = size.width
    val h = size.height
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(glowColor, Color.Transparent),
            center = Offset(w * 0.5f, h * 0.88f),
            radius = w * 0.42f
        ),
        topLeft = Offset(w * 0.12f, h * 0.78f),
        size = Size(w * 0.76f, h * 0.18f)
    )
}

private fun DrawScope.drawWheel(
    center: Offset,
    radius: Float,
    angleRad: Float,
    rimColor: Color,
    spokeColor: Color
) {
    drawCircle(
        color = rimColor,
        radius = radius,
        center = center,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = size.width * 0.045f)
    )
    for (i in 0 until 4) {
        val a = angleRad + i * (PI.toFloat() / 2f)
        val end = Offset(center.x + radius * 0.86f * cos(a), center.y + radius * 0.86f * sin(a))
        drawLine(spokeColor.copy(alpha = 0.85f), center, end, strokeWidth = size.width * 0.022f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawBipedCharacter(
    pose: QuickStartKinematics.WalkRunPose,
    primaryColor: Color,
    secondaryColor: Color,
    isRunning: Boolean,
    phase: Float
) {
    val w = size.width
    val h = size.height
    val limbStroke = w * 0.068f

    val bouncePx = pose.bounceYFraction * h
    val hip = Offset(w * 0.48f, h * 0.52f + bouncePx)
    val torsoLen = h * 0.25f
    val shoulder = Offset(
        hip.x + torsoLen * sin(pose.torsoLeanRad),
        hip.y - torsoLen * cos(pose.torsoLeanRad)
    )
    val headCenter = Offset(
        shoulder.x + h * 0.105f * sin(pose.torsoLeanRad),
        shoulder.y - h * 0.105f * cos(pose.torsoLeanRad)
    )

    val thighLen = h * 0.18f
    val shinLen = h * 0.18f
    val upperArmLen = h * 0.14f
    val forearmLen = h * 0.13f

    fun drawLeg(hipAngle: Float, kneeBend: Float, color: Color) {
        val knee = Offset(
            hip.x + thighLen * sin(hipAngle),
            hip.y + thighLen * cos(hipAngle)
        )
        val shinAngle = hipAngle - kneeBend
        val foot = Offset(
            knee.x + shinLen * sin(shinAngle),
            knee.y + shinLen * cos(shinAngle)
        )
        drawLine(color, hip, knee, strokeWidth = limbStroke, cap = StrokeCap.Round)
        drawLine(color, knee, foot, strokeWidth = limbStroke, cap = StrokeCap.Round)
    }

    fun drawArm(shoulderAngle: Float, color: Color) {
        val elbow = Offset(
            shoulder.x + upperArmLen * sin(shoulderAngle),
            shoulder.y + upperArmLen * cos(shoulderAngle)
        )
        val forearmAngle = shoulderAngle + pose.elbowBendRad
        val hand = Offset(
            elbow.x + forearmLen * sin(forearmAngle),
            elbow.y + forearmLen * cos(forearmAngle)
        )
        drawLine(color, shoulder, elbow, strokeWidth = limbStroke * 0.9f, cap = StrokeCap.Round)
        drawLine(color, elbow, hand, strokeWidth = limbStroke * 0.85f, cap = StrokeCap.Round)
    }

    // Subtle speed lines for running character
    if (isRunning) {
        val trailOffset = (sin(phase * 2f * PI.toFloat()) * w * 0.03f)
        drawLine(
            secondaryColor.copy(alpha = 0.55f),
            Offset(w * 0.10f + trailOffset, h * 0.30f),
            Offset(w * 0.25f + trailOffset, h * 0.30f),
            strokeWidth = w * 0.03f,
            cap = StrokeCap.Round
        )
        drawLine(
            secondaryColor.copy(alpha = 0.40f),
            Offset(w * 0.07f - trailOffset, h * 0.42f),
            Offset(w * 0.21f - trailOffset, h * 0.42f),
            strokeWidth = w * 0.03f,
            cap = StrokeCap.Round
        )
    }

    // Far limbs
    drawLeg(pose.rightHipAngleRad, pose.rightKneeBendRad, secondaryColor)
    drawArm(pose.rightShoulderAngleRad, secondaryColor)

    // Torso & head
    drawLine(primaryColor, hip, shoulder, strokeWidth = limbStroke * 1.15f, cap = StrokeCap.Round)
    drawCircle(primaryColor, radius = w * 0.09f, center = headCenter)

    // Near limbs
    drawLeg(pose.leftHipAngleRad, pose.leftKneeBendRad, primaryColor)
    drawArm(pose.leftShoulderAngleRad, primaryColor)
}
