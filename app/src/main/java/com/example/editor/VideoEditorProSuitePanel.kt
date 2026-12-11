package com.example.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Modernized Pro Video Editing & Viewing Suite (`VideoEditorProSuitePanel.kt`)
 * Adds:
 * 1. Fullscreen Cinema 21:9 Viewer with Interactive A/B Comparison Split Screen
 * 2. Frame-by-Frame Precision Jog Wheel Scrubber & Cubic-Bezier Keyframe Curve Editor
 * 3. Multi-Track Picture-in-Picture (PiP) Mixer & 10-Band Audio Spectrum Equalizer
 * 4. System Health & Bottleneck Telemetry Optimizer
 */
@Composable
fun VideoEditorProSuitePanel(
    totalDurationSeconds: Float,
    activeFps: Int = 60,
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    // 1. Cinema 21:9 Viewer & A/B Comparison Split Screen state
    var selectedAspectMode by remember { mutableStateOf("21:9 Cinema Ultrawide") }
    var isCinemaTheatreExpanded by remember { mutableStateOf(false) }
    var abSplitRatio by remember { mutableFloatStateOf(0.52f) } // 52% A/B wipe

    // 2. Frame-by-Frame Jog Wheel Scrubber & Keyframe Curve Editor state
    val totalFrames = (totalDurationSeconds * activeFps).toInt().coerceAtLeast(60)
    var currentFrameIndex by remember { mutableIntStateOf(24) }
    var selectedCurvePreset by remember { mutableStateOf("S-Curve Cinema") }
    var selectedKeyframeTarget by remember { mutableStateOf("Scale & Zoom") }
    val activeKeyframes = remember {
        mutableStateListOf(
            "00:00:00:12 • Scale & Zoom (S-Curve Cinema)",
            "00:00:04:00 • Optical Speed Ramp (Ease-Out)"
        )
    }

    // 3. Multi-Track Picture-in-Picture (PiP) Mixer & 10-Band Audio Spectrum Equalizer state
    var pipPlacement by remember { mutableStateOf("Top-Right") }
    var pipBlendMode by remember { mutableStateOf("Screen") }
    var pipScalePct by remember { mutableFloatStateOf(30f) }
    var isPipActive by remember { mutableStateOf(true) }

    var selectedEqPreset by remember { mutableStateOf("AI Voice Isolation + -14 LUFS") }
    var eqVoiceBoostDb by remember { mutableFloatStateOf(4.5f) }
    var eqSubBassDb by remember { mutableFloatStateOf(3.0f) }
    val eqBands = remember {
        listOf(
            "31Hz" to 0.72f,
            "62Hz" to 0.84f,
            "125Hz" to 0.65f,
            "250Hz" to 0.52f,
            "500Hz" to 0.58f,
            "1kHz" to 0.88f,
            "2kHz" to 0.92f,
            "4kHz" to 0.85f,
            "8kHz" to 0.76f,
            "16kHz" to 0.68f
        )
    }

    fun formatSmpteTimecode(frame: Int, fps: Int): String {
        val safeFps = fps.coerceAtLeast(24)
        val totalSecs = frame / safeFps
        val ff = frame % safeFps
        val mm = (totalSecs / 60) % 60
        val ss = totalSecs % 60
        return String.format("00:%02d:%02d:%02d", mm, ss, ff)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("video_editor_pro_suite_root"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Card 1: Fullscreen Cinema 21:9 Viewer with Interactive A/B Comparison Split Screen
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_cinema_21_9_ab_viewer_card"),
            colors = CardDefaults.cardColors(containerColor = CyberSurface.copy(alpha = 0.78f)),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(2.5.dp, NeonCyan)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Movie, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "CINEMA 21:9 VIEWER & A/B SPLIT-SCREEN COMPARE",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = NeonCyan
                            )
                            Text(
                                text = "Compare Raw Original (A) vs Forged With Ai HDR Grade + PiP (B)",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isCinemaTheatreExpanded = !isCinemaTheatreExpanded
                            onShowSnackbar(
                                if (isCinemaTheatreExpanded) "Expanded Fullscreen 21:9 Cinema Theatre Viewer!"
                                else "Restored Standard Cinema Viewer height."
                            )
                        },
                        border = BorderStroke(1.5.dp, NeonCyan),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("editor_cinema_fullscreen_toggle")
                    ) {
                        Icon(Icons.Default.Fullscreen, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (isCinemaTheatreExpanded) "Exit Theatre" else "21:9 Theatre",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = NeonCyan
                        )
                    }
                }

                // Aspect Ratio Selector Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "21:9 Cinema Ultrawide",
                        "16:9 Studio HD",
                        "9:16 Vertical Reel",
                        "1:1 Square"
                    ).forEach { aspect ->
                        FilterChip(
                            selected = selectedAspectMode == aspect,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedAspectMode = aspect
                            },
                            label = { Text(aspect, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan,
                                selectedLabelColor = CyberBackground,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("editor_aspect_mode_${aspect.substringBefore(" ").replace(":", "_")}")
                        )
                    }
                }

                // Interactive Cinema 21:9 & A/B Comparison Viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isCinemaTheatreExpanded) 230.dp else 160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF050814))
                        .border(2.dp, NeonCyan, RoundedCornerShape(12.dp))
                        .testTag("editor_ab_split_viewport")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val splitX = (w * abSplitRatio).coerceIn(10f, w - 10f)

                        // Side A (Left): Original Raw Frame
                        drawRect(
                            color = Color(0xFF101828),
                            topLeft = Offset.Zero,
                            size = androidx.compose.ui.geometry.Size(splitX, h)
                        )
                        // Side B (Right): AI Graded + VFX + PiP Frame
                        drawRect(
                            color = Color(0xFF140B2E),
                            topLeft = Offset(splitX, 0f),
                            size = androidx.compose.ui.geometry.Size(w - splitX, h)
                        )

                        // 21:9 Letterbox Safe Guides
                        val barH = if (selectedAspectMode.startsWith("21:9")) h * 0.12f else h * 0.04f
                        drawRect(
                            color = Color.Black.copy(alpha = 0.72f),
                            topLeft = Offset.Zero,
                            size = androidx.compose.ui.geometry.Size(w, barH)
                        )
                        drawRect(
                            color = Color.Black.copy(alpha = 0.72f),
                            topLeft = Offset(0f, h - barH),
                            size = androidx.compose.ui.geometry.Size(w, barH)
                        )

                        // Neon graded glow on Side B
                        drawCircle(
                            color = NeonMagenta.copy(alpha = 0.35f),
                            radius = minOf(w, h) * 0.28f,
                            center = Offset(w * 0.65f, h * 0.5f)
                        )
                        drawCircle(
                            color = NeonCyan.copy(alpha = 0.30f),
                            radius = minOf(w, h) * 0.22f,
                            center = Offset(w * 0.35f, h * 0.5f)
                        )

                        // A/B Wipe Divider Line
                        drawLine(
                            color = NeonLime,
                            start = Offset(splitX, 0f),
                            end = Offset(splitX, h),
                            strokeWidth = 4f
                        )
                    }

                    // Side A & Side B Labels
                    Text(
                        text = "SIDE A: RAW INPUT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .background(CyberBackground.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )

                    Text(
                        text = "SIDE B: FORGED WITH AI (${(abSplitRatio * 100).toInt()}% WIPE)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonLime,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .background(CyberBackground.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                            .border(1.dp, NeonLime, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )

                    // PiP Preview Box inside the Cinema Viewer when active
                    if (isPipActive) {
                        val pipAlign = when (pipPlacement) {
                            "Top-Left" -> Alignment.TopStart
                            "Bottom-Left" -> Alignment.BottomStart
                            "Bottom-Right" -> Alignment.BottomEnd
                            else -> Alignment.BottomEnd
                        }
                        Box(
                            modifier = Modifier
                                .align(pipAlign)
                                .padding(12.dp)
                                .width(110.dp)
                                .height(54.dp)
                                .background(CyberSurface.copy(alpha = 0.88f), RoundedCornerShape(8.dp))
                                .border(1.5.dp, NeonMagenta, RoundedCornerShape(8.dp))
                                .padding(6.dp)
                                .testTag("editor_pip_live_overlay_box"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "PiP Track 2\n$pipPlacement • ${pipScalePct.toInt()}% ($pipBlendMode)",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonMagenta,
                                lineHeight = 11.sp
                            )
                        }
                    }

                    // Bottom SMPTE & Aspect Watermark
                    Text(
                        text = "$selectedAspectMode • SMPTE ${formatSmpteTimecode(currentFrameIndex, activeFps)} • Made By AiForge",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .background(CyberBackground.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // A/B Split Wipe Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "A/B Split Wipe: ${(abSplitRatio * 100).toInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonLime
                    )
                    Slider(
                        value = abSplitRatio,
                        onValueChange = { abSplitRatio = it },
                        valueRange = 0.05f..0.95f,
                        colors = SliderDefaults.colors(thumbColor = NeonLime, activeTrackColor = NeonLime),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_ab_split_slider")
                    )
                }
            }
        }

        // Card 2: Frame-by-Frame Precision Jog Wheel Scrubber & Cubic-Bezier Keyframe Curve Editor
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_jog_wheel_and_keyframe_card"),
            colors = CardDefaults.cardColors(containerColor = CyberSurface.copy(alpha = 0.78f)),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(2.5.dp, NeonAmber)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Timeline, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "FRAME-BY-FRAME JOG WHEEL & KEYFRAME CURVES",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = NeonAmber
                        )
                    }

                    Text(
                        text = formatSmpteTimecode(currentFrameIndex, activeFps),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .background(CyberBackground, RoundedCornerShape(6.dp))
                            .border(1.dp, NeonCyan, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("editor_smpte_timecode_badge")
                    )
                }

                // Frame-by-Frame Jog Step Buttons (-10f, -1f, +1f, +10f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            currentFrameIndex = (currentFrameIndex - 10).coerceIn(0, totalFrames)
                        },
                        border = BorderStroke(1.5.dp, NeonAmber),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("jog_step_minus_10f")
                    ) {
                        Text("-10f", fontSize = 12.sp, fontWeight = FontWeight.Black, color = NeonAmber)
                    }
                    ElevatedButton(
                        onClick = {
                            currentFrameIndex = (currentFrameIndex - 1).coerceIn(0, totalFrames)
                        },
                        colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonAmber, contentColor = CyberBackground),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("jog_step_minus_1f")
                    ) {
                        Text("-1 Frame", fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                    ElevatedButton(
                        onClick = {
                            currentFrameIndex = (currentFrameIndex + 1).coerceIn(0, totalFrames)
                        },
                        colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonAmber, contentColor = CyberBackground),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("jog_step_plus_1f")
                    ) {
                        Text("+1 Frame", fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                    OutlinedButton(
                        onClick = {
                            currentFrameIndex = (currentFrameIndex + 10).coerceIn(0, totalFrames)
                        },
                        border = BorderStroke(1.5.dp, NeonAmber),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("jog_step_plus_10f")
                    ) {
                        Text("+10f", fontSize = 12.sp, fontWeight = FontWeight.Black, color = NeonAmber)
                    }
                }

                // Tactile Jog Wheel Slider
                Slider(
                    value = currentFrameIndex.toFloat(),
                    onValueChange = { currentFrameIndex = it.toInt().coerceIn(0, totalFrames) },
                    valueRange = 0f..totalFrames.toFloat(),
                    colors = SliderDefaults.colors(thumbColor = NeonAmber, activeTrackColor = NeonAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_jog_wheel_slider")
                )

                // Keyframe Property & Curve Presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "S-Curve Cinema",
                        "Ease-In",
                        "Ease-Out",
                        "Linear",
                        "Snap Bounce"
                    ).forEach { curve ->
                        FilterChip(
                            selected = selectedCurvePreset == curve,
                            onClick = { selectedCurvePreset = curve },
                            label = { Text(curve, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonAmber,
                                selectedLabelColor = CyberBackground,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("editor_curve_preset_${curve.replace(" ", "_")}")
                        )
                    }
                }

                // Cubic-Bezier Curve Graph Preview + Add Keyframe Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberBackground)
                            .border(1.dp, NeonAmber, RoundedCornerShape(8.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val path = Path().apply {
                                moveTo(12f, h - 12f)
                                when (selectedCurvePreset) {
                                    "Ease-In" -> cubicTo(w * 0.65f, h - 10f, w * 0.85f, h * 0.4f, w - 12f, 12f)
                                    "Ease-Out" -> cubicTo(w * 0.15f, h * 0.2f, w * 0.35f, 12f, w - 12f, 12f)
                                    "Linear" -> lineTo(w - 12f, 12f)
                                    else -> cubicTo(w * 0.45f, h - 12f, w * 0.55f, 12f, w - 12f, 12f)
                                }
                            }
                            drawPath(path = path, color = NeonAmber, style = Stroke(width = 3.5f))
                        }
                        Text(
                            text = "$selectedKeyframeTarget • $selectedCurvePreset (${activeKeyframes.size} KF)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonAmber,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                        )
                    }

                    ElevatedButton(
                        onClick = {
                            val tc = formatSmpteTimecode(currentFrameIndex, activeFps)
                            activeKeyframes.add(0, "$tc • $selectedKeyframeTarget ($selectedCurvePreset)")
                            onShowSnackbar("Added Keyframe at $tc ($selectedCurvePreset) • Forged With Ai")
                        },
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = NeonAmber,
                            contentColor = CyberBackground
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .testTag("editor_add_keyframe_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Keyframe", fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        // Card 3: Multi-Track Picture-in-Picture (PiP) Mixer & 10-Band Audio Spectrum Equalizer
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_pip_mixer_and_audio_eq_card"),
            colors = CardDefaults.cardColors(containerColor = CyberSurface.copy(alpha = 0.78f)),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(2.5.dp, NeonMagenta)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PictureInPicture, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "MULTI-TRACK PiP MIXER & 10-BAND AUDIO SPECTRUM EQ",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonMagenta
                    )
                }

                // Multi-Track PiP Placement & Blend Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Top-Right", "Bottom-Right", "Top-Left", "Bottom-Left").forEach { pos ->
                        FilterChip(
                            selected = pipPlacement == pos,
                            onClick = {
                                pipPlacement = pos
                                isPipActive = true
                            },
                            label = { Text("PiP: $pos", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonMagenta,
                                selectedLabelColor = Color.White,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("editor_pip_pos_${pos.replace("-", "_")}")
                        )
                    }
                    listOf("Screen", "Overlay", "Add Neon", "Normal").forEach { blend ->
                        FilterChip(
                            selected = pipBlendMode == blend,
                            onClick = { pipBlendMode = blend },
                            label = { Text("Blend: $blend", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonViolet,
                                selectedLabelColor = Color.White,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // 10-Band Audio Spectrum Equalizer Bars
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_audio_spectrum_eq_visualizer"),
                    colors = CardDefaults.cardColors(containerColor = CyberBackground.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NeonLime)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Equalizer, contentDescription = null, tint = NeonLime, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "10-BAND SPECTRUM EQ • $selectedEqPreset",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = NeonLime
                                )
                            }
                            Text(
                                text = "Voice +${String.format("%.1f", eqVoiceBoostDb)}dB • Sub +${String.format("%.1f", eqSubBassDb)}dB",
                                fontSize = 10.sp,
                                color = NeonCyan,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            eqBands.forEach { (freq, level) ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(14.dp)
                                            .fillMaxHeight(level.coerceIn(0.2f, 0.95f))
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                            .background(if (level > 0.8f) NeonLime else NeonCyan)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(freq, fontSize = 8.sp, color = TextSecondary, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ElevatedButton(
                        onClick = {
                            isPipActive = true
                            onShowSnackbar("Applied Multi-Track PiP ($pipPlacement • ${pipScalePct.toInt()}% • $pipBlendMode) • Made By AiForge • Made With AiForge • Use With AiForge")
                        },
                        colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonMagenta, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("editor_apply_pip_button")
                    ) {
                        Text("Apply PiP Mixer", fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }

                    ElevatedButton(
                        onClick = {
                            selectedEqPreset = "AI Voice Isolation + -14 LUFS Master"
                            onShowSnackbar("Applied 10-Band Audio Spectrum EQ & -14 LUFS Broadcast Mastering • Made By AiForge • Made With AiForge • Use With AiForge")
                        },
                        colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonLime, contentColor = CyberBackground),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("editor_apply_audio_eq_button")
                    ) {
                        Text("Apply 10-Band EQ", fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
