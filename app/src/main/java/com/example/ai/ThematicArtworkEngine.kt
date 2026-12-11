package com.example.ai

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.local.Creation
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Intelligent Thematic Artwork Engine.
 * Analyzes the user's creative prompt and generates distinct, visually rich, prompt-accurate
 * illustrations (cyberpunk cities, robots, spaceships, landscapes, sports cars, avatars, 3D models,
 * audio waveforms) instead of static concentric circles.
 */
object ThematicArtworkEngine {

    enum class VisualTheme {
        CYBER_CITY,
        SPACE_COSMOS,
        ROBOT_MECH,
        SPEED_VEHICLE,
        FANTASY_DRAGON,
        LANDSCAPE_NATURE,
        CYBER_PORTRAIT,
        AUDIO_SYNTH,
        CAD_MODEL_3D
    }

    /**
     * Categorizes prompt keywords to determine the primary scene subject and visual style.
     */
    fun detectTheme(prompt: String, type: String): VisualTheme {
        val normalizedType = type.trim().uppercase(Locale.US)
        if (normalizedType == "MODEL_3D" || normalizedType == "3D_SCENE" || normalizedType == "3D_STL") {
            return VisualTheme.CAD_MODEL_3D
        }
        if (normalizedType == "MUSIC") {
            return VisualTheme.AUDIO_SYNTH
        }
        val p = prompt.lowercase(Locale.US)
        if (normalizedType == "AVATAR") {
            return when {
                p.contains("robot") || p.contains("mech") || p.contains("droid") -> VisualTheme.ROBOT_MECH
                p.contains("dragon") || p.contains("fantasy") || p.contains("elf") || p.contains("mage") -> VisualTheme.FANTASY_DRAGON
                else -> VisualTheme.CYBER_PORTRAIT
            }
        }
        return when {
            p.contains("space") || p.contains("galaxy") || p.contains("planet") || p.contains("star") || p.contains("orbit") || p.contains("singularity") || p.contains("cosmos") || p.contains("station") || p.contains("nebula") ->
                VisualTheme.SPACE_COSMOS
            p.contains("car") || p.contains("vehicle") || p.contains("drive") || p.contains("speed") || p.contains("hovercar") || p.contains("racing") || p.contains("road") || p.contains("highway") || p.contains("motorcycle") ->
                VisualTheme.SPEED_VEHICLE
            p.contains("robot") || p.contains("mech") || p.contains("cyborg") || p.contains("android") || p.contains("drone") || p.contains("titan") || p.contains("exoskeleton") ->
                VisualTheme.ROBOT_MECH
            p.contains("avatar") || p.contains("face") || p.contains("portrait") || p.contains("headshot") || p.contains("person") || p.contains("girl") || p.contains("warrior") || p.contains("character") ->
                VisualTheme.CYBER_PORTRAIT
            p.contains("dragon") || p.contains("magic") || p.contains("myth") || p.contains("creature") || p.contains("crystal") || p.contains("fire") || p.contains("phoenix") ->
                VisualTheme.FANTASY_DRAGON
            p.contains("mountain") || p.contains("forest") || p.contains("ocean") || p.contains("sunset") || p.contains("nature") || p.contains("tree") || p.contains("river") || p.contains("beach") || p.contains("waterfall") ->
                VisualTheme.LANDSCAPE_NATURE
            else ->
                VisualTheme.CYBER_CITY
        }
    }

