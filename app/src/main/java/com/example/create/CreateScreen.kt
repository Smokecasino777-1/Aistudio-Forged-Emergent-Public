package com.example.create

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.ui.components.GlassCard
import com.example.ui.components.GlowingPulseCreateButton
import com.example.ui.theme.Crimson
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.Ink
import com.example.ui.theme.MatrixGreen
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.BindAiEdgePulseEffect
import com.example.ui.theme.backlitTitleStyle
import java.io.File
import java.util.Locale
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.OutlinedButton
import com.example.about.LegalAgreementGateBanner
import com.example.about.LegalAgreementManager
import com.example.ai.CinemaCameraConfig
import com.example.ai.GeminiForgeEngine
import com.example.ai.GeminiTaskingPlan
import com.example.assistant.AssistantMode
import com.example.audio.ReadAloudManager
import com.example.audio.ReadOutLoudButton
import com.example.audio.rememberReadAloudManager
import com.example.billing.DigitalGoodActionType
import com.example.billing.PreFlightCreditConfirmationDialog
import com.example.billing.TokenCostQuote
import com.example.billing.TokenPricingEngine
import com.example.data.AiForgeDatabase
import com.example.data.AllowanceManager
import com.example.data.CreationEntity
import com.example.data.CreationType
import com.example.data.UsageGuard
import com.example.data.UsageGuardBlockType
import com.example.data.UsageGuardDecision
import com.example.data.UsageGuardUpgradeDialog
import com.example.data.UsageManager
import com.example.data.local.Creation
import com.example.data.local.CreationDatabase
import com.example.data.sync.CloudSyncManager
import com.example.library.CreationMediaExporter
import com.example.limits.LimitsControlSheet
import com.example.limits.MandatoryAccountLockBanner
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.components.AnimatedCyberButton
import com.example.ui.components.LocalNavigateWorkflowNext
import com.example.ui.components.WorkflowNextStageFooterButton
import com.example.ui.theme.ChatInputBoxSurface
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ai.AiEnginePowerHubSheet
import com.example.ai.AiForgeToolsEngine
import com.example.ai.AiProviderManager
import com.example.ai.AiRoutingMode
import com.example.ui.theme.SolidEdgeGlow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class CreateMode(val label: String, val icon: ImageVector) {
    IMAGES("Images", Icons.Default.Image),
    VIDEOS("Videos", Icons.Default.Videocam),
    SPEECH("Speech", Icons.Default.RecordVoiceOver),
    MUSIC("Music + MV", Icons.Default.MusicNote),
    MODELS_3D("3D Models", Icons.Default.ViewInAr),
    AVATARS("Avatars", Icons.Default.AccountCircle),
    CODE_AI("Code AI", Icons.Default.Code)
}

/**
 * Media-only modes shown in the Create Studio.
 * 3D STL, CAD, and 3D Printing live exclusively in the standalone 3D Print Studio tab.
 */
