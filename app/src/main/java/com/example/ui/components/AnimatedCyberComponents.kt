package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CelestialBlueGold
import com.example.ui.theme.Crimson
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IceWhite
import com.example.ui.theme.MatrixGreen
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SolidEdgeGlow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ProvideSharedAiEdgePulse
import com.example.ui.theme.backlitTitleStyle
import com.example.ui.theme.neonEdgeBloom
import com.example.ui.theme.rememberAiEdgePulse
import kotlin.math.cos
import kotlin.math.sin

val LocalIsInCyberBackground = compositionLocalOf { false }

/**
 * Live 3-layer Parallax Matrix Rain Backdrop active throughout ALL app pages.
 * Shares [com.example.wallpaper.MatrixRainEngine] with the Android Live Wallpaper service.
 */
@Composable
fun AnimatedCyberBackground(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") showFloatingControls: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    MatrixCinematicBackground(
        modifier = modifier,
        showMatrixRain = true,
        content = content
    )
}

/**
 * Shared crystal-clear Matrix glass card with deep-navy translucency and subtle rim border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accent: Color = com.example.ui.theme.OutlineSubtle,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    MatrixGlassCard(
        modifier = modifier,
        accent = accent,
        content = content
    )
}

/**
 * Expandable Cyber Card Component ("Layout Windows Spread Out").
 * Production-grade dark obsidian smoked-glass surface with crisp accent rim and high text contrast.
 */
@Composable
fun ExpandableCyberCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeText: String? = null,
    icon: ImageVector? = null,
    accentColor: Color = ElectricBlue,
    initialExpanded: Boolean = false,
    content: @Composable () -> Unit
) {
    var isExpanded by remember { mutableStateOf(initialExpanded) }
    val haptic = LocalHapticFeedback.current
    val aiPulse = rememberAiEdgePulse(idleAlpha = if (isExpanded) 0.90f else 0.76f)
    val secondary = if (accentColor == ElectricBlue) Crimson else ElectricBlue
    val stormFlash = aiPulse.stormFlashIntensity
    val surging = aiPulse.isActive || stormFlash > 0.16f
    val cardShape = remember { RoundedCornerShape(16.dp) }
    val borderBrush = remember(aiPulse, accentColor, secondary) {
        aiPulse.edgeBrush(accentColor, secondary)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .neonEdgeBloom(
                cornerRadius = 16.dp,
                primaryAccent = accentColor,
                secondaryAccent = secondary,
                intensity = (if (isExpanded || aiPulse.isActive) 1.00f else 0.70f) + 0.32f * stormFlash,
                isPulsing = surging
            )
            .clip(cardShape)
            .border(
                width = if (surging) {
                    (if (isExpanded) 2.0f else 1.5f) * aiPulse.borderWidthScale
                } else {
                    if (isExpanded) 1.6f else 1.2f
                }.dp,
                brush = borderBrush,
                shape = cardShape
            ),
        shape = cardShape,
        color = Color(0xC2080E1C),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header Row (Always Visible - Tap to Expand/Collapse)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isExpanded = !isExpanded
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (icon != null) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.14f))
                                    .border(1.8.dp, NeonBlue.copy(alpha = 0.88f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = title,
                                    tint = accentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = title.uppercase(),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    letterSpacing = 0.6.sp,
                                    style = backlitTitleStyle(glowColor = accentColor, blurRadius = 14f)
                                )

                                if (badgeText != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(accentColor.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                                            .border(1.2.dp, accentColor.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor
                                        )
                                    }
                                }
                            }

                            if (subtitle != null) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = subtitle,
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }

                    // Expand Toggle Arrow Icon
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isExpanded) accentColor.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.35f))
                            .border(1.5.dp, if (isExpanded) NeonBlue else NeonViolet, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isExpanded) "Collapse window" else "Spread out window",
                            tint = if (isExpanded) NeonBlue else TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Expandable Content Body ("Spread Out" with readable dark smoked-glass backing)
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)),
                    exit = shrinkVertically(animationSpec = tween(250)) + fadeOut(animationSpec = tween(250))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Transparent)
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        content()
                    }
                }
        }
    }
}

private val PrismIceWhite = TextPrimary

/**
 * Animated Cyber Button with Luminous Prism Edge Lighting, ice-white high-contrast text,
 * memoized 60FPS gradient brushes, spring physics, and optional floating hover title pill.
 */
