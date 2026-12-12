package com.example.wallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onSizeChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

data class RainLayer(
    val textPx: Float,
    val speed: Float,
    val maxAlpha: Int,
    val trail: Int,
    val density: Float
)

val DefaultMatrixLayers = listOf(
    RainLayer(22f, 24f, 155, 13, 0.85f),   // far: dense Matrix code cascade
    RainLayer(36f, 44f, 195, 15, 0.70f),   // mid: luminous parallax streams
    RainLayer(50f, 68f, 235, 16, 0.42f)    // near: bright foreground Matrix glyphs
)

private const val MATRIX_GLYPHS = "0123456789ABCDEF<>/\\|{}アイウエオカキクケコ"
private val MATRIX_GLYPH_CHARS: CharArray = MATRIX_GLYPHS.toCharArray()
const val COLOR_MATRIX_GREEN = 0xFF00FF66.toInt()
private const val COLOR_PHOSPHOR_GREEN = 0xFF18FF85.toInt()
private const val COLOR_EMERALD_MATRIX = 0xFF00E676.toInt()
private const val COLOR_DEEP_MATRIX_GREEN = 0xFF00C853.toInt()
private const val COLOR_BIO_MINT = 0xFF2EFFA3.toInt()
private const val COLOR_CRIMSON = 0xFFFF1E3C.toInt()
const val COLOR_ELECTRIC_BLUE = 0xFF2D7BFF.toInt()
private const val COLOR_DEEP_AZURE = 0xFF1E5EFF.toInt()
private const val COLOR_ICE_CYAN = 0xFF60C8FF.toInt()
private const val COLOR_ICE_WHITE = 0xFFEAF4FF.toInt()

/**
 * Multi-cadence lightning strike windows requested for storm realism & CSS/UI edge sync:
 * 5-9s, 2-8s, 6-10s ("10-6"), and 3-8s.
 */
val LIGHTNING_CADENCE_WINDOWS_SEC: List<Pair<Float, Float>> = listOf(
    5.0f to 9.0f,
    2.0f to 8.0f,
    6.0f to 10.0f,
    3.0f to 8.0f
)

data class LightningSegment(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val widthScale: Float,
    val depth: Int = 0,       // 0 = trunk, 1 = primary fork, 2 = hairline micro-arc, 3 = crackle twig
    val revealAt: Float = 0f  // 0f..1f propagation order down from storm cloud
)

data class LightningSpark(
    val x: Float,
    val y: Float,
    val radius: Float,
    val revealAt: Float
)

data class OriginParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    val color: Int,
    var ageSec: Float,
    val lifeSec: Float,
    val drag: Float
)

private class RainStream(
    val x: Float,
    var headY: Float,
    var speed: Float,
    val color: Int,
    val trail: Int,
    val seed: Int
)

/**
 * Shared 3-layer parallax Matrix digital rain + realistic fractal stepped-leader lightning engine
 * used by both the in-app [MatrixRain] composable and [AiForgeWallpaperService].
 */
class MatrixRainEngine(private val layers: List<RainLayer> = DefaultMatrixLayers) {
    private val rnd = Random(7)
    // Lush Matrix green digital rain palette with electric cyan/blue storm accents
    private val palette = intArrayOf(
        COLOR_PHOSPHOR_GREEN,
        COLOR_EMERALD_MATRIX,
        COLOR_EMERALD_MATRIX,
        COLOR_DEEP_MATRIX_GREEN,
        COLOR_BIO_MINT,
        COLOR_ICE_CYAN,
        COLOR_ELECTRIC_BLUE,
        COLOR_MATRIX_GREEN
    )
    private var w = 0
    private var h = 0
    private var streams: List<List<RainStream>> = emptyList()
    private val paint = Paint().apply {
        isAntiAlias = true
        typeface = Typeface.MONOSPACE
    }
    private val boltPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val coronaPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    // Alternating Green -> Blue lightning state cycling through 5-9s, 2-8s, 6-10s, and 3-8s windows
    // Phase 1 (0..0.34s): slow-to-fast stepped leader crawl; Phase 2 (0.34..0.96s): sharp initial flash + rapid flicker fade-out
    private var nextStrikeDelaySec = 0.65f
    private var nextStrikeIsBlue = false
    private var activeBoltSegments: List<LightningSegment> = emptyList()
    private var activeSparks: List<LightningSpark> = emptyList()
    private var originParticles: MutableList<OriginParticle> = mutableListOf()
    private var activeBoltColor: Int = COLOR_MATRIX_GREEN
    private var strikeOriginX = 0f
    private var strikeOriginY = 0f
    private var strikeEndX = 0f
    private var strikeEndY = 0f
    private var cloudSheetShader: android.graphics.LinearGradient? = null
    private var cloudCoronaShader: android.graphics.RadialGradient? = null
    private var impactCoronaShader: android.graphics.RadialGradient? = null
    private var groundBounceShader: android.graphics.RadialGradient? = null
    private var boltAgeSec = 0f
    private val leaderPhaseSec = 0.34f
    private val boltDurationSec = 0.96f

