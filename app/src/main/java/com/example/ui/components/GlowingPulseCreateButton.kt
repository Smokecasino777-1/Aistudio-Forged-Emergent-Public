package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta

/**
 * Floating, glowing neon 'pulse' animation button that stands out prominently from the background
 * and triggers AI generation requests via the GenerationCoordinator.
 */
@Composable
fun GlowingPulseCreateButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isGenerating: Boolean = false,
    text: String = "SYNTHESIZE WITH AI",
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    var pointerHovered by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }
    val isInteractive = enabled && !isGenerating
    val activeHover = isInteractive && (isHovered || pointerHovered)

    val isRobolectric = remember {
        android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            android.os.Build.MODEL.contains("robolectric", ignoreCase = true)
    }

    // Run subtle pulsing aura only when interactive on real devices
    val pulseTransition = if (isInteractive && !isRobolectric) {
        rememberInfiniteTransition(label = "pulse_button_anim")
    } else {
        null
    }

    val pulseScaleState = pulseTransition?.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val auraAlphaState = pulseTransition?.animateFloat(
        initialValue = 0.32f,
        targetValue = 0.68f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_alpha"
    )

    // 3D Lift hover & press physics
    val liftScale by animateFloatAsState(
        targetValue = when {
            isPressed && isInteractive -> 0.975f
            activeHover -> 1.028f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "create_btn_lift_scale"
    )
    val liftTranslationY by animateFloatAsState(
        targetValue = when {
            isPressed && isInteractive -> with(density) { -1.dp.toPx() }
            activeHover -> with(density) { -4.dp.toPx() }
            else -> 0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "create_btn_lift_y"
    )
    val liftRotationX by animateFloatAsState(
        targetValue = if (activeHover && !isPressed) 3.5f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "create_btn_tilt_x"
    )
    val liftElevation by animateDpAsState(
        targetValue = when {
            activeHover -> 18.dp
            isInteractive -> 6.dp
            else -> 0.dp
        },
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "create_btn_elevation"
    )

    // Subtle color shift on hover
    val surfaceStop1 by animateColorAsState(
        targetValue = if (activeHover) Color(0xFF0A2444) else Color(0xFF06162B),
        animationSpec = tween(durationMillis = 240),
        label = "create_btn_stop_1"
    )
    val surfaceStop2 by animateColorAsState(
        targetValue = if (activeHover) Color(0xFF281254) else Color(0xFF180C36),
        animationSpec = tween(durationMillis = 240),
        label = "create_btn_stop_2"
    )
    val surfaceStop3 by animateColorAsState(
        targetValue = if (activeHover) Color(0xFF381048) else Color(0xFF220A2E),
        animationSpec = tween(durationMillis = 240),
        label = "create_btn_stop_3"
    )
    val surfaceStop4 by animateColorAsState(
        targetValue = if (activeHover) Color(0xFF0A2D42) else Color(0xFF061B29),
        animationSpec = tween(durationMillis = 240),
        label = "create_btn_stop_4"
    )

    val buttonShape = remember { RoundedCornerShape(14.dp) }
    val auraShape = remember { RoundedCornerShape(16.dp) }
    val auraBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                NeonCyan.copy(alpha = 0.50f),
                NeonMagenta.copy(alpha = 0.50f),
                NeonAmber.copy(alpha = 0.46f),
                com.example.ui.theme.NeonGreen.copy(alpha = 0.44f)
            )
        )
    }
    val borderBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                NeonCyan,
                NeonMagenta,
                NeonAmber,
                com.example.ui.theme.NeonGreen,
                NeonCyan
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .graphicsLayer {
                scaleX = liftScale
                scaleY = liftScale
                translationY = liftTranslationY
                rotationX = liftRotationX
                cameraDistance = 14f * this.density
                shadowElevation = liftElevation.toPx()
                shape = buttonShape
                clip = false
                ambientShadowColor = if (activeHover) NeonMagenta else NeonCyan
                spotShadowColor = if (activeHover) NeonCyan else NeonMagenta
            }
            .clip(buttonShape)
            .pointerInput(isInteractive) {
                awaitEachGesture {
                    val event = awaitPointerEvent()
                    when (event.type) {
                        PointerEventType.Enter -> pointerHovered = true
                        PointerEventType.Exit -> pointerHovered = false
                        else -> Unit
                    }
                }
            }
            .pointerInput(isInteractive) {
                while (true) {
                    awaitPointerEventScope {
                        awaitFirstDown(requireUnconsumed = false)
                        if (isInteractive) isPressed = true
                        waitForUpOrCancellation()
                        isPressed = false
                    }
                }
            }
            .clickable(
                enabled = isInteractive,
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        // Outer Multi-Color Glowing Pulsing Aura Box updated in graphicsLayer (no recomposition of children)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = pulseScaleState?.value ?: 1f
                    scaleX = s
                    scaleY = s
                    alpha = (auraAlphaState?.value ?: 0.45f) * if (activeHover) 1.2f else 1f
                }
                .background(
                    brush = auraBrush,
                    shape = auraShape
                )
        )

        // Main Primary Create Button Surface with Multi-Color Edge Lighting & Subtle Hover Color Shift
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .clip(buttonShape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = if (isInteractive) {
                            listOf(surfaceStop1, surfaceStop2, surfaceStop3, surfaceStop4)
                        } else {
                            listOf(Color(0xFF1B2232), Color(0xFF131824))
                        }
                    )
                )
                .border(
                    width = if (activeHover) 2.6.dp else 2.2.dp,
                    brush = borderBrush,
                    shape = buttonShape
                )
                .testTag("glowing_pulse_create_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                if (isGenerating) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier
                            .size(22.dp)
                            .testTag("generate_button_loading_spinner"),
                        color = NeonCyan,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "SYNTHESIZING REAL AI ASSET...",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = com.example.ui.theme.TextPrimary,
                        letterSpacing = 1.sp
                    )
                } else {
                    AiForgeBrandLogo(
                        size = 24.dp,
                        badgeColor = NeonCyan,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = com.example.ui.theme.TextPrimary,
                        letterSpacing = 1.1.sp
                    )
                }
            }
        }
    }
}
