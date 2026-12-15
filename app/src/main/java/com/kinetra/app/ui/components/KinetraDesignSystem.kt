package com.kinetra.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.R
import com.kinetra.app.ui.theme.*

// ==========================================
// 0. SPACING & OFFICIAL KINETRA BRAND MARKS
// ==========================================

object KinetraSpacing {
    val xs = 6.dp
    val sm = 10.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 28.dp
}

/**
 * Official KINETRA geometric K emblem vector.
 */
@Composable
fun KinetraLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color = KinetraMaroon
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_kinetra_logo_mark),
        contentDescription = "KINETRA Emblem",
        tint = tint,
        modifier = modifier.size(size)
    )
}

/**
 * Matte black rounded square tile with the centered deep maroon K emblem.
 * Ideal for Auth screens, Navigation Drawer, and compact brand headers.
 */
@Composable
fun KinetraAppBadge(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(KinetraBlack)
            .border(
                width = 1.dp,
                color = if (KinetraTheme.colors.isDark) CardBorder else KinetraBlack,
                shape = RoundedCornerShape(cornerRadius)
            ),
        contentAlignment = Alignment.Center
    ) {
        KinetraLogoMark(
            size = size * 0.62f,
            tint = KinetraMaroon
        )
    }
}

/**
 * Horizontal KINETRA brand lockup: matte black K badge + crisp uppercase KINETRA wordmark.
 */
@Composable
fun KinetraBrandLockup(
    modifier: Modifier = Modifier,
    badgeSize: Dp = 32.dp,
    wordmarkSizeSp: Float = 16f,
    onDarkSurface: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KinetraAppBadge(
            size = badgeSize,
            cornerRadius = badgeSize * 0.26f
        )
        Text(
            text = "KINETRA",
            color = if (onDarkSurface) KinetraWhite else TextWhite,
            fontSize = wordmarkSizeSp.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 3.sp
        )
    }
}

/**
 * Consistent minimal screen header with back button, eyebrow subtitle, and screen title.
 */
@Composable
fun KinetraScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            KinetraIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                onClick = onBack,
                contentDescription = "Back",
                size = 40.dp
            )
            Column {
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle.uppercase(),
                        color = BrandAccentText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                }
                Text(
                    text = title,
                    color = TextWhite,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp
                )
            }
        }

        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        }
    }
}

// ==========================================
// 1. ATHLETIC CARDS
// ==========================================

/**
 * Standard KINETRA card with clean white/charcoal container and subtle #E7E1E2 border.
 */
@Composable
fun KinetraCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(KinetraTheme.cardRadius),
    backgroundColor: Color = CardBackground,
    borderColor: Color = CardBorder,
    borderWidth: Dp = KinetraTheme.borderWidth,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = KinetraTheme.cardElevation),
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Clickable KINETRA card with subtle press scale animation.
 */
@Composable
fun KinetraClickableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(KinetraTheme.cardRadius),
    backgroundColor: Color = CardBackground,
    borderColor: Color = CardBorder,
    borderWidth: Dp = KinetraTheme.borderWidth,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1.0f,
        animationSpec = tween(durationMillis = 100),
        label = "card_press_scale"
    )

    Card(
        modifier = modifier
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = KinetraTheme.cardElevation),
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

// ==========================================
// 2. ATHLETIC BUTTONS
// ==========================================

/**
 * Primary action capsule button in Deep Maroon (#800020) with crisp white label.
 */