@Composable
fun AnimatedCyberButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    accentColor: Color = NeonCyan,
    hoverTitle: String? = null,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    val hapticFeedback = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    var pointerHovered by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }
    val activeHover = isHovered || pointerHovered

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.94f
            activeHover -> 1.02f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "btn_scale"
    )

    val isRobolectric = remember {
        android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            android.os.Build.MODEL.contains("robolectric", ignoreCase = true)
    }
    val glowAlpha = if (isRobolectric) {
        0.88f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "btn_glow")
        val animatedAlpha by infiniteTransition.animateFloat(
            initialValue = 0.70f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_alpha"
        )
        animatedAlpha
    }

    val fillBrush = remember(accentColor) {
        Brush.horizontalGradient(
            listOf(
                Color(0xFF091428),
                accentColor.copy(alpha = 0.34f),
                NeonViolet.copy(alpha = 0.38f),
                Color(0xFF0A1224)
            )
        )
    }
    val prismRimBrush = remember(accentColor) {
        Brush.horizontalGradient(
            listOf(
                accentColor,
                PrismIceWhite,
                ElectricBlue,
                NeonRed.copy(alpha = 0.94f)
            )
        )
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) (0.92f + glowAlpha * 0.08f) else 0.55f
                }
                .neonEdgeBloom(
                    cornerRadius = 14.dp,
                    primaryAccent = accentColor,
                    secondaryAccent = NeonRed,
                    intensity = if (activeHover) 1.25f else 0.90f,
                    isPulsing = activeHover
                )
                .clip(RoundedCornerShape(14.dp))
                .background(fillBrush)
                .border(
                    width = if (activeHover) 2.8.dp else 2.2.dp,
                    brush = prismRimBrush,
                    shape = RoundedCornerShape(14.dp)
                )
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> pointerHovered = true
                            PointerEventType.Exit -> pointerHovered = false
                            else -> Unit
                        }
                    }
                }
                .pointerInput(enabled && !isLoading) {
                    while (true) {
                        awaitPointerEventScope {
                            awaitFirstDown(requireUnconsumed = false)
                            isPressed = true
                            waitForUpOrCancellation()
                            isPressed = false
                        }
                    }
                }
                .clickable(
                    enabled = enabled && !isLoading,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = PrismIceWhite,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "PROCESSING...",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp,
                        color = PrismIceWhite,
                        fontFamily = FontFamily.Monospace
                    )
                } else {
                    if (leadingIcon != null) {
                        leadingIcon()
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp,
                        color = PrismIceWhite,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        if (!hoverTitle.isNullOrBlank()) {
            PrismHoverTitlePill(
                title = hoverTitle,
                visible = activeHover,
                accentColor = accentColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-12).dp)
            )
        }
    }
}

/**
 * Animated Neon Beacon Badge with Readable Dark Smoked-Glass Backing.
 */
@Composable
fun AnimatedNeonBeaconBadge(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = ElectricCyan
) {
    val isRobolectric = remember {
        android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            android.os.Build.MODEL.contains("robolectric", ignoreCase = true)
    }
    val beaconScale = if (isRobolectric) {
        1.0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "beacon_anim")
        val animatedScale by infiniteTransition.animateFloat(
            initialValue = 0.7f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "beacon_scale"
        )
        animatedScale
    }

    Box(
        modifier = modifier
            .neonEdgeBloom(cornerRadius = 12.dp, primaryAccent = color, secondaryAccent = ElectricBlue, intensity = 0.85f)
            .background(Color(0xFF050A16).copy(alpha = 0.84f), RoundedCornerShape(12.dp))
            .border(1.6.dp, SolidEdgeGlow, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .scale(beaconScale)
                    .background(color, CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = PrismIceWhite,
                letterSpacing = 0.5.sp
            )
        }
    }
}

/**
 * Animated Glowing Card with Luminous Prism Edge lighting, vivid neon outer bloom halo,
 * and optional floating hover title pill.
 */
