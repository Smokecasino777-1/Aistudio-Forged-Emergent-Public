package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.audio.ImmersiveAudioManager
import com.example.ui.theme.*

private val IceWhiteSpecular = TextPrimary

/**
 * Modern floating hover title badge revealed smoothly when hovering or focusing
 * cards, toolbars, buttons, and interactive tiles.
 */
@Composable
fun PrismHoverTitlePill(
    title: String,
    visible: Boolean,
    accentColor: Color = SolidEdgeGlow,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && title.isNotBlank(),
        enter = fadeIn(tween(150)) +
            scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) +
            slideInVertically(initialOffsetY = { 8 }),
        exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.92f) + slideOutVertically(targetOffsetY = { 4 }),
        modifier = modifier.zIndex(12f)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xF0050A18),
            border = BorderStroke(1.2.dp, SolidEdgeGlow),
            shadowElevation = 6.dp
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * Lightweight hover wrapper attaching a modern Luminous Prism Edge floating hover title pill
 * and subtle spring elevation to any button, toolbar action, or interactive tile.
 */
@Composable
fun PrismHoverContainer(
    hoverTitle: String,
    modifier: Modifier = Modifier,
    accentColor: Color = NeonCyan,
    content: @Composable (isHovered: Boolean) -> Unit
) {
    var pointerHovered by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pointerHovered) 1.02f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "prism_hover_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(hoverTitle) {
                awaitEachGesture {
                    val event = awaitPointerEvent()
                    when (event.type) {
                        PointerEventType.Enter -> pointerHovered = true
                        PointerEventType.Exit -> pointerHovered = false
                        else -> Unit
                    }
                }
            }
    ) {
        content(pointerHovered)
        PrismHoverTitlePill(
            title = hoverTitle,
            visible = pointerHovered,
            accentColor = accentColor,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-14).dp)
        )
    }
}

/**
 * Luminous Prism Edge glass overlay card with animated cyan-violet-ice rim lighting,
 * memoized gradient brushes for locked 60FPS performance, ice-white lettering support,
 * and optional floating hover title pill.
 */
@Composable
fun EdgeGlowCard(
    modifier: Modifier = Modifier,
    glowColor: Color = EmeraldAccent,
    secondaryGlowColor: Color = CyanPrimary,
    backgroundAlpha: Float = 0.24f,
    cornerRadius: Dp = 18.dp,
    hoverTitle: String? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    var pointerHovered by remember { mutableStateOf(false) }

    val activeHover = isHovered || pointerHovered || isPressed

    val isRobolectric = remember {
        android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            android.os.Build.MODEL.contains("robolectric", ignoreCase = true)
    }
    val pulseAlpha = if (isRobolectric) {
        0.85f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "edge_glow_card")
        val animatedAlpha by infiniteTransition.animateFloat(
            initialValue = 0.70f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        )
        animatedAlpha
    }

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.975f
            activeHover -> 1.014f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "card_scale"
    )

    val aiPulse = rememberAiEdgePulse(idleAlpha = 0.84f)
    val shape: Shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val stormFlash = aiPulse.stormFlashIntensity
    val surging = aiPulse.isActive || stormFlash > 0.16f
    val effectiveGlowAlpha = if (activeHover || surging) aiPulse.glowAlpha else pulseAlpha
    val borderBrush = aiPulse.edgeBrush(glowColor, secondaryGlowColor)

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .neonEdgeBloom(
                    cornerRadius = cornerRadius,
                    primaryAccent = glowColor,
                    secondaryAccent = secondaryGlowColor,
                    intensity = (if (activeHover || aiPulse.isActive) 1.18f else effectiveGlowAlpha) + 0.45f * stormFlash,
                    isPulsing = surging || activeHover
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
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            ImmersiveAudioManager.playClickSound()
                            onClick()
                        }
                    } else Modifier
                ),
            shape = shape,
            color = Color(0xFF031009).copy(
                alpha = if (activeHover) 0.40f else backgroundAlpha.coerceIn(0.20f, 0.34f)
            ),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            border = BorderStroke(
                width = if (surging) {
                    (1.8f * aiPulse.borderWidthScale).dp
                } else if (activeHover) 2.4.dp else 1.6.dp,
                brush = borderBrush
            )
        ) {
            Column(content = content)
        }

        if (!hoverTitle.isNullOrBlank()) {
            PrismHoverTitlePill(
                title = hoverTitle,
                visible = activeHover,
                accentColor = glowColor,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 10.dp)
            )
        }
    }
}

/**
 * Hoverable and touch-animated Luminous Prism Edge cyber tab with Electric Blue-Ice-Crimson rim,
 * outer neon bloom halo, crisp backlit lettering, and floating hover title badge.
 */
@Composable
fun HoverableCyberTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = ElectricCyan,
    badgeText: String? = null,
    hoverTitle: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    var pointerHovered by remember { mutableStateOf(false) }

    val activeHover = isHovered || pointerHovered || isPressed
    val aiPulse = rememberAiEdgePulse(idleAlpha = if (selected || activeHover) 0.96f else 0.65f)
    val secondary = if (accentColor == ElectricBlue) Crimson else ElectricBlue
    val stormFlash = aiPulse.stormFlashIntensity
    val surging = aiPulse.isActive || stormFlash > 0.16f

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.95f
            activeHover -> 1.035f
            selected -> 1.02f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tab_scale"
    )

    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> Color(0xFF062016).copy(alpha = 0.42f)
            activeHover -> Color(0xFF041710).copy(alpha = 0.36f)
            else -> Color(0xFF030F0A).copy(alpha = 0.24f)
        },
        label = "tab_bg"
    )

    val shape = remember { RoundedCornerShape(14.dp) }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (selected || activeHover || surging) {
                    Modifier.neonEdgeBloom(
                        cornerRadius = 14.dp,
                        primaryAccent = accentColor,
                        secondaryAccent = secondary,
                        intensity = (if (selected || activeHover) 1.05f else 0.78f) + 0.42f * stormFlash,
                        isPulsing = surging
                    )
                } else Modifier
            )
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (surging) {
                    (if (selected || activeHover) 2.0f else 1.4f) * aiPulse.borderWidthScale
                } else {
                    if (selected || activeHover) 1.9f else 1.2f
                }.dp,
                brush = aiPulse.edgeBrush(accentColor, secondary),
                shape = shape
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
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                ImmersiveAudioManager.playClickSound()
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected || activeHover) TextPrimary else TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                color = if (selected || activeHover) TextPrimary else TextSecondary,
                fontSize = 12.sp,
                fontWeight = if (selected || activeHover) FontWeight.ExtraBold else FontWeight.SemiBold
            )
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = SolidEdgeGlow.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, SolidEdgeGlow.copy(alpha = 0.75f))
                ) {
                    Text(
                        text = badgeText,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (!hoverTitle.isNullOrBlank()) {
            PrismHoverTitlePill(
                title = hoverTitle,
                visible = pointerHovered,
                accentColor = accentColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-10).dp)
            )
        }
    }
}