@Composable
fun KinetraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    containerColor: Color = IndicatorActive,
    contentColor: Color = OnAccent,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    shape: Shape = RoundedCornerShape(KinetraTheme.buttonRadius),
    height: Dp = 52.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) 0.98f else 1.0f,
        animationSpec = tween(durationMillis = 100),
        label = "btn_press_scale"
    )

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier
            .scale(scale)
            .height(height),
        shape = shape,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.45f),
            disabledContentColor = contentColor.copy(alpha = 0.7f)
        ),
        contentPadding = PaddingValues(horizontal = 24.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                strokeWidth = 2.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = contentColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                )
                if (trailingIcon != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Secondary outlined capsule button with clean surface fill and subtle border.
 */
@Composable
fun KinetraOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = ButtonBorder,
    containerColor: Color = ButtonBackground,
    contentColor: Color = TextWhite,
    leadingIcon: ImageVector? = null,
    shape: Shape = RoundedCornerShape(KinetraTheme.buttonRadius),
    height: Dp = 52.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.98f else 1.0f,
        animationSpec = tween(durationMillis = 100),
        label = "outlined_btn_scale"
    )

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .scale(scale)
            .height(height),
        shape = shape,
        interactionSource = interactionSource,
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = contentColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            )
        }
    }
}

/**
 * Compact squircle icon button with subtle border.
 */
@Composable
fun KinetraIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    tint: Color = TextWhite,
    containerColor: Color = ButtonBackground,
    borderColor: Color = ButtonBorder,
    size: Dp = 42.dp,
    shape: Shape = RoundedCornerShape(12.dp)
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

// ==========================================
// 3. ATHLETIC TEXT FIELDS
// ==========================================

/**
 * Minimal KINETRA input field with leading icon, password visibility toggle, and error display.
 */
@Composable
fun KinetraTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    isPassword: Boolean = false,
    errorMessage: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(6.dp))

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = singleLine,
            placeholder = {
                if (placeholder.isNotEmpty()) {
                    Text(text = placeholder, color = TextMuted, fontSize = 14.sp)
                }
            },
            leadingIcon = if (leadingIcon != null) {
                {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (errorMessage != null) AthleticRed else BrandAccentText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            } else null,
            trailingIcon = if (isPassword) {
                {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = if (passwordVisible) BrandAccentText else TextGray
                        )
                    }
                }
            } else null,
            visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (errorMessage != null) AthleticRed else BrandAccentText,
                unfocusedBorderColor = if (errorMessage != null) AthleticRed else ButtonBorder,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                focusedContainerColor = ButtonBackground,
                unfocusedContainerColor = ButtonBackground,
                cursorColor = BrandAccentText
            )
        )

        AnimatedVisibility(
            visible = errorMessage != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Text(
                text = errorMessage.orEmpty(),
                color = AthleticRed,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }
    }
}

// ==========================================
// 4. METRIC CARDS & STAT DISPLAY
// ==========================================

/**
 * High-contrast metric card displaying athletic values (Pace, Distance, Time, Heart Rate).
 */
@Composable
fun MetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String = "",
    icon: ImageVector? = null,
    accentColor: Color = BrandAccentText,
    subtext: String? = null
) {
    KinetraCard(
        modifier = modifier,
        backgroundColor = CardBackground,
        borderColor = CardBorder,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                color = TextGray,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                color = TextWhite,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold
            )
            if (unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = unit,
                    color = accentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }

        if (subtext != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtext,
                color = TextMuted,
                fontSize = 11.sp
            )
        }
    }
}

// ==========================================
// 5. BADGES, CHIPS & STATUS PILLS
// ==========================================

/**
 * Capsule badge for categories, levels, or event statuses.
 */
@Composable
fun KinetraBadge(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = BrandAccentText,
    backgroundColor: Color = AccentTintSurface,
    borderColor: Color = CardBorder
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(50.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp
        )
    }
}

// ==========================================
// 6. SECTION HEADERS & LABELS
// ==========================================

/**
 * Standard uppercase section header with optional trailing action text.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            color = TextGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )

        if (actionText != null && onActionClick != null) {
            Text(
                text = actionText,
                color = BrandAccentText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onActionClick() }
            )
        }
    }
}

// ==========================================
// 7. ATHLETIC TOP BAR
// ==========================================

/**
 * Top bar with optional leading icon (hamburger / back), title, and notification bell.
 */