val MEDIA_CREATE_MODES: List<CreateMode> = listOf(
    CreateMode.IMAGES,
    CreateMode.VIDEOS,
    CreateMode.SPEECH,
    CreateMode.MUSIC,
    CreateMode.AVATARS,
    CreateMode.CODE_AI
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScreen(
    allowanceManager: AllowanceManager,
    cloudSyncManager: CloudSyncManager? = null,
    readAloudManager: ReadAloudManager? = null,
    initialPrompt: String = "",
    initialReferenceMedia: String = "",
    onNavigateToAssistantWithCode: () -> Unit,
    onNavigateTo3DViewer: () -> Unit,
    onSendImageTo3DArt: (imagePath: String, prompt: String) -> Unit = { _, _ -> },
    onNavigateToLibrary: () -> Unit,
    onNavigateToVideoEditor: () -> Unit = {},
    onNavigateToCamera: () -> Unit = {},
    onRequestAccountSignIn: () -> Unit = {},
    onRequestLegalDisclaimer: () -> Unit = {},
    onNavigateToUpgradePlan: () -> Unit = {},
    isMasterAdmin: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val allowanceState by allowanceManager.state.collectAsState()
    val legalState by LegalAgreementManager.state.collectAsState()
    val activeReadAloud = readAloudManager ?: rememberReadAloudManager()

    var selectedMode by remember { mutableStateOf(CreateMode.IMAGES) }
    var showTaskingHelpCard by remember { mutableStateOf(false) }
    var showLimitsControlSheet by remember { mutableStateOf(false) }
    var upgradeDialogDecision by remember { mutableStateOf<UsageGuardDecision?>(null) }
    var taskingGoalInput by remember { mutableStateOf("") }
    var isTaskingLoading by remember { mutableStateOf(false) }
    var activeTaskingPlan by remember {
        mutableStateOf<GeminiTaskingPlan?>(
            GeminiTaskingPlan(
                goalTitle = "Quick Start Tasking Plan",
                summarySpokenText = "Tasking Help Plan: Step 1: Sign into your account to unlock your device allowance. Step 2: Select your creation mode such as Images, Videos, Music, or Avatars. Step 3: Enter a descriptive prompt or load a tasking step below. Step 4: Tap Generate and inspect your creation in the Library. For 3D STL and CAD printing, open the dedicated 3D Print tab.",
                steps = listOf(
                    "Verify your account is signed in (1 account per device for the 5 free gens).",
                    "Choose your media mode (Images, Videos, Music, or Avatars).",
                    "Use an enriched creative prompt with lighting and camera details.",
                    "Generate media and export or sequence in Video Editor."
                ),
                suggestedCreatePrompt = "Futuristic cybernetic drone hovering over a neon-lit rain street, volumetric cyan lighting, 8k detail"
            )
        )
    }
    var completedTaskIndices by remember { mutableStateOf(setOf<Int>()) }

    // Form States
    var promptInput by remember { mutableStateOf(initialPrompt) }
    var referenceMediaPath by remember { mutableStateOf(initialReferenceMedia) }

    // When an initialPrompt is passed (e.g. from Assistant), sync it
    LaunchedEffect(initialPrompt) {
        if (initialPrompt.isNotBlank()) {
            promptInput = initialPrompt
        }
    }

    LaunchedEffect(initialReferenceMedia) {
        if (initialReferenceMedia.isNotBlank()) {
            referenceMediaPath = initialReferenceMedia
        }
    }

    // Image options
    var imageAspectRatio by remember { mutableStateOf("16:9") }
    var imageStyle by remember { mutableStateOf("Photorealistic") }

    // Realistic Cinema Mode & Expandable Cinema Camera Controls (Fast 1K default + Pro Cinema 2K/4K toggle)
    var cinemaConfig by remember { mutableStateOf(CinemaCameraConfig()) }
    var cinemaCameraExpanded by remember { mutableStateOf(false) }

    // Video options: 16:9 / 9:16 aspect ratio + 4, 6, or 8 seconds Veo clip duration
    var videoAspectRatio by remember { mutableStateOf("16:9") }
    var videoDurationSeconds by remember { mutableIntStateOf(6) }
    var videoMotion by remember { mutableStateOf("Dynamic") }

    // 3D Model options
    var modelFormat by remember { mutableStateOf("STL") }
    var modelDensity by remember { mutableStateOf("Medium Mesh") }

    // Music options: genre, mood, length, tempo, Lyria 3 tier (`lyria-3-clip-preview` vs `lyria-3-pro-preview`) + optional Music Video mode
    var musicGenre by remember { mutableStateOf("Synthwave") }
    var musicMood by remember { mutableStateOf("Energetic") }
    var musicLength by remember { mutableStateOf("30s") }
    var musicTempoBpm by remember { mutableFloatStateOf(128f) }
    var musicModelTier by remember { mutableStateOf(com.example.ai.LyriaLiveMusicEngine.MODEL_CLIP_PREVIEW) }
    var musicCreateMusicVideo by remember { mutableStateOf(false) }

    // Speech TTS voice option (`gemini-3.1-flash-tts-preview`)
    var speechVoiceName by remember { mutableStateOf(AiForgeToolsEngine.SUPPORTED_TTS_VOICES.first()) }

    // Persisted Prompt History Strip (up to 10 recent prompts)
    val promptHistoryPrefs = remember(context) {
        context.getSharedPreferences("aiforge_create_prompt_history", Context.MODE_PRIVATE)
    }
    var recentPrompts by remember {
        val raw = promptHistoryPrefs.getString("recent_prompts_v1", "") ?: ""
        mutableStateOf(
            raw.split("\n").map { it.trim() }.filter { it.isNotBlank() }.take(10)
        )
    }
    fun recordPromptToHistory(prompt: String) {
        val cleaned = prompt.trim()
        if (cleaned.isBlank()) return
        val updated = (listOf(cleaned) + recentPrompts.filterNot { it.equals(cleaned, ignoreCase = true) }).take(10)
        recentPrompts = updated
        promptHistoryPrefs.edit().putString("recent_prompts_v1", updated.joinToString("\n")).apply()
    }

    // Image Fix vs Recreate action mode when a user uploads a photo
    var photoEditMode by remember { mutableStateOf("FIX") }

    // Voice-to-Prompt (Speak to Create) launcher using system speech recognition
    val speechPromptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                promptInput = if (promptInput.isBlank()) spoken else "${promptInput.trim()} $spoken"
                scope.launch {
                    snackbarHostState.showSnackbar("Voice prompt added: \"$spoken\"")
                }
            }
        }
    }
    val launchVoicePrompt: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak what you want AI to create or fix...")
        }
        val launched = runCatching { speechPromptLauncher.launch(intent) }.isSuccess
        if (!launched) {
            scope.launch {
                snackbarHostState.showSnackbar("Voice input is unavailable on this device. Type your prompt in the box above.")
            }
        }
    }

    // Zero-permission Android Photo Picker (`PickVisualMedia`) for Create/Edit Image & Animate Image into Video
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val dest = File(context.cacheDir, "picked_ref_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                if (dest.exists() && dest.length() > 0L) {
                    referenceMediaPath = dest.absolutePath
                }
            }
        }
    }
    val launchPhotoPicker = {
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    // Avatar options: cyberpunk, anime, realistic, pixel art, 3D render per brief!
    var avatarStyle by remember { mutableStateOf("Cyberpunk") }
    var avatarFraming by remember { mutableStateOf("Headshot") }

    // Generation state
    var isGenerating by remember { mutableStateOf(false) }
    BindAiEdgePulseEffect(
        active = isGenerating,
        label = "Forging ${selectedMode.label}..."
    )
    var generationStage by remember { mutableStateOf("") }
    var generationProgress by remember { mutableFloatStateOf(0f) }
    var generationStep by remember { mutableIntStateOf(1) }
    var lastCreatedTitle by remember { mutableStateOf<String?>(null) }
    var lastCreatedType by remember { mutableStateOf<CreationType?>(null) }
    var lastCreatedCreation by remember { mutableStateOf<Creation?>(null) }
    var createErrorMessage by remember { mutableStateOf<String?>(null) }
    var lastFailedGenerationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showPowerHubSheet by remember { mutableStateOf(false) }
    var pendingCreateQuote by remember { mutableStateOf<TokenCostQuote?>(null) }
    var pendingCreateAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var injectedActionTypeOverride by remember { mutableStateOf<DigitalGoodActionType?>(null) }

    val aiProviderManager = remember(context) { AiProviderManager.getInstance(context) }
    val aiEngineState by aiProviderManager.engineState.collectAsState()

    // Style Preset dropdown state ('Cinematic', 'Anime', 'Cyberpunk', 'Hyper-Realistic') that auto-adjusts system prompt input
    val stylePresetPrompts = remember {
        linkedMapOf(
            "Cinematic" to "Cinematic 21:9 anamorphic lens, dramatic volumetric lighting, shallow depth of field, 4K HDR film grade",
            "Anime" to "Anime studio masterwork, vibrant cel-shaded keyframe animation, dynamic speed lines, expressive lighting",
            "Cyberpunk" to "Cyberpunk neon-drenched metropolis, holographic rain reflections, high-contrast cyan and magenta volumetrics",
            "Hyper-Realistic" to "Hyper-Realistic 8K photorealistic ray-traced rendering, physically based materials, micro-surface detail"
        )
    }
    var selectedStylePreset by remember { mutableStateOf("Cyberpunk") }
    var stylePresetMenuExpanded by remember { mutableStateOf(false) }

    // Visual Countdown Timer state while asset is generating
    var totalCountdownSeconds by remember { mutableFloatStateOf(15f) }
    var remainingCountdownSeconds by remember { mutableFloatStateOf(0f) }

    // 30s Video Showcase Range Slider Scrubber state (scrubs 0s..30s instead of only looping)
    var showcaseScrubSeconds by remember { mutableFloatStateOf(0f) }
    var isShowcasePlaying by remember { mutableStateOf(false) }

    val mainVerticalScrollState = rememberScrollState()

    LaunchedEffect(isGenerating) {
        if (isGenerating) {
            val estTotal = when (selectedMode) {
                CreateMode.VIDEOS -> videoDurationSeconds.toFloat().coerceIn(5f, 30f)
                CreateMode.SPEECH -> 8f
                CreateMode.MUSIC -> (musicLength.substringBefore("s").toFloatOrNull() ?: 15f).coerceIn(5f, 30f)
                CreateMode.IMAGES, CreateMode.AVATARS -> 6f
                else -> 10f
            }
            totalCountdownSeconds = estTotal
            remainingCountdownSeconds = estTotal
            while (isGenerating && remainingCountdownSeconds > 0.1f) {
                kotlinx.coroutines.delay(100L)
                val progressBound = estTotal * (1f - generationProgress.coerceIn(0f, 0.98f))
                remainingCountdownSeconds = kotlin.math.min(remainingCountdownSeconds - 0.1f, progressBound)
                    .coerceAtLeast(0.1f)
            }
        } else {
            remainingCountdownSeconds = 0f
        }
    }

    LaunchedEffect(isShowcasePlaying, lastCreatedTitle) {
        while (isShowcasePlaying && lastCreatedTitle != null) {
            kotlinx.coroutines.delay(100L)
            if (showcaseScrubSeconds < 30f) {
                showcaseScrubSeconds = (showcaseScrubSeconds + 0.1f).coerceAtMost(30f)
            } else {
                isShowcasePlaying = false
            }
        }
    }

    val densityDims = com.example.ui.theme.rememberAnimatedDensityDimensions()

    val navigateWorkflowNext = LocalNavigateWorkflowNext.current

    AnimatedCyberBackground(
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(mainVerticalScrollState)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 112.dp
                )
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 920.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Screen Header with Allowance Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AiForge Studio",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontFamily = FontFamily.Default
                    )
                    Text(
                        text = "Multi-modal AI creative engine",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        fontFamily = FontFamily.Default
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Allowance Tracker Badge (Clickable to open Limits & Positions Control Inspector)
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CyberSurfaceVariant, RoundedCornerShape(12.dp))
                        .border(
                            1.dp,
                            if (allowanceState.isUnlimitedAdmin) NeonMagenta
                            else if (!allowanceState.isAccountAuthenticated || allowanceState.remainingAllowance <= 0) NeonRed
                            else CyberBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (isMasterAdmin) {
                                showLimitsControlSheet = true
                            } else if (!allowanceState.isAccountAuthenticated) {
                                onRequestAccountSignIn()
                            } else {
                                onNavigateToUpgradePlan()
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("create_allowance_badge_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    when {
                                        allowanceState.isUnlimitedAdmin -> NeonMagenta
                                        !allowanceState.isAccountAuthenticated -> NeonRed
                                        allowanceState.remainingAllowance > 0 -> NeonCyan
                                        else -> NeonRed
                                    },
                                    CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                allowanceState.isUnlimitedAdmin -> "UNLIMITED"
                                !allowanceState.isAccountAuthenticated -> "SIGN IN REQ"
                                allowanceState.isSecondaryAccountFreeBlocked && allowanceState.sparkTokens <= 0 -> "0 FREE"
                                else -> "${allowanceState.remainingAllowance}/${allowanceState.maxAllowance} Left"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Default,
                            maxLines = 2,
                            color = when {
                                allowanceState.isUnlimitedAdmin -> NeonMagenta
                                !allowanceState.isAccountAuthenticated -> NeonRed
                                else -> TextPrimary
                            }
                        )
                    }
                }
            }

            // Legal Disclaimer Gate Banner (Blocks all generation features until confirmed)
            if (!legalState.isConfirmed) {
                LegalAgreementGateBanner(
                    onReviewAndAcceptClick = onRequestLegalDisclaimer
                )
            }

            // Mandatory Account Lock Banner (Shown if user is not logged into an account)
            if (!allowanceState.isAccountAuthenticated && !allowanceState.isUnlimitedAdmin) {
                MandatoryAccountLockBanner(
                    boundDeviceOwnerEmail = allowanceState.primaryDeviceFreeOwnerEmail,
                    deviceFreeUsed = allowanceState.deviceLifetimeFreeUsed,
                    onOpenAccountSignIn = onRequestAccountSignIn
                )
            } else if (!allowanceState.isUnlimitedAdmin && allowanceState.remainingAllowance <= 0) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("monthly_limit_reached_banner"),
                    colors = CardDefaults.cardColors(containerColor = NeonRed.copy(alpha = 0.14f)),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonRed.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Monthly Limit Reached (${allowanceState.usedAllowance}/${allowanceState.activePlan.monthlyLimit})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonRed,
                                fontFamily = FontFamily.Default
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = allowanceManager.getBlockingReason(),
                                fontSize = 12.sp,
                                color = TextSecondary,
                                lineHeight = 17.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (isMasterAdmin) {
                                    showLimitsControlSheet = true
                                } else {
                                    onNavigateToUpgradePlan()
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NeonAmber),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (isMasterAdmin) "Limits" else "Plans", fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default)
                        }
                    }
                }
            }

            // 1. PRIMARY 2x2 ELECTRIC GLASS MEDIA GRID (Images, Videos, Speech, Music) + Secondary Strip (Avatars, Code AI, 3D Print ->)
            GlassCard(
                accent = ElectricBlue,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_mode_tabs_row")
            ) {
                Text(
                    text = "CREATE STUDIO • AI TOOLS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ElectricCyan,
                    fontFamily = FontFamily.Monospace,
                    style = backlitTitleStyle(glowColor = ElectricBlue, blurRadius = 14f)
                )
                Spacer(modifier = Modifier.height(8.dp))

                val primaryGridModes = listOf(
                    CreateMode.IMAGES,
                    CreateMode.VIDEOS,
                    CreateMode.SPEECH,
                    CreateMode.MUSIC
                )
                primaryGridModes.chunked(2).forEach { rowModes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowModes.forEach { mode ->
                            val isSelected = selectedMode == mode
                            val tabAccent = when (mode) {
                                CreateMode.IMAGES -> ElectricCyan
                                CreateMode.VIDEOS -> Crimson
                                CreateMode.SPEECH -> ElectricBlue
                                CreateMode.MUSIC -> NeonViolet
                                else -> ElectricCyan
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 60.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) tabAccent.copy(alpha = 0.24f)
                                        else Ink.copy(alpha = 0.36f)
                                    )
                                    .border(
                                        width = if (isSelected) 1.8.dp else 1.dp,
                                        color = if (isSelected) tabAccent else tabAccent.copy(alpha = 0.42f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                        injectedActionTypeOverride = null
                                        selectedMode = mode
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                                    .testTag("tab_${mode.name}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = mode.icon,
                                    contentDescription = mode.label,
                                    modifier = Modifier.size(22.dp),
                                    tint = if (isSelected) tabAccent else tabAccent.copy(alpha = 0.85f)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = mode.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                    maxLines = 1,
                                    fontFamily = FontFamily.Default,
                                    color = if (isSelected) tabAccent else TextPrimary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Secondary studio strip: Avatars, Code AI, and 3D Print Studio jump pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(CreateMode.AVATARS, CreateMode.CODE_AI).forEach { mode ->
                        val isSelected = selectedMode == mode
                        val tabAccent = if (mode == CreateMode.AVATARS) Crimson else ElectricBlue
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) tabAccent.copy(alpha = 0.24f)
                                    else Ink.copy(alpha = 0.36f)
                                )
                                .border(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = if (isSelected) tabAccent else CyberBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                    injectedActionTypeOverride = null
                                    if (mode == CreateMode.CODE_AI) {
                                        onNavigateToAssistantWithCode()
                                    } else {
                                        selectedMode = mode
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                                .testTag("tab_${mode.name}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = mode.icon,
                                contentDescription = mode.label,
                                modifier = Modifier.size(18.dp),
                                tint = if (isSelected) tabAccent else TextSecondary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = mode.label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                color = if (isSelected) tabAccent else TextPrimary
                            )
                        }
                    }

                    // Dedicated redirect button to standalone 3D Print & CAD Studio (STL + OpenSCAD)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NeonViolet.copy(alpha = 0.14f))
                            .border(
                                width = 1.dp,
                                color = NeonViolet.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                onNavigateTo3DViewer()
                            }
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                            .testTag("create_open_3d_print_studio_button"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewInAr,
                            contentDescription = "Open Standalone 3D Print Studio",
                            modifier = Modifier.size(18.dp),
                            tint = NeonViolet
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "3D Print ->",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            color = NeonViolet
                        )
                    }
                }
            }

            // Persisted Prompt History Strip
            if (recentPrompts.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_prompt_history_strip"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "RECENT PROMPTS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentPrompts.forEachIndexed { idx, historyPrompt ->
                            FilterChip(
                                selected = promptInput == historyPrompt,
                                onClick = { promptInput = historyPrompt },
                                label = {
                                    Text(
                                        text = historyPrompt.take(40),
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricBlue.copy(alpha = 0.24f),
                                    selectedLabelColor = TextPrimary,
                                    containerColor = CyberSurfaceVariant,
                                    labelColor = TextSecondary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("prompt_history_chip_$idx")
                            )
                        }
                    }
                }
            }

            // 2. TOP-PRIORITY PROMPT & MODE CONFIGURATION CARD
            val activeAccentColor = when (selectedMode) {
                CreateMode.IMAGES -> ElectricCyan
                CreateMode.VIDEOS -> Crimson
                CreateMode.SPEECH -> ElectricBlue
                CreateMode.MODELS_3D -> NeonViolet
                CreateMode.MUSIC -> NeonViolet
                CreateMode.AVATARS -> Crimson
                CreateMode.CODE_AI -> ElectricBlue
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isGenerating) {
                            Modifier.border(
                                width = 1.5.dp,
                                color = activeAccentColor.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(14.dp)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .testTag("create_config_pulse_container")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    when (selectedMode) {
                        CreateMode.IMAGES -> {
                            ImageConfigCard(
                                prompt = promptInput,
                                onPromptChange = { promptInput = it },
                                aspectRatio = imageAspectRatio,
                                onAspectRatioChange = { imageAspectRatio = it },
                                style = imageStyle,
                                onStyleChange = { imageStyle = it },
                                referenceMediaPath = referenceMediaPath,
                                photoEditMode = photoEditMode,
                                onPhotoEditModeChange = { photoEditMode = it },
                                onClearReferencePhoto = { referenceMediaPath = "" },
                                onPickPhotoClick = launchPhotoPicker,
                                onVoicePromptClick = launchVoicePrompt
                            )
                        }
                        CreateMode.VIDEOS -> {
                            VideoConfigCard(
                                prompt = promptInput,
                                onPromptChange = { promptInput = it },
                                aspectRatio = videoAspectRatio,
                                onAspectRatioChange = { videoAspectRatio = it },
                                durationSeconds = videoDurationSeconds,
                                onDurationChange = { videoDurationSeconds = it },
                                motion = videoMotion,
                                onMotionChange = { videoMotion = it },
                                hasReferencePhoto = referenceMediaPath.isNotBlank(),
                                onPickPhotoClick = launchPhotoPicker,
                                onVoicePromptClick = launchVoicePrompt,
                                onOpenVideoEditor = {
                                    lastCreatedCreation?.let {
                                        com.example.editor.VideoEditorHandoffState.sendToVideoEditor(it)
                                    }
                                    onNavigateToVideoEditor()
                                }
                            )
                        }
                        CreateMode.SPEECH -> {
                            SpeechConfigCard(
                                prompt = promptInput,
                                onPromptChange = { promptInput = it },
                                voiceName = speechVoiceName,
                                onVoiceNameChange = { speechVoiceName = it },
                                onVoicePromptClick = launchVoicePrompt
                            )
                        }
                        CreateMode.MODELS_3D -> {
                            LaunchedEffect(Unit) {
                                selectedMode = CreateMode.IMAGES
                                onNavigateTo3DViewer()
                            }
                        }
                        CreateMode.MUSIC -> {
                            MusicConfigCard(
                                prompt = promptInput,
                                onPromptChange = { promptInput = it },
                                genre = musicGenre,
                                onGenreChange = { musicGenre = it },
                                mood = musicMood,
                                onMoodChange = { musicMood = it },
                                length = musicLength,
                                onLengthChange = { musicLength = it },
                                tempoBpm = musicTempoBpm,
                                onTempoChange = { musicTempoBpm = it },
                                musicModelTier = musicModelTier,
                                onMusicModelTierChange = { tier ->
                                    musicModelTier = tier
                                    if (tier == com.example.ai.LyriaLiveMusicEngine.MODEL_CLIP_PREVIEW &&
                                        (musicLength.substringBefore("s").toIntOrNull() ?: 30) > 30
                                    ) {
                                        musicLength = "30s"
                                    }
                                },
                                createMusicVideo = musicCreateMusicVideo,
                                onCreateMusicVideoChange = { musicCreateMusicVideo = it },
                                hasReferencePhoto = referenceMediaPath.isNotBlank(),
                                onPickPhotoClick = launchPhotoPicker,
                                onVoicePromptClick = launchVoicePrompt
                            )
                        }
                        CreateMode.AVATARS -> {
                            AvatarConfigCard(
                                prompt = promptInput,
                                onPromptChange = { promptInput = it },
                                style = avatarStyle,
                                onStyleChange = { avatarStyle = it },
                                framing = avatarFraming,
                                onFramingChange = { avatarFraming = it },
                                referenceMediaPath = referenceMediaPath,
                                photoEditMode = photoEditMode,
                                onPhotoEditModeChange = { photoEditMode = it },
                                onClearReferencePhoto = { referenceMediaPath = "" },
                                onPickPhotoClick = launchPhotoPicker,
                                onVoicePromptClick = launchVoicePrompt
                            )
                        }
                        CreateMode.CODE_AI -> {
                            // Handled via navigation
                        }
                    }

                    // Clean 1-Tap Realistic Cinema Bar + Expandable Cinema Camera Drawer (Images, Videos, Avatars)
                    if (selectedMode == CreateMode.IMAGES || selectedMode == CreateMode.VIDEOS || selectedMode == CreateMode.AVATARS) {
                        val syncedRatio = if (selectedMode == CreateMode.VIDEOS) videoAspectRatio else imageAspectRatio
                        CinemaCameraControlPanel(
                            config = cinemaConfig.copy(aspectRatio = syncedRatio),
                            onConfigChange = { updated ->
                                cinemaConfig = updated.copy(aspectRatio = syncedRatio)
                            },
                            isVideoMode = selectedMode == CreateMode.VIDEOS,
                            isExpanded = cinemaCameraExpanded,
                            onExpandedChange = { cinemaCameraExpanded = it },
                            accentColor = activeAccentColor
                        )
                    }

                    // Style Preset Dropdown ('Cinematic', 'Anime', 'Cyberpunk', 'Hyper-Realistic')
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_style_preset_card"),
                        colors = CardDefaults.cardColors(containerColor = CyberSurface),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, activeAccentColor.copy(alpha = 0.7f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Style Preset (Auto-System Prompt)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = activeAccentColor,
                                        fontFamily = FontFamily.Default
                                    )
                                    Text(
                                        text = "Select Cinematic, Anime, Cyberpunk, or Hyper-Realistic to auto-tune the prompt",
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        maxLines = 2
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box {
                                    OutlinedButton(
                                        onClick = { stylePresetMenuExpanded = true },
                                        border = BorderStroke(1.5.dp, activeAccentColor),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = CyberSurfaceVariant,
                                            contentColor = TextPrimary
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("create_style_preset_dropdown")
                                    ) {
                                        Text(
                                            text = selectedStylePreset,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = activeAccentColor,
                                            fontFamily = FontFamily.Default
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = "Select Style Preset",
                                            tint = activeAccentColor
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = stylePresetMenuExpanded,
                                        onDismissRequest = { stylePresetMenuExpanded = false },
                                        modifier = Modifier.background(CyberSurfaceHighlight)
                                    ) {
                                        stylePresetPrompts.forEach { (presetName, presetDirective) ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(
                                                            text = presetName,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (selectedStylePreset == presetName) activeAccentColor else TextPrimary
                                                        )
                                                        Text(
                                                            text = presetDirective,
                                                            fontSize = 12.sp,
                                                            color = TextSecondary,
                                                            maxLines = 1
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    selectedStylePreset = presetName
                                                    stylePresetMenuExpanded = false
                                                    imageStyle = when (presetName) {
                                                        "Hyper-Realistic" -> "Hyper-realistic"
                                                        "Cinematic" -> "Concept Art"
                                                        else -> presetName
                                                    }
                                                    avatarStyle = when (presetName) {
                                                        "Cyberpunk" -> "Gamer / Cyberpunk"
                                                        "Anime" -> "Cinematic Anime"
                                                        else -> "Photorealistic Cinematic"
                                                    }
                                                    val baseSubject = promptInput
                                                        .substringBefore(" | [Style Preset:")
                                                        .trim()
                                                    promptInput = if (baseSubject.isBlank() || stylePresetPrompts.values.any { baseSubject == it }) {
                                                        presetDirective
                                                    } else {
                                                        "$baseSubject | [Style Preset: $presetName — $presetDirective]"
                                                    }
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("style_preset_option_$presetName")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val currentModeActionType = injectedActionTypeOverride ?: when (selectedMode) {
                CreateMode.IMAGES, CreateMode.AVATARS -> DigitalGoodActionType.CREATE_IMAGE
                CreateMode.VIDEOS -> DigitalGoodActionType.CREATE_SHORT_VIDEO
                CreateMode.SPEECH -> DigitalGoodActionType.VOICE_CONVERSATION_TURN
                CreateMode.MODELS_3D -> DigitalGoodActionType.CREATE_3D_STL
                CreateMode.MUSIC -> DigitalGoodActionType.STUDIO_MUSIC_FLOW
                CreateMode.CODE_AI -> DigitalGoodActionType.CHAT_PROMPT
            }
            val currentModeDuration = when (selectedMode) {
                CreateMode.VIDEOS -> videoDurationSeconds.coerceAtMost(30)
                CreateMode.MUSIC -> (musicLength.substringBefore("s").toIntOrNull() ?: 30).coerceAtMost(30)
                else -> 0
            }
            val liveCreateQuote = remember(selectedMode, injectedActionTypeOverride, videoDurationSeconds, musicLength, allowanceState.activePlan) {
                TokenPricingEngine.calculateQuote(
                    context = context,
                    actionType = currentModeActionType,
                    durationSeconds = currentModeDuration,
                    customDescription = "${selectedMode.label} Creation"
                )
            }

            // 3. ONE-TAP GENERATE ACTION BUTTON AT THE TOP OF THE WORKSPACE
            val generateButtonModeLabel = if (selectedMode == CreateMode.MUSIC) {
                if (musicCreateMusicVideo) "MUSIC + MUSIC VIDEO" else "MUSIC TRACK"
            } else {
                selectedMode.label.uppercase()
            }
            GlowingPulseCreateButton(
                text = "GENERATE $generateButtonModeLabel (${if (liveCreateQuote.isAdminExempt) "0 CR ADMIN" else "${liveCreateQuote.finalCreditCost} CREDITS"})",
                isGenerating = isGenerating,
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (isGenerating) return@GlowingPulseCreateButton

                    // UsageGuard pre-check (verifies LegalDisclaimer acceptance, account auth, and monthly quota)
                    val immediateGuard = UsageGuard.evaluateImmediateGuard(context, allowanceManager)
                    if (!immediateGuard.allowed) {
                        when (immediateGuard.blockType) {
                            UsageGuardBlockType.LEGAL_AGREEMENT_REQUIRED -> onRequestLegalDisclaimer()
                            UsageGuardBlockType.ACCOUNT_SIGN_IN_REQUIRED -> onRequestAccountSignIn()
                            UsageGuardBlockType.MONTHLY_QUOTA_EXCEEDED_UPGRADE_REQUIRED -> {
                                upgradeDialogDecision = immediateGuard
                            }
                            UsageGuardBlockType.NONE -> {}
                        }
                        scope.launch {
                            snackbarHostState.showSnackbar(immediateGuard.message)
                        }
                        return@GlowingPulseCreateButton
                    }

                    val effectivePrompt = if (promptInput.isNotBlank()) {
                        promptInput.trim()
                    } else if (referenceMediaPath.isNotBlank() && (selectedMode == CreateMode.IMAGES || selectedMode == CreateMode.AVATARS)) {
                        if (photoEditMode == "FIX") {
                            "Fix and repair uploaded image artifacts, improve lighting, sharpness, and natural colors"
                        } else {
                            "Recreate uploaded image in $imageStyle style with rich natural photographic detail"
                        }
                    } else {
                        when (selectedMode) {
                            CreateMode.SPEECH -> "Welcome to AiForge! Your Gemini Speech TTS studio engine is online and ready to narrate."
                            CreateMode.MUSIC -> if (musicCreateMusicVideo) {
                                "$musicMood $musicGenre music video at ${musicTempoBpm.toInt()} BPM with vibrant concert stage visuals"
                            } else {
                                "$musicMood $musicGenre track at ${musicTempoBpm.toInt()} BPM"
                            }
                            CreateMode.IMAGES -> "$imageStyle high-resolution photograph, balanced natural lighting ($imageAspectRatio)"
                            CreateMode.VIDEOS -> "$videoMotion cinematic video clip, smooth camera movement (${videoDurationSeconds}s)"
                            CreateMode.MODELS_3D -> "Articulated $modelFormat 3D printable model ($modelDensity)"
                            CreateMode.AVATARS -> "$avatarStyle $avatarFraming character portrait, high detail"
                            CreateMode.CODE_AI -> "Kotlin Jetpack Compose architecture blueprint"
                        }
                    }

                    val activeCinemaConfig = cinemaConfig.copy(
                        aspectRatio = if (selectedMode == CreateMode.VIDEOS) videoAspectRatio else imageAspectRatio
                    )
                    val cinemaMetaTag = if (selectedMode == CreateMode.IMAGES || selectedMode == CreateMode.VIDEOS || selectedMode == CreateMode.AVATARS) {
                        " | ${activeCinemaConfig.toParametersTag(includeMotion = selectedMode == CreateMode.VIDEOS)}"
                    } else {
                        ""
                    }
                    val photoActionTag = if (referenceMediaPath.isNotBlank()) " | [Photo Action: $photoEditMode]" else ""
                    val musicOutputTag = if (musicCreateMusicVideo) " | Output: MUSIC_VIDEO | Aspect: $videoAspectRatio" else " | Output: AUDIO_ONLY"
                    val params = when (selectedMode) {
                        CreateMode.IMAGES -> "Aspect: $imageAspectRatio | Style: $imageStyle$cinemaMetaTag$photoActionTag"
                        CreateMode.VIDEOS -> "Aspect: $videoAspectRatio | Duration: ${videoDurationSeconds}s | Motion: $videoMotion$cinemaMetaTag$photoActionTag"
                        CreateMode.SPEECH -> "Format: Speech TTS | Voice: $speechVoiceName"
                        CreateMode.MODELS_3D -> "Format: $modelFormat | Mesh: $modelDensity"
                        CreateMode.MUSIC -> "Genre: $musicGenre | Mood: $musicMood | ${musicTempoBpm.toInt()} BPM | $musicLength$musicOutputTag"
                        CreateMode.AVATARS -> "Style: $avatarStyle | Framing: $avatarFraming$cinemaMetaTag$photoActionTag"
                        CreateMode.CODE_AI -> ""
                    }

                    val quote = TokenPricingEngine.calculateQuote(
                        context = context,
                        actionType = currentModeActionType,
                        durationSeconds = currentModeDuration,
                        customDescription = "${selectedMode.label} (${params.ifBlank { "Standard" }})"
                    )
                    lateinit var runGenerationAction: () -> Unit
                    runGenerationAction = {
                        isGenerating = true
                        createErrorMessage = null
                        lastCreatedTitle = null
                        lastCreatedCreation = null
                        lastFailedGenerationAction = { runGenerationAction() }
                        scope.launch {
                            try {
                                // Verify live monthly generation quota in Cloud Firestore before AI request
                                val remoteGuard = UsageGuard.checkFirestoreQuotaBeforeAiRequest(context, allowanceManager)
                                if (!remoteGuard.allowed) {
                                    if (remoteGuard.blockType == UsageGuardBlockType.MONTHLY_QUOTA_EXCEEDED_UPGRADE_REQUIRED) {
                                        upgradeDialogDecision = remoteGuard
                                    }
                                    snackbarHostState.showSnackbar(remoteGuard.message)
                                    return@launch
                                }

                                val result = GeminiForgeEngine.generateCreation(
                                    context = context,
                                    mode = selectedMode,
                                    prompt = effectivePrompt,
                                    referenceMediaPath = referenceMediaPath,
                                    paramsDescription = params,
                                    cinemaConfig = activeCinemaConfig,
                                    onStageUpdate = { step, progress, stageText ->
                                        generationStep = step
                                        generationProgress = progress
                                        generationStage = stageText
                                    }
                                )

                                generationProgress = 1.0f

                                // Log generation via UsageGuard without double-charging
                                UsageGuard.recordCompletedAiGeneration(
                                    context = context,
                                    allowanceManager = allowanceManager,
                                    modeLabel = selectedMode.label,
                                    promptSummary = effectivePrompt,
                                    modelUsed = result.usedLiveGeminiModel,
                                    consumeCredit = false
                                )

                                val localDao = CreationDatabase.getDatabase(context).creationDao()
                                localDao.insertCreation(result.creation)
                                com.example.history.GenerationHistoryManager.recordGenerationTask(
                                    context = context,
                                    creation = result.creation,
                                    modeLabel = selectedMode.label,
                                    modelUsed = result.usedLiveGeminiModel
                                )
                                cloudSyncManager?.refreshCounts()

                                lastCreatedCreation = result.creation
                                lastCreatedTitle = "${result.creation.title} (${result.usedLiveGeminiModel})"
                                lastCreatedType = runCatching { CreationType.valueOf(result.creation.type) }
                                    .getOrDefault(CreationType.IMAGE)
                                lastFailedGenerationAction = null
                                recordPromptToHistory(effectivePrompt)
                                promptInput = ""
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                val msg = e.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                                    ?: e.localizedMessage?.takeIf { it.isNotBlank() }
                                    ?: e.message?.takeIf { it.isNotBlank() }
                                    ?: "AI generation failed. Check your connection and tap Retry."
                                createErrorMessage = msg
                                snackbarHostState.showSnackbar(msg)
                            } finally {
                                isGenerating = false
                                generationProgress = 0f
                            }
                        }
                    }

                    // One-Tap execution when user is Admin or has sufficient credits; show dialog if confirmation/top-up needed
                    if (quote.isAdminExempt) {
                        runGenerationAction()
                    } else if (allowanceState.remainingAllowance >= quote.finalCreditCost) {
                        val deducted = AllowanceManager.consumeCredits(context, quote.finalCreditCost)
                        if (deducted) {
                            AllowanceManager.recordActionCharge(
                                context = context,
                                actionKey = quote.actionType.name,
                                creditsCharged = quote.finalCreditCost
                            )
                            runGenerationAction()
                        } else {
                            pendingCreateQuote = quote
                            pendingCreateAction = { runGenerationAction() }
                        }
                    } else {
                        pendingCreateQuote = quote
                        pendingCreateAction = { runGenerationAction() }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("generate_action_button")
            )

            if (pendingCreateQuote != null) {
                PreFlightCreditConfirmationDialog(
                    quote = pendingCreateQuote!!,
                    onConfirmProceed = {
                        val act = pendingCreateAction
                        pendingCreateQuote = null
                        pendingCreateAction = null
                        act?.invoke()
                    },
                    onCancel = {
                        pendingCreateQuote = null
                        pendingCreateAction = null
                    },
                    onNavigateToUpgradeOrTokens = onNavigateToUpgradePlan
                )
            }

            // 4. SINGLE CLEAN LOADING STATE WHILE GENERATING (No duplicate stacked progress cards)
            AnimatedVisibility(visible = isGenerating) {
                if (selectedMode == CreateMode.IMAGES || selectedMode == CreateMode.AVATARS) {
                    ImageAndAvatarLoadingSpinnerOverlayCard(
                        mode = selectedMode,
                        stageText = generationStage,
                        currentStep = generationStep,
                        progress = generationProgress,
                        remainingCountdownSeconds = remainingCountdownSeconds,
                        totalCountdownSeconds = totalCountdownSeconds,
                        accentColor = activeAccentColor
                    )
                } else {
                    AiSynthesisPulseFeedbackPanel(
                        modeLabel = selectedMode.label,
                        stageText = generationStage,
                        currentStep = generationStep,
                        progress = generationProgress,
                        remainingCountdownSeconds = remainingCountdownSeconds,
                        totalCountdownSeconds = totalCountdownSeconds,
                        accentColor = activeAccentColor
                    )
                }
            }

            if (!createErrorMessage.isNullOrBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_error_banner"),
                    colors = CardDefaults.cardColors(containerColor = NeonRed.copy(alpha = 0.14f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonRed.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isMasterAdmin) {
                                "AI Generation Failed (${aiEngineState.routingMode.displayName})"
                            } else {
                                "Generation Failed"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeonRed
                        )
                        Text(
                            text = createErrorMessage ?: "",
                            fontSize = 12.sp,
                            color = TextPrimary,
                            lineHeight = 17.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ElevatedButton(
                                onClick = {
                                    val retry = lastFailedGenerationAction
                                    createErrorMessage = null
                                    retry?.invoke()
                                },
                                enabled = !isGenerating && lastFailedGenerationAction != null,
                                colors = ButtonDefaults.elevatedButtonColors(
                                    containerColor = NeonCyan,
                                    contentColor = Color.Black
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("create_error_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Retry Generation",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            if (isMasterAdmin) {
                                OutlinedButton(
                                    onClick = { showPowerHubSheet = true },
                                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonAmber),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("create_error_ai_hub_button")
                                ) {
                                    Text("AI Hub", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = { createErrorMessage = null },
                                border = androidx.compose.foundation.BorderStroke(1.dp, CyberBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("create_error_dismiss_button")
                            ) {
                                Text("Dismiss", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 5. INSTANT INLINE PREVIEW CARD (Auto-Playing Audible Music + Full Image + Playable Video + Download/Share)
            AnimatedVisibility(
                visible = lastCreatedTitle != null,
                enter = fadeIn(animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)) +
                    slideInVertically(
                        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                        initialOffsetY = { fullHeight -> fullHeight / 3 }
                    ) +
                    scaleIn(
                        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                        initialScale = 0.94f
                    ),
                exit = fadeOut(animationSpec = tween(durationMillis = 220)) +
                    slideOutVertically(
                        animationSpec = tween(durationMillis = 220),
                        targetOffsetY = { fullHeight -> fullHeight / 4 }
                    ) +
                    scaleOut(
                        animationSpec = tween(durationMillis = 220),
                        targetScale = 0.96f
                    )
            ) {
                InlineCreatedMediaPreviewCard(
                    creation = lastCreatedCreation,
                    lastCreatedTitle = lastCreatedTitle ?: "",
                    lastCreatedType = lastCreatedType ?: CreationType.IMAGE,
                    readAloudManager = activeReadAloud,
                    onNavigateTo3DViewer = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNavigateTo3DViewer()
                    },
                    onNavigateToVideoEditor = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNavigateToVideoEditor()
                    },
                    onNavigateToLibrary = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNavigateToLibrary()
                    },
                    onStatusMessage = { msg ->
                        scope.launch {
                            snackbarHostState.showSnackbar(msg)
                        }
                    },
                    onFixOrRecreateImage = { targetCreation, isFix ->
                        if (targetCreation.localFilePath.isNotBlank()) {
                            referenceMediaPath = targetCreation.localFilePath
                        }
                        photoEditMode = if (isFix) "FIX" else "RECREATE"
                        if (selectedMode != CreateMode.IMAGES && selectedMode != CreateMode.AVATARS) {
                            selectedMode = CreateMode.IMAGES
                        }
                        if (promptInput.isBlank()) {
                            promptInput = if (isFix) {
                                "Fix artifacts and enhance clarity, lighting, and natural detail"
                            } else {
                                targetCreation.prompt.ifBlank { "Recreate image with clean natural photographic detail" }
                            }
                        }
                        scope.launch {
                            mainVerticalScrollState.animateScrollTo(0)
                            snackbarHostState.showSnackbar(
                                if (isFix) "Loaded image for AI Fix — tap Generate to repair!"
                                else "Loaded image to Recreate — adjust prompt & tap Generate!"
                            )
                        }
                    },
                    onAnimateImageToVideo = { targetCreation ->
                        if (targetCreation.localFilePath.isNotBlank()) {
                            referenceMediaPath = targetCreation.localFilePath
                        }
                        selectedMode = CreateMode.VIDEOS
                        cinemaConfig = cinemaConfig.copy(realisticModeEnabled = true)
                        promptInput = targetCreation.prompt.ifBlank {
                            "Cinematic live-action video animating this photorealistic frame with smooth dolly camera motion"
                        }
                        scope.launch {
                            mainVerticalScrollState.animateScrollTo(0)
                            snackbarHostState.showSnackbar("Image loaded into Realistic Cinema Video — tap Generate to animate!")
                        }
                    },
                    onSendImageTo3DArt = { targetCreation ->
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSendImageTo3DArt(
                            targetCreation.localFilePath,
                            targetCreation.prompt.ifBlank { targetCreation.title }
                        )
                    }
                )
            }

            // 6. SECONDARY STUDIO CONTROLS (Read Out Loud, Tasking Help, Limits, AI Routing, Camera Reference, and 11-in-1 Hub)
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val textToSpeakInCreate = when {
                        lastCreatedTitle != null -> "Creation completed and saved to library: $lastCreatedTitle."
                        promptInput.isNotBlank() -> "Current ${selectedMode.label} prompt: $promptInput"
                        activeTaskingPlan != null && showTaskingHelpCard -> activeTaskingPlan!!.summarySpokenText
                        else -> "AiForge Create Studio, ${selectedMode.label} mode selected. ${allowanceManager.getBlockingReason()}"
                    }

                    ReadOutLoudButton(
                        textToRead = textToSpeakInCreate,
                        readAloudManager = activeReadAloud,
                        utteranceTag = "create_main_read_aloud",
                        labelWhenIdle = "Read Out Loud",
                        labelWhenSpeaking = "Stop Reading",
                        accentColor = NeonCyan,
                        testTag = "read_aloud_button"
                    )

                    OutlinedButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            showTaskingHelpCard = !showTaskingHelpCard
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (showTaskingHelpCard) NeonLime.copy(alpha = 0.2f) else CyberSurfaceVariant,
                            contentColor = NeonLime
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonLime.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("create_tasking_help_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Checklist,
                            contentDescription = "Tasking Help",
                            tint = NeonLime,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showTaskingHelpCard) "Hide Tasking Help" else "Tasking Help",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Default
                        )
                    }

                    if (isMasterAdmin) {
                        OutlinedButton(
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                showLimitsControlSheet = true
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CyberSurfaceVariant,
                                contentColor = NeonAmber
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NeonAmber.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("create_limits_control_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Limits & Positions Control",
                                tint = NeonAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Limits & Positions",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Default
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(24.dp)
                        .height(48.dp)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberBackground.copy(alpha = 0.85f))))
                )
            }

            // Admin-Only Switchable AI Engine Routing Strip (Hidden from regular users)
            if (isMasterAdmin) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Admin AI Engine:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonAmber
                    )
                    AiRoutingMode.entries.forEach { mode ->
                        val isSelected = aiEngineState.routingMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                aiProviderManager.setRoutingMode(mode)
                                createErrorMessage = null
                            },
                            label = {
                                Text(
                                    text = when (mode) {
                                        AiRoutingMode.AUTO_WATERFALL -> "Auto Waterfall"
                                        AiRoutingMode.FIREBASE_AI_LOGIC -> "Firebase AI"
                                        AiRoutingMode.LOCAL_ENGINE -> "Local Engine"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            modifier = Modifier.testTag("create_routing_chip_${mode.name}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan,
                                selectedLabelColor = CyberBackground,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = { showPowerHubSheet = true },
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonMagenta),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("create_open_power_hub_button")
                    ) {
                        Text("AI Hub", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Interactive AI Tasking Help Option Card
            AnimatedVisibility(visible = showTaskingHelpCard) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_tasking_help_card"),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonLime.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Checklist,
                                    contentDescription = null,
                                    tint = NeonLime,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "AI Tasking Help & Step Planner",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonLime,
                                        fontFamily = FontFamily.Default
                                    )
                                    Text(
                                        text = "Break down any project into guided steps",
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                }
                            }

                            activeTaskingPlan?.let { plan ->
                                ReadOutLoudButton(
                                    textToRead = plan.summarySpokenText,
                                    readAloudManager = activeReadAloud,
                                    utteranceTag = "tasking_plan_read_aloud",
                                    labelWhenIdle = "Read Tasks",
                                    labelWhenSpeaking = "Stop",
                                    accentColor = NeonLime,
                                    testTag = "tasking_read_aloud_button"
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = taskingGoalInput,
                                onValueChange = { taskingGoalInput = it },
                                textStyle = TextStyle(fontSize = 16.sp),
                                placeholder = {
                                    Text(
                                        "Enter task goal...",
                                        fontSize = 14.sp,
                                        color = TextMuted
                                    )
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = ChatInputBoxSurface,
                                    unfocusedContainerColor = ChatInputBoxSurface,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedBorderColor = NeonLime,
                                    unfocusedBorderColor = CyberBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tasking_goal_input")
                            )

                            ElevatedButton(
                                onClick = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (isTaskingLoading) return@ElevatedButton
                                    isTaskingLoading = true
                                    scope.launch {
                                        try {
                                            val plan = GeminiForgeEngine.generateTaskingPlanWithGemini(
                                                goal = taskingGoalInput.ifBlank { promptInput.ifBlank { "Create a ${selectedMode.label} showcase" } },
                                                modeLabel = selectedMode.label
                                            )
                                            activeTaskingPlan = plan
                                            completedTaskIndices = emptySet()
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            val msg = e.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                                                ?: e.localizedMessage?.takeIf { it.isNotBlank() }
                                                ?: e.message?.takeIf { it.isNotBlank() }
                                                ?: "Tasking plan failed"
                                            createErrorMessage = msg
                                            snackbarHostState.showSnackbar(msg)
                                        } finally {
                                            isTaskingLoading = false
                                        }
                                    }
                                },
                                colors = ButtonDefaults.elevatedButtonColors(
                                    containerColor = NeonLime,
                                    contentColor = CyberBackground
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("generate_tasking_plan_button")
                            ) {
                                Text(
                                    text = if (isTaskingLoading) "Planning..." else "Plan",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Default
                                )
                            }
                        }

                        activeTaskingPlan?.let { plan ->
                            Text(
                                text = plan.goalTitle,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                            plan.steps.forEachIndexed { idx, stepText ->
                                val isDone = completedTaskIndices.contains(idx)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isDone) NeonLime.copy(alpha = 0.12f) else CyberSurfaceVariant
                                        )
                                        .border(
                                            0.5.dp,
                                            if (isDone) NeonLime else CyberBorder,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                            completedTaskIndices = if (isDone) {
                                                completedTaskIndices - idx
                                            } else {
                                                completedTaskIndices + idx
                                            }
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = if (isDone) NeonLime else TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Step ${idx + 1}: $stepText",
                                            fontSize = 13.sp,
                                            color = if (isDone) NeonLime else TextPrimary,
                                            lineHeight = 18.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                            promptInput = stepText
                                        },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                        border = androidx.compose.foundation.BorderStroke(0.5.dp, NeonCyan),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Use Step", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            ElevatedButton(
                                onClick = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                    promptInput = plan.suggestedCreatePrompt
                                },
                                colors = ButtonDefaults.elevatedButtonColors(
                                    containerColor = NeonCyan,
                                    contentColor = CyberBackground
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("tasking_load_recommended_prompt_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Load Recommended Starter Prompt", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Camera Reference Media Banner & Attached Media Card
            if (referenceMediaPath.isNotBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("attached_camera_reference_card"),
                    colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, NeonCyan, RoundedCornerShape(8.dp))
                        ) {
                            AsyncImage(
                                model = File(referenceMediaPath),
                                contentDescription = "Camera Media Reference",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CAMERA MEDIA ATTACHED",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan,
                                fontFamily = FontFamily.Default
                            )
                            Text(
                                text = File(referenceMediaPath).name,
                                fontSize = 12.sp,
                                color = TextMuted,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = { referenceMediaPath = "" },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Remove Media",
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                // Quick Camera Capture Shortcut Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            onNavigateToCamera()
                        }
                        .testTag("camera_shortcut_card"),
                    colors = CardDefaults.cardColors(containerColor = CyberSurfaceHighlight),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(NeonCyan.copy(alpha = 0.15f), CircleShape)
                                    .border(1.dp, NeonCyan, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Capture Camera Media",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Default,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Snap real-world reference for AI generation",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                        IconButton(
                            onClick = { launchPhotoPicker() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("create_pick_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = "Pick Photo",
                                tint = NeonMagenta,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Open Camera",
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Creative Quick Launch Hub (User shortcuts + Admin-gated dev tools)
            com.example.ui.components.AllIntegrationsAndPerformanceHub(
                allowanceManager = allowanceManager,
                onInjectPromptAndMode = { injectedPrompt, targetModeName, injectedAction ->
                    if (promptInput.isBlank() || injectedPrompt.startsWith("[")) {
                        promptInput = injectedPrompt
                    }
                    injectedActionTypeOverride = injectedAction
                    runCatching {
                        selectedMode = CreateMode.valueOf(targetModeName)
                    }
                },
                onOpenVideoEditor = {
                    lastCreatedCreation?.let {
                        com.example.editor.VideoEditorHandoffState.sendToVideoEditor(it)
                    }
                    onNavigateToVideoEditor()
                },
                onOpen3dViewer = onNavigateTo3DViewer,
                onOpenLimitsAndPackages = {
                    if (isMasterAdmin) showLimitsControlSheet = true else onNavigateToUpgradePlan()
                },
                onLaunchPhotoPicker = launchPhotoPicker,
                onTriggerVoicePrompt = launchVoicePrompt,
                onOpenCloudAndAuth = {
                    if (isMasterAdmin) showLimitsControlSheet = true else onRequestAccountSignIn()
                },
                onScrollToTop = {
                    scope.launch {
                        mainVerticalScrollState.animateScrollTo(0)
                    }
                },
                isMasterAdmin = isMasterAdmin
            )

            // Recent Generation History Section (LocalStorage + Cloud Firestore) allowing users to revisit past creations
            com.example.history.GenerationHistorySection(
                onRevisitTask = { task ->
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (task.mode.equals("MODELS_3D", ignoreCase = true) ||
                        task.localFilePath.endsWith(".stl", ignoreCase = true)
                    ) {
                        onNavigateTo3DViewer()
                        return@GenerationHistorySection
                    }
                    promptInput = task.prompt
                    if (task.localFilePath.isNotBlank()) {
                        referenceMediaPath = task.localFilePath
                    }
                    runCatching {
                        val parsedMode = CreateMode.valueOf(task.mode)
                        selectedMode = if (parsedMode == CreateMode.MODELS_3D) CreateMode.IMAGES else parsedMode
                    }
                    scope.launch {
                        snackbarHostState.showSnackbar("Revisited '${task.title}' — prompt & mode restored!")
                    }
                },
                onOpenInLibrary = onNavigateToLibrary
            )

            WorkflowNextStageFooterButton(
                currentRouteName = "CREATE",
                onSelectRoute = navigateWorkflowNext
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (showLimitsControlSheet && isMasterAdmin) {
            LimitsControlSheet(
                allowanceManager = allowanceManager,
                readAloudManager = activeReadAloud,
                onOpenAccountSignIn = onRequestAccountSignIn,
                onDismiss = { showLimitsControlSheet = false }
            )
        }

        LaunchedEffect(isMasterAdmin) {
            if (!isMasterAdmin) {
                showPowerHubSheet = false
                showLimitsControlSheet = false
            }
        }

        if (showPowerHubSheet && isMasterAdmin) {
            AiEnginePowerHubSheet(onDismiss = { showPowerHubSheet = false })
        }

        if (upgradeDialogDecision != null) {
            UsageGuardUpgradeDialog(
                decision = upgradeDialogDecision!!,
                onUpgradePlanClick = onNavigateToUpgradePlan,
                onDismiss = { upgradeDialogDecision = null }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ImageConfigCard(
    prompt: String,
    onPromptChange: (String) -> Unit,
    aspectRatio: String,
    onAspectRatioChange: (String) -> Unit,
    style: String,
    onStyleChange: (String) -> Unit,
    referenceMediaPath: String = "",
    photoEditMode: String = "FIX",
    onPhotoEditModeChange: (String) -> Unit = {},
    onClearReferencePhoto: () -> Unit = {},
    onPickPhotoClick: () -> Unit = {},
    onVoicePromptClick: () -> Unit = {}
) {
    val hasReferencePhoto = referenceMediaPath.isNotBlank()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, CyberBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Text or Voice to Image • Upload to Fix or Recreate",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                    fontFamily = FontFamily.Default,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = onVoicePromptClick,
                    modifier = Modifier
                        .size(48.dp)
                        .background(NeonCyan.copy(alpha = 0.14f), CircleShape)
                        .border(1.dp, NeonCyan.copy(alpha = 0.7f), CircleShape)
                        .testTag("image_voice_prompt_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Speak Image Prompt",
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(
                    onClick = onPickPhotoClick,
                    border = BorderStroke(1.dp, if (hasReferencePhoto) NeonLime else NeonCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (hasReferencePhoto) NeonLime else NeonCyan),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("image_pick_photo_button")
                ) {
                    Text(
                        text = if (hasReferencePhoto) "Photo Ready ✓" else "Upload Photo",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Default
                    )
                }
            }

            if (hasReferencePhoto) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CyberSurfaceVariant)
                        .border(1.dp, NeonLime.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = File(referenceMediaPath),
                            contentDescription = "Uploaded Photo Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, NeonLime, RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Uploaded Image Ready",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonLime
                            )
                            Text(
                                text = "Choose Fix to repair spots or Recreate to remix",
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = onClearReferencePhoto,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove Uploaded Photo",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = photoEditMode == "FIX",
                            onClick = { onPhotoEditModeChange("FIX") },
                            leadingIcon = {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Fix / Repair Image", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("image_photo_action_fix"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonLime,
                                selectedLabelColor = CyberBackground,
                                selectedLeadingIconColor = CyberBackground,
                                containerColor = CyberSurface,
                                labelColor = TextPrimary
                            )
                        )
                        FilterChip(
                            selected = photoEditMode == "RECREATE",
                            onClick = { onPhotoEditModeChange("RECREATE") },
                            leadingIcon = {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Recreate Image", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("image_photo_action_recreate"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan,
                                selectedLabelColor = CyberBackground,
                                selectedLeadingIconColor = CyberBackground,
                                containerColor = CyberSurface,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = prompt,
                onValueChange = onPromptChange,
                textStyle = TextStyle(fontSize = 16.sp),
                label = {
                    Text(
                        if (hasReferencePhoto) "Describe what to fix or recreate in your photo..."
                        else "Type or tap mic to describe your image...",
                        fontSize = 13.sp,
                        color = NeonCyan
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ChatInputBoxSurface,
                    unfocusedContainerColor = ChatInputBoxSurface,
                    focusedTextColor = NeonCyan,
                    unfocusedTextColor = NeonGreen,
                    cursorColor = NeonLime,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = CyberBorder
                ),
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("image_prompt_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Aspect Ratio & Screen Target", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("9:16 (Phone)", "1:1 (Square)", "16:9 (Laptop)", "21:9 (Ultrawide TV)", "4:3 (Desktop)").forEach { ratio ->
                        FilterChip(
                            selected = aspectRatio == ratio || aspectRatio == ratio.split(" ")[0],
                            onClick = { onAspectRatioChange(ratio.split(" ")[0]) },
                            label = { Text(ratio, fontSize = 13.sp, fontFamily = FontFamily.Default) },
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

            Text("Visual Style", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Cyberpunk", "Hyper-realistic", "Anime", "Concept Art", "Pixel Art").forEach { s ->
                        FilterChip(
                            selected = style == s,
                            onClick = { onStyleChange(s) },
                            label = { Text(s, fontSize = 13.sp, fontFamily = FontFamily.Default) },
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
        }
    }
}

@Composable
private fun VideoConfigCard(
    prompt: String,
    onPromptChange: (String) -> Unit,
    aspectRatio: String,
    onAspectRatioChange: (String) -> Unit,
    durationSeconds: Int,
    onDurationChange: (Int) -> Unit,
    motion: String,
    onMotionChange: (String) -> Unit,
    hasReferencePhoto: Boolean = false,
    onPickPhotoClick: () -> Unit = {},
    onVoicePromptClick: () -> Unit = {},
    onOpenVideoEditor: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, CyberBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Text, Voice or Image to AI Video",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonAmber,
                    fontFamily = FontFamily.Default,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = onVoicePromptClick,
                    modifier = Modifier
                        .size(48.dp)
                        .background(NeonAmber.copy(alpha = 0.14f), CircleShape)
                        .border(1.dp, NeonAmber.copy(alpha = 0.7f), CircleShape)
                        .testTag("video_voice_prompt_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Speak Video Prompt",
                        tint = NeonAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(
                    onClick = onPickPhotoClick,
                    border = BorderStroke(1.dp, if (hasReferencePhoto) NeonLime else NeonCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (hasReferencePhoto) NeonLime else NeonCyan),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("video_pick_photo_button")
                ) {
                    Text(
                        text = if (hasReferencePhoto) "Image Ready ✓" else "Animate Image",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Default
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = prompt,
                onValueChange = onPromptChange,
                textStyle = TextStyle(fontSize = 16.sp),
                label = { Text("Type or tap mic to describe your AI video clip...", fontSize = 13.sp, color = NeonAmber) },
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
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("video_prompt_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Aspect Ratio (16:9 Landscape or 9:16 Portrait)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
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
                        "16:9" to "16:9 (Landscape)",
                        "9:16" to "9:16 (Portrait)"
                    ).forEach { (ratioVal, ratioLabel) ->
                        FilterChip(
                            selected = aspectRatio == ratioVal,
                            onClick = { onAspectRatioChange(ratioVal) },
                            label = { Text(ratioLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(if (ratioVal == "9:16") "video_aspect_9_16" else "video_aspect_16_9"),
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

            Text("Veo Clip Duration (4–8s MP4 • Extendable in Video Editor)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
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
                        4 to "4s Veo Fast",
                        6 to "6s Veo",
                        8 to "8s Veo"
                    ).forEach { (dur, label) ->
                        FilterChip(
                            selected = durationSeconds == dur,
                            onClick = { onDurationChange(dur) },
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

            Text("Camera & Motion Dynamism", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Subtle", "Dynamic", "Cinematic Orbit").forEach { m ->
                        FilterChip(
                            selected = motion == m,
                            onClick = { onMotionChange(m) },
                            label = { Text(m, fontSize = 13.sp, fontFamily = FontFamily.Default) },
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

            // Direct Bridge to Full Video Editing Editor (Fix / Recreate / Enhance / Extend +5s, +15s, +30s)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("video_config_open_editor_card"),
                colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, NeonViolet)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Need longer than 30s or AI editing tools?",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeonViolet,
                        fontFamily = FontFamily.Default
                    )
                    Text(
                        text = "Open the Full Video Editor to Fix, Recreate, or Enhance clips with AI tools, and extend lengths by +5s, +15s, or +30s repeatedly.",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        lineHeight = 18.sp
                    )
                    ElevatedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenVideoEditor()
                        },
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = NeonViolet,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("open_full_video_editor_button")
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
    }
}

@Composable
private fun Model3DConfigCard(
    prompt: String,
    onPromptChange: (String) -> Unit,
    format: String,
    onFormatChange: (String) -> Unit,
    density: String,
    onDensityChange: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, CyberBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("3D Model Generation", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NeonViolet, fontFamily = FontFamily.Default)
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = prompt,
                onValueChange = onPromptChange,
                textStyle = TextStyle(fontSize = 16.sp),
                label = { Text("Describe 3D model geometry (e.g. cyber helmet, drone)...", fontSize = 13.sp, color = NeonViolet) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ChatInputBoxSurface,
                    unfocusedContainerColor = ChatInputBoxSurface,
                    focusedTextColor = NeonCyan,
                    unfocusedTextColor = NeonGreen,
                    cursorColor = NeonLime,
                    focusedBorderColor = NeonViolet,
                    unfocusedBorderColor = CyberBorder
                ),
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("model3d_prompt_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Export Mesh Format", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("STL", "GLTF", "OBJ").forEach { fmt ->
                    FilterChip(
                        selected = format == fmt,
                        onClick = { onFormatChange(fmt) },
                        label = { Text(fmt, fontSize = 13.sp, fontFamily = FontFamily.Default) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonViolet,
                            selectedLabelColor = TextPrimary,
                            containerColor = CyberSurfaceVariant,
                            labelColor = TextPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text("Polygon Density", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Low-Poly", "Medium Mesh", "High-Density").forEach { d ->
                        FilterChip(
                            selected = density == d,
                            onClick = { onDensityChange(d) },
                            label = { Text(d, fontSize = 13.sp, fontFamily = FontFamily.Default) },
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
        }
    }
}

@Composable
private fun MusicConfigCard(
    prompt: String,
    onPromptChange: (String) -> Unit,
    genre: String,
    onGenreChange: (String) -> Unit,
    mood: String,
    onMoodChange: (String) -> Unit,
    length: String,
    onLengthChange: (String) -> Unit,
    tempoBpm: Float,
    onTempoChange: (Float) -> Unit,
    musicModelTier: String = com.example.ai.LyriaLiveMusicEngine.MODEL_CLIP_PREVIEW,
    onMusicModelTierChange: (String) -> Unit = {},
    createMusicVideo: Boolean = true,
    onCreateMusicVideoChange: (Boolean) -> Unit = {},
    hasReferencePhoto: Boolean = false,
    onPickPhotoClick: () -> Unit = {},
    onVoicePromptClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, CyberBorder)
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
                    Text("Music + Music Video Creator", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeonMagenta, fontFamily = FontFamily.Default)
                }
                IconButton(
                    onClick = onVoicePromptClick,
                    modifier = Modifier
                        .size(48.dp)
                        .background(NeonMagenta.copy(alpha = 0.14f), CircleShape)
                        .border(1.dp, NeonMagenta.copy(alpha = 0.7f), CircleShape)
                        .testTag("music_voice_prompt_button")
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Speak Music Prompt", tint = NeonMagenta, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(
                    onClick = onPickPhotoClick,
                    border = BorderStroke(1.dp, if (hasReferencePhoto) NeonLime else NeonCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (hasReferencePhoto) NeonLime else NeonCyan),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("music_pick_photo_button")
                ) {
                    Text(if (hasReferencePhoto) "Cover Ready ✓" else "Cover Photo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Create an AI Song alone OR a full synced AI Music Video (playable audio + animated visuals)", fontSize = 12.sp, color = TextSecondary)
            Spacer(modifier = Modifier.height(10.dp))

            // Primary Output Mode: Music + Music Video vs Audio Track Only
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = createMusicVideo,
                    onClick = { onCreateMusicVideoChange(true) },
                    leadingIcon = {
                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Music + Music Video", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("music_output_music_video"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonMagenta,
                        selectedLabelColor = CyberBackground,
                        selectedLeadingIconColor = CyberBackground,
                        containerColor = CyberSurfaceVariant,
                        labelColor = TextPrimary
                    )
                )
                FilterChip(
                    selected = !createMusicVideo,
                    onClick = { onCreateMusicVideoChange(false) },
                    leadingIcon = {
                        Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Audio Track Only", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("music_output_audio_only"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan,
                        selectedLabelColor = CyberBackground,
                        selectedLeadingIconColor = CyberBackground,
                        containerColor = CyberSurfaceVariant,
                        labelColor = TextPrimary
                    )
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = musicModelTier == com.example.ai.LyriaLiveMusicEngine.MODEL_CLIP_PREVIEW,
                        onClick = { onMusicModelTierChange(com.example.ai.LyriaLiveMusicEngine.MODEL_CLIP_PREVIEW) },
                        label = { Text("Studio Clip (<=30s)", fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("music_model_clip"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan,
                            selectedLabelColor = CyberBackground,
                            containerColor = CyberSurfaceVariant,
                            labelColor = TextPrimary
                        )
                    )
                    FilterChip(
                        selected = musicModelTier == com.example.ai.LyriaLiveMusicEngine.MODEL_PRO_PREVIEW,
                        onClick = { onMusicModelTierChange(com.example.ai.LyriaLiveMusicEngine.MODEL_PRO_PREVIEW) },
                        label = { Text("Studio Pro (Full Track)", fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("music_model_pro"),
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
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, CyberSurface.copy(alpha = 0.85f))))
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = prompt,
                onValueChange = onPromptChange,
                textStyle = TextStyle(fontSize = 16.sp),
                label = { Text("Flow description (synth leads, bassline, rhythm)...", fontSize = 13.sp, color = NeonMagenta) },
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
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("music_prompt_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Flow Genre", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Synthwave", "Cyberpunk", "Trap Flow", "Lo-Fi Beats", "Dark Electro", "Cinematic").forEach { g ->
                        FilterChip(
                            selected = genre == g,
                            onClick = { onGenreChange(g) },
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

            Text("Flow Mood", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Energetic", "Dark", "Chill", "Epic", "Melancholic").forEach { m ->
                        FilterChip(
                            selected = mood == m,
                            onClick = { onMoodChange(m) },
                            label = { Text(m, fontSize = 13.sp, fontFamily = FontFamily.Default) },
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Flow Tempo: ${tempoBpm.toInt()} BPM", fontSize = 13.sp, color = TextSecondary, fontFamily = FontFamily.Default)
                Text("Duration: $length", fontSize = 13.sp, color = NeonMagenta, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default)
            }
            Slider(
                value = tempoBpm,
                onValueChange = onTempoChange,
                valueRange = 60f..180f,
                colors = SliderDefaults.colors(
                    thumbColor = NeonMagenta,
                    activeTrackColor = NeonMagenta,
                    inactiveTrackColor = CyberSurfaceHighlight
                )
            )

            val durationOptions = if (musicModelTier == com.example.ai.LyriaLiveMusicEngine.MODEL_PRO_PREVIEW) {
                listOf("15s", "30s", "60s (Pro Full)")
            } else {
                listOf("5s", "15s", "30s (Max Gen)")
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    durationOptions.forEach { l ->
                        FilterChip(
                            selected = length == l || length == l.split(" ")[0],
                            onClick = { onLengthChange(l.split(" ")[0]) },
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
        }
    }
}

@Composable
private fun AvatarConfigCard(
    prompt: String,
    onPromptChange: (String) -> Unit,
    style: String,
    onStyleChange: (String) -> Unit,
    framing: String,
    onFramingChange: (String) -> Unit,
    referenceMediaPath: String = "",
    photoEditMode: String = "FIX",
    onPhotoEditModeChange: (String) -> Unit = {},
    onClearReferencePhoto: () -> Unit = {},
    onPickPhotoClick: () -> Unit = {},
    onVoicePromptClick: () -> Unit = {}
) {
    val hasReferencePhoto = referenceMediaPath.isNotBlank()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CyberSurface.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(3.5.dp, NeonLime)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AI Avatar Creator",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonLime,
                    fontFamily = FontFamily.Default,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onVoicePromptClick,
                    modifier = Modifier
                        .size(48.dp)
                        .background(NeonLime.copy(alpha = 0.14f), CircleShape)
                        .border(1.dp, NeonLime.copy(alpha = 0.7f), CircleShape)
                        .testTag("avatar_voice_prompt_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Speak Avatar Prompt",
                        tint = NeonLime,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(
                    onClick = onPickPhotoClick,
                    border = BorderStroke(1.dp, if (hasReferencePhoto) NeonLime else NeonCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (hasReferencePhoto) NeonLime else NeonCyan),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("avatar_pick_photo_button")
                ) {
                    Text(
                        text = if (hasReferencePhoto) "Photo Ready ✓" else "Upload Photo",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (hasReferencePhoto) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = photoEditMode == "FIX",
                        onClick = { onPhotoEditModeChange("FIX") },
                        label = { Text("Fix Portrait", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = photoEditMode == "RECREATE",
                        onClick = { onPhotoEditModeChange("RECREATE") },
                        label = { Text("Recreate Avatar", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                    IconButton(onClick = onClearReferencePhoto, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Remove Photo", tint = TextMuted)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = prompt,
                onValueChange = onPromptChange,
                textStyle = TextStyle(fontSize = 16.sp),
                label = { Text("Describe character persona, outfit, hairstyle, lighting...", fontSize = 13.sp, color = NeonLime) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ChatInputBoxSurface,
                    unfocusedContainerColor = ChatInputBoxSurface,
                    focusedTextColor = NeonCyan,
                    unfocusedTextColor = NeonGreen,
                    cursorColor = NeonLime,
                    focusedBorderColor = NeonLime,
                    unfocusedBorderColor = CyberBorder
                ),
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("avatar_prompt_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Camera Shot Framing", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Face Close-Up", "Half Body", "Full Body").forEach { f ->
                        FilterChip(
                            selected = framing.equals(f, ignoreCase = true) || (framing == "Headshot" && f == "Face Close-Up"),
                            onClick = { onFramingChange(f) },
                            label = { Text(f, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonLime,
                                selectedLabelColor = CyberBackground,
                                containerColor = CyberSurfaceVariant.copy(alpha = 0.7f),
                                labelColor = TextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = framing.equals(f, ignoreCase = true),
                                borderColor = CyberBorder,
                                selectedBorderColor = NeonLime,
                                borderWidth = 2.dp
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

            Text("Visual Aesthetic & Style", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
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
                        "Gamer / Cyberpunk",
                        "Executive Business",
                        "Casual Everyday",
                        "Cinematic Anime",
                        "Photorealistic Cinematic"
                    ).forEach { s ->
                        FilterChip(
                            selected = style == s,
                            onClick = { onStyleChange(s) },
                            label = { Text(s, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan,
                                selectedLabelColor = CyberBackground,
                                containerColor = CyberSurfaceVariant.copy(alpha = 0.7f),
                                labelColor = TextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = style == s,
                                borderColor = CyberBorder,
                                selectedBorderColor = NeonCyan,
                                borderWidth = 2.dp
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

            Text("Quick Avatar Generation Presets:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onFramingChange("Face Close-Up")
                            onStyleChange("Gamer / Cyberpunk")
                            onPromptChange("Neon gamer streamer portrait with glowing LED headset, purple cyber lighting, cinematic depth of field")
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        border = BorderStroke(1.5.dp, NeonCyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Gamer Streamer", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            onFramingChange("Half Body")
                            onStyleChange("Executive Business")
                            onPromptChange("Executive tech founder in sharp modern suit, standing in futuristic glass office tower, realistic studio lighting")
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                        border = BorderStroke(1.5.dp, NeonLime),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Executive Founder", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            onFramingChange("Full Body")
                            onStyleChange("Photorealistic Cinematic")
                            onPromptChange("Full body action pose of futuristic urban character in street tech apparel, standing on rainy city street with glowing planet background")
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber),
                        border = BorderStroke(1.5.dp, NeonAmber),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Sci-Fi Hero", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            onFramingChange("Face Close-Up")
                            onStyleChange("Cinematic Anime")
                            onPromptChange("High detailed anime protagonist portrait with vibrant blue hair, expressive eyes, dynamic wind effect, 4k render")
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonMagenta),
                        border = BorderStroke(1.5.dp, NeonMagenta),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Anime Hero", fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
        }
    }
}

@Composable
private fun SpeechConfigCard(
    prompt: String,
    onPromptChange: (String) -> Unit,
    voiceName: String,
    onVoiceNameChange: (String) -> Unit,
    onVoicePromptClick: () -> Unit = {}
) {
    GlassCard(
        accent = ElectricBlue,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("speech_config_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Gemini 3.1 Flash Speech TTS",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = ElectricBlue
                )
                Text(
                    text = "Synthesizes spoken narration WAV audio (App Check protected)",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
                onClick = onVoicePromptClick,
                modifier = Modifier
                    .size(48.dp)
                    .background(ElectricBlue.copy(alpha = 0.14f), CircleShape)
                    .border(1.dp, ElectricBlue.copy(alpha = 0.7f), CircleShape)
                    .testTag("speech_voice_prompt_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Dictate Speech Script",
                    tint = ElectricBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = prompt,
            onValueChange = onPromptChange,
            textStyle = TextStyle(fontSize = 16.sp),
            label = { Text("Enter narration script to speak aloud...", fontSize = 13.sp, color = ElectricBlue) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ChatInputBoxSurface,
                unfocusedContainerColor = ChatInputBoxSurface,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextSecondary,
                cursorColor = ElectricCyan,
                focusedBorderColor = ElectricBlue,
                unfocusedBorderColor = CyberBorder
            ),
            minLines = 3,
            maxLines = 5,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("speech_prompt_input")
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text("Voice Persona (${AiForgeToolsEngine.MODEL_TTS})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AiForgeToolsEngine.SUPPORTED_TTS_VOICES.forEach { v ->
                val selected = voiceName == v
                FilterChip(
                    selected = selected,
                    onClick = { onVoiceNameChange(v) },
                    label = { Text(v, fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("speech_voice_chip_$v"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Ink,
                        containerColor = CyberSurfaceVariant,
                        labelColor = TextPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Sample Scripts", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Sci-Fi Trailer" to "In a city powered by quantum neural nets, one engineer discovers the code that rewrites reality.",
                "Product Launch" to "Meet AiForge: research with live sources, execute Python analytics, and sculpt 3D prints in seconds.",
                "Documentary" to "Deep beneath the solar photosphere, magnetic plasma loops stretch hundreds of thousands of kilometers into space."
            ).forEach { (label, script) ->
                OutlinedButton(
                    onClick = { onPromptChange(script) },
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AiSynthesisPulseFeedbackPanel(
    modeLabel: String,
    stageText: String,
    currentStep: Int,
    progress: Float,
    remainingCountdownSeconds: Float = 0f,
    totalCountdownSeconds: Float = 15f,
    accentColor: Color
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ai_pulse_panel")

    // Outer radar ring scale & alpha pulse
    val outerRingScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.38f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_ring_scale"
    )
    val outerRingAlpha by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_ring_alpha"
    )

    // Inner core breathing glow
    val coreGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "core_glow_alpha"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0.05f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "synthesis_progress"
    )

    val displayRemaining = if (remainingCountdownSeconds > 0f) {
        remainingCountdownSeconds
    } else {
        (totalCountdownSeconds * (1f - animatedProgress)).coerceAtLeast(0.1f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("create_ai_loading_panel"),
        colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = coreGlowAlpha))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.12f),
                            CyberSurfaceVariant,
                            NeonMagenta.copy(alpha = 0.08f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Pulsing concentric indicator with CircularProgressIndicator
                    Box(
                        modifier = Modifier.size(42.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .scale(outerRingScale)
                                .border(1.5.dp, accentColor.copy(alpha = outerRingAlpha), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(accentColor.copy(alpha = coreGlowAlpha * 0.25f), CircleShape)
                        )
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(22.dp)
                                .testTag("create_ai_circular_spinner"),
                            color = accentColor,
                            strokeWidth = 2.5.dp
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "SYNTHESIZING ${modeLabel.uppercase()}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                fontFamily = FontFamily.Default
                            )
                            Box(
                                modifier = Modifier
                                    .background(accentColor.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "STEP $currentStep/3",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    fontFamily = FontFamily.Default
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = stageText.ifBlank { "Processing neural pipeline..." },
                            fontSize = 13.sp,
                            color = TextPrimary,
                            modifier = Modifier.testTag("create_ai_stage_text")
                        )
                    }
                }

                // Visual Countdown Timer Pill + Percentage Readout
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.testTag("create_countdown_timer")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(CyberSurface, RoundedCornerShape(6.dp))
                            .border(1.dp, NeonLime.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = "Countdown Timer",
                            tint = NeonLime,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = String.format(Locale.US, "%04.1fs LEFT", displayRemaining),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Default,
                            color = NeonLime,
                            modifier = Modifier.testTag("create_countdown_timer_text")
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${(animatedProgress * 100).toInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Default,
                        color = accentColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .testTag("create_ai_progress_indicator"),
                color = accentColor,
                trackColor = CyberBackground
            )
        }
    }
}

@Composable
private fun ImageAndAvatarLoadingSpinnerOverlayCard(
    mode: CreateMode,
    stageText: String,
    currentStep: Int,
    progress: Float,
    remainingCountdownSeconds: Float,
    totalCountdownSeconds: Float,
    accentColor: Color
) {
    val infiniteTransition = rememberInfiniteTransition(label = "image_avatar_spinner_overlay")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spinner_halo_scale"
    )
    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.80f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spinner_halo_alpha"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0.08f, 1f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "image_avatar_spinner_progress"
    )
    val displayRemaining = if (remainingCountdownSeconds > 0f) {
        remainingCountdownSeconds
    } else {
        (totalCountdownSeconds * (1f - animatedProgress)).coerceAtLeast(0.1f)
    }
    val elapsedSeconds = (totalCountdownSeconds - displayRemaining).coerceAtLeast(0.1f)

    val titleBadge = if (mode == CreateMode.AVATARS) {
        "AI AVATAR PORTRAIT ENGINE • LIVE PHOTO SYNTHESIS"
    } else {
        "AI PHOTO DIFFUSION ENGINE • LIVE IMAGE SYNTHESIS"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("image_avatar_loading_spinner_overlay"),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF070D19).copy(alpha = 0.96f)),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(2.dp, accentColor.copy(alpha = 0.9f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.16f),
                            Color(0xFF070D19),
                            NeonMagenta.copy(alpha = 0.10f)
                        )
                    )
                )
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Prominent Dual-Ring Loading Spinner
            Box(
                modifier = Modifier.size(76.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .scale(haloScale)
                        .background(accentColor.copy(alpha = haloAlpha * 0.18f), CircleShape)
                        .border(2.dp, accentColor.copy(alpha = haloAlpha), CircleShape)
                )
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("image_avatar_loading_spinner"),
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.18f),
                    strokeWidth = 4.dp
                )
                Text(
                    text = "${(animatedProgress * 100).toInt()}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    fontFamily = FontFamily.Monospace
                )
            }

            Text(
                text = titleBadge,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                letterSpacing = 0.8.sp
            )

            Text(
                text = stageText.ifBlank {
                    if (mode == CreateMode.AVATARS) {
                        "Generating photorealistic AI character portrait..."
                    } else {
                        "Generating high-definition AI photograph..."
                    }
                },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.testTag("image_avatar_spinner_stage_text")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(CyberSurfaceVariant, RoundedCornerShape(8.dp))
                        .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI Photo Model Active",
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "STAGE $currentStep/3 • REAL AI PHOTO",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(CyberSurfaceVariant, RoundedCornerShape(8.dp))
                        .border(1.dp, NeonLime.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("image_avatar_spinner_timer_badge")
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Elapsed and Remaining Time",
                        tint = NeonLime,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = String.format(Locale.US, "%.1fs • %.1fs LEFT", elapsedSeconds, displayRemaining),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeonLime,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accentColor,
                trackColor = CyberBackground
            )
        }
    }
}


