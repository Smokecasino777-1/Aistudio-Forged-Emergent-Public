package com.example.studio

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.example.ai.FlowMusicEngine
import com.example.ai.LyriaLiveMusicEngine
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import com.example.ui.components.VideoPlayerView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiEnginePowerHubSheet
import com.example.ai.AiProviderManager
import com.example.ai.AiRoutingMode
import com.example.ai.GeminiForgeEngine
import com.example.audio.ImmersiveAudioManager
import com.example.billing.DigitalGoodActionType
import com.example.billing.PreFlightCreditConfirmationDialog
import com.example.billing.TokenCostQuote
import com.example.billing.TokenPricingEngine
import com.example.create.CreateMode
import com.example.data.AllowanceManager
import com.example.data.UsageGuard
import com.example.data.local.CreationDatabase
import kotlinx.coroutines.CancellationException
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.components.GlowingPulseCreateButton
import com.example.ui.components.LocalNavigateWorkflowNext
import com.example.ui.components.WorkflowNextStageFooterButton
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import androidx.compose.ui.draw.scale
import com.example.ui.components.AnimatedCyberButton
import com.example.ui.theme.ChatInputBoxSurface
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.components.EdgeGlowCard
import com.example.ui.components.HoverableCyberTab
import kotlinx.coroutines.launch