@Composable
fun KinetraTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    onLeadingClick: (() -> Unit)? = null,
    unreadNotificationsCount: Int = 0,
    onNotificationsClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (leadingIcon != null && onLeadingClick != null) {
                KinetraIconButton(
                    icon = leadingIcon,
                    onClick = onLeadingClick,
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
            }

            Column {
                if (subtitle != null) {
                    Text(
                        text = subtitle.uppercase(),
                        color = BrandAccentText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }
                Text(
                    text = title,
                    color = TextWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.2.sp
                )
            }
        }

        if (onNotificationsClick != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ButtonBackground)
                    .border(1.dp, ButtonBorder, RoundedCornerShape(12.dp))
                    .clickable { onNotificationsClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = "Notifications",
                    tint = if (unreadNotificationsCount > 0) BrandAccentText else TextGray,
                    modifier = Modifier.size(20.dp)
                )

                if (unreadNotificationsCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .size(8.dp)
                            .background(BrandPrimary, CircleShape)
                    )
                }
            }
        }
    }
}

// ==========================================
// 8. ATHLETIC PROGRESS TRACK
// ==========================================

/**
 * Animated linear progress bar using KINETRA Maroon accent fill.
 */
@Composable
fun ProgressTrack(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp,
    trackColor: Color = SurfaceDark,
    fillBrush: Brush = BrushMaroon,
    shape: Shape = RoundedCornerShape(4.dp)
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550),
        label = "progress_anim"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedProgress)
                .clip(shape)
                .background(fillBrush)
        )
    }
}

// ==========================================
// 9. 10-SCREEN REFERENCE DESIGN SYSTEM SPEC
// ==========================================

/**
 * Screen 2 / All Screens — Full-width primary burgundy (#85002B) button.
 */
@Composable
fun KinetraBurgundyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    height: Dp = 50.dp,
    shape: Shape = RoundedCornerShape(12.dp)
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.height(height),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = KinetraBurgundy,
            contentColor = Color.White,
            disabledContainerColor = KinetraBurgundy.copy(alpha = 0.5f),
            disabledContentColor = Color.White.copy(alpha = 0.7f)
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = text,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Screen 2 — Google / Apple social sign-in pill buttons.
 */
@Composable
fun KinetraSocialPillButton(
    onClick: () -> Unit,
    isGoogle: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (KinetraTheme.colors.isDark) Color(0xFF1C1E26) else Color.White)
            .border(
                1.dp,
                if (KinetraTheme.colors.isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (isGoogle) {
            Text(
                text = "G",
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = if (KinetraTheme.colors.isDark) Color.White else KinetraTextBlack
            )
        } else {
            // Apple logo character or stylized icon
            Text(
                text = "",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = if (KinetraTheme.colors.isDark) Color.White else KinetraTextBlack
            )
        }
    }
}

/**
 * Screen 3 & 10 — Burgundy "Total Distance" card with interactive bar chart.
 */
@Composable
fun TotalDistanceCard(
    distanceKm: String = "12.5",
    trendText: String = "+12%",
    modifier: Modifier = Modifier,
    barHeights: List<Float> = listOf(0.40f, 0.65f, 0.50f, 0.82f, 0.95f, 0.70f)
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        KinetraBurgundy,
                        Color(0xFF5E0017)
                    )
                )
            )
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Total Distance",
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = distanceKm,
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "km",
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = trendText,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Right side: Vertical Bar Chart
            Canvas(
                modifier = Modifier
                    .width(96.dp)
                    .height(64.dp)
            ) {
                val barCount = barHeights.size
                val barWidth = 8.dp.toPx()
                val totalBarsWidth = barCount * barWidth
                val spacing = (size.width - totalBarsWidth) / (barCount - 1).coerceAtLeast(1)

                barHeights.forEachIndexed { index, fraction ->
                    val x = index * (barWidth + spacing)
                    val barHeight = size.height * fraction.coerceIn(0.15f, 1f)
                    val y = size.height - barHeight

                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.40f + (fraction * 0.55f)),
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                    )
                }
            }
        }
    }
}

