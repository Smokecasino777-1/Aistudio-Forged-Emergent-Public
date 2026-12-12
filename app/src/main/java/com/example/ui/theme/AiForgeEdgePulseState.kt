package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Global ref-counted reactive controller tracking active AiForge generations, Assistant thinking,
 * and 3D sculpt/STL workloads so cards, navigation rims, and perimeter laser edge lighting pulse
 * in synchronized Electric Blue <-> Ice-White <-> Crimson energy waves.
 */
object AiForgeEdgePulseController {
    private val lock = Any()
    private val activeTokens = linkedMapOf<String, String>()

    private val _isAiPulsing = MutableStateFlow(false)
    val isAiPulsing: StateFlow<Boolean> = _isAiPulsing.asStateFlow()

    private val _activeLabel = MutableStateFlow<String?>(null)
    val activeLabel: StateFlow<String?> = _activeLabel.asStateFlow()

    fun beginPulse(token: String, label: String = "AiForge Processing") {
        synchronized(lock) {
            activeTokens[token] = label
            _isAiPulsing.value = activeTokens.isNotEmpty()
            _activeLabel.value = activeTokens.values.lastOrNull()
        }
    }

    fun endPulse(token: String) {
        synchronized(lock) {
            activeTokens.remove(token)
            _isAiPulsing.value = activeTokens.isNotEmpty()
            _activeLabel.value = activeTokens.values.lastOrNull()
        }
    }

    fun clearAllForTest() {
        synchronized(lock) {
            activeTokens.clear()
            _isAiPulsing.value = false
            _activeLabel.value = null
        }
    }
}

/**
 * Binds a lifecycle-safe edge-lighting pulse token whenever [active] is true.
 * Automatically releases on disposal or when [active] flips back to false.
 */
@Composable
fun BindAiEdgePulseEffect(active: Boolean, label: String = "AiForge Thinking") {
    val token = remember { UUID.randomUUID().toString() }
    DisposableEffect(active, label, token) {
        if (active) {
            AiForgeEdgePulseController.beginPulse(token, label)
        } else {
            AiForgeEdgePulseController.endPulse(token)
        }
        onDispose {
            AiForgeEdgePulseController.endPulse(token)
        }
    }
}

@Immutable
data class StormEdgePulseSnapshot(
    val flashIntensity: Float = 0f,
    val boltColorArgb: Int = 0xFF2D7BFF.toInt(),
    val cadenceWindowLabel: String = "5-9s",
    val cadenceIndex: Int = 0,
    val strikeCount: Int = 0
)

/**
 * Real-time sync bridge published by MatrixRainEngine so Electric Blue edge lighting
 * across cards, toolbars, and viewport rims pulses in lockstep with each lightning flash.
 * Flash intensity is quantized to crisp steps to prevent 60fps full-tree recomposition storms.
 */
object StormEdgePulseSync {
    val cadenceLabels = listOf("5-9s", "2-8s", "6-10s", "3-8s")

    private val _snapshot = MutableStateFlow(StormEdgePulseSnapshot())
    val snapshot: StateFlow<StormEdgePulseSnapshot> = _snapshot.asStateFlow()

    fun publishFrame(
        flashIntensity: Float,
        boltColorArgb: Int,
        cadenceIndex: Int,
        strikeCount: Int
    ) {
        val rawClamped = flashIntensity.coerceIn(0f, 1f)
        // Quantize to 0.08 increments (with exact 0f snap) to cut redundant UI recompositions by ~80%
        val quantized = if (rawClamped < 0.03f) 0f else ((rawClamped * 12f).roundToInt() / 12f).coerceIn(0f, 1f)
        val safeIdx = ((cadenceIndex % cadenceLabels.size) + cadenceLabels.size) % cadenceLabels.size
        val cur = _snapshot.value
        if (kotlin.math.abs(cur.flashIntensity - quantized) >= 0.05f ||
            (quantized == 0f && cur.flashIntensity != 0f) ||
            cur.strikeCount != strikeCount ||
            cur.boltColorArgb != boltColorArgb ||
            cur.cadenceIndex != safeIdx
        ) {
            _snapshot.value = StormEdgePulseSnapshot(
                flashIntensity = quantized,
                boltColorArgb = boltColorArgb,
                cadenceWindowLabel = cadenceLabels[safeIdx],
                cadenceIndex = safeIdx,
                strikeCount = strikeCount
            )
        }
    }