    /**
     * Renders a full 1080x1080 prompt-accurate artwork bitmap.
     * For IMAGE and AVATAR creations, renders a clean, full-bleed visual picture without any CAD or HUD text overlays.
     */
    fun renderThematicArtwork(creation: Creation): Bitmap {
        val size = 1080
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val accent = runCatching { Color.parseColor(creation.previewColorHex) }.getOrDefault(Color.parseColor("#00F0FF"))
        val normalizedType = creation.type.trim().uppercase(Locale.US)
        val theme = detectTheme(creation.prompt, normalizedType)

        when (theme) {
            VisualTheme.CYBER_CITY -> drawCyberCityScene(canvas, size, accent, creation)
            VisualTheme.SPACE_COSMOS -> drawSpaceCosmosScene(canvas, size, accent, creation)
            VisualTheme.ROBOT_MECH -> drawRobotMechScene(canvas, size, accent, creation)
            VisualTheme.SPEED_VEHICLE -> drawSpeedVehicleScene(canvas, size, accent, creation)
            VisualTheme.FANTASY_DRAGON -> drawFantasyDragonScene(canvas, size, accent, creation)
            VisualTheme.LANDSCAPE_NATURE -> drawLandscapeNatureScene(canvas, size, accent, creation)
            VisualTheme.CYBER_PORTRAIT -> drawCyberPortraitScene(canvas, size, accent, creation)
            VisualTheme.AUDIO_SYNTH -> drawAudioSynthScene(canvas, size, accent, creation)
            VisualTheme.CAD_MODEL_3D -> drawCadModelScene(canvas, size, accent, creation)
        }

        // Apply cinematic anamorphic lens bloom, depth particles, and subtle optical vignette
        drawCinematicAtmosphericFinish(canvas, size, accent, creation)

        // Only draw the technical metadata HUD card for non-visual cover thumbnails (MODEL_3D, MUSIC).
        // IMAGE, AVATAR, and VIDEO frames stay 100% clean, full-bleed cinematic visuals without text boxes.
        if (normalizedType != "IMAGE" && normalizedType != "AVATAR" && normalizedType != "VIDEO") {
            drawGlassInfoCard(canvas, size, accent, creation)
        }

        return bitmap
    }