/**
 * Screen 3 & 10 — "Quick Start" individual activity card (Walk, Run, Cycle).
 */
@Composable
fun QuickStartCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    QuickStartCard(
        title = title,
        onClick = onClick,
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = KinetraBurgundy,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
fun QuickStartCard(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualContent: @Composable () -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isDark) Color(0xFF1C1E26) else Color.White)
            .border(
                1.dp,
                if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            visualContent()
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                color = if (isDark) Color.White else KinetraTextBlack,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Screen 3 & 10 — "Upcoming Events" mini card.
 */
@Composable
fun UpcomingEventMiniCard(
    title: String = "City Marathon 2026",
    dateTime: String = "Dec 14, 2026 • 7:00 AM",
    venue: String = "New Delhi",
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = KinetraTheme.colors.isDark
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isDark) Color(0xFF1C1E26) else Color.White)
            .border(
                1.dp,
                if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                RoundedCornerShape(16.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFFF0F4)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.DirectionsRun,
                    contentDescription = null,
                    tint = KinetraBurgundy,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = dateTime,
                    color = KinetraTextMuted,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = venue,
                    color = KinetraTextMuted,
                    fontSize = 11.sp
                )
            }

            Button(
                onClick = onRegisterClick,
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KinetraBurgundy,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    text = "Register",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Screen 3 & 10 — Floating running shoe graphic for Welcome Header.
 */
@Composable
fun FloatingRunningShoeGraphic(
    modifier: Modifier = Modifier,
    size: Dp = 68.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .rotate(-14f),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_running_shoe),
            contentDescription = "Running Shoe",
            tint = Color.Unspecified,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Screen 6 — Large circular progress ring "70% Overall Progress".
 */
@Composable
fun GoalsOverallProgressRing(
    progress: Float = 0.70f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(160.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(150.dp)) {
            val strokeWidth = 14.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
            val arcSize = Size(diameter, diameter)

            // Background track
            drawArc(
                color = Color(0xFFF2E6E9),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Progress arc in Burgundy #85002B
            drawArc(
                color = KinetraBurgundy,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(progress * 100).toInt()}%",
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                color = if (KinetraTheme.colors.isDark) Color.White else KinetraTextBlack
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Overall Progress",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = KinetraTextMuted
            )
        }
    }
}

/**
 * Screen 6 — "Weekly Goal" card: "25 / 35 km".
 */
@Composable
fun WeeklyGoalMetricCard(
    currentKm: String = "25",
    targetKm: String = "35",
    progress: Float = 0.71f,
    modifier: Modifier = Modifier
) {
    val isDark = KinetraTheme.colors.isDark
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isDark) Color(0xFF1C1E26) else Color.White)
            .border(
                1.dp,
                if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                RoundedCornerShape(16.dp)
            )
            .padding(18.dp)
    ) {
        Column {
            Text(
                text = "Weekly Goal",
                color = KinetraTextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "$currentKm / $targetKm km",
                color = if (isDark) Color.White else KinetraTextBlack,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(12.dp))

            ProgressTrack(
                progress = progress,
                height = 8.dp,
                trackColor = if (isDark) Color(0xFF2A2D38) else Color(0xFFF2E6E9),
                fillBrush = Brush.horizontalGradient(listOf(KinetraBurgundy, KinetraBurgundyLight)),
                shape = RoundedCornerShape(50.dp)
            )
        }
    }
}

/**
 * Screen 6 — Individual goal item (Run distance / Calorie burn).
 */