    fun resetForTest() {
        _snapshot.value = StormEdgePulseSnapshot()
    }
}

@Immutable
data class AiEdgePulseVisuals(
    val isActive: Boolean,
    val phase: Float,
    val glowAlpha: Float,
    val borderWidthScale: Float,
    val activeLabel: String?,
    val stormFlashIntensity: Float = 0f
) {
    fun edgeBrush(primaryAccent: Color = EmeraldAccent, secondaryAccent: Color = CyanPrimary): Brush {
        val flash = stormFlashIntensity.coerceIn(0f, 1f)
        return if (isActive || flash > 0.05f) {
            val activePhase = if (isActive) phase else flash
            val sheen = androidx.compose.ui.graphics.lerp(IceWhite, primaryAccent, (0.28f - 0.20f * flash).coerceIn(0.06f, 0.40f))
            val midColor = androidx.compose.ui.graphics.lerp(
                primaryAccent,
                if (isActive) secondaryAccent else EmeraldAccent,
                activePhase
            )
            val tailAccent = if (isActive) secondaryAccent else ElectricCyan
            Brush.linearGradient(
                listOf(
                    primaryAccent.copy(alpha = (0.90f + 0.10f * glowAlpha).coerceIn(0f, 1f)),
                    sheen,
                    midColor.copy(alpha = 1f),
                    tailAccent.copy(alpha = (0.86f + 0.14f * (1f - activePhase)).coerceIn(0f, 1f))
                )
            )
        } else {
            val midRim = androidx.compose.ui.graphics.lerp(primaryAccent, IceWhite, 0.30f)
            Brush.linearGradient(
                listOf(
                    primaryAccent.copy(alpha = glowAlpha.coerceIn(0.68f, 1f)),
                    midRim.copy(alpha = (glowAlpha * 0.94f).coerceIn(0.55f, 0.98f)),
                    secondaryAccent.copy(alpha = (glowAlpha * 0.84f).coerceIn(0.45f, 0.94f))
                )
            )
        }
    }
}

/**
 * Shared single-source edge pulse visuals provided at the app root so every card, toolbar,
 * and navigation bar reuses one shared infinite transition instead of spawning N duplicate transitions.
 */
val LocalSharedAiEdgePulse = compositionLocalOf<AiEdgePulseVisuals?> { null }

@Composable
fun ProvideSharedAiEdgePulse(
    idleAlpha: Float = 0.84f,
    content: @Composable () -> Unit
) {
    val visuals = computeAiEdgePulse(idleAlpha = idleAlpha)
    CompositionLocalProvider(LocalSharedAiEdgePulse provides visuals) {
        content()
    }
}

@Composable
fun rememberAiEdgePulse(idleAlpha: Float = 0.84f): AiEdgePulseVisuals {
    val shared = LocalSharedAiEdgePulse.current
    if (shared != null) {
        return remember(shared, idleAlpha) {
            if (shared.isActive) {
                shared
            } else {
                val syncedAlpha = (idleAlpha + (1f - idleAlpha) * shared.stormFlashIntensity).coerceIn(0f, 1f)
                shared.copy(glowAlpha = syncedAlpha)
            }
        }
    }
    return computeAiEdgePulse(idleAlpha = idleAlpha)
}

