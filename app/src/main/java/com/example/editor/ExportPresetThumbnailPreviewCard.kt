package com.example.editor

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ExportPresetPreviewProfile(
    val normalizedCategory: String,
    val aspectLabel: String,
    val framingSubtitle: String,
    val accentColor: Color,
    val secondaryColor: Color,
    val icon: ImageVector,
    val widthFraction: Float,
    val letterboxFraction: Float
)

/**
 * Real-time animated video preset thumbnail preview displayed inside the Export Presets modal.
 * Dynamically adapts aspect framing, color grading, Look & Feel filter matrix, motion cadence,
 * and live resolution / frame-rate HUD indicators as the user switches preset categories or specs.
 */
@Composable
fun ExportPresetThumbnailPreviewCard(
    selectedCategory: String,
    selectedResolution: String,
    selectedFrameRate: String,
    selectedFileFormat: String,
    selectedLookAndFeelFilter: String,
    effectiveMbps: Float,
    qualityScorePct: Int,
    activeClipTitle: String,
    activeMediaPath: String? = null,
    activeMediaType: String? = null,
    modifier: Modifier = Modifier
) {
    val profile = remember(selectedCategory) {
        when {
            selectedCategory.equals("Social Media", ignoreCase = true) -> ExportPresetPreviewProfile(
                normalizedCategory = "SOCIAL MEDIA",
                aspectLabel = "9:16 VERTICAL",
                framingSubtitle = "Reels • Shorts • TikTok Safe Zone",
                accentColor = NeonCyan,
                secondaryColor = NeonMagenta,
                icon = Icons.Default.Smartphone,
                widthFraction = 0.44f,
                letterboxFraction = 0f
            )
            selectedCategory.equals("Cinematic", ignoreCase = true) -> ExportPresetPreviewProfile(
                normalizedCategory = "CINEMATIC",
                aspectLabel = "2.39:1 SCOPE",
                framingSubtitle = "Anamorphic Letterbox • Film Cadence",
                accentColor = NeonOrange,
                secondaryColor = NeonAmber,
                icon = Icons.Default.Movie,
                widthFraction = 1f,
                letterboxFraction = 0.14f
            )
            selectedCategory.equals("Archival", ignoreCase = true) -> ExportPresetPreviewProfile(
                normalizedCategory = "ARCHIVAL",
                aspectLabel = "16:9 MASTER",
                framingSubtitle = "10-Bit ProRes • Broadcast Safe Grid",
                accentColor = NeonGreen,
                secondaryColor = NeonCyan,
                icon = Icons.Default.Verified,
                widthFraction = 1f,
                letterboxFraction = 0f
            )
            else -> ExportPresetPreviewProfile(
                normalizedCategory = selectedCategory.uppercase().take(16),
                aspectLabel = "16:9 CUSTOM",
                framingSubtitle = "Custom Pipeline • Manual Override",
                accentColor = NeonViolet,
                secondaryColor = NeonMagenta,
                icon = Icons.Default.Tune,
                widthFraction = 0.92f,
                letterboxFraction = 0.04f
            )
        }
    }

    val fpsValue = remember(selectedFrameRate) {
        Regex("""(\d+)""").find(selectedFrameRate)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 60
    }
    val frameTimeMs = remember(fpsValue) {
        String.format("%.1f", 1000f / fpsValue.coerceAtLeast(1))
    }
    val fpsDescriptor = remember(fpsValue) {
        when {
            fpsValue >= 120 -> "Ultra HFR"
            fpsValue >= 60 -> "Smooth Studio"
            fpsValue >= 30 -> "Broadcast Std"
            else -> "Cinema Cadence"
        }
    }
    val shortResolutionLabel = remember(selectedResolution) {
        selectedResolution.substringBefore(" (").trim()
    }
    val pixelDimensionsLabel = remember(selectedResolution) {
        Regex("""\(([^)]+)\)""").find(selectedResolution)?.groupValues?.getOrNull(1)?.replace("x", "×")
            ?: when {
                selectedResolution.contains("4K") -> "3840×2160"
                selectedResolution.contains("1440") -> "2560×1440"
                selectedResolution.contains("1080") -> "1920×1080"
                else -> "1280×720"
            }
    }
    val resolutionTierColor = remember(selectedResolution) {
        when {
            selectedResolution.contains("4K") -> NeonGreen
            selectedResolution.contains("1440") -> NeonCyan
            selectedResolution.contains("1080") -> NeonAmber
            else -> NeonOrange
        }
    }
    val fpsTierColor = remember(fpsValue) {
        when {
            fpsValue >= 120 -> NeonLime
            fpsValue >= 60 -> NeonCyan
            fpsValue >= 30 -> NeonAmber
            else -> NeonOrange
        }
    }

    // Smooth category transitions
    val animatedAccent by animateColorAsState(
        targetValue = profile.accentColor,
        animationSpec = tween(durationMillis = 280),
        label = "export_preview_accent"
    )
    val animatedWidthFraction by animateFloatAsState(
        targetValue = profile.widthFraction,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "export_preview_width_fraction"
    )
    val animatedLetterbox by animateFloatAsState(
        targetValue = profile.letterboxFraction,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "export_preview_letterbox"
    )

    // Real-time motion phase (speed scales visually with selected FPS)
    val sweepDurationMs = remember(fpsValue) {
        when {
            fpsValue >= 120 -> 1800
            fpsValue >= 60 -> 2600
            fpsValue >= 30 -> 3600
            else -> 4600
        }
    }
    val infiniteTransition = rememberInfiniteTransition(label = "export_thumbnail_realtime_motion")
    val motionPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = sweepDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "export_thumbnail_phase"
    )
    val cadencePulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (1000 / (fpsValue.coerceIn(24, 120) / 12)).coerceIn(180, 650),
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "export_fps_cadence_pulse"
    )

    // Optional real video frame extraction when user has an active local video clip
    var extractedVideoThumb by remember(activeMediaPath, activeMediaType) { mutableStateOf<Bitmap?>(null) }
    val hasLocalFile = remember(activeMediaPath) {
        !activeMediaPath.isNullOrBlank() && runCatching { File(activeMediaPath).exists() }.getOrDefault(false)
    }
    val isVideoFile = remember(activeMediaPath, activeMediaType) {
        activeMediaType.equals("VIDEO", ignoreCase = true) ||
            (activeMediaPath?.endsWith(".mp4", ignoreCase = true) == true) ||
            (activeMediaPath?.endsWith(".mov", ignoreCase = true) == true) ||
            (activeMediaPath?.endsWith(".webm", ignoreCase = true) == true)
    }
    LaunchedEffect(activeMediaPath, hasLocalFile, isVideoFile) {
        extractedVideoThumb = null
        if (!hasLocalFile || !isVideoFile || Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) {
            return@LaunchedEffect
        }
        val path = activeMediaPath ?: return@LaunchedEffect
        extractedVideoThumb = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(path)
                retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }
    }

    // Look & Feel filter ColorFilter + tint overlay
    val lookColorFilter = remember(selectedLookAndFeelFilter) {
        when (selectedLookAndFeelFilter) {
            "Monochrome" -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            "Vintage Film" -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.08f, 0.14f, 0.04f, 0f, 8f,
                        0.06f, 0.96f, 0.04f, 0f, 4f,
                        0.02f, 0.06f, 0.76f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            "HDR Boost" -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.45f) })
            "Cyber Neon" -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.18f, 0f, 0.18f, 0f, 6f,
                        0f, 1.05f, 0.22f, 0f, 4f,
                        0.16f, 0.12f, 1.32f, 0f, 12f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            else -> null
        }
    }
    val lookTintOverlay = remember(selectedLookAndFeelFilter) {
        when (selectedLookAndFeelFilter) {
            "Vintage Film" -> Color(0x38D49B4B)
            "Monochrome" -> Color(0x4218202B)
            "HDR Boost" -> Color(0x2200E5FF)
            "Cyber Neon" -> Color(0x36D500F9)
            else -> Color.Transparent
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("export_category_thumbnail_preview_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CyberBackground),
        border = BorderStroke(1.5.dp, animatedAccent.copy(alpha = 0.85f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top bar: Real-time Thumbnail Label + Resolution & Frame Rate Indicator Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(animatedAccent.copy(alpha = cadencePulse))
                    )
                    Icon(
                        imageVector = profile.icon,
                        contentDescription = "Selected preset category",
                        tint = animatedAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${profile.normalizedCategory} • ${profile.aspectLabel}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = animatedAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("export_preview_category_badge")
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Resolution Indicator Pill
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = resolutionTierColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, resolutionTierColor.copy(alpha = 0.8f)),
                        modifier = Modifier.testTag("export_preview_resolution_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.HighQuality,
                                contentDescription = "Output resolution indicator",
                                tint = resolutionTierColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$shortResolutionLabel ($pixelDimensionsLabel)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = resolutionTierColor,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1
                            )
                        }
                    }

                    // Frame Rate Indicator Pill
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = fpsTierColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, fpsTierColor.copy(alpha = 0.85f)),
                        modifier = Modifier.testTag("export_preview_fps_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = "Frame rate indicator",
                                tint = fpsTierColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = selectedFrameRate,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = fpsTierColor,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Live Thumbnail Viewport Stage
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF040814),
                                animatedAccent.copy(alpha = 0.14f),
                                Color(0xFF070D1F)
                            )
                        )
                    )
                    .border(1.dp, animatedAccent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                // Ambient side glow for vertical Social Media framing
                if (animatedWidthFraction < 0.85f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val gridStep = 18.dp.toPx()
                        var x = 0f
                        while (x < size.width) {
                            drawLine(
                                color = animatedAccent.copy(alpha = 0.08f),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 1f
                            )
                            x += gridStep
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(
                                color = animatedAccent.copy(alpha = 0.08f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1f
                            )
                            y += gridStep
                        }
                    }
                }

                // Active Category-Framed Video Thumbnail Window
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedWidthFraction.coerceIn(0.38f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.5.dp, animatedAccent.copy(alpha = 0.9f), RoundedCornerShape(8.dp))
                ) {
                    // 1) Underlying real media frame if available, else real-time synthesized video scene
                    val videoBitmap = extractedVideoThumb
                    if (videoBitmap != null) {
                        Image(
                            bitmap = videoBitmap.asImageBitmap(),
                            contentDescription = "Real-time video preset thumbnail",
                            contentScale = ContentScale.Crop,
                            colorFilter = lookColorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (hasLocalFile && !isVideoFile && activeMediaPath != null) {
                        AsyncImage(
                            model = File(activeMediaPath),
                            contentDescription = "Real-time media preset thumbnail",
                            contentScale = ContentScale.Crop,
                            colorFilter = lookColorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        // Procedural real-time animated video thumbnail matching preset category & FPS cadence
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val phaseRad = motionPhase * 2f * PI.toFloat()

                            // Deep category-graded sky/scene backdrop
                            val bgColors = when (profile.normalizedCategory) {
                                "CINEMATIC" -> listOf(Color(0xFF0B132B), Color(0xFF1C2541), Color(0xFF3A1C1A))
                                "SOCIAL MEDIA" -> listOf(Color(0xFF0E0826), Color(0xFF2B0A4E), Color(0xFF062E44))
                                "ARCHIVAL" -> listOf(Color(0xFF041418), Color(0xFF0A2B2E), Color(0xFF0C1C2C))
                                else -> listOf(Color(0xFF140826), Color(0xFF241042), Color(0xFF071B33))
                            }
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = bgColors,
                                    start = Offset(0f, 0f),
                                    end = Offset(w, h)
                                )
                            )

                            // Animated perspective horizon grid (moves with FPS-scaled phase)
                            val horizonY = h * 0.58f
                            val glowX = w * (0.28f + 0.44f * ((sin(phaseRad) + 1f) * 0.5f))
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        animatedAccent.copy(alpha = 0.55f),
                                        profile.secondaryColor.copy(alpha = 0.18f),
                                        Color.Transparent
                                    ),
                                    center = Offset(glowX, horizonY * 0.72f),
                                    radius = w * 0.42f
                                ),
                                radius = w * 0.42f,
                                center = Offset(glowX, horizonY * 0.72f)
                            )

                            // Subtle silhouette mountains / skyline
                            val skyline = Path().apply {
                                moveTo(0f, horizonY)
                                val peaks = 7
                                for (i in 0..peaks) {
                                    val px = (w / peaks) * i
                                    val py = horizonY - (h * 0.16f) * (0.45f + 0.55f * sin(i * 1.4f + phaseRad * 0.25f).coerceAtLeast(0f))
                                    lineTo(px, py)
                                }
                                lineTo(w, horizonY)
                                close()
                            }
                            drawPath(skyline, color = Color(0xFF070D1D).copy(alpha = 0.82f))

                            // Dynamic ground perspective scanlines
                            val horizontalLines = 6
                            for (i in 1..horizontalLines) {
                                val t = ((i.toFloat() / horizontalLines) + motionPhase) % 1f
                                val ly = horizonY + (h - horizonY) * (t * t)
                                drawLine(
                                    color = animatedAccent.copy(alpha = 0.18f + 0.35f * t),
                                    start = Offset(0f, ly),
                                    end = Offset(w, ly),
                                    strokeWidth = 1.2f
                                )
                            }
                            val rays = 8
                            for (i in 0..rays) {
                                val frac = (i.toFloat() / rays) - 0.5f
                                drawLine(
                                    color = profile.secondaryColor.copy(alpha = 0.24f),
                                    start = Offset(w * 0.5f + frac * w * 0.18f, horizonY),
                                    end = Offset(w * 0.5f + frac * w * 1.45f, h),
                                    strokeWidth = 1f
                                )
                            }

                            // Motion cadence waveform / kinetic pulse bar across center
                            val wavePath = Path()
                            val steps = 36
                            for (i in 0..steps) {
                                val frac = i.toFloat() / steps
                                val x = w * frac
                                val amp = h * (0.055f + 0.035f * (fpsValue / 120f))
                                val y = horizonY - h * 0.08f + sin(frac * 10f + phaseRad * 2f) * amp * cos(frac * PI.toFloat() - PI.toFloat() / 2f)
                                if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                            }
                            drawPath(
                                path = wavePath,
                                color = animatedAccent.copy(alpha = 0.9f),
                                style = Stroke(width = 2.4f)
                            )

                            // Resolution pixel density micro-indicator (sharper grid for higher res)
                            if (selectedResolution.contains("4K") || profile.normalizedCategory == "ARCHIVAL") {
                                val tickLen = 10.dp.toPx()
                                val inset = 10.dp.toPx()
                                val tickColor = animatedAccent.copy(alpha = 0.72f)
                                // Corner broadcast registration brackets
                                drawLine(tickColor, Offset(inset, inset), Offset(inset + tickLen, inset), 2f)
                                drawLine(tickColor, Offset(inset, inset), Offset(inset, inset + tickLen), 2f)
                                drawLine(tickColor, Offset(w - inset, inset), Offset(w - inset - tickLen, inset), 2f)
                                drawLine(tickColor, Offset(w - inset, inset), Offset(w - inset, inset + tickLen), 2f)
                                drawLine(tickColor, Offset(inset, h - inset), Offset(inset + tickLen, h - inset), 2f)
                                drawLine(tickColor, Offset(inset, h - inset), Offset(inset, h - inset - tickLen), 2f)
                                drawLine(tickColor, Offset(w - inset, h - inset), Offset(w - inset - tickLen, h - inset), 2f)
                                drawLine(tickColor, Offset(w - inset, h - inset), Offset(w - inset, h - inset - tickLen), 2f)
                            }

                            // Social Media vertical UI safe-zone overlay guide
                            if (profile.normalizedCategory == "SOCIAL MEDIA") {
                                drawRoundRect(
                                    color = NeonCyan.copy(alpha = 0.55f),
                                    topLeft = Offset(w * 0.08f, h * 0.14f),
                                    size = Size(w * 0.84f, h * 0.68f),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                    style = Stroke(width = 1.2f)
                                )
                            }
                        }
                    }

                    // 2) Active Look & Feel Filter Tint Overlay
                    if (lookTintOverlay != Color.Transparent) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(lookTintOverlay)
                        )
                    }

                    // 3) CinemaScope Letterbox Bars (smoothly animated for Cinematic category)
                    if (animatedLetterbox > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(animatedLetterbox)
                                .align(Alignment.TopCenter)
                                .background(Color.Black.copy(alpha = 0.92f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(animatedLetterbox)
                                .align(Alignment.BottomCenter)
                                .background(Color.Black.copy(alpha = 0.92f))
                        )
                    }

                    // 4) Live Frame Counter & Active Clip Watermark Overlay
                    val simulatedFrame = ((motionPhase * fpsValue).toInt() % fpsValue).coerceAtLeast(0)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color.Black.copy(alpha = 0.68f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "LIVE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = animatedAccent,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "TC 00:00:04:${simulatedFrame.toString().padStart(2, '0')}",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Bottom in-frame spec strip
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                                )
                            )
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeClipTitle.ifBlank { "Master Timeline Sequence" },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${selectedFileFormat.substringBefore(" ")} • ${String.format("%.1f", effectiveMbps)} Mbps",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = animatedAccent,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    }
                }
            }

            // Bottom Real-Time Telemetry Bar (Cadence, Framing, Look & Quality)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(CyberSurfaceVariant.copy(alpha = 0.85f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("export_preview_cadence_summary"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${profile.framingSubtitle} • Look: $selectedLookAndFeelFilter",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$fpsDescriptor (${frameTimeMs}ms) • Q$qualityScorePct%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = fpsTierColor,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }
        }
    }
}