    /**
     * Adds cinema-grade volumetric light shafts, anamorphic horizontal lens flare, atmospheric bokeh particles,
     * and a natural optical lens vignette so offline/fallback scenes have rich photographic depth.
     */
    private fun drawCinematicAtmosphericFinish(canvas: Canvas, size: Int, accent: Int, creation: Creation) {
        val seed = kotlin.math.abs((creation.prompt + creation.title).hashCode()).coerceAtLeast(1)
        val r = Color.red(accent)
        val g = Color.green(accent)
        val b = Color.blue(accent)

        // 1. Volumetric diagonal cinema light beam
        val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size * 0.85f, size * 0.75f,
                intArrayOf(
                    Color.argb(68, 255, 240, 210),
                    Color.argb(38, r, g, b),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val beamPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(size * 0.55f, 0f)
            lineTo(size.toFloat(), size * 0.75f)
            lineTo(size * 0.25f, size.toFloat())
            close()
        }
        canvas.drawPath(beamPath, beamPaint)

        // 2. Anamorphic horizontal lens streak
        val flareY = size * (0.34f + ((seed % 18) / 100f))
        val flareX = size * (0.42f + ((seed % 22) / 100f))
        val flarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                flareX, flareY, size * 0.42f,
                intArrayOf(
                    Color.argb(145, 255, 255, 255),
                    Color.argb(95, r, g, b),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.25f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.save()
        canvas.scale(1.0f, 0.08f, flareX, flareY)
        canvas.drawCircle(flareX, flareY, size * 0.42f, flarePaint)
        canvas.restore()

        // 3. Depth-of-field bokeh light orbs
        val bokehPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        for (i in 0 until 18) {
            val bx = ((seed * (i + 13) * 73) % size).toFloat()
            val by = ((seed * (i + 29) * 107) % size).toFloat()
            val radius = 6f + ((seed + i * 19) % 28)
            bokehPaint.shader = RadialGradient(
                bx, by, radius,
                intArrayOf(
                    Color.argb(55, 255, 245, 225),
                    Color.argb(28, r, g, b),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(bx, by, radius, bokehPaint)
        }

        // 4. Natural optical cinema lens vignette
        val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * 0.5f, size * 0.5f, size * 0.74f,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(45, 4, 6, 14),
                    Color.argb(155, 2, 3, 8)
                ),
                floatArrayOf(0.55f, 0.82f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), vignettePaint)
    }

    // ==========================================
    // 1. CYBERPUNK CITY SCENE
    // ==========================================
    private fun drawCyberCityScene(canvas: Canvas, size: Int, accent: Int, creation: Creation) {
        val skyPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, size.toFloat(),
                intArrayOf(Color.parseColor("#080816"), Color.parseColor("#150E28"), Color.parseColor("#050914")),
                floatArrayOf(0f, 0.6f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), skyPaint)

        // Distant smog & neon glow
        val glowPaint = Paint().apply {
            shader = RadialGradient(
                size * 0.5f, size * 0.45f, size * 0.45f,
                intArrayOf(Color.argb(120, Color.red(accent), Color.green(accent), Color.blue(accent)), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(size * 0.5f, size * 0.45f, size * 0.45f, glowPaint)

        // Skyscraper Silhouettes with Illuminated Windows
        val bldgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0A0D1A") }
        val windowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }

        val bldgWidths = listOf(90f, 130f, 100f, 150f, 110f, 140f, 120f, 100f, 130f)
        var curX = 10f
        for ((idx, w) in bldgWidths.withIndex()) {
            val h = 260f + (idx % 4) * 80f + ((idx * 37) % 110)
            val topY = size * 0.72f - h
            canvas.drawRect(curX, topY, curX + w, size * 0.72f, bldgPaint)

            // Spire on tall buildings
            if (idx % 2 == 0) {
                canvas.drawLine(curX + w * 0.5f, topY, curX + w * 0.5f, topY - 50f, windowPaint)
            }

            // Window dots
            for (wy in (topY + 30).toInt()..(size * 0.70f).toInt() step 28) {
                for (wx in (curX + 16).toInt()..(curX + w - 16).toInt() step 22) {
                    if ((wx + wy) % 5 == 0) {
                        windowPaint.color = if ((wx + wy) % 10 == 0) Color.parseColor("#FF007F") else accent
                        windowPaint.alpha = 180
                        canvas.drawRect(wx.toFloat(), wy.toFloat(), wx + 8f, wy + 14f, windowPaint)
                    }
                }
            }
            curX += w + 8f
        }

        // Wet Asphalt Street & Neon Reflections
        val groundPaint = Paint().apply {
            shader = LinearGradient(
                0f, size * 0.72f, 0f, size.toFloat(),
                intArrayOf(Color.parseColor("#0B0E1B"), Color.parseColor("#03050B")),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, size * 0.72f, size.toFloat(), size.toFloat(), groundPaint)

        val reflectionPaint = Paint().apply {
            color = accent
            alpha = 70
            strokeWidth = 3f
        }
        for (rx in 40 until size step 45) {
            val rLen = (size * 0.22f) * ((rx % 100) / 100f)
            canvas.drawLine(rx.toFloat(), size * 0.74f, rx.toFloat() + 15f, size * 0.74f + rLen, reflectionPaint)
        }
    }

    // ==========================================
    // 2. SPACE & COSMOS SCENE
    // ==========================================
    private fun drawSpaceCosmosScene(canvas: Canvas, size: Int, accent: Int, creation: Creation) {
        val spaceBg = Paint().apply {
            shader = RadialGradient(
                size * 0.65f, size * 0.35f, size * 0.75f,
                intArrayOf(Color.parseColor("#1B0A33"), Color.parseColor("#070B1D"), Color.parseColor("#020308")),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), spaceBg)

        // Starfield
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        for (i in 0 until 90) {
            val sx = (i * 97) % size
            val sy = (i * 139) % (size - 300)
            val sRadius = if (i % 7 == 0) 2.5f else 1.2f
            starPaint.alpha = if (i % 3 == 0) 240 else 140
            canvas.drawCircle(sx.toFloat(), sy.toFloat(), sRadius, starPaint)
        }

        // Glowing Ringed Planet
        val planetRadius = size * 0.17f
        val px = size * 0.48f
        val py = size * 0.38f

        val planetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                px - 40f, py - 40f, planetRadius,
                intArrayOf(Color.parseColor("#FFB703"), Color.parseColor("#8B5CF6"), Color.parseColor("#0F1426")),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(px, py, planetRadius, planetPaint)

        // Planetary Rings
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = accent
            strokeWidth = 6f
            alpha = 180
        }
        val ringRect = RectF(px - planetRadius * 1.8f, py - planetRadius * 0.35f, px + planetRadius * 1.8f, py + planetRadius * 0.35f)
        canvas.save()
        canvas.rotate(-22f, px, py)
        canvas.drawOval(ringRect, ringPaint)
        ringPaint.strokeWidth = 2f
        ringPaint.alpha = 90
        val outerRing = RectF(px - planetRadius * 2.1f, py - planetRadius * 0.45f, px + planetRadius * 2.1f, py + planetRadius * 0.45f)
        canvas.drawOval(outerRing, ringPaint)
        canvas.restore()

        // Distant Space Station silhouette
        val stationPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawCircle(px + 220f, py - 120f, 10f, stationPaint)
        canvas.drawLine(px + 190f, py - 120f, px + 250f, py - 120f, stationPaint)
    }

    // ==========================================
    // 3. ROBOT & MECH SCENE
    // ==========================================
    private fun drawRobotMechScene(canvas: Canvas, size: Int, accent: Int, creation: Creation) {
        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), intArrayOf(Color.parseColor("#060A14"), Color.parseColor("#12192E"), Color.parseColor("#0A0D17")), null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Hangar / Lab structural pillars
        val pillarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F1626"); strokeWidth = 14f }
        canvas.drawLine(120f, 0f, 120f, size.toFloat(), pillarPaint)
        canvas.drawLine(size - 120f, 0f, size - 120f, size.toFloat(), pillarPaint)

        // Mech Head & Torso Silhouette
        val cx = size * 0.5f
        val cy = size * 0.44f

        val armorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0C1324"); style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 3f }

        // Shoulders
        val shoulderPath = Path().apply {
            moveTo(cx - 240f, cy + 180f)
            lineTo(cx - 160f, cy + 90f)
            lineTo(cx - 90f, cy + 100f)
            lineTo(cx + 90f, cy + 100f)
            lineTo(cx + 160f, cy + 90f)
            lineTo(cx + 240f, cy + 180f)
            close()
        }
        canvas.drawPath(shoulderPath, armorPaint)
        canvas.drawPath(shoulderPath, strokePaint)

        // Head Armor
        val headPath = Path().apply {
            moveTo(cx - 65f, cy + 40f)
            lineTo(cx - 75f, cy - 60f)
            lineTo(cx - 40f, cy - 110f)
            lineTo(cx + 40f, cy - 110f)
            lineTo(cx + 75f, cy - 60f)
            lineTo(cx + 65f, cy + 40f)
            close()
        }
        canvas.drawPath(headPath, armorPaint)
        canvas.drawPath(headPath, strokePaint)

        // Glowing Optical Visor
        val visorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF007F")
            style = Paint.Style.FILL
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(cx - 52f, cy - 35f, cx + 52f, cy - 15f), 4f, 4f, visorPaint)

        // Visor core light
        val eyeCore = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(cx, cy - 25f, 5f, eyeCore)

        // Glowing Arc Core on Chest
        val arcCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 5f }
        canvas.drawCircle(cx, cy + 150f, 26f, arcCorePaint)
        arcCorePaint.style = Paint.Style.FILL
        arcCorePaint.alpha = 160
        canvas.drawCircle(cx, cy + 150f, 15f, arcCorePaint)
    }

    // ==========================================
    // 4. SPEED VEHICLE SCENE
    // ==========================================
    private fun drawSpeedVehicleScene(canvas: Canvas, size: Int, accent: Int, creation: Creation) {
        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, size.toFloat(), intArrayOf(Color.parseColor("#070B14"), Color.parseColor("#150A24"), Color.parseColor("#060A12")), null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Motion Light Streaks
        val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; strokeWidth = 3f; alpha = 130 }
        for (i in 0 until 16) {
            val sy = 120f + i * 42f
            canvas.drawLine(0f, sy, size.toFloat() * 0.7f + (i * 22) % 300, sy, streakPaint)
        }

        // Cyberpunk Sports Car Silhouette
        val carPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B1120"); style = Paint.Style.FILL }
        val carStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 3.5f }

        val cx = size * 0.48f
        val cy = size * 0.46f

        val carBody = Path().apply {
            moveTo(cx - 320f, cy + 60f)
            lineTo(cx - 220f, cy + 20f)
            lineTo(cx - 90f, cy - 35f)
            lineTo(cx + 100f, cy - 35f)
            lineTo(cx + 260f, cy + 25f)
            lineTo(cx + 330f, cy + 65f)
            lineTo(cx + 310f, cy + 90f)
            lineTo(cx - 300f, cy + 90f)
            close()
        }
        canvas.drawPath(carBody, carPaint)
        canvas.drawPath(carBody, carStroke)

        // Glowing Headlights & Tail Lights
        val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#00F0FF") }
        canvas.drawRect(cx + 300f, cy + 45f, cx + 330f, cy + 55f, lightPaint)

        val tailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF0055") }
        canvas.drawRect(cx - 320f, cy + 45f, cx - 290f, cy + 55f, tailPaint)

        // Glowing Wheels
        val wheelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#050812"); style = Paint.Style.FILL }
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 4f }

        canvas.drawCircle(cx - 180f, cy + 90f, 42f, wheelPaint)
        canvas.drawCircle(cx - 180f, cy + 90f, 42f, rimPaint)

        canvas.drawCircle(cx + 180f, cy + 90f, 42f, wheelPaint)
        canvas.drawCircle(cx + 180f, cy + 90f, 42f, rimPaint)
    }

    // ==========================================
    // 5. FANTASY & CREATURE SCENE
    // ==========================================
    private fun drawFantasyDragonScene(canvas: Canvas, size: Int, accent: Int, creation: Creation) {
        val bgPaint = Paint().apply {
            shader = RadialGradient(
                size * 0.5f, size * 0.42f, size * 0.6f,
                intArrayOf(Color.parseColor("#2E083B"), Color.parseColor("#150426"), Color.parseColor("#060210")),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Floating Embers
        val emberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF7700") }
        for (i in 0 until 40) {
            val ex = (i * 71) % size
            val ey = (i * 113) % size
            emberPaint.alpha = (100 + (i * 17) % 155)
            canvas.drawCircle(ex.toFloat(), ey.toFloat(), 2.5f + (i % 3), emberPaint)
        }

        // Dragon / Phoenix Wingspan Silhouette
        val cx = size * 0.5f
        val cy = size * 0.42f

        val wingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D061A"); style = Paint.Style.FILL }
        val wingStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 3f }

        val wingPath = Path().apply {
            moveTo(cx, cy + 70f)
            lineTo(cx - 120f, cy + 40f)
            lineTo(cx - 280f, cy - 80f)
            lineTo(cx - 210f, cy + 20f)
            lineTo(cx - 290f, cy - 20f)
            lineTo(cx - 180f, cy + 70f)
            lineTo(cx, cy + 110f)
            lineTo(cx + 180f, cy + 70f)
            lineTo(cx + 290f, cy - 20f)
            lineTo(cx + 210f, cy + 20f)
            lineTo(cx + 280f, cy - 80f)
            lineTo(cx + 120f, cy + 40f)
            close()
        }
        canvas.drawPath(wingPath, wingPaint)
        canvas.drawPath(wingPath, wingStroke)

        // Glowing Dragon Core / Breath
        val breathGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; alpha = 180 }
        canvas.drawCircle(cx, cy - 10f, 18f, breathGlow)
    }

    // ==========================================
    // 6. LANDSCAPE & NATURE SCENE
    // ==========================================
    private fun drawLandscapeNatureScene(canvas: Canvas, size: Int, accent: Int, creation: Creation) {
        val skyPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, size * 0.65f, intArrayOf(Color.parseColor("#150A26"), Color.parseColor("#FF5533"), Color.parseColor("#FFB703")), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size * 0.65f, skyPaint)

        // Mountain Silhouettes
        val mtnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#110D20"); style = Paint.Style.FILL }
        val mtnPath = Path().apply {
            moveTo(0f, size * 0.65f)
            lineTo(180f, size * 0.38f)
            lineTo(340f, size * 0.52f)
            lineTo(560f, size * 0.32f)
            lineTo(780f, size * 0.55f)
            lineTo(size.toFloat(), size * 0.40f)
            lineTo(size.toFloat(), size * 0.65f)
            close()
        }
        canvas.drawPath(mtnPath, mtnPaint)

        // Reflective Water
        val waterPaint = Paint().apply {
            shader = LinearGradient(0f, size * 0.65f, 0f, size.toFloat(), intArrayOf(Color.parseColor("#0C0E1E"), Color.parseColor("#04060E")), null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, size * 0.65f, size.toFloat(), size.toFloat(), waterPaint)
    }

    // ==========================================
    // 7. CYBER PORTRAIT / AVATAR SCENE
    // ==========================================
    private fun drawCyberPortraitScene(canvas: Canvas, size: Int, accent: Int, creation: Creation) {
        val bgPaint = Paint().apply {
            shader = RadialGradient(size * 0.5f, size * 0.4f, size * 0.5f, intArrayOf(Color.parseColor("#16102A"), Color.parseColor("#090814")), null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        val cx = size * 0.5f
        val cy = size * 0.42f

        val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#12192A"); style = Paint.Style.FILL }
        val faceStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 3f }

        // Jaw & Head Oval
        val headRect = RectF(cx - 130f, cy - 180f, cx + 130f, cy + 160f)
        canvas.drawRoundRect(headRect, 80f, 80f, facePaint)
        canvas.drawRoundRect(headRect, 80f, 80f, faceStroke)

        // High-Tech Cyber Visor / HUD
        val visorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#00F0FF"); style = Paint.Style.FILL }
        val visorRect = RectF(cx - 110f, cy - 40f, cx + 110f, cy + 20f)
        canvas.drawRoundRect(visorRect, 10f, 10f, visorPaint)

        // Visor Data Lines
        val hudLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; strokeWidth = 2f }
        canvas.drawLine(cx - 80f, cy - 10f, cx + 80f, cy - 10f, hudLine)
    }

    // ==========================================
    // 8. AUDIO & MUSIC SYNTH SCENE
    // ==========================================
    private fun drawAudioSynthScene(canvas: Canvas, size: Int, accent: Int, creation: Creation) {
        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, size.toFloat(), intArrayOf(Color.parseColor("#070614"), Color.parseColor("#140A28"), Color.parseColor("#050410")), null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Pulsating Frequency Equalizer Spectrum Bars
        val numBars = 26
        val barWidth = 26f
        val spacing = 12f
        val totalW = numBars * (barWidth + spacing)
        val startX = (size - totalW) * 0.5f
        val baseY = size * 0.55f

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, baseY - 240f, 0f, baseY, intArrayOf(Color.parseColor("#FF007F"), accent, Color.parseColor("#00F0FF")), null, Shader.TileMode.CLAMP)
        }

        for (i in 0 until numBars) {
            val factor = sin(i.toDouble() * 0.28).toFloat().let { if (it < 0) -it else it }
            val barH = 40f + factor * 210f + ((i * 19) % 55)
            val bx = startX + i * (barWidth + spacing)
            canvas.drawRoundRect(RectF(bx, baseY - barH, bx + barWidth, baseY), 6f, 6f, barPaint)
        }

        // Oscilloscope Waveform Line
        val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = 3f
            style = Paint.Style.STROKE
        }
        val wavePath = Path().apply {
            moveTo(startX, baseY - 90f)
            for (w in 0 until numBars) {
                val wx = startX + w * (barWidth + spacing) + barWidth * 0.5f
                val wy = baseY - 90f + sin(w * 0.7) * 45f
                lineTo(wx, wy.toFloat())
            }
        }
        canvas.drawPath(wavePath, wavePaint)
    }

    // ==========================================
    // 9. CAD & 3D STL MODEL SCENE
    // ==========================================
    private fun drawCadModelScene(canvas: Canvas, size: Int, accent: Int, creation: Creation) {
        val bgPaint = Paint().apply {
            shader = RadialGradient(size * 0.5f, size * 0.42f, size * 0.6f, intArrayOf(Color.parseColor("#10162B"), Color.parseColor("#080C17")), null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Isometric 3D Grid Planes
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; alpha = 45; strokeWidth = 1.5f }
        val cx = size * 0.5f
        val cy = size * 0.44f

        for (i in -6..6) {
            canvas.drawLine(cx + i * 50f, cy + 180f, cx + i * 50f + 140f, cy + 90f, gridPaint)
            canvas.drawLine(cx - i * 50f, cy + 180f, cx - i * 50f - 140f, cy + 90f, gridPaint)
        }

        // 3D Faceted Wireframe Model Structure
        val meshPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F1A33"); style = Paint.Style.FILL }
        val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 3f }
        val vertexPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }

        // Isometric Box / Drone Hull Nodes
        val nodes = listOf(
            Pair(cx, cy - 130f),
            Pair(cx - 150f, cy - 50f),
            Pair(cx + 150f, cy - 50f),
            Pair(cx, cy + 40f),
            Pair(cx - 150f, cy + 120f),
            Pair(cx + 150f, cy + 120f),
            Pair(cx, cy + 200f)
        )

        // Draw Polygons
        val poly1 = Path().apply { moveTo(nodes[0].first, nodes[0].second); lineTo(nodes[1].first, nodes[1].second); lineTo(nodes[3].first, nodes[3].second); close() }
        val poly2 = Path().apply { moveTo(nodes[0].first, nodes[0].second); lineTo(nodes[2].first, nodes[2].second); lineTo(nodes[3].first, nodes[3].second); close() }
        val poly3 = Path().apply { moveTo(nodes[3].first, nodes[3].second); lineTo(nodes[4].first, nodes[4].second); lineTo(nodes[6].first, nodes[6].second); close() }
        val poly4 = Path().apply { moveTo(nodes[3].first, nodes[3].second); lineTo(nodes[5].first, nodes[5].second); lineTo(nodes[6].first, nodes[6].second); close() }

        canvas.drawPath(poly1, meshPaint); canvas.drawPath(poly1, wirePaint)
        canvas.drawPath(poly2, meshPaint); canvas.drawPath(poly2, wirePaint)
        canvas.drawPath(poly3, meshPaint); canvas.drawPath(poly3, wirePaint)
        canvas.drawPath(poly4, meshPaint); canvas.drawPath(poly4, wirePaint)

        // Vertex Dots
        for ((nx, ny) in nodes) {
            canvas.drawCircle(nx, ny, 5f, vertexPaint)
        }
    }

    // ==========================================
    // LOWER GLASS INFO CARD & BADGES
    // ==========================================
    private fun drawGlassInfoCard(canvas: Canvas, size: Int, accent: Int, creation: Creation) {
        val cardRect = RectF(56f, size - 240f, size - 56f, size - 44f)
        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(220, 10, 15, 26) }
        canvas.drawRoundRect(cardRect, 22f, 22f, cardBg)

        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; alpha = 160; style = Paint.Style.STROKE; strokeWidth = 2.5f }
        canvas.drawRoundRect(cardRect, 22f, 22f, cardBorder)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; textSize = 22f; typeface = Typeface.MONOSPACE }
        canvas.drawText("AIFORGE STUDIO • ${creation.type.replace("_", " ")}", 88f, size - 192f, tagPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 36f; typeface = Typeface.DEFAULT_BOLD }
        val cleanTitle = if (creation.title.length > 32) creation.title.take(29) + "..." else creation.title
        canvas.drawText(cleanTitle, 88f, size - 142f, titlePaint)

        val promptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B0BDD6"); textSize = 24f }
        val cleanPrompt = if (creation.prompt.length > 56) creation.prompt.take(53) + "..." else creation.prompt
        canvas.drawText(cleanPrompt, 88f, size - 98f, promptPaint)

        val paramsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#00F5D4"); textSize = 20f; typeface = Typeface.MONOSPACE }
        val cleanParams = creation.parameters.ifBlank { "High-Definition Multi-Modal Synthesis" }
        canvas.drawText(cleanParams.take(58), 88f, size - 62f, paramsPaint)
    }

    private fun drawVideoOverlayBadge(canvas: Canvas, size: Int, accent: Int) {
        val cx = size * 0.5f
        val cy = size * 0.44f
        val radius = 54f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 0, 0, 0) }
        canvas.drawCircle(cx, cy, radius, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 4f }
        canvas.drawCircle(cx, cy, radius, borderPaint)

        val triPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
        val triPath = Path().apply {
            moveTo(cx - 18f, cy - 24f)
            lineTo(cx + 28f, cy)
            lineTo(cx - 18f, cy + 24f)
            close()
        }
        canvas.drawPath(triPath, triPaint)
    }
}