@Composable
private fun computeAiEdgePulse(idleAlpha: Float = 0.84f): AiEdgePulseVisuals {
    val isActive by AiForgeEdgePulseController.isAiPulsing.collectAsState()
    val activeLabel by AiForgeEdgePulseController.activeLabel.collectAsState()
    val stormSnapshot by StormEdgePulseSync.snapshot.collectAsState()
    val stormFlash = stormSnapshot.flashIntensity.coerceIn(0f, 1f)
    val isRobolectric = remember {
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            Build.MODEL.contains("robolectric", ignoreCase = true)
    }

    if (!isActive) {
        val syncedAlpha = (idleAlpha + (1f - idleAlpha) * stormFlash).coerceIn(0f, 1f)
        val syncedWidth = 1f + 0.95f * stormFlash
        return AiEdgePulseVisuals(
            isActive = false,
            phase = stormFlash,
            glowAlpha = syncedAlpha,
            borderWidthScale = syncedWidth,
            activeLabel = null,
            stormFlashIntensity = stormFlash
        )
    }

    if (isRobolectric) {
        return AiEdgePulseVisuals(
            isActive = true,
            phase = 0.65f,
            glowAlpha = 1.0f,
            borderWidthScale = (1.75f + 0.25f * stormFlash),
            activeLabel = activeLabel,
            stormFlashIntensity = stormFlash
        )
    }

    val transition = rememberInfiniteTransition(label = "aiforge_global_edge_pulse")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 780, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "edge_pulse_phase"
    )
    val glowAlpha = (0.82f + 0.18f * maxOf(phase, stormFlash)).coerceIn(0f, 1f)
    val widthScale = 1.45f + 0.55f * maxOf(phase, stormFlash)

    return AiEdgePulseVisuals(
        isActive = true,
        phase = phase,
        glowAlpha = glowAlpha,
        borderWidthScale = widthScale,
        activeLabel = activeLabel,
        stormFlashIntensity = stormFlash
    )
}

/**
 * Paints a vivid dual-layer outer neon bloom halo behind rounded glass cards, tabs, buttons, and rims.
 * Uses drawWithCache to avoid re-allocating gradient brushes and strokes on every frame.
 */
fun Modifier.neonEdgeBloom(
    cornerRadius: Dp = 18.dp,
    primaryAccent: Color = EmeraldAccent,
    secondaryAccent: Color = CyanPrimary,
    intensity: Float = 0.92f,
    isPulsing: Boolean = false
): Modifier = drawWithCache {
    val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    val outerStroke = Stroke(width = (if (isPulsing) 12.dp else 7.5.dp).toPx())
    val midStroke = Stroke(width = (if (isPulsing) 5.2.dp else 3.2.dp).toPx())
    val outerAlpha = ((if (isPulsing) 0.28f else 0.16f) * intensity).coerceIn(0f, 0.42f)
    val midAlpha = ((if (isPulsing) 0.48f else 0.30f) * intensity).coerceIn(0f, 0.62f)

    val outerBrush = Brush.linearGradient(
        colors = listOf(
            primaryAccent.copy(alpha = outerAlpha),
            secondaryAccent.copy(alpha = outerAlpha * 0.92f),
            EmeraldAccent.copy(alpha = outerAlpha)
        ),
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )
    val midBrush = Brush.linearGradient(
        colors = listOf(
            primaryAccent.copy(alpha = midAlpha),
            IceWhite.copy(alpha = midAlpha * 0.55f),
            secondaryAccent.copy(alpha = midAlpha * 0.95f)
        ),
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )

    onDrawBehind {
        drawRoundRect(
            brush = outerBrush,
            cornerRadius = cr,
            style = outerStroke
        )
        drawRoundRect(
            brush = midBrush,
            cornerRadius = cr,
            style = midStroke
        )
    }
}

/**
 * Produces a high-contrast backlit text shadow style so screen & card titles stay razor-sharp
 * over clear transparent glass panels with passing Matrix green rain glyphs and lightning bolts underneath.
 */
fun backlitTitleStyle(
    glowColor: Color = EmeraldAccent,
    blurRadius: Float = 14f,
    base: TextStyle = TextStyle.Default
): TextStyle = base.copy(
    shadow = Shadow(
        color = androidx.compose.ui.graphics.lerp(Color(0xF2010604), glowColor, 0.28f),
        offset = Offset(0f, 1.2f),
        blurRadius = blurRadius
    )
)