    var totalStrikesTriggered: Int = 0
        private set
    var lastStrikeColor: Int? = null
        private set
    var strikeColorsHistory: MutableList<Int> = mutableListOf()
        private set
    var activeSegmentCount: Int = 0
        private set
    var activeOriginParticleCount: Int = 0
        private set
    var totalOriginBurstParticlesSpawned: Int = 0
        private set
    var cadenceIndex: Int = 0
        private set

    fun currentStrikeIntensity(): Float = computeStrikeEnvelope().intensity

    fun currentCadenceWindowLabel(): String {
        val labels = com.example.ui.theme.StormEdgePulseSync.cadenceLabels
        return labels[((cadenceIndex % labels.size) + labels.size) % labels.size]
    }

    fun greenStreamRatio(): Float {
        val total = streams.sumOf { it.size }
        if (total == 0) return 0f
        val greenCount = streams.sumOf { list -> list.count { it.color == COLOR_MATRIX_GREEN } }
        return greenCount.toFloat() / total.toFloat()
    }

    private fun newStream(layer: RainLayer, x: Float, y: Float) = RainStream(
        x = x,
        headY = y,
        speed = layer.speed * (0.72f + rnd.nextFloat() * 0.56f),
        color = palette[rnd.nextInt(palette.size)],
        trail = (layer.trail * (0.75f + rnd.nextFloat() * 0.50f)).toInt().coerceAtLeast(8),
        seed = rnd.nextInt(1000)
    )