@Composable
fun AnimatedGlowingCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ElectricBlue,
    hoverTitle: String? = null,
    content: @Composable () -> Unit
) {
    var pointerHovered by remember { mutableStateOf(false) }
    val isRobolectric = remember {
        android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            android.os.Build.MODEL.contains("robolectric", ignoreCase = true)
    }
    val borderAlpha = if (isRobolectric) {
        0.86f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "glowing_card")
        val animatedBorderAlpha by infiniteTransition.animateFloat(
            initialValue = 0.68f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "card_border_alpha"
        )
        animatedBorderAlpha
    }
    val scale by animateFloatAsState(
        targetValue = if (pointerHovered) 1.012f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "glowing_card_scale"
    )
    val aiPulse = rememberAiEdgePulse(idleAlpha = 0.82f)
    val secondary = if (borderColor == ElectricBlue) NeonRed else ElectricBlue
    val stormFlash = aiPulse.stormFlashIntensity
    val surging = aiPulse.isActive || stormFlash > 0.16f

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .neonEdgeBloom(
                    cornerRadius = 16.dp,
                    primaryAccent = borderColor,
                    secondaryAccent = secondary,
                    intensity = (if (aiPulse.isActive || pointerHovered) 1.15f else borderAlpha) + 0.42f * stormFlash,
                    isPulsing = surging
                )
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> pointerHovered = true
                            PointerEventType.Exit -> pointerHovered = false
                            else -> Unit
                        }
                    }
                }
                .border(
                    width = if (surging) {
                        (1.9f * aiPulse.borderWidthScale).dp
                    } else if (pointerHovered) 2.4.dp else 1.6.dp,
                    brush = aiPulse.edgeBrush(borderColor, secondary),
                    shape = RoundedCornerShape(16.dp)
                ),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF060B16).copy(alpha = if (pointerHovered) 0.54f else 0.42f),
            shadowElevation = 0.dp
        ) {
            content()
        }

        if (!hoverTitle.isNullOrBlank()) {
            PrismHoverTitlePill(
                title = hoverTitle,
                visible = pointerHovered,
                accentColor = borderColor,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 10.dp)
            )
        }
    }
}

/**
 * Animated Holographic Telemetry HUD Banner with Crystal-Clear Smoked Glass, Outer Bloom & Backlit Title.
 */
@Composable
fun AnimatedHolographicHudBanner(
    title: String,
    subtitle: String,
    accentColor: Color = ElectricCyan,
    modifier: Modifier = Modifier
) {
    val isRobolectric = remember {
        android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            android.os.Build.MODEL.contains("robolectric", ignoreCase = true)
    }
    val alphaAnim = if (isRobolectric) {
        0.88f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "hud_banner")
        val animatedAlpha by infiniteTransition.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hud_alpha"
        )
        animatedAlpha
    }
    val aiPulse = rememberAiEdgePulse(idleAlpha = alphaAnim)
    val secondary = if (accentColor == ElectricBlue) NeonRed else ElectricBlue
    val stormFlash = aiPulse.stormFlashIntensity
    val surging = aiPulse.isActive || stormFlash > 0.16f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .neonEdgeBloom(
                cornerRadius = 14.dp,
                primaryAccent = accentColor,
                secondaryAccent = secondary,
                intensity = (if (aiPulse.isActive) 1.15f else 0.90f) + 0.42f * stormFlash,
                isPulsing = surging
            )
            .border(
                width = if (surging) (1.8f * aiPulse.borderWidthScale).dp else 1.6.dp,
                brush = aiPulse.edgeBrush(accentColor, secondary),
                shape = RoundedCornerShape(14.dp)
            ),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF060B16).copy(alpha = 0.44f)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title.uppercase(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = accentColor,
                    letterSpacing = 0.9.sp,
                    style = backlitTitleStyle(glowColor = accentColor, blurRadius = 14f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .scale(alphaAnim)
                    .background(accentColor, CircleShape)
            )
        }
    }
}

/**
 * Reusable AiForge Brand Logo Badge Component ("AF").
 */
@Composable
fun AiForgeBrandLogo(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 28.dp,
    badgeColor: Color = NeonBlue,
    fontSize: androidx.compose.ui.unit.TextUnit = 12.sp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF040812).copy(alpha = 0.90f))
            .border(
                width = 1.5.dp,
                color = SolidEdgeGlow,
                shape = RoundedCornerShape(8.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "AF",
            fontSize = fontSize,
            fontWeight = FontWeight.Black,
            color = badgeColor
        )
    }
}

data class WorkflowPipelineStage(
    val stepNumber: Int,
    val label: String,
    val routeName: String,
    val accentColor: Color
)

val DEFAULT_WORKFLOW_PIPELINE_STAGES = listOf(
    WorkflowPipelineStage(1, "CREATE", "CREATE", NeonCyan),
    WorkflowPipelineStage(2, "AI STUDIO", "AI_STUDIO", NeonViolet),
    WorkflowPipelineStage(3, "EDITOR", "EDITOR", NeonGreen),
    WorkflowPipelineStage(4, "3D VIEW", "VIEWER_3D", NeonAmber),
    WorkflowPipelineStage(5, "LIBRARY", "LIBRARY", NeonBlue),
    WorkflowPipelineStage(6, "SELL", "SELL", NeonMagenta),
    WorkflowPipelineStage(7, "ASSISTANT", "ASSISTANT", NeonLime)
)

/**
 * Connected Creative Pipeline Bar that shows where the user is in the workflow
 * and provides 1-tap navigation to any stage plus a glowing "NEXT STEP ->" button.
 */