data class StudioTemplate(
    val id: String,
    val title: String,
    val description: String,
    val targetScreenLabel: String,
    val durationLabel: String,
    val durationSeconds: Int,
    val mode: CreateMode,
    val prompt: String,
    val params: String,
    val accentColor: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiStudioScreen(
    onNavigateToLibrary: () -> Unit = {},
    onNavigateToVideoEditor: () -> Unit = {},
    onNavigateTo3DViewer: () -> Unit = {},
    isMasterAdmin: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val dao = remember { CreationDatabase.getDatabase(context).creationDao() }

    var selectedStudioTab by remember { mutableIntStateOf(0) }

    // Video Studio state (capped at 30s longest initial gen; extendable in Video Editor!)
    var videoPrompt by remember { mutableStateOf("Cyberpunk city neon highway music video with flying vehicles and pulsing synthwave lights") }
    var selectedAspectRatio by remember { mutableStateOf("21:9 (Ultrawide TV)") }
    var videoDurationSeconds by remember { mutableIntStateOf(30) } // Default 30s max initial gen!
    var cameraMotion by remember { mutableStateOf("Cinematic Orbit") }

    // Music Composition Studio & Flow Music state
    var musicPrompt by remember { mutableStateOf("Darksynth heavy bassline with pulsing arpeggiators and cyberpunk brass lead") }
    var selectedGenre by remember { mutableStateOf("Synthwave") }
    var selectedMood by remember { mutableStateOf("Energetic") }
    var musicDurationLabel by remember { mutableStateOf("30s (Max Gen)") }
    var musicTempoBpm by remember { mutableFloatStateOf(128f) }
    var activeStems by remember { mutableStateOf(FlowMusicEngine.getDefaultStems()) }
    var selectedFlowScale by remember { mutableStateOf(FlowMusicEngine.CYBER_MINOR) }
    var flowLyrics by remember { mutableStateOf<List<FlowMusicEngine.FlowLyricBar>>(emptyList()) }
    var isFlowMusicSyncEnabled by remember { mutableStateOf(true) }
    var flowAudioReactiveVfx by remember { mutableStateOf("Neon Waveform Pulse") }
    var isLyriaLiveMode by remember { mutableStateOf(false) }
    var selectedLyriaModel by remember { mutableStateOf(LyriaLiveMusicEngine.MODEL_CLIP_PREVIEW) }
    val lyriaState by LyriaLiveMusicEngine.state.collectAsStateWithLifecycle()
    
    // Tactile Sound Effects Manager
    val playTouchSound = { ImmersiveAudioManager.playClickSound() }
    val playSuccess = { ImmersiveAudioManager.playSuccessSound() }

    var isRenderingStudioItem by remember { mutableStateOf(false) }
    var studioRenderMessage by remember { mutableStateOf<String?>(null) }
    var studioErrorMessage by remember { mutableStateOf<String?>(null) }
    var lastRenderedVideoPath by remember { mutableStateOf<String?>(null) }
    var lastRenderedAudioPath by remember { mutableStateOf<String?>(null) }
    var showStudioPowerHub by remember { mutableStateOf(false) }
    var pendingStudioQuote by remember { mutableStateOf<TokenCostQuote?>(null) }
    var pendingStudioAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val aiProviderManager = remember(context) { AiProviderManager.getInstance(context) }
    val aiEngineState by aiProviderManager.engineState.collectAsState()

    val templates = remember {
        listOf(
            StudioTemplate(
                id = "tpl_cyber_tv",
                title = "Cyberpunk Night Drive 30s Music Video",
                description = "21:9 Ultrawide TV, 30s max initial gen video (extendable in Video Editor), Flow Music synced",
                targetScreenLabel = "21:9 TV / Cinema",
                durationLabel = "30s (Max Gen)",
                durationSeconds = 30,
                mode = CreateMode.VIDEOS,
                prompt = "High-speed synthwave night drive through futuristic Tokyo, 21:9, anamorphic flare, synced to 128BPM Flow Music",
                params = "Aspect: 21:9 | Duration: 30s | Made By AiForge",
                accentColor = NeonAmber
            ),
            StudioTemplate(
                id = "tpl_lyria_live",
                title = "Studio Live Real-time Music Stream",
                description = "Interactive real-time music generation with weighted prompts and studio audio synthesis",
                targetScreenLabel = "Real-time Audio",
                durationLabel = "30s Live",
                durationSeconds = 30,
                mode = CreateMode.MUSIC,
                prompt = "Minimal techno with dark atmospheric textures and resonant filter sweeps",
                params = "Mode: Studio Real-time | Made With AiForge",
                accentColor = NeonCyan
            ),
            StudioTemplate(
                id = "tpl_mobile_shorts",
                title = "Vertical Phone Reel 15s Music Video",
                description = "9:16 Vertical Phone, 15s viral TikTok/Reel synced to rhythmic Flow Music bass drops",
                targetScreenLabel = "9:16 Phone",
                durationLabel = "15s Reel",
                durationSeconds = 15,
                mode = CreateMode.VIDEOS,
                prompt = "Energetic cyber fashion avatar dancing in neon strobe environment, synced to heavy 808 Flow Music",
                params = "Aspect: 9:16 | Duration: 15s | Beat-Sync: Active",
                accentColor = NeonMagenta
            ),
            StudioTemplate(
                id = "tpl_5min_song",
                title = "30s Flow Music Composition",
                description = "30s multi-stem synthesis, 128 BPM dark synth bassline with epic cinematic chorus",
                targetScreenLabel = "Audio Hi-Res",
                durationLabel = "30s (Max Gen)",
                durationSeconds = 30,
                mode = CreateMode.MUSIC,
                prompt = "Full cinematic synthwave track with layered stems, arpeggiated leads and deep sub-bass",
                params = "Genre: Synthwave | 128 BPM | Use With AiForge",
                accentColor = NeonLime
            ),
            StudioTemplate(
                id = "tpl_wan2_2_space",
                title = "AiForge Cinema 30s Video Preset",
                description = "High-definition Text & Image-to-Video generation pipeline • Made By AiForge • Made With AiForge • Use With AiForge",
                targetScreenLabel = "720p / 4K Cinema",
                durationLabel = "30s (Max Gen)",
                durationSeconds = 30,
                mode = CreateMode.VIDEOS,
                prompt = "A cat and a dog baking a cake together in a cozy glowing cyberpunk kitchen, sunlight streaming through the window",
                params = "Made By AiForge • Made With AiForge • Use With AiForge",
                accentColor = NeonViolet
            )
        )
    }

    val navigateWorkflowNext = LocalNavigateWorkflowNext.current

    AnimatedCyberBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Movie,
                            contentDescription = null,
                            tint = NeonAmber,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AiForge Studio",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontFamily = FontFamily.Default
                        )
                    }
                    Text(
                        text = "Cinematic Video & Music Studio • Made By AiForge • Made With AiForge • Use With AiForge",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        maxLines = 2
                    )
                }
            }

            // Customer Tab Navigation Row (Video Studio & Music only — Agents, Environments & Wire-to-Air Proof locked in Owner Admin Console)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_tabs_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HoverableCyberTab(
                        label = "Video Studio",
                        selected = selectedStudioTab == 0,
                        onClick = {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            selectedStudioTab = 0
                        },
                        icon = Icons.Default.Videocam,
                        accentColor = NeonAmber,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("studio_tab_video")
                    )
                    HoverableCyberTab(
                        label = "Music",
                        selected = selectedStudioTab == 1,
                        onClick = {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            selectedStudioTab = 1
                        },
                        icon = Icons.Default.MusicNote,
                        accentColor = NeonMagenta,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("studio_tab_music")
                    )
                    HoverableCyberTab(
                        label = "Timeline Editor",
                        selected = false,
                        onClick = onNavigateToVideoEditor,
                        icon = Icons.Default.Movie,
                        accentColor = NeonCyan,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("studio_open_video_editor_button")
                    )
                    HoverableCyberTab(
                        label = "3D Print Studio",
                        selected = false,
                        onClick = onNavigateTo3DViewer,
                        icon = Icons.Default.Palette,
                        accentColor = NeonViolet,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("studio_open_3d_viewer_button")
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(24.dp)
                        .height(48.dp)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberBackground.copy(alpha = 0.85f))))
                )
            }

            // LIVE TEMPLATES SECTION (Compact Horizontal Carousel to eliminate vertical scroll clutter)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Creative Templates", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeonAmber, fontFamily = FontFamily.Default)
                Text("${templates.size} Presets", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonCyan, fontFamily = FontFamily.Default)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                templates.forEach { template ->
                    EdgeGlowCard(
                        modifier = Modifier
                            .width(290.dp)
                            .testTag("template_${template.id}"),
                        glowColor = template.accentColor,
                        secondaryGlowColor = NeonCyan,
                        backgroundAlpha = 0.52f,
                        onClick = {
                            if (template.mode == CreateMode.VIDEOS) {
                                videoPrompt = template.prompt
                                selectedStudioTab = 0
                            } else {
                                musicPrompt = template.prompt
                                selectedStudioTab = 1
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // LIVE PREVIEW ANIMATION BOX
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CyberBackground.copy(alpha = 0.8f))
                                    .border(1.dp, template.accentColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                TemplateLivePreview(accentColor = template.accentColor)
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(template.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 2)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(template.description, fontSize = 12.sp, color = TextSecondary, maxLines = 2)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .background(template.accentColor.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(template.durationLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = template.accentColor)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(CyberSurfaceHighlight.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(template.targetScreenLabel, fontSize = 12.sp, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.fillMaxWidth(), thickness = 0.5.dp, color = CyberBorder.copy(alpha = 0.5f))

            // Tab 0: 5-Min Video Studio
            if (selectedStudioTab == 0) {
                EdgeGlowCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cinematic_video_studio_card"),
                    glowColor = NeonAmber,
                    secondaryGlowColor = NeonCyan,
                    backgroundAlpha = 0.58f
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cinematic Video Director",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonAmber,
                                fontFamily = FontFamily.Default,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .background(NeonAmber.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("MAX 30S GEN", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonAmber, fontFamily = FontFamily.Default)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = videoPrompt,
                            onValueChange = { videoPrompt = it },
                            textStyle = TextStyle(fontSize = 16.sp),
                            label = { Text("Describe the video concept (up to 30s initial gen)...", fontSize = 13.sp, color = NeonAmber) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ChatInputBoxSurface,
                                unfocusedContainerColor = ChatInputBoxSurface,
                                focusedTextColor = NeonCyan,
                                unfocusedTextColor = NeonGreen,
                                cursorColor = NeonLime,
                                focusedBorderColor = NeonAmber,
                                unfocusedBorderColor = CyberBorder
                            ),
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_video_prompt_input")
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text("Screen Target & Aspect Ratio Template", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(end = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "9:16 (Vertical Phone)",
                                    "16:9 (Laptop / Desktop)",
                                    "21:9 (Ultrawide TV / Cinema)",
                                    "4:3 (Classic Monitor)"
                                ).forEach { ratio ->
                                    FilterChip(
                                        selected = selectedAspectRatio == ratio,
                                        onClick = { selectedAspectRatio = ratio },
                                        label = { Text(ratio, fontSize = 13.sp, fontFamily = FontFamily.Default) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonAmber,
                                            selectedLabelColor = CyberBackground,
                                            containerColor = CyberSurfaceVariant,
                                            labelColor = TextPrimary
                                        )
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(24.dp)
                                    .height(48.dp)
                                    .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberSurface.copy(alpha = 0.85f))))
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Initial Video Gen Duration", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(end = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    5 to "5s (10 CR)",
                                    15 to "15s (18 CR)",
                                    30 to "30s Max Gen (30 CR)"
                                ).forEach { (dur, label) ->
                                    FilterChip(
                                        selected = videoDurationSeconds == dur,
                                        onClick = { videoDurationSeconds = dur },
                                        label = { Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonAmber,
                                            selectedLabelColor = CyberBackground,
                                            containerColor = CyberSurfaceVariant,
                                            labelColor = TextPrimary
                                        )
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(24.dp)
                                    .height(48.dp)
                                    .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberSurface.copy(alpha = 0.85f))))
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Camera & Motion Style", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(end = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Cinematic Orbit", "Dynamic Drone Push", "Hyperlapse Sweep", "Subtle Ambient").forEach { motion ->
                                    FilterChip(
                                        selected = cameraMotion == motion,
                                        onClick = { cameraMotion = motion },
                                        label = { Text(motion, fontSize = 13.sp, fontFamily = FontFamily.Default) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonCyan,
                                            selectedLabelColor = CyberBackground,
                                            containerColor = CyberSurfaceVariant,
                                            labelColor = TextPrimary
                                        )
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(24.dp)
                                    .height(48.dp)
                                    .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberSurface.copy(alpha = 0.85f))))
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Google Flow Music Audio & Beat Sync Section
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("flow_music_sync_card"),
                            colors = CardDefaults.cardColors(containerColor = CyberSurfaceHighlight.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Flow Music Beat-Sync", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeonAmber, fontFamily = FontFamily.Default)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (isFlowMusicSyncEnabled)
                                                "${musicTempoBpm.toInt()} BPM • ${60000 / musicTempoBpm.toInt().coerceAtLeast(1)}ms beat pulse"
                                            else "Standard cinematic pacing",
                                            fontSize = 12.sp,
                                            color = TextSecondary,
                                            fontFamily = FontFamily.Default
                                        )
                                    }
                                    Switch(
                                        checked = isFlowMusicSyncEnabled,
                                        onCheckedChange = {
                                            isFlowMusicSyncEnabled = it
                                            playTouchSound()
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = NeonAmber,
                                            checkedTrackColor = NeonAmber.copy(alpha = 0.35f),
                                            uncheckedThumbColor = TextMuted,
                                            uncheckedTrackColor = CyberSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("flow_sync_toggle")
                                    )
                                }

                                if (isFlowMusicSyncEnabled) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Audio-Reactive Video VFX", fontSize = 13.sp, color = TextMuted)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                                .padding(end = 24.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(
                                                "Neon Waveform Pulse",
                                                "Cyber Grid Horizon Shift",
                                                "Particle Flare Shockwave",
                                                "Chromatic Distortion",
                                                "BPM Lighting Flash"
                                            ).forEach { vfx ->
                                                FilterChip(
                                                    selected = flowAudioReactiveVfx == vfx,
                                                    onClick = {
                                                        flowAudioReactiveVfx = vfx
                                                        playTouchSound()
                                                    },
                                                    label = { Text(vfx, fontSize = 12.sp, fontFamily = FontFamily.Default) },
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = NeonAmber,
                                                        selectedLabelColor = CyberBackground,
                                                        containerColor = CyberSurfaceVariant,
                                                        labelColor = TextPrimary
                                                    )
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .width(24.dp)
                                                .height(48.dp)
                                                .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberSurfaceHighlight.copy(alpha = 0.85f))))
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // MUSIC VIDEO STUDIO SECTION
                        Text("Music Video Flow Studio", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeonMagenta, fontFamily = FontFamily.Default)
                        Spacer(modifier = Modifier.height(8.dp))
                        EdgeGlowCard(
                            modifier = Modifier.fillMaxWidth().testTag("music_video_flow_card"),
                            glowColor = NeonMagenta,
                            secondaryGlowColor = NeonCyan,
                            backgroundAlpha = 0.45f
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Prompt-to-Video Flow Score", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Links AI music composition with visual camera cues & beat-aligned cuts.", fontSize = 13.sp, color = TextSecondary)

                                Spacer(modifier = Modifier.height(14.dp))

                                AnimatedCyberButton(
                                    text = "SYNTHESIZE MUSIC VIDEO (25 CR)",
                                    accentColor = NeonMagenta,
                                    onClick = {
                                        playTouchSound()
                                        val quote = TokenPricingEngine.calculateQuote(
                                            context = context,
                                            actionType = DigitalGoodActionType.STUDIO_LONG_VIDEO,
                                            durationSeconds = 60,
                                            customDescription = "1-Min Music Video Flow Synthesis"
                                        )
                                        val runMusicVideoSynth = {
                                            isRenderingStudioItem = true
                                            studioErrorMessage = null
                                            scope.launch {
                                                try {
                                                    val res = GeminiForgeEngine.generateCreation(
                                                        context = context,
                                                        mode = CreateMode.VIDEOS,
                                                        prompt = "Music Video: $videoPrompt",
                                                        paramsDescription = "FlowSync: $selectedGenre @ ${musicTempoBpm.toInt()}BPM | AudioReactive: $flowAudioReactiveVfx"
                                                    )
                                                    UsageGuard.recordCompletedAiGeneration(
                                                        context = context,
                                                        allowanceManager = AllowanceManager(context),
                                                        modeLabel = "Studio Music Video",
                                                        promptSummary = videoPrompt,
                                                        modelUsed = res.usedLiveGeminiModel,
                                                        consumeCredit = false
                                                    )
                                                    dao.insertCreation(res.creation)
                                                    lastRenderedVideoPath = res.creation.localFilePath
                                                    studioRenderMessage = "Music Video Flow Complete • ${res.creation.title} (${res.usedLiveGeminiModel})"
                                                    playSuccess()
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (e: Exception) {
                                                    val err = e.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                                                        ?: e.localizedMessage?.takeIf { it.isNotBlank() }
                                                        ?: e.message?.takeIf { it.isNotBlank() }
                                                        ?: "Music video synthesis failed"
                                                    studioErrorMessage = err
                                                    snackbarHostState.showSnackbar(err)
                                                } finally {
                                                    isRenderingStudioItem = false
                                                }
                                            }
                                        }
                                        if (quote.isAdminExempt) {
                                            runMusicVideoSynth()
                                        } else {
                                            pendingStudioQuote = quote
                                            pendingStudioAction = { runMusicVideoSynth() }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("studio_synthesize_music_video_button")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        val currentVideoQuote = remember(videoDurationSeconds) {
                            TokenPricingEngine.calculateQuote(
                                context = context,
                                actionType = DigitalGoodActionType.STUDIO_LONG_VIDEO,
                                durationSeconds = videoDurationSeconds,
                                customDescription = "${videoDurationSeconds}s Studio Music Video ($selectedAspectRatio)"
                            )
                        }

                        GlowingPulseCreateButton(
                            text = "SYNTHESIZE ${videoDurationSeconds}S VIDEO (${if (currentVideoQuote.isAdminExempt) "0 CR ADMIN" else "${currentVideoQuote.finalCreditCost} CREDITS"})",
                            isGenerating = isRenderingStudioItem,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("studio_synthesize_video_button"),
                            onClick = {
                                if (isRenderingStudioItem) return@GlowingPulseCreateButton
                                val quote = TokenPricingEngine.calculateQuote(
                                    context = context,
                                    actionType = DigitalGoodActionType.STUDIO_LONG_VIDEO,
                                    durationSeconds = videoDurationSeconds.coerceAtMost(30),
                                    customDescription = "${videoDurationSeconds.coerceAtMost(30)}s Studio Music Video ($selectedAspectRatio)"
                                )
                                val runStudioVideo = {
                                    isRenderingStudioItem = true
                                    studioErrorMessage = null
                                    scope.launch {
                                        try {
                                            val syncNote = if (isFlowMusicSyncEnabled) " | AudioSync: FlowMusic ${musicTempoBpm.toInt()}BPM ($flowAudioReactiveVfx)" else ""
                                            val params = "Aspect: ${selectedAspectRatio.split(" ")[0]} | Duration: ${videoDurationSeconds.coerceAtMost(30)}s | Motion: $cameraMotion$syncNote"
                                            val res = GeminiForgeEngine.generateCreation(
                                                context = context,
                                                mode = CreateMode.VIDEOS,
                                                prompt = videoPrompt,
                                                paramsDescription = params
                                            )
                                            UsageGuard.recordCompletedAiGeneration(
                                                context = context,
                                                allowanceManager = AllowanceManager(context),
                                                modeLabel = "Studio Video",
                                                promptSummary = videoPrompt,
                                                modelUsed = res.usedLiveGeminiModel,
                                                consumeCredit = false
                                            )
                                            dao.insertCreation(res.creation)
                                            lastRenderedVideoPath = res.creation.localFilePath
                                            studioRenderMessage = "Created by AiForge • ${res.creation.title} (${res.usedLiveGeminiModel})"
                                            playSuccess()
                                            snackbarHostState.showSnackbar("Studio video rendered! Open Video Editor to extend +5s/+15s/+30s.")
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            val err = e.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                                                ?: e.localizedMessage?.takeIf { it.isNotBlank() }
                                                ?: e.message?.takeIf { it.isNotBlank() }
                                                ?: "Studio video generation failed"
                                            studioErrorMessage = err
                                            snackbarHostState.showSnackbar(err)
                                        } finally {
                                            isRenderingStudioItem = false
                                        }
                                    }
                                }
                                if (quote.isAdminExempt) {
                                    runStudioVideo()
                                } else {
                                    pendingStudioQuote = quote
                                    pendingStudioAction = { runStudioVideo() }
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        ElevatedButton(
                            onClick = {
                                playTouchSound()
                                onNavigateToVideoEditor()
                            },
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = NeonViolet,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("studio_open_full_video_editor_button")
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Open Full Video Editor (+5s / +15s / +30s)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            // Tab 1: AiForge Music Studio
            if (selectedStudioTab == 1) {
                EdgeGlowCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("music_composition_studio_card"),
                    glowColor = NeonMagenta,
                    secondaryGlowColor = NeonCyan,
                    backgroundAlpha = 0.58f
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AiForge Music Studio", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NeonMagenta, fontFamily = FontFamily.Default)
                            }

                            // Studio Live Real-time Mode Toggle
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("LIVE STUDIO", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isLyriaLiveMode) NeonCyan else TextMuted, fontFamily = FontFamily.Default)
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = isLyriaLiveMode,
                                    onCheckedChange = {
                                        isLyriaLiveMode = it
                                        if (!it) LyriaLiveMusicEngine.stop()
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = NeonCyan,
                                        checkedTrackColor = NeonCyan.copy(alpha = 0.3f),
                                        uncheckedThumbColor = TextMuted,
                                        uncheckedTrackColor = CyberSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("lyria_live_toggle")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isLyriaLiveMode) "Real-time interactive music stream • Made By AiForge • Made With AiForge • Use With AiForge"
                            else "Multi-stem synth generation & procedural 16-bit PCM WAV composition • Made By AiForge",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )

                        if (isLyriaLiveMode) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = CyberSurfaceHighlight.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                                .padding(end = 24.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilterChip(
                                                selected = selectedLyriaModel == LyriaLiveMusicEngine.MODEL_CLIP_PREVIEW,
                                                onClick = { selectedLyriaModel = LyriaLiveMusicEngine.MODEL_CLIP_PREVIEW },
                                                label = { Text("Studio Clip (<=30s)", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = NeonCyan,
                                                    selectedLabelColor = CyberBackground,
                                                    containerColor = CyberSurfaceVariant,
                                                    labelColor = TextPrimary
                                                )
                                            )
                                            FilterChip(
                                                selected = selectedLyriaModel == LyriaLiveMusicEngine.MODEL_PRO_PREVIEW,
                                                onClick = { selectedLyriaModel = LyriaLiveMusicEngine.MODEL_PRO_PREVIEW },
                                                label = { Text("Studio Pro (Full Track)", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = NeonMagenta,
                                                    selectedLabelColor = CyberBackground,
                                                    containerColor = CyberSurfaceVariant,
                                                    labelColor = TextPrimary
                                                )
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .width(24.dp)
                                                .height(48.dp)
                                                .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberSurfaceHighlight.copy(alpha = 0.85f))))
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("AIFORGE MUSIC • Made By AiForge • Made With AiForge • Use With AiForge", fontSize = 12.sp, color = TextMuted)
                                            Text(
                                                text = when (lyriaState) {
                                                    is LyriaLiveMusicEngine.LyriaState.Idle -> "DISCONNECTED"
                                                    is LyriaLiveMusicEngine.LyriaState.Connecting -> "CONNECTING..."
                                                    is LyriaLiveMusicEngine.LyriaState.Connected -> "LIVE • READY"
                                                    is LyriaLiveMusicEngine.LyriaState.Playing -> "LIVE • STREAMING MUSIC"
                                                    is LyriaLiveMusicEngine.LyriaState.Error -> "STATUS: Reconnecting..."
                                                },
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = when (lyriaState) {
                                                    is LyriaLiveMusicEngine.LyriaState.Connected, is LyriaLiveMusicEngine.LyriaState.Playing -> NeonCyan
                                                    is LyriaLiveMusicEngine.LyriaState.Error -> NeonRed
                                                    else -> TextPrimary
                                                }
                                            )
                                        }

                                        if (lyriaState is LyriaLiveMusicEngine.LyriaState.Idle || lyriaState is LyriaLiveMusicEngine.LyriaState.Error) {
                                            AnimatedCyberButton(
                                                text = "CONNECT",
                                                onClick = {
                                                    ImmersiveAudioManager.playSweepSound()
                                                    LyriaLiveMusicEngine.connect(context, selectedLyriaModel)
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        } else if (lyriaState is LyriaLiveMusicEngine.LyriaState.Connected) {
                                            ElevatedButton(
                                                onClick = {
                                                    scope.launch {
                                                        ImmersiveAudioManager.playSuccessSound()
                                                        LyriaLiveMusicEngine.setWeightedPrompts(listOf(LyriaLiveMusicEngine.WeightedPrompt(musicPrompt, 1.0f)))
                                                        LyriaLiveMusicEngine.setMusicGenerationConfig(LyriaLiveMusicEngine.LiveMusicGenerationConfig(bpm = musicTempoBpm.toInt()))
                                                        LyriaLiveMusicEngine.play()
                                                    }
                                                },
                                                colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonCyan, contentColor = CyberBackground),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("PLAY LIVE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        } else if (lyriaState is LyriaLiveMusicEngine.LyriaState.Playing) {
                                            OutlinedButton(
                                                onClick = {
                                                    playTouchSound()
                                                    LyriaLiveMusicEngine.stop()
                                                },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
                                                border = BorderStroke(1.dp, NeonRed),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("STOP", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = musicPrompt,
                            onValueChange = { musicPrompt = it },
                            textStyle = TextStyle(fontSize = 16.sp),
                            label = { Text("Describe melodic synth stems, basslines or instruments...", fontSize = 13.sp, color = NeonMagenta) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ChatInputBoxSurface,
                                unfocusedContainerColor = ChatInputBoxSurface,
                                focusedTextColor = NeonCyan,
                                unfocusedTextColor = NeonGreen,
                                cursorColor = NeonLime,
                                focusedBorderColor = NeonMagenta,
                                unfocusedBorderColor = CyberBorder
                            ),
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text("Genre & Flow Style", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(end = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Synthwave", "Cyberpunk", "Lo-Fi Beats", "Cinematic Orchestral", "Dark Electro", "Ambient Chill").forEach { g ->
                                    FilterChip(
                                        selected = selectedGenre == g,
                                        onClick = { selectedGenre = g },
                                        label = { Text(g, fontSize = 13.sp, fontFamily = FontFamily.Default) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonMagenta,
                                            selectedLabelColor = CyberBackground,
                                            containerColor = CyberSurfaceVariant,
                                            labelColor = TextPrimary
                                        )
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(24.dp)
                                    .height(48.dp)
                                    .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberSurface.copy(alpha = 0.85f))))
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Musical Scale & Key Signature", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(end = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FlowMusicEngine.ALL_SCALES.forEach { scale ->
                                    val isSelected = selectedFlowScale.name == scale.name
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedFlowScale = scale },
                                        label = { Text(scale.name, fontSize = 13.sp, fontFamily = FontFamily.Default) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonCyan,
                                            selectedLabelColor = CyberBackground,
                                            containerColor = CyberSurfaceVariant,
                                            labelColor = TextPrimary
                                        )
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(24.dp)
                                    .height(48.dp)
                                    .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberSurface.copy(alpha = 0.85f))))
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Multi-Track Audio Stems (WAV Synthesis)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(end = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                activeStems.forEachIndexed { index, stem ->
                                    FilterChip(
                                        selected = stem.enabled,
                                        onClick = {
                                            activeStems = activeStems.toMutableList().also {
                                                it[index] = stem.copy(enabled = !stem.enabled)
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = "${stem.name} ${if (stem.enabled) "• ON" else "• MUTE"}",
                                                fontSize = 12.sp,
                                                fontWeight = if (stem.enabled) FontWeight.Bold else FontWeight.Normal,
                                                fontFamily = FontFamily.Default
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(android.graphics.Color.parseColor(stem.colorHex)),
                                            selectedLabelColor = CyberBackground,
                                            containerColor = CyberSurfaceVariant,
                                            labelColor = TextMuted
                                        )
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(24.dp)
                                    .height(48.dp)
                                    .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberSurface.copy(alpha = 0.85f))))
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Track Length (Max 30s Initial Gen)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(end = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("5s", "15s", "30s (Max Gen)").forEach { l ->
                                    FilterChip(
                                        selected = musicDurationLabel == l,
                                        onClick = { musicDurationLabel = l },
                                        label = { Text(l, fontSize = 13.sp, fontFamily = FontFamily.Default) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonMagenta,
                                            selectedLabelColor = CyberBackground,
                                            containerColor = CyberSurfaceVariant,
                                            labelColor = TextPrimary
                                        )
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(24.dp)
                                    .height(48.dp)
                                    .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberSurface.copy(alpha = 0.85f))))
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Flow Tempo: ${musicTempoBpm.toInt()} BPM", fontSize = 13.sp, color = TextSecondary, fontFamily = FontFamily.Default)
                            OutlinedButton(
                                onClick = { ImmersiveAudioManager.playSynthPulse() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonMagenta),
                                border = BorderStroke(1.dp, NeonMagenta),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Test Synth Tone", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Slider(
                            value = musicTempoBpm,
                            onValueChange = { musicTempoBpm = it },
                            valueRange = 60f..180f,
                            colors = SliderDefaults.colors(
                                thumbColor = NeonMagenta,
                                activeTrackColor = NeonMagenta,
                                inactiveTrackColor = CyberSurfaceHighlight
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Flow Lyrics & Cadence Generator
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CyberSurfaceHighlight.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Flow Lyrics & Cadence", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeonViolet, fontFamily = FontFamily.Default)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            ImmersiveAudioManager.playClickSound()
                                            val quote = TokenPricingEngine.calculateQuote(
                                                context = context,
                                                actionType = DigitalGoodActionType.CHAT_PROMPT,
                                                customDescription = "Flow Lyrics & Cadence ($selectedGenre)"
                                            )
                                            val runLyrics = {
                                                flowLyrics = FlowMusicEngine.generateFlowLyrics(
                                                    prompt = musicPrompt,
                                                    genre = selectedGenre,
                                                    bpm = musicTempoBpm.toInt()
                                                )
                                                UsageGuard.recordCompletedAiGeneration(
                                                    context = context,
                                                    allowanceManager = AllowanceManager(context),
                                                    modeLabel = "Studio Flow Lyrics",
                                                    promptSummary = musicPrompt,
                                                    modelUsed = "gemini-flash-latest",
                                                    consumeCredit = false
                                                )
                                                studioRenderMessage = "Flow Lyrics Generated • ${flowLyrics.size} Bars"
                                            }
                                            if (quote.isAdminExempt) {
                                                runLyrics()
                                            } else {
                                                pendingStudioQuote = quote
                                                pendingStudioAction = { runLyrics() }
                                            }
                                        },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonViolet),
                                        border = BorderStroke(1.dp, NeonViolet),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("studio_generate_lyrics_button")
                                    ) {
                                        Text(if (flowLyrics.isEmpty()) "Generate Bars" else "Regenerate", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (flowLyrics.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    flowLyrics.take(4).forEach { bar ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .background(CyberSurface.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                                .padding(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("[${bar.section}] Bar ${bar.barNumber} (${bar.timecode})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                                                Text("${bar.syllables} syll • ${bar.flowVelocity}", fontSize = 12.sp, color = TextSecondary)
                                            }
                                            Text(bar.lyrics, fontSize = 13.sp, color = TextPrimary, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                                            Text("Director cue: ${bar.videoDirectorCue}", fontSize = 12.sp, color = NeonAmber)
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Generate AI lyrics mapped to syllables, rhyme cadence, and video camera cuts.", fontSize = 12.sp, color = TextMuted)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        val musicDurationSecs = remember(musicDurationLabel) {
                            musicDurationLabel.substringBefore("s").toIntOrNull() ?: 300
                        }
                        val currentMusicQuote = remember(musicDurationSecs) {
                            TokenPricingEngine.calculateQuote(
                                context = context,
                                actionType = DigitalGoodActionType.STUDIO_MUSIC_FLOW,
                                durationSeconds = musicDurationSecs,
                                customDescription = "$musicDurationLabel AI Flow Music Track ($selectedGenre)"
                            )
                        }

                        GlowingPulseCreateButton(
                            text = "COMPOSE FLOW TRACK (${if (currentMusicQuote.isAdminExempt) "0 CR ADMIN" else "${currentMusicQuote.finalCreditCost} CREDITS"})",
                            isGenerating = isRenderingStudioItem,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("studio_compose_flow_track_button"),
                            onClick = {
                                if (isRenderingStudioItem) return@GlowingPulseCreateButton
                                val quote = TokenPricingEngine.calculateQuote(
                                    context = context,
                                    actionType = DigitalGoodActionType.STUDIO_MUSIC_FLOW,
                                    durationSeconds = musicDurationSecs,
                                    customDescription = "$musicDurationLabel AI Flow Music Track ($selectedGenre)"
                                )
                                val runMusicCompose = {
                                    isRenderingStudioItem = true
                                    studioErrorMessage = null
                                    scope.launch {
                                        try {
                                            val activeStemsNames = activeStems.filter { it.enabled }.joinToString(", ") { it.name }
                                            val params = "Genre: $selectedGenre | Mood: $selectedMood | ${musicTempoBpm.toInt()} BPM | Scale: ${selectedFlowScale.name} | Stems: $activeStemsNames | Duration: $musicDurationLabel | Model: $selectedLyriaModel"
                                            val res = GeminiForgeEngine.generateCreation(
                                                context = context,
                                                mode = CreateMode.MUSIC,
                                                prompt = musicPrompt,
                                                paramsDescription = params
                                            )
                                            UsageGuard.recordCompletedAiGeneration(
                                                context = context,
                                                allowanceManager = AllowanceManager(context),
                                                modeLabel = "Studio Flow Music",
                                                promptSummary = musicPrompt,
                                                modelUsed = res.usedLiveGeminiModel,
                                                consumeCredit = false
                                            )
                                            dao.insertCreation(res.creation)
                                            lastRenderedAudioPath = res.creation.localFilePath
                                            studioRenderMessage = "Created by AiForge • ${res.creation.title} (${res.usedLiveGeminiModel})"
                                            playSuccess()
                                            snackbarHostState.showSnackbar("Flow Music track composed and saved to library!")
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            val err = e.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                                                ?: e.localizedMessage?.takeIf { it.isNotBlank() }
                                                ?: e.message?.takeIf { it.isNotBlank() }
                                                ?: "Flow Music composition failed"
                                            studioErrorMessage = err
                                            snackbarHostState.showSnackbar(err)
                                        } finally {
                                            isRenderingStudioItem = false
                                        }
                                    }
                                }
                                if (quote.isAdminExempt) {
                                    runMusicCompose()
                                } else {
                                    pendingStudioQuote = quote
                                    pendingStudioAction = { runMusicCompose() }
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Direct Bridge to 5-Min Music Video Director
                        OutlinedButton(
                            onClick = {
                                ImmersiveAudioManager.playClickSound()
                                selectedStudioTab = 0
                                videoPrompt = "Cinematic 5-Minute Music Video synced to $musicPrompt at ${musicTempoBpm.toInt()} BPM (${selectedFlowScale.name}) with dynamic beat drops and neon flares"
                                isFlowMusicSyncEnabled = true
                                scope.launch {
                                    snackbarHostState.showSnackbar("Switched to 5-Min Video Director! Camera cuts locked to Flow Music beat.")
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                            border = BorderStroke(1.dp, NeonCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("bridge_to_music_video_button")
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Direct 5-Min Music Video with This Flow", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                        }
                    }
                }
            }

            if (pendingStudioQuote != null) {
                PreFlightCreditConfirmationDialog(
                    quote = pendingStudioQuote!!,
                    onConfirmProceed = {
                        val action = pendingStudioAction
                        pendingStudioQuote = null
                        pendingStudioAction = null
                        action?.invoke()
                    },
                    onCancel = {
                        pendingStudioQuote = null
                        pendingStudioAction = null
                    }
                )
            }

            // Honest Diagnostic Error Banner
            if (!studioErrorMessage.isNullOrBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_error_banner"),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2D1218)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonAmber)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isMasterAdmin) {
                                "Studio AI Diagnostic (${aiEngineState.routingMode.displayName})"
                            } else {
                                "Studio Generation Issue"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonAmber
                        )
                        Text(
                            text = studioErrorMessage ?: "",
                            fontSize = 12.sp,
                            color = TextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isMasterAdmin) {
                                OutlinedButton(
                                    onClick = {
                                        aiProviderManager.setRoutingMode(AiRoutingMode.LOCAL_ENGINE)
                                        studioErrorMessage = null
                                    },
                                    border = BorderStroke(1.dp, NeonLime),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Use Local Engine", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { showStudioPowerHub = true },
                                    border = BorderStroke(1.dp, NeonCyan),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("AI Power Hub", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { studioErrorMessage = null },
                                    border = BorderStroke(1.dp, CyberBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Dismiss", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Success Confirmation Banner
            if (studioRenderMessage != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberSurfaceHighlight),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonLime)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonLime, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(studioRenderMessage!!, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeonLime)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = onNavigateToLibrary,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                border = BorderStroke(1.dp, NeonCyan),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("View Library", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if ((selectedStudioTab == 0 || selectedStudioTab == 1) && !lastRenderedVideoPath.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            VideoPlayerView(
                                videoUrl = lastRenderedVideoPath ?: "",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, NeonCyan.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
                                showControls = true,
                                autoPlay = false,
                                thumbnailUrl = null
                            )
                        } else if (!lastRenderedAudioPath.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Saved audio file: $lastRenderedAudioPath",
                                fontSize = 12.sp,
                                color = NeonCyan
                            )
                        }
                    }
                }
            }

            LaunchedEffect(isMasterAdmin) {
                if (!isMasterAdmin) {
                    showStudioPowerHub = false
                }
            }

            if (showStudioPowerHub && isMasterAdmin) {
                AiEnginePowerHubSheet(onDismiss = { showStudioPowerHub = false })
            }

            WorkflowNextStageFooterButton(
                currentRouteName = "AI_STUDIO",
                onSelectRoute = navigateWorkflowNext
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
fun TemplateLivePreview(accentColor: Color) {
    val isRobolectric = remember {
        android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            android.os.Build.MODEL.contains("robolectric", ignoreCase = true)
    }
    val phase = if (isRobolectric) {
        0.35f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "template_anim")
        val animatedPhase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = androidx.compose.animation.core.LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        animatedPhase
    }

    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        
        // Draw some animated procedural lines/circles
        for (i in 0..2) {
            val p = (phase + i * 0.33f) % 1f
            val radius = width * 0.4f * p
            drawCircle(
                color = accentColor.copy(alpha = 0.5f * (1f - p)),
                radius = radius,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )
        }
        
        // Horizontal scanline
        val scanY = height * phase
        drawLine(
            color = accentColor.copy(alpha = 0.4f),
            start = androidx.compose.ui.geometry.Offset(0f, scanY),
            end = androidx.compose.ui.geometry.Offset(width, scanY),
            strokeWidth = 1.dp.toPx()
        )
    }
}