    fun resize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        w = width
        h = height
        streams = layers.mapIndexed { idx, layer ->
            val pitch = if (idx < 2) layer.textPx * 0.92f else layer.textPx
            val cols = (w / pitch).toInt().coerceAtLeast(1)
            (0 until cols)
                .filter { rnd.nextFloat() < layer.density }
                .map { col -> newStream(layer, col * pitch, -rnd.nextFloat() * h) }
        }
    }

    private fun subdivideFractalPolyline(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        displacementSpan: Float,
        generations: Int
    ): List<Pair<Float, Float>> {
        var points = mutableListOf(x1 to y1, x2 to y2)
        var span = displacementSpan
        repeat(generations) {
            val next = ArrayList<Pair<Float, Float>>(points.size * 2)
            for (i in 0 until points.lastIndex) {
                val (ax, ay) = points[i]
                val (bx, by) = points[i + 1]
                val mx = (ax + bx) * 0.5f + (rnd.nextFloat() - 0.5f) * span
                val my = (ay + by) * 0.5f + (rnd.nextFloat() - 0.5f) * (span * 0.22f)
                next.add(ax to ay)
                next.add(mx.coerceIn(0f, w.toFloat()) to my.coerceIn(0f, h.toFloat()))
            }
            next.add(points.last())
            points = next
            span *= 0.54f
        }
        return points
    }

    fun triggerLightningBolt(isBlue: Boolean = nextStrikeIsBlue) {
        if (w <= 0 || h <= 0) return
        val segments = mutableListOf<LightningSegment>()
        val sparks = mutableListOf<LightningSpark>()

        val startX = w * (0.18f + rnd.nextFloat() * 0.64f)
        val startY = 0f
        val endX = (startX + (rnd.nextFloat() - 0.5f) * (w * 0.34f)).coerceIn(w * 0.08f, w * 0.92f)
        val endY = h * (0.74f + rnd.nextFloat() * 0.23f)

        val trunkPoints = subdivideFractalPolyline(
            x1 = startX,
            y1 = startY,
            x2 = endX,
            y2 = endY,
            displacementSpan = w * 0.24f,
            generations = 4 // 16 fractal trunk segments
        )
        val trunkCount = (trunkPoints.size - 1).coerceAtLeast(1)

        for (i in 0 until trunkCount) {
            val (ax, ay) = trunkPoints[i]
            val (bx, by) = trunkPoints[i + 1]
            val t0 = i.toFloat() / trunkCount.toFloat()
            val t1 = (i + 1).toFloat() / trunkCount.toFloat()
            val wScale = (1.20f - t0 * 0.45f).coerceAtLeast(0.60f)
            segments.add(LightningSegment(ax, ay, bx, by, widthScale = wScale, depth = 0, revealAt = t0))

            // Primary fractal fork off ~48% of joints + rapid multiple forked micro-arcs
            if (i in 1..(trunkCount - 2) && rnd.nextFloat() < 0.48f) {
                val forkDir = if (rnd.nextBoolean()) 1f else -1f
                val forkEndX = (bx + forkDir * w * (0.10f + rnd.nextFloat() * 0.18f)).coerceIn(0f, w.toFloat())
                val forkEndY = (by + h * (0.11f + rnd.nextFloat() * 0.19f)).coerceAtMost(h.toFloat())
                val forkPoints = subdivideFractalPolyline(
                    x1 = bx,
                    y1 = by,
                    x2 = forkEndX,
                    y2 = forkEndY,
                    displacementSpan = w * 0.085f,
                    generations = 3
                )
                val fCount = (forkPoints.size - 1).coerceAtLeast(1)
                for (f in 0 until fCount) {
                    val (fx1, fy1) = forkPoints[f]
                    val (fx2, fy2) = forkPoints[f + 1]
                    val fNorm = f.toFloat() / fCount.toFloat()
                    val fReveal = (t1 + fNorm * (1f - t1) * 0.72f).coerceIn(0f, 1f)
                    segments.add(
                        LightningSegment(
                            x1 = fx1,
                            y1 = fy1,
                            x2 = fx2,
                            y2 = fy2,
                            widthScale = (0.52f * (1f - fNorm * 0.55f)).coerceAtLeast(0.22f),
                            depth = 1,
                            revealAt = fReveal
                        )
                    )

                    // Ultra-thin hairline micro-arcs & tertiary crackle twigs branching rapidly off primary forks
                    if (f in 1..(fCount - 1) && rnd.nextFloat() < 0.58f) {
                        val microDir = if (rnd.nextBoolean()) 1f else -1f
                        val mx2 = (fx2 + microDir * w * (0.035f + rnd.nextFloat() * 0.065f)).coerceIn(0f, w.toFloat())
                        val my2 = (fy2 + h * (0.035f + rnd.nextFloat() * 0.065f)).coerceAtMost(h.toFloat())
                        val microMidX = (fx2 + mx2) * 0.5f + (rnd.nextFloat() - 0.5f) * (w * 0.020f)
                        val microMidY = (fy2 + my2) * 0.5f + (rnd.nextFloat() - 0.5f) * (h * 0.014f)
                        segments.add(LightningSegment(fx2, fy2, microMidX, microMidY, 0.24f, depth = 2, revealAt = fReveal))
                        segments.add(LightningSegment(microMidX, microMidY, mx2, my2, 0.16f, depth = 2, revealAt = fReveal))
                        sparks.add(LightningSpark(mx2, my2, radius = 2.0f + rnd.nextFloat() * 2.2f, revealAt = fReveal))

                        if (rnd.nextFloat() < 0.5f) {
                            val twigX = (microMidX + microDir * w * (0.02f + rnd.nextFloat() * 0.03f)).coerceIn(0f, w.toFloat())
                            val twigY = (microMidY + h * (0.02f + rnd.nextFloat() * 0.035f)).coerceAtMost(h.toFloat())
                            segments.add(LightningSegment(microMidX, microMidY, twigX, twigY, 0.12f, depth = 3, revealAt = fReveal))
                        }
                    }
                }
            } else if (i in 1..(trunkCount - 2) && rnd.nextFloat() < 0.42f) {
                // Direct rapid micro-arc crackle off trunk even without a full primary fork
                val microDir = if (rnd.nextBoolean()) 1f else -1f
                val mx2 = (bx + microDir * w * (0.04f + rnd.nextFloat() * 0.07f)).coerceIn(0f, w.toFloat())
                val my2 = (by + h * (0.04f + rnd.nextFloat() * 0.07f)).coerceAtMost(h.toFloat())
                val midX = (bx + mx2) * 0.5f + (rnd.nextFloat() - 0.5f) * (w * 0.02f)
                val midY = (by + my2) * 0.5f
                segments.add(LightningSegment(bx, by, midX, midY, 0.20f, depth = 2, revealAt = t1))
                segments.add(LightningSegment(midX, midY, mx2, my2, 0.14f, depth = 3, revealAt = t1))
            }

            // Scatter tiny electrical ionized sparks near sharp trunk vertices
            if (i in 1..(trunkCount - 1) && rnd.nextFloat() < 0.62f) {
                sparks.add(
                    LightningSpark(
                        x = bx + (rnd.nextFloat() - 0.5f) * (w * 0.025f),
                        y = by + (rnd.nextFloat() - 0.5f) * (h * 0.015f),
                        radius = 1.8f + rnd.nextFloat() * 2.6f,
                        revealAt = t1
                    )
                )
            }
        }

        // Ground-impact rebound ionized sparks near strike base
        repeat(4) {
            sparks.add(
                LightningSpark(
                    x = (endX + (rnd.nextFloat() - 0.5f) * (w * 0.12f)).coerceIn(0f, w.toFloat()),
                    y = (endY - rnd.nextFloat() * (h * 0.045f)).coerceIn(0f, h.toFloat()),
                    radius = 2.2f + rnd.nextFloat() * 3.0f,
                    revealAt = 0.96f
                )
            )
        }

        val chosenColor = if (isBlue) COLOR_ELECTRIC_BLUE else COLOR_MATRIX_GREEN
        activeBoltSegments = segments
        activeSparks = sparks
        activeSegmentCount = segments.size
        activeBoltColor = chosenColor
        strikeOriginX = startX
        strikeOriginY = startY
        strikeEndX = endX
        strikeEndY = endY

        // Spawn randomized plasma particle burst at the strike origin for explosive impact
        val burstCount = if (isBlue) (22 + rnd.nextInt(9)) else (14 + rnd.nextInt(6))
        val originColors = if (isBlue) {
            intArrayOf(
                COLOR_ICE_WHITE,
                COLOR_ICE_CYAN,
                COLOR_ELECTRIC_BLUE,
                COLOR_ELECTRIC_BLUE,
                COLOR_DEEP_AZURE,
                COLOR_CRIMSON
            )
        } else {
            intArrayOf(
                COLOR_ICE_WHITE,
                COLOR_MATRIX_GREEN,
                COLOR_ICE_CYAN,
                COLOR_ELECTRIC_BLUE
            )
        }
        val baseSpan = w.coerceAtLeast(h).toFloat().coerceAtLeast(320f)
        repeat(burstCount) {
            val angle = (0.06f + rnd.nextFloat() * 0.88f) * PI.toFloat() // fan downward & outward from strike origin
            val speed = baseSpan * (0.14f + rnd.nextFloat() * 0.42f)
            val vx = cos(angle) * speed * (if (rnd.nextBoolean()) 1f else 0.88f)
            val vy = abs(sin(angle)) * speed + baseSpan * 0.04f
            originParticles.add(
                OriginParticle(
                    x = startX + (rnd.nextFloat() - 0.5f) * 14f,
                    y = startY + rnd.nextFloat() * 10f,
                    vx = vx,
                    vy = vy,
                    radius = 2.2f + rnd.nextFloat() * 4.2f,
                    color = originColors[rnd.nextInt(originColors.size)],
                    ageSec = 0f,
                    lifeSec = 0.36f + rnd.nextFloat() * 0.50f,
                    drag = 0.90f + rnd.nextFloat() * 0.06f
                )
            )
        }
        activeOriginParticleCount = originParticles.size
        totalOriginBurstParticlesSpawned += burstCount

        val cr = android.graphics.Color.red(chosenColor)
        val cg = android.graphics.Color.green(chosenColor)
        val cb = android.graphics.Color.blue(chosenColor)

        // Wide full-canopy atmospheric storm cloud sheet-flash
        cloudSheetShader = android.graphics.LinearGradient(
            0f,
            0f,
            0f,
            h * 0.44f,
            intArrayOf(
                android.graphics.Color.argb(120, cr, cg, cb),
                android.graphics.Color.argb(46, cr, cg, cb),
                android.graphics.Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.35f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )

        val cloudR = (w.coerceAtLeast(h) * 0.40f).coerceAtLeast(72f)
        cloudCoronaShader = android.graphics.RadialGradient(
            startX,
            startY + cloudR * 0.05f,
            cloudR,
            intArrayOf(
                android.graphics.Color.argb(215, 240, 248, 255),
                android.graphics.Color.argb(165, cr, cg, cb),
                android.graphics.Color.argb(55, cr, cg, cb),
                android.graphics.Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.22f, 0.52f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )
        val impactR = (w.coerceAtLeast(h) * 0.26f).coerceAtLeast(54f)
        impactCoronaShader = android.graphics.RadialGradient(
            endX,
            endY,
            impactR,
            intArrayOf(
                android.graphics.Color.argb(215, 240, 248, 255),
                android.graphics.Color.argb(155, cr, cg, cb),
                android.graphics.Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.32f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )
        val bounceR = (w.coerceAtLeast(h) * 0.38f).coerceAtLeast(64f)
        groundBounceShader = android.graphics.RadialGradient(
            endX,
            h.toFloat(),
            bounceR,
            intArrayOf(
                android.graphics.Color.argb(150, cr, cg, cb),
                android.graphics.Color.argb(48, cr, cg, cb),
                android.graphics.Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.42f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )

        boltAgeSec = 0f
        totalStrikesTriggered += 1
        lastStrikeColor = chosenColor
        strikeColorsHistory.add(chosenColor)
    }

    fun hasActiveLightning(): Boolean = activeBoltSegments.isNotEmpty()

    /**
     * Normalized 0f..1f propagation of the stepped leader down the bolt.
     * Uses quadratic ease-in (`leaderFrac^2`) so it starts slow at the storm cloud
     * and accelerates rapidly toward ground connection!
     */
    fun currentRevealedFraction(): Float {
        if (activeBoltSegments.isEmpty()) return 0f
        val leaderFrac = (boltAgeSec / leaderPhaseSec).coerceIn(0f, 1f)
        return if (leaderFrac < 1f) leaderFrac * leaderFrac else 1f
    }

    fun update(dtRaw: Float) {
        if (h <= 0 || w <= 0) return
        val dt = dtRaw.coerceIn(0f, 0.05f)
        streams.forEachIndexed { i, list ->
            val layer = layers[i]
            list.forEach { s ->
                s.headY += s.speed * dt
                if (s.headY - s.trail * layer.textPx > h) {
                    s.headY = -rnd.nextFloat() * h * 0.45f
                    s.speed = layer.speed * (0.72f + rnd.nextFloat() * 0.56f)
                }
            }
        }

        if (originParticles.isNotEmpty()) {
            val iter = originParticles.iterator()
            val gravity = h.toFloat().coerceAtLeast(480f) * 0.22f
            while (iter.hasNext()) {
                val p = iter.next()
                p.ageSec += dt
                if (p.ageSec >= p.lifeSec) {
                    iter.remove()
                } else {
                    val stepDrag = p.drag.pow(dt * 60f)
                    p.vx *= stepDrag
                    p.vy = p.vy * stepDrag + gravity * dt
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                }
            }
            activeOriginParticleCount = originParticles.size
        }

        if (activeBoltSegments.isNotEmpty()) {
            boltAgeSec += dt
            if (boltAgeSec >= boltDurationSec) {
                activeBoltSegments = emptyList()
                activeSparks = emptyList()
            }
        }

        nextStrikeDelaySec -= dt
        if (nextStrikeDelaySec <= 0f) {
            val (minWait, maxWait) = LIGHTNING_CADENCE_WINDOWS_SEC[cadenceIndex % LIGHTNING_CADENCE_WINDOWS_SEC.size]
            triggerLightningBolt(isBlue = nextStrikeIsBlue)
            nextStrikeIsBlue = !nextStrikeIsBlue
            nextStrikeDelaySec = minWait + rnd.nextFloat() * (maxWait - minWait)
            cadenceIndex = (cadenceIndex + 1) % LIGHTNING_CADENCE_WINDOWS_SEC.size
        }

        val env = computeStrikeEnvelope()
        com.example.ui.theme.StormEdgePulseSync.publishFrame(
            flashIntensity = env.intensity,
            boltColorArgb = activeBoltColor,
            cadenceIndex = cadenceIndex,
            strikeCount = totalStrikesTriggered
        )
    }

    /**
     * Sharper instantaneous initial return flash (`returnNorm < 0.08f -> 1.0f`) followed by
     * rapid multi-peak flicker fade-out for crisp atmospheric lightning realism.
     */
    fun sampleReturnFlashIntensity(returnNormRaw: Float): Float {
        val returnNorm = returnNormRaw.coerceIn(0f, 1f)
        if (returnNorm < 0.08f) {
            return 1.0f
        }
        val decay = (1f - returnNorm).coerceIn(0f, 1f).pow(2.15f)
        val flicker = when {
            returnNorm < 0.14f -> 0.22f
            returnNorm < 0.22f -> 0.88f
            returnNorm < 0.29f -> 0.18f
            returnNorm < 0.38f -> 0.68f
            else -> 0.42f + 0.58f * abs(sin(returnNorm * 42f))
        }
        return (decay * flicker).coerceIn(0f, 1f)
    }

    private data class StrikeEnvelope(
        val revealedFraction: Float,
        val intensity: Float,
        val isReturnFlash: Boolean
    )

    private fun computeStrikeEnvelope(): StrikeEnvelope {
        if (activeBoltSegments.isEmpty()) return StrikeEnvelope(0f, 0f, false)
        if (boltAgeSec < leaderPhaseSec) {
            val lFrac = (boltAgeSec / leaderPhaseSec).coerceIn(0f, 1f)
            // Slow-to-fast stepped-leader acceleration (lFrac^2)
            val easedReach = (lFrac * lFrac).coerceIn(0.06f, 1f)
            val leaderIntensity = 0.24f + 0.32f * lFrac
            return StrikeEnvelope(easedReach, leaderIntensity, false)
        }
        val returnNorm = ((boltAgeSec - leaderPhaseSec) / (boltDurationSec - leaderPhaseSec)).coerceIn(0f, 1f)
        return StrikeEnvelope(1f, sampleReturnFlashIntensity(returnNorm), true)
    }

    fun draw(canvas: android.graphics.Canvas) {
        val env = computeStrikeEnvelope()
        val flashGlyphBoost = if (env.isReturnFlash) (92f * env.intensity).toInt() else (28f * env.intensity).toInt()
        val boltCenterX = (strikeOriginX + strikeEndX) * 0.5f

        // Upper Storm-Cloud Sheet-Flash + Focused Canopy Corona + Ground-Impact Reflection Bounce
        if (env.intensity > 0.02f) {
            cloudSheetShader?.let { sheet ->
                coronaPaint.shader = sheet
                coronaPaint.alpha = ((if (env.isReturnFlash) 205f else 110f) * env.intensity).toInt().coerceIn(0, 225)
                canvas.drawRect(0f, 0f, w.toFloat(), h * 0.44f, coronaPaint)
                coronaPaint.shader = null
            }

            cloudCoronaShader?.let { shader ->
                coronaPaint.shader = shader
                coronaPaint.alpha = ((if (env.isReturnFlash) 235f else 155f) * env.intensity).toInt().coerceIn(0, 245)
                canvas.drawRect(0f, 0f, w.toFloat(), h * 0.55f, coronaPaint)
                coronaPaint.shader = null
            }

            if (env.isReturnFlash) {
                impactCoronaShader?.let { shader ->
                    coronaPaint.shader = shader
                    coronaPaint.alpha = (205f * env.intensity).toInt().coerceIn(0, 225)
                    canvas.drawRect(0f, h * 0.45f, w.toFloat(), h.toFloat(), coronaPaint)
                    coronaPaint.shader = null
                }

                groundBounceShader?.let { bounce ->
                    coronaPaint.shader = bounce
                    coronaPaint.alpha = (185f * env.intensity).toInt().coerceIn(0, 210)
                    canvas.drawRect(0f, h * 0.62f, w.toFloat(), h.toFloat(), coronaPaint)
                    coronaPaint.shader = null
                }

                paint.color = activeBoltColor
                paint.alpha = (34f * env.intensity).toInt().coerceIn(0, 48)
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
        }

        // Layer 0 (far slow dense streams behind bolt, spatially illuminated by strike)
        if (streams.isNotEmpty()) {
            drawLayer(canvas, 0, flashGlyphBoost, env, boltCenterX)
        }

        // Render recursive fractal lightning (wide atmospheric bloom + white-hot core + rapid micro-arcs + sparks)
        if (env.intensity > 0.02f && activeBoltSegments.isNotEmpty()) {
            val glowMul = env.intensity
            var frontierX = strikeOriginX
            var frontierY = strikeOriginY
            for (seg in activeBoltSegments) {
                if (seg.revealAt > env.revealedFraction) continue
                if (seg.depth == 0) {
                    frontierX = seg.x2
                    frontierY = seg.y2
                }
                when {
                    seg.depth >= 2 -> {
                        // Ultra-thin hairline micro-arc / crackle twig
                        val isTwig = seg.depth >= 3
                        boltPaint.color = activeBoltColor
                        boltPaint.strokeWidth = if (isTwig) 2.2f else 3.8f
                        boltPaint.alpha = ((if (isTwig) 95f else 135f) * glowMul).toInt().coerceIn(0, 255)
                        canvas.drawLine(seg.x1, seg.y1, seg.x2, seg.y2, boltPaint)

                        boltPaint.color = android.graphics.Color.WHITE
                        boltPaint.strokeWidth = if (isTwig) 0.8f else 1.2f
                        boltPaint.alpha = ((if (isTwig) 175f else 225f) * glowMul).toInt().coerceIn(0, 255)
                        canvas.drawLine(seg.x1, seg.y1, seg.x2, seg.y2, boltPaint)
                    }
                    else -> {
                        // Trunk & Primary Forks: 4-pass wide atmospheric storm bloom -> white-hot plasma core
                        val coreScale = if (env.isReturnFlash) 1f else 0.72f

                        boltPaint.color = activeBoltColor
                        boltPaint.strokeWidth = 40f * seg.widthScale * coreScale
                        boltPaint.alpha = (28f * glowMul).toInt().coerceIn(0, 255)
                        canvas.drawLine(seg.x1, seg.y1, seg.x2, seg.y2, boltPaint)

                        boltPaint.color = activeBoltColor
                        boltPaint.strokeWidth = 20f * seg.widthScale * coreScale
                        boltPaint.alpha = (76f * glowMul).toInt().coerceIn(0, 255)
                        canvas.drawLine(seg.x1, seg.y1, seg.x2, seg.y2, boltPaint)

                        boltPaint.color = activeBoltColor
                        boltPaint.strokeWidth = 7.6f * seg.widthScale * coreScale
                        boltPaint.alpha = (205f * glowMul).toInt().coerceIn(0, 255)
                        canvas.drawLine(seg.x1, seg.y1, seg.x2, seg.y2, boltPaint)

                        boltPaint.color = android.graphics.Color.WHITE
                        boltPaint.strokeWidth = 2.6f * seg.widthScale * coreScale
                        boltPaint.alpha = (255f * glowMul).toInt().coerceIn(0, 255)
                        canvas.drawLine(seg.x1, seg.y1, seg.x2, seg.y2, boltPaint)
                    }
                }
            }

            // Pinpoint ionized micro-sparks around sharp joints, filament tips & ground bounce
            for (spark in activeSparks) {
                if (spark.revealAt > env.revealedFraction) continue
                paint.color = activeBoltColor
                paint.alpha = (185f * glowMul).toInt().coerceIn(0, 255)
                canvas.drawCircle(spark.x, spark.y, spark.radius * 2.1f, paint)

                paint.color = android.graphics.Color.WHITE
                paint.alpha = (245f * glowMul).toInt().coerceIn(0, 255)
                canvas.drawCircle(spark.x, spark.y, spark.radius * 0.8f, paint)
            }

            // Bright ionized head dot leading the downward leader crawl
            if (!env.isReturnFlash) {
                paint.color = activeBoltColor
                paint.alpha = 210
                canvas.drawCircle(frontierX, frontierY, 10.5f, paint)
                paint.color = android.graphics.Color.WHITE
                paint.alpha = 250
                canvas.drawCircle(frontierX, frontierY, 3.8f, paint)
            }
        }

        // Randomized plasma burst particles exploding outward from the strike origin
        if (originParticles.isNotEmpty()) {
            for (p in originParticles) {
                val lifeFrac = (p.ageSec / p.lifeSec).coerceIn(0f, 1f)
                val pAlpha = (1f - lifeFrac).pow(1.4f).coerceIn(0f, 1f)
                if (pAlpha <= 0.02f) continue

                val tailScale = 0.028f
                boltPaint.color = p.color
                boltPaint.strokeWidth = p.radius * 0.9f
                boltPaint.alpha = (180f * pAlpha).toInt().coerceIn(0, 255)
                canvas.drawLine(p.x, p.y, p.x - p.vx * tailScale, p.y - p.vy * tailScale, boltPaint)

                paint.color = p.color
                paint.alpha = (175f * pAlpha).toInt().coerceIn(0, 255)
                canvas.drawCircle(p.x, p.y, p.radius * 2.2f, paint)

                paint.color = COLOR_ICE_WHITE
                paint.alpha = (240f * pAlpha).toInt().coerceIn(0, 255)
                canvas.drawCircle(p.x, p.y, p.radius * 0.78f, paint)
            }
        }

        // Layers 1..2 (calm mid & gentle foreground streams in front of lightning, catching ambient flash)
        if (streams.size > 1) {
            for (li in 1 until streams.size) {
                drawLayer(canvas, li, flashGlyphBoost, env, boltCenterX)
            }
        }
    }

    private fun drawLayer(
        canvas: android.graphics.Canvas,
        layerIndex: Int,
        flashGlyphBoost: Int,
        env: StrikeEnvelope,
        boltCenterX: Float
    ) {
        val list = streams.getOrNull(layerIndex) ?: return
        val layer = layers[layerIndex]
        paint.textSize = layer.textPx
        val hasFlash = env.intensity > 0.04f && w > 0
        val illumRange = (w * 0.44f).coerceAtLeast(1f)
        list.forEach { s ->
            val headRow = (s.headY / layer.textPx).toInt()
            val prox = if (hasFlash) (1f - abs(s.x - boltCenterX) / illumRange).coerceIn(0f, 1f) else 0f
            val spatialFactor = 0.22f + 1.45f * prox
            for (i in 0 until s.trail) {
                val y = s.headY - i * layer.textPx
                if (y < -layer.textPx || y > h + layer.textPx) continue
                val fade = 1f - i / s.trail.toFloat()
                val litByBolt = hasFlash && env.isReturnFlash && prox > 0.42f && i < 3
                paint.color = when {
                    i == 0 -> COLOR_ICE_WHITE
                    litByBolt -> activeBoltColor
                    else -> s.color
                }
                val boost = if (i < 4) (flashGlyphBoost * spatialFactor).toInt() else ((flashGlyphBoost * spatialFactor) * 0.48f).toInt()
                paint.alpha = ((layer.maxAlpha * fade * fade).toInt() + boost).coerceIn(0, 255)
                val glyphIdx = abs((headRow - i) * 31 + s.seed) % MATRIX_GLYPH_CHARS.size
                canvas.drawText(MATRIX_GLYPH_CHARS, glyphIdx, 1, s.x, y, paint)
            }
        }
    }

    fun isHighActivityFrame(): Boolean {
        return activeBoltSegments.isNotEmpty() ||
            originParticles.isNotEmpty() ||
            currentStrikeIntensity() > 0.02f
    }
}

@Composable
fun MatrixRain(modifier: Modifier = Modifier) {
    val engine = remember { MatrixRainEngine() }
    val frame = remember { mutableLongStateOf(0L) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val isRobolectric = remember {
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            Build.MODEL.contains("robolectric", ignoreCase = true)
    }

    LaunchedEffect(engine, isRobolectric) {
        if (isRobolectric) {
            engine.update(0.016f)
            frame.longValue = 1L
            return@LaunchedEffect
        }
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var lastUpdateNanos = 0L
            // Pace calm background rain to ~30fps to cut GPU/CPU overhead in half;
            // automatically run full 60fps+ during lightning strikes and particle bursts.
            val idleFrameIntervalNanos = 33_333_333L
            while (true) {
                withFrameNanos { now ->
                    if (lastUpdateNanos == 0L) {
                        lastUpdateNanos = now
                        engine.update(0f)
                        frame.longValue = now
                    } else {
                        val elapsedNanos = now - lastUpdateNanos
                        if (engine.isHighActivityFrame() || elapsedNanos >= idleFrameIntervalNanos) {
                            val dt = (elapsedNanos / 1e9f).coerceAtMost(0.1f)
                            lastUpdateNanos = now
                            engine.update(dt)
                            frame.longValue = now
                        }
                    }
                }
            }
        }
    }

    Canvas(
        modifier = modifier.onSizeChanged { engine.resize(it.width, it.height) }
    ) {
        frame.longValue // invalidate draw pass cleanly
        drawIntoCanvas { engine.draw(it.nativeCanvas) }
    }
}

fun setMatrixLiveWallpaper(context: Context) {
    val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
        putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(context, AiForgeWallpaperService::class.java)
        )
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        val fallback = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}