@Composable
fun WorkflowPipelineStepperBar(
    currentRouteName: String,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val stages = DEFAULT_WORKFLOW_PIPELINE_STAGES
    val currentIndex = stages.indexOfFirst { it.routeName == currentRouteName }.let { if (it == -1) 0 else it }
    val nextStage = stages[(currentIndex + 1) % stages.size]
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .border(
                width = 1.5.dp,
                color = SolidEdgeGlow.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp)
            )
            .testTag("workflow_pipeline_stepper_bar"),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF040812).copy(alpha = 0.84f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                stages.forEachIndexed { idx, stage ->
                    val isCurrent = stage.routeName == currentRouteName
                    PrismHoverContainer(
                        hoverTitle = "Jump to ${stage.label}",
                        accentColor = stage.accentColor
                    ) { isTileHovered ->
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isCurrent || isTileHovered) stage.accentColor.copy(alpha = 0.24f)
                                    else Color.White.copy(alpha = 0.05f)
                                )
                                .border(
                                    width = if (isCurrent || isTileHovered) 1.5.dp else 0.8.dp,
                                    color = if (isCurrent || isTileHovered) stage.accentColor else PrismIceWhite.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectRoute(stage.routeName) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("workflow_stage_${stage.routeName}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${stage.stepNumber}.${stage.label}",
                                fontSize = 12.sp,
                                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isCurrent) stage.accentColor else PrismIceWhite
                            )
                        }
                    }
                    if (idx < stages.lastIndex) {
                        Text(
                            text = "→",
                            fontSize = 12.sp,
                            color = NeonViolet,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            PrismHoverContainer(
                hoverTitle = "Next Stage: ${nextStage.label}",
                accentColor = nextStage.accentColor
            ) {
                val nextBtnBrush = remember(nextStage.accentColor) {
                    Brush.horizontalGradient(
                        listOf(
                            nextStage.accentColor.copy(alpha = 0.30f),
                            NeonViolet.copy(alpha = 0.32f)
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(nextBtnBrush)
                        .border(1.5.dp, nextStage.accentColor, RoundedCornerShape(9.dp))
                        .clickable { onSelectRoute(nextStage.routeName) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("workflow_next_step_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "NEXT: ${nextStage.label} →",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PrismIceWhite
                    )
                }
            }
        }
    }
}

/**
 * Thin (~28dp) header progress indicator replacing the bulky multi-pill stepper on main screens.
 */
@Composable
fun CompactWorkflowProgressBar(
    currentRouteName: String,
    modifier: Modifier = Modifier
) {
    val stages = DEFAULT_WORKFLOW_PIPELINE_STAGES
    val currentIndex = stages.indexOfFirst { it.routeName == currentRouteName }.let { if (it == -1) 0 else it }
    val currentStage = stages[currentIndex]
    val progress = (currentIndex + 1).toFloat() / stages.size.toFloat()
    val barBrush = remember(currentStage.accentColor) {
        Brush.horizontalGradient(
            listOf(NeonCyan, PrismIceWhite, NeonViolet, currentStage.accentColor)
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .background(Color(0xFF060B14).copy(alpha = 0.14f))
            .padding(horizontal = 16.dp)
            .testTag("compact_workflow_progress_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Step ${currentStage.stepNumber}/${stages.size} • ${currentStage.label}",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrismIceWhite,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.08f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barBrush)
            )
        }
    }
}

/**
 * Full-width (>= 52dp) Next Stage CTA button placed at the bottom of scrollable workspace content.
 */
@Composable
fun WorkflowNextStageFooterButton(
    currentRouteName: String,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val stages = DEFAULT_WORKFLOW_PIPELINE_STAGES
    val currentIndex = stages.indexOfFirst { it.routeName == currentRouteName }.let { if (it == -1) 0 else it }
    val nextStage = stages[(currentIndex + 1) % stages.size]
    val bgBrush = remember(nextStage.accentColor) {
        Brush.horizontalGradient(
            listOf(
                nextStage.accentColor.copy(alpha = 0.24f),
                NeonViolet.copy(alpha = 0.26f)
            )
        )
    }
    val borderBrush = remember(nextStage.accentColor) {
        Brush.horizontalGradient(
            listOf(NeonCyan, PrismIceWhite, nextStage.accentColor, NeonViolet)
        )
    }

    PrismHoverContainer(
        hoverTitle = "Proceed to ${nextStage.label}",
        accentColor = nextStage.accentColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bgBrush)
                .border(1.8.dp, borderBrush, RoundedCornerShape(14.dp))
                .clickable { onSelectRoute(nextStage.routeName) }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("workflow_next_step_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "NEXT STEP: ${nextStage.label} →",
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PrismIceWhite
            )
        }
    }
}

val LocalNavigateWorkflowNext = staticCompositionLocalOf<(String) -> Unit> { {} }