@Composable
fun YourGoalCardItem(
    title: String,
    progressText: String,
    progress: Float,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val isDark = KinetraTheme.colors.isDark
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isDark) Color(0xFF1C1E26) else Color.White)
            .border(
                1.dp,
                if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                RoundedCornerShape(16.dp)
            )
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFF0F4)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = KinetraBurgundy,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = progressText,
                    color = KinetraTextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(8.dp))

                ProgressTrack(
                    progress = progress,
                    height = 6.dp,
                    trackColor = if (isDark) Color(0xFF2A2D38) else Color(0xFFF2E6E9),
                    fillBrush = Brush.horizontalGradient(listOf(KinetraBurgundy, KinetraBurgundyLight)),
                    shape = RoundedCornerShape(50.dp)
                )
            }
        }
    }
}

/**
 * Screen 7 — Featured Challenge Hero Card ("Step Up Challenge").
 */
@Composable
fun ChallengeFeaturedHeroCard(
    title: String = "Step Up Challenge",
    subtitle: String = "Walk 100 km this month!",
    daysLeft: String = "12 days left",
    onJoinClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        KinetraBurgundy,
                        Color(0xFF5E0017)
                    )
                )
            )
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 13.sp
                    )
                }

                // Medal Badge
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD49B28)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Medal",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = daysLeft,
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Button(
                    onClick = onJoinClick,
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = KinetraBurgundy
                    ),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(
                        text = "Join",
                        color = KinetraBurgundy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Screen 7 — Available Challenge Item (Run 50 km, Cycle 100 km, Active Week).
 */
@Composable
fun AvailableChallengeListItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onJoinClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = KinetraTheme.colors.isDark
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isDark) Color(0xFF1C1E26) else Color.White)
            .border(
                1.dp,
                if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                RoundedCornerShape(16.dp)
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFF0F4)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = KinetraBurgundy,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = KinetraTextMuted,
                    fontSize = 11.sp
                )
            }

            Button(
                onClick = onJoinClick,
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KinetraBurgundy,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    text = "Join",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Screen 8 — Sports Event Card with Photo, Date/Time, Venue, Register button.
 */
@Composable
fun SportsEventListItem(
    title: String,
    dateTime: String,
    venue: String,
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = KinetraTheme.colors.isDark
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isDark) Color(0xFF1C1E26) else Color.White)
            .border(
                1.dp,
                if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                RoundedCornerShape(16.dp)
            )
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Event photo placeholder
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFFF0F4)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.DirectionsRun,
                    contentDescription = null,
                    tint = KinetraBurgundy,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = null,
                        tint = KinetraTextMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = dateTime,
                        color = KinetraTextMuted,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = KinetraTextMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = venue,
                        color = KinetraTextMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Button(
                onClick = onRegisterClick,
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KinetraBurgundy,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    text = "Register",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Screen 5 — Athlete Stat Card (42 Activities, 120 km Total Distance, 12 Events).
 */
@Composable
fun AthleteStatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val isDark = KinetraTheme.colors.isDark
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isDark) Color(0xFF1C1E26) else Color.White)
            .border(
                1.dp,
                if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                RoundedCornerShape(14.dp)
            )
            .padding(vertical = 14.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                color = if (isDark) Color.White else KinetraTextBlack,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                color = KinetraTextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Screen 5 — Profile Menu Item Row (Edit Profile, My Goals, Achievements, Notifications, Settings).
 */
@Composable
fun ProfileMenuItemRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = KinetraTheme.colors.isDark
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (isDark) Color.White else KinetraTextBlack,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            color = if (isDark) Color.White else KinetraTextBlack,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = KinetraTextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Screen 9 — Settings Radio Item (Light Mode, Dark Mode, System Default).
 */
@Composable
fun SettingsRadioItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = KinetraTheme.colors.isDark
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = if (isDark) Color.White else KinetraTextBlack,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Icon(
                imageVector = if (selected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (selected) "Selected" else "Unselected",
                tint = if (selected) KinetraBurgundy else KinetraTextMuted,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
