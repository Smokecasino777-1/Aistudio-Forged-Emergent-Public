package com.example.assistant

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.about.LegalAgreementGateBanner
import com.example.about.LegalAgreementManager
import com.example.ai.AiEnginePowerHubSheet
import com.example.ai.AiForgeToolsEngine
import com.example.ai.AiProviderManager
import com.example.ai.AiRoutingMode
import com.example.ai.GeminiForgeEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.audio.ImmersiveAudioManager
import com.example.audio.ReadAloudManager
import com.example.audio.ReadOutLoudButton
import com.example.audio.rememberReadAloudManager
import com.example.billing.DigitalGoodActionType
import com.example.billing.PreFlightCreditConfirmationDialog
import com.example.billing.TokenCostQuote
import com.example.billing.TokenPricingEngine
import com.example.data.AllowanceManager
import com.example.data.UsageGuard
import com.example.data.UsageGuardBlockType
import com.example.data.UsageGuardDecision
import com.example.data.UsageGuardUpgradeDialog
import com.example.limits.MandatoryAccountLockBanner
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.components.GlassCard
import com.example.ui.theme.BindAiEdgePulseEffect
import com.example.ui.theme.backlitTitleStyle
import com.example.ui.theme.ChatBubbleSurface
import com.example.ui.theme.ChatInputBoxSurface
import com.example.ui.theme.Crimson
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IceWhite
import com.example.ui.theme.Ink
import com.example.ui.theme.MatrixGreen
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DeploymentManager
import com.example.util.DeploymentStatus
import com.example.wallpaper.setMatrixLiveWallpaper
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(
    allowanceManager: AllowanceManager,
    readAloudManager: ReadAloudManager? = null,
    initialMode: AssistantMode = AssistantMode.CREATIVE,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    onNavigateToCreate: (prompt: String) -> Unit,
    onRequestAccountSignIn: () -> Unit = {},
    onRequestLegalDisclaimer: () -> Unit = {},
    onNavigateToUpgradePlan: () -> Unit = {},
    isMasterAdmin: Boolean = false,
    modifier: Modifier = Modifier
) {
    var currentMode by remember { mutableStateOf(initialMode) }
    var inputText by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }
    BindAiEdgePulseEffect(
        active = isThinking,
        label = "AiForge ${currentMode.title} Thinking..."
    )
    var autoReadAloud by remember { mutableStateOf(false) }
    var localFullscreen by remember { mutableStateOf(false) }
    val activeFullscreen = if (onToggleFullscreen != null) isFullscreen else localFullscreen
    var overflowExpanded by remember { mutableStateOf(false) }
    var upgradeDialogDecision by remember { mutableStateOf<UsageGuardDecision?>(null) }
    var pendingAssistantQuote by remember { mutableStateOf<TokenCostQuote?>(null) }
    var pendingAssistantAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var assistantErrorMessage by remember { mutableStateOf<String?>(null) }
    var showAssistantPowerHub by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val activeReadAloud = readAloudManager ?: rememberReadAloudManager()
    val allowanceState by allowanceManager.state.collectAsState()
    val aiProviderManager = remember(context) { AiProviderManager.getInstance(context) }
    val aiEngineState by aiProviderManager.engineState.collectAsState()
    val legalState by LegalAgreementManager.state.collectAsState()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val pendingAttachments = remember { mutableStateListOf<AssistantAttachment>() }

    fun resolveDisplayName(uri: Uri, fallback: String): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback
    }

    fun attachUri(uri: Uri, defaultMime: String, fallbackName: String) {
        scope.launch {
            val attachmentResult = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = context.contentResolver.getType(uri) ?: defaultMime
                    val name = resolveDisplayName(uri, fallbackName)
                    val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Unable to read selected file.")
                    if (rawBytes.isEmpty()) {
                        throw IllegalStateException("Selected file is empty.")
                    }
                    if (rawBytes.size > AiForgeToolsEngine.MAX_INLINE_BYTES) {
                        throw IllegalStateException("File exceeds 20 MB Firebase AI Logic inline limit.")
                    }
                    val sizeKb = (rawBytes.size / 1024).coerceAtLeast(1)
                    val sizeLabel = if (sizeKb >= 1024) {
                        String.format(java.util.Locale.US, "%.1f MB", sizeKb / 1024f)
                    } else {
                        "$sizeKb KB"
                    }
                    AssistantAttachment(
                        displayName = name,
                        mimeType = mime,
                        bytes = rawBytes,
                        sizeLabel = sizeLabel
                    )
                }
            }
            attachmentResult.fold(
                onSuccess = { att ->
                    pendingAttachments.add(att)
                    snackbarHostState.showSnackbar("Attached ${att.displayName} (${att.sizeLabel})")
                },
                onFailure = { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Could not attach file")
                }
            )
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachUri(uri, "image/jpeg", "image_${System.currentTimeMillis()}.jpg")
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            attachUri(uri, "application/pdf", "document_${System.currentTimeMillis()}.pdf")
        }
    }

    // Pre-populate sample conversations including Auto, Research, Code & Tasking Help
    val messages = remember {
        mutableStateListOf(
            AssistantMessage(
                isUser = false,
                text = "Welcome to Forger Ai Assistant! Pick Auto to route automatically, Research for live web grounding with sources, Code AI for Python execution, or attach an image/PDF.",
                mode = AssistantMode.AUTO,
                taskSteps = listOf(
                    "Use Auto mode to route to Research, Python Code, or Create Studio.",
                    "Use Research mode for Google Search & clickable source cards.",
                    "Attach photos or PDFs (up to 20 MB) for multi-turn analysis."
                )
            ),
            AssistantMessage(
                isUser = true,
                text = "How can I expand a cyber street concept into a vivid prompt?",
                mode = AssistantMode.CREATIVE
            ),
            AssistantMessage(
                isUser = false,
                text = "Here is an optimized cinematic prompt with volumetric lighting and atmospheric rain reflections:",
                mode = AssistantMode.CREATIVE,
                extractedPrompt = "Hyper-detailed Neo-Shinjuku alleyway bathed in wet neon cyan and violet reflections, dense smog, holographic kanji advertisements flickering in rain puddles, 8k resolution, cinematic composition."
            )
        )
    }

    fun submitAssistantQuery(rawQuery: String, displayText: String = rawQuery) {
        val currentAttachments = pendingAttachments.toList()
        val userQuery = rawQuery.trim().ifEmpty {
            if (currentAttachments.isNotEmpty()) {
                "Analyze the attached ${currentAttachments.joinToString { it.displayName }}."
            } else {
                ""
            }
        }
        if (userQuery.isEmpty() || isThinking) return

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
            return
        }

        if (rawQuery == inputText) {
            inputText = ""
        }
        pendingAttachments.clear()

        val shownUserText = displayText.trim().ifEmpty { userQuery }
        messages.add(
            AssistantMessage(
                isUser = true,
                text = shownUserText,
                mode = currentMode,
                attachmentNames = currentAttachments.map { "${it.displayName} (${it.sizeLabel})" }
            )
        )

        assistantErrorMessage = null
        isThinking = true
        scope.launch {
            try {
                val remoteGuard = UsageGuard.checkFirestoreQuotaBeforeAiRequest(context, allowanceManager)
                if (!remoteGuard.allowed) {
                    if (remoteGuard.blockType == UsageGuardBlockType.MONTHLY_QUOTA_EXCEEDED_UPGRADE_REQUIRED) {
                        upgradeDialogDecision = remoteGuard
                    }
                    snackbarHostState.showSnackbar(remoteGuard.message)
                    return@launch
                }

                val toolResult = GeminiForgeEngine.generateAssistantToolReply(
                    query = userQuery,
                    mode = currentMode,
                    history = messages.dropLast(1),
                    attachments = currentAttachments
                )

                UsageGuard.recordCompletedAiGeneration(
                    context = context,
                    allowanceManager = allowanceManager,
                    modeLabel = "Assistant (${currentMode.title})",
                    promptSummary = shownUserText,
                    modelUsed = toolResult.modelUsed.ifBlank { aiEngineState.routingMode.name }
                )

                val newMsg = AssistantMessage(
                    isUser = false,
                    text = toolResult.text,
                    mode = currentMode,
                    extractedPrompt = toolResult.extractedPrompt,
                    taskSteps = toolResult.taskSteps,
                    sources = toolResult.sources,
                    executableCode = toolResult.executableCode,
                    executionOutput = toolResult.executionOutput,
                    routedTarget = toolResult.routedTarget?.badge
                )
                messages.add(newMsg)

                if (autoReadAloud) {
                    activeReadAloud.speak(
                        rawText = toolResult.text + (toolResult.extractedPrompt?.let { ". Recommended prompt: $it" } ?: ""),
                        tag = "msg_${newMsg.id}"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val err = e.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: e.message?.takeIf { it.isNotBlank() }
                    ?: "Assistant AI request failed"
                assistantErrorMessage = err
                snackbarHostState.showSnackbar(err)
            } finally {
                isThinking = false
            }
        }
    }

    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Quick suggestion prompts based on current mode
    val suggestions = when (currentMode) {
        AssistantMode.AUTO -> listOf(
            "Search the latest Gemini AI Logic Android docs",
            "Write & run Python to solve 15! / 2^10",
            "Generate a futuristic glass city image prompt",
            "Design a parametric OpenSCAD phone stand"
        )
        AssistantMode.RESEARCH -> listOf(
            "Latest Android Jetpack Compose 1.8 release notes",
            "Compare PLA vs PETG print strength for functional parts",
            "What is OpenSCAD manifold CSG tolerance?",
            "Best practices for Firebase App Check Play Integrity"
        )
        AssistantMode.CREATIVE -> listOf(
            "Expand a synthwave city concept",
            "Generate 3D drone prompt",
            "Suggest visual style for tactical avatar",
            "Create music prompt for dark EDM"
        )
        AssistantMode.TASKING -> listOf(
            "Break down tasks to launch a 3D game asset pack",
            "Step-by-step plan for a 15s cyber promo video",
            "Task checklist for creating a music track + cover art",
            "Help me organize a daily creative workflow"
        )
        AssistantMode.CODE -> listOf(
            "Calculate compound interest in Python for 10 years at 7%",
            "Run Python to analyze [12, 18, 25, 31, 44] stats",
            "How do I render STL mesh in Compose?",
            "Explain Room database reactive Flow"
        )
        AssistantMode.DEPLOY -> listOf(
            "Google Play Creator policy checks",
            "Anti-double-account free tier protection",
            "Android zero-permission photo picker setup",
            "Handling API limits and rate throttling"
        )
        AssistantMode.BROWSER -> listOf(
            "Connect to remote instance",
            "Complex task orchestration",
            "Remote viewport sync",
            "Automated task execution"
        )
    }

    val densityDims = com.example.ui.theme.rememberAnimatedDensityDimensions()

    AnimatedCyberBackground(
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val latestAssistantReply = messages.lastOrNull { !it.isUser }?.let { msg ->
                buildString {
                    append(msg.text)
                    if (msg.taskSteps.isNotEmpty()) {
                        append(". Tasking steps: ")
                        msg.taskSteps.forEachIndexed { idx, s -> append("Step ${idx + 1}: $s. ") }
                    }
                    if (!msg.extractedPrompt.isNullOrBlank()) {
                        append(" Recommended prompt: ${msg.extractedPrompt}")
                    }
                }
            } ?: "Welcome to AiForge Assistant and Tasking Help."

            // Compact 1-line Header (~48dp) + Star Live Wallpaper + Fullscreen Toggle + Overflow "⋮" Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when (currentMode) {
                            AssistantMode.AUTO -> Icons.Default.AutoAwesome
                            AssistantMode.RESEARCH -> Icons.Default.Public
                            AssistantMode.CODE -> Icons.Default.Code
                            else -> Icons.Default.AutoAwesome
                        },
                        contentDescription = null,
                        tint = when (currentMode) {
                            AssistantMode.AUTO -> ElectricCyan
                            AssistantMode.RESEARCH -> Crimson
                            AssistantMode.CREATIVE -> NeonMagenta
                            AssistantMode.TASKING -> NeonLime
                            AssistantMode.CODE -> ElectricBlue
                            AssistantMode.DEPLOY -> NeonAmber
                            AssistantMode.BROWSER -> NeonOrange
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (activeFullscreen) "FORGER AI • FULLSCREEN" else "FORGER AI • ${currentMode.title}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = backlitTitleStyle(
                            glowColor = if (isThinking) Crimson else ElectricBlue,
                            blurRadius = if (isThinking) 20f else 15f
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!activeFullscreen) {
                        Box(
                            modifier = Modifier
                                .background(CyberSurfaceVariant, RoundedCornerShape(10.dp))
                                .border(1.dp, CyberBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = when {
                                    allowanceState.isUnlimitedAdmin -> "PRO"
                                    !allowanceState.isAccountAuthenticated -> "LOCK"
                                    else -> "${allowanceState.remainingAllowance}/${allowanceState.maxAllowance}"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                color = when {
                                    allowanceState.isUnlimitedAdmin -> NeonMagenta
                                    !allowanceState.isAccountAuthenticated -> NeonRed
                                    allowanceState.remainingAllowance > 0 -> ElectricCyan
                                    else -> NeonRed
                                }
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            ImmersiveAudioManager.playClickSound()
                            setMatrixLiveWallpaper(context)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("assistant_live_wallpaper_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Set Matrix Live Wallpaper",
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (onToggleFullscreen != null) {
                                onToggleFullscreen()
                            } else {
                                localFullscreen = !localFullscreen
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("assistant_fullscreen_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (activeFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = if (activeFullscreen) "Exit Fullscreen Chat" else "Expand Chat Fullscreen",
                            tint = ElectricCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { overflowExpanded = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("assistant_overflow_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Chat actions menu",
                                tint = TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false },
                            modifier = Modifier
                                .background(CyberSurface)
                                .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (allowanceState.isUnlimitedAdmin) "UNLIMITED • MADE BY AIFORGE" else "${allowanceState.remainingAllowance} / ${allowanceState.maxAllowance} Left",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonMagenta
                                    )
                                },
                                onClick = { overflowExpanded = false },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            HorizontalDivider(color = CyberBorder)
                            DropdownMenuItem(
                                text = { Text("Paste Clipboard", fontSize = 14.sp, color = NeonAmber) },
                                leadingIcon = { Icon(Icons.Default.ContentPaste, contentDescription = null, tint = NeonAmber) },
                                onClick = {
                                    overflowExpanded = false
                                    ImmersiveAudioManager.playClickSound()
                                    val clip = clipboardManager.getText()?.text.orEmpty()
                                    if (clip.isNotBlank()) {
                                        inputText = if (inputText.isBlank()) clip else "$inputText $clip"
                                        scope.launch { snackbarHostState.showSnackbar("Pasted from clipboard") }
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("assistant_paste_button")
                            )
                            DropdownMenuItem(
                                text = { Text("Copy Latest Reply", fontSize = 14.sp, color = NeonCyan) },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = NeonCyan) },
                                onClick = {
                                    overflowExpanded = false
                                    ImmersiveAudioManager.playClickSound()
                                    clipboardManager.setText(AnnotatedString(latestAssistantReply))
                                    scope.launch { snackbarHostState.showSnackbar("Copied latest reply") }
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("assistant_copy_button")
                            )
                            DropdownMenuItem(
                                text = { Text("Share Transcript", fontSize = 14.sp, color = NeonMagenta) },
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = NeonMagenta) },
                                onClick = {
                                    overflowExpanded = false
                                    ImmersiveAudioManager.playClickSound()
                                    val transcript = messages.joinToString("\n\n") { "${if (it.isUser) "You" else "Forger Ai Assistant"}: ${it.text}" }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Forger Ai Assistant Transcript")
                                        putExtra(Intent.EXTRA_TEXT, transcript)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Assistant Transcript"))
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("assistant_share_button")
                            )
                            DropdownMenuItem(
                                text = { Text("Clear Chat", fontSize = 14.sp, color = NeonRed) },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = NeonRed) },
                                onClick = {
                                    overflowExpanded = false
                                    ImmersiveAudioManager.playClickSound()
                                    activeReadAloud.stop()
                                    messages.clear()
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("assistant_delete_button")
                            )
                        }
                    }
                }
            }

            // ONE Horizontally Scrollable Controls & Modes Row (~48dp with right-edge fade)
            if (!activeFullscreen) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(end = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReadOutLoudButton(
                            textToRead = latestAssistantReply,
                            readAloudManager = activeReadAloud,
                            utteranceTag = "assistant_latest_read_aloud",
                            labelWhenIdle = "Read Back",
                            labelWhenSpeaking = "Stop",
                            accentColor = NeonCyan,
                            testTag = "assistant_read_aloud_top_button"
                        )

                        FilterChip(
                            selected = autoReadAloud,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                autoReadAloud = !autoReadAloud
                            },
                            label = {
                                Text(
                                    text = if (autoReadAloud) "Auto-Read: ON" else "Auto-Read",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonLime,
                                selectedLabelColor = CyberBackground,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("assistant_auto_read_chip")
                        )

                        OutlinedButton(
                            onClick = {
                                ImmersiveAudioManager.playClickSound()
                                activeReadAloud.stop()
                                messages.clear()
                                messages.add(
                                    AssistantMessage(
                                        isUser = false,
                                        text = "Started a fresh new Forger Ai Assistant session! Select a mode and enter your goal.",
                                        mode = currentMode
                                    )
                                )
                            },
                            border = BorderStroke(1.dp, NeonLime),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("assistant_new_session_button")
                        ) {
                            Icon(Icons.Default.AddComment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Chat", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        AssistantMode.entries.forEach { mode ->
                            val isSelected = mode == currentMode
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    currentMode = mode
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (mode) {
                                            AssistantMode.AUTO -> Icons.Default.AutoAwesome
                                            AssistantMode.RESEARCH -> Icons.Default.Public
                                            AssistantMode.CREATIVE -> Icons.Default.Palette
                                            AssistantMode.TASKING -> Icons.Default.Checklist
                                            AssistantMode.CODE -> Icons.Default.Code
                                            AssistantMode.DEPLOY -> Icons.Default.CloudUpload
                                            AssistantMode.BROWSER -> Icons.Default.Launch
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = if (isSelected) Ink else Color(android.graphics.Color.parseColor(mode.colorHex))
                                    )
                                },
                                label = {
                                    Text(
                                        text = mode.title,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        color = if (isSelected) Ink else TextPrimary
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = when (mode) {
                                        AssistantMode.AUTO -> ElectricCyan
                                        AssistantMode.RESEARCH -> Crimson
                                        AssistantMode.CREATIVE -> NeonMagenta
                                        AssistantMode.TASKING -> NeonLime
                                        AssistantMode.CODE -> ElectricBlue
                                        AssistantMode.DEPLOY -> NeonAmber
                                        AssistantMode.BROWSER -> NeonOrange
                                    },
                                    containerColor = CyberSurfaceVariant
                                ),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("mode_chip_${mode.name}")
                            )
                        }
                    }

                    // Right-edge fade cue for scrollable strip
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(28.dp)
                            .height(48.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, CyberBackground.copy(alpha = 0.36f))
                                )
                            )
                    )
                }
            }

            // Messages Stream fills all remaining viewport space
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("assistant_messages_list"),
                contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!legalState.isConfirmed) {
                    item(key = "assistant_legal_banner") {
                        LegalAgreementGateBanner(
                            onReviewAndAcceptClick = onRequestLegalDisclaimer
                        )
                    }
                }

                if (!allowanceState.isAccountAuthenticated && !allowanceState.isUnlimitedAdmin) {
                    item(key = "assistant_account_lock_banner") {
                        MandatoryAccountLockBanner(
                            boundDeviceOwnerEmail = allowanceState.primaryDeviceFreeOwnerEmail,
                            deviceFreeUsed = allowanceState.deviceLifetimeFreeUsed,
                            onOpenAccountSignIn = onRequestAccountSignIn
                        )
                    }
                }

                item(key = "assistant_quick_suggestions") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val modeSuggestions = when (currentMode) {
                            AssistantMode.AUTO -> listOf("Research Compose 1.8", "Python 15! / 2^10", "Image prompt", "OpenSCAD stand")
                            AssistantMode.RESEARCH -> listOf("Android Jetpack news", "PLA vs PETG", "Firebase App Check", "OpenSCAD CSG")
                            AssistantMode.CREATIVE -> listOf("Expand synth city", "3D drone prompt", "Visual style", "EDM prompt")
                            AssistantMode.TASKING -> listOf("3D game pack plan", "15s promo plan", "Music + Art plan", "Workflow org")
                            AssistantMode.CODE -> listOf("Python: 10y 7% interest", "Python stats array", "Render STL in Compose", "Room DB Flow")
                            AssistantMode.DEPLOY -> listOf("Play Console prepare", "Full-stack hosting", "Web deployment plan", "Hosting automation")
                            AssistantMode.BROWSER -> listOf("Open remote management", "Connect to tasking browser", "Complex task automation", "Remote task execution")
                        }
                        modeSuggestions.forEach { prompt ->
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .background(CyberSurface, RoundedCornerShape(16.dp))
                                    .border(1.dp, CyberBorder.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                    .clickable {
                                        com.example.audio.ImmersiveAudioManager.playClickSound()
                                        inputText = prompt
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = prompt,
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    MessageBubble(
                        message = msg,
                        readAloudManager = activeReadAloud,
                        onUsePrompt = { p -> onNavigateToCreate(p) },
                        onCopy = { text ->
                            clipboardManager.setText(AnnotatedString(text))
                            scope.launch { snackbarHostState.showSnackbar("Copied to clipboard") }
                        },
                        onDeployAction = {
                            val quote = TokenPricingEngine.calculateQuote(
                                context = context,
                                actionType = DigitalGoodActionType.CLOUD_DEPLOY_HOST,
                                durationSeconds = 0,
                                customDescription = "AI Full-Stack Cloud Deployment & Hosting"
                            )
                            val runDeploy = {
                                scope.launch {
                                    UsageGuard.recordCompletedAiGeneration(
                                        context = context,
                                        allowanceManager = allowanceManager,
                                        modeLabel = "Cloud Deploy",
                                        promptSummary = "AI Full-Stack Cloud Deployment & Hosting",
                                        modelUsed = "gemini-flash-latest",
                                        consumeCredit = false
                                    )
                                    DeploymentManager.deployProject("android", "aiforge_app").collectLatest { status ->
                                        when (status) {
                                            is DeploymentStatus.Progress -> snackbarHostState.showSnackbar("${status.stage} (${status.percentage}%)")
                                            is DeploymentStatus.Success -> snackbarHostState.showSnackbar("DEPLOYED! URL: ${status.url}")
                                            is DeploymentStatus.Error -> snackbarHostState.showSnackbar("ERROR: ${status.message}")
                                            else -> {}
                                        }
                                    }
                                }
                            }
                            if (quote.isAdminExempt) {
                                runDeploy()
                            } else {
                                pendingAssistantQuote = quote
                                pendingAssistantAction = { runDeploy() }
                            }
                        },
                        onBrowserAction = {
                            val quote = TokenPricingEngine.calculateQuote(
                                context = context,
                                actionType = DigitalGoodActionType.REMOTE_TASK_BROWSER,
                                durationSeconds = 0,
                                customDescription = "Remote Tasking Browser Instance"
                            )
                            val runBrowser = {
                                scope.launch {
                                    UsageGuard.recordCompletedAiGeneration(
                                        context = context,
                                        allowanceManager = allowanceManager,
                                        modeLabel = "Remote Tasking Browser",
                                        promptSummary = "Remote Tasking Browser Execution",
                                        modelUsed = "gemini-flash-latest",
                                        consumeCredit = false
                                    )
                                    DeploymentManager.connectToRemoteBrowser("sess_cyber_88").collectLatest { statusMsg ->
                                        snackbarHostState.showSnackbar(statusMsg)
                                    }
                                }
                            }
                            if (quote.isAdminExempt) {
                                runBrowser()
                            } else {
                                pendingAssistantQuote = quote
                                pendingAssistantAction = { runBrowser() }
                            }
                        }
                    )
                }

                if (!assistantErrorMessage.isNullOrBlank()) {
                    item(key = "assistant_error_banner") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = NeonRed.copy(alpha = 0.14f)),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assistant_error_banner")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isMasterAdmin) {
                                        "Assistant AI Diagnostic (${aiEngineState.routingMode.displayName})"
                                    } else {
                                        "Assistant Response Issue"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonRed
                                )
                                Text(
                                    text = assistantErrorMessage ?: "",
                                    fontSize = 12.sp,
                                    color = TextPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (isMasterAdmin) {
                                        OutlinedButton(
                                            onClick = {
                                                aiProviderManager.setRoutingMode(AiRoutingMode.LOCAL_ENGINE)
                                                assistantErrorMessage = null
                                            },
                                            border = BorderStroke(1.dp, NeonLime),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Use Local Engine", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { showAssistantPowerHub = true },
                                            border = BorderStroke(1.dp, NeonCyan),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("AI Power Hub", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { assistantErrorMessage = null },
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
                }

                if (isThinking) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Thinking with AiForge...", fontSize = 14.sp, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            LaunchedEffect(isMasterAdmin) {
                if (!isMasterAdmin) {
                    showAssistantPowerHub = false
                }
            }

            if (showAssistantPowerHub && isMasterAdmin) {
                AiEnginePowerHubSheet(onDismiss = { showAssistantPowerHub = false })
            }

            if (pendingAttachments.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("assistant_pending_attachments_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pendingAttachments.forEachIndexed { idx, att ->
                        FilterChip(
                            selected = true,
                            onClick = { pendingAttachments.removeAt(idx) },
                            label = {
                                Text(
                                    text = "${att.displayName} (${att.sizeLabel})",
                                    fontSize = 12.sp,
                                    color = ElectricCyan,
                                    maxLines = 1
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove ${att.displayName}",
                                    tint = Crimson,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Ink,
                                selectedLabelColor = ElectricCyan
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Pinned Input Bar (Electric Storm Glass surface with Photo Picker + PDF Picker + Send)
            Card(
                colors = CardDefaults.cardColors(containerColor = ChatInputBoxSurface),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.6.dp, ElectricBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isThinking,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("assistant_attach_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "Attach Image",
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            pdfPickerLauncher.launch(arrayOf("application/pdf"))
                        },
                        enabled = !isThinking,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("assistant_attach_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = "Attach PDF Document",
                            tint = ElectricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        textStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
                        placeholder = {
                            Text(
                                "Ask ${currentMode.title}...",
                                fontSize = 15.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ChatInputBoxSurface,
                            unfocusedContainerColor = ChatInputBoxSurface,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextSecondary,
                            cursorColor = ElectricCyan
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("assistant_input_field"),
                        maxLines = 4
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    val canSend = (inputText.isNotBlank() || pendingAttachments.isNotEmpty()) && !isThinking
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            submitAssistantQuery(inputText)
                        },
                        enabled = canSend,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                if (canSend) ElectricBlue else CyberSurfaceVariant,
                                CircleShape
                            )
                            .testTag("assistant_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send message",
                            tint = if (canSend) TextPrimary else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (pendingAssistantQuote != null) {
            PreFlightCreditConfirmationDialog(
                quote = pendingAssistantQuote!!,
                onConfirmProceed = {
                    val act = pendingAssistantAction
                    pendingAssistantQuote = null
                    pendingAssistantAction = null
                    act?.invoke()
                },
                onCancel = {
                    pendingAssistantQuote = null
                    pendingAssistantAction = null
                },
                onNavigateToUpgradeOrTokens = onNavigateToUpgradePlan
            )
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
private fun MessageBubble(
    message: AssistantMessage,
    readAloudManager: ReadAloudManager,
    onUsePrompt: (String) -> Unit,
    onCopy: (String) -> Unit,
    onDeployAction: () -> Unit = {},
    onBrowserAction: () -> Unit = {}
) {
    val uriHandler = LocalUriHandler.current
    val isUser = message.isUser
    val alignment = if (isUser) Alignment.End else Alignment.Start
    var completedStepIndices by remember { mutableStateOf(setOf<Int>()) }

    val fullSpokenMessage = buildString {
        append(message.text)
        if (message.taskSteps.isNotEmpty()) {
            append(". Action steps: ")
            message.taskSteps.forEachIndexed { idx, s -> append("Step ${idx + 1}: $s. ") }
        }
        if (!message.extractedPrompt.isNullOrBlank()) {
            append(". Enriched prompt: ${message.extractedPrompt}")
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        GlassCard(
            accent = if (isUser) ElectricBlue else Color(android.graphics.Color.parseColor(message.mode.colorHex)),
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .testTag("assistant_message_bubble_${message.id}")
        ) {
            // Sender badge + Read Out Loud + Copy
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
                    Text(
                        text = if (isUser) "YOU" else "FORGER AI • ${message.mode.title.uppercase()}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = if (isUser) ElectricBlue else Color(android.graphics.Color.parseColor(message.mode.colorHex)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isUser && !message.routedTarget.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .background(ElectricBlue.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                                .border(1.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = message.routedTarget,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ElectricCyan,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReadOutLoudButton(
                        textToRead = fullSpokenMessage,
                        readAloudManager = readAloudManager,
                        utteranceTag = "msg_${message.id}",
                        labelWhenIdle = "Read",
                        labelWhenSpeaking = "Stop",
                        accentColor = ElectricCyan,
                        testTag = "message_read_aloud_button_${message.id}"
                    )

                    IconButton(
                        onClick = { onCopy(message.text) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy message", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (message.attachmentNames.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    message.attachmentNames.forEach { fileLabel ->
                        Box(
                            modifier = Modifier
                                .background(Ink, RoundedCornerShape(8.dp))
                                .border(1.dp, ElectricBlue.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = fileLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ElectricBlue,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = message.text,
                fontSize = 16.sp,
                color = TextPrimary,
                lineHeight = 22.4.sp
            )

            // Crimson Research Sources Card (clickable URLs grounded via Google Search + UrlContext)
            if (!isUser && message.sources.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                GlassCard(
                    accent = Crimson,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("research_sources_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = Crimson,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SOURCES (${message.sources.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = Crimson
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    message.sources.forEachIndexed { idx, src ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Ink.copy(alpha = 0.72f))
                                .border(0.8.dp, Crimson.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .clickable {
                                    runCatching { uriHandler.openUri(src.url) }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("research_source_link_$idx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = src.title.ifBlank { src.url },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ElectricCyan,
                                    textDecoration = TextDecoration.Underline,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = src.url,
                                    fontSize = 11.sp,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Launch,
                                contentDescription = "Open source link",
                                tint = ElectricCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (idx < message.sources.lastIndex) {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }

            // Python Code Execution Sandbox Card
            if (!isUser && (!message.executableCode.isNullOrBlank() || !message.executionOutput.isNullOrBlank())) {
                Spacer(modifier = Modifier.height(10.dp))
                GlassCard(
                    accent = ElectricBlue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("python_execution_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PYTHON CODE EXECUTION",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = ElectricBlue
                        )
                    }
                    if (!message.executableCode.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Ink)
                                .border(0.8.dp, ElectricBlue.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = message.executableCode,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TextPrimary
                            )
                        }
                    }
                    if (!message.executionOutput.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "STDOUT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ElectricCyan
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Ink)
                                .border(0.8.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = message.executionOutput,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = IceWhite
                            )
                        }
                    }
                }
            }

                // MODE SPECIFIC ACTIONS (DEPLOY / BROWSER)
                if (!isUser && message.mode == AssistantMode.DEPLOY) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ElevatedButton(
                        onClick = {
                            com.example.audio.ImmersiveAudioManager.playSynthPulse()
                            onDeployAction()
                        },
                        colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonAmber, contentColor = CyberBackground),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("INITIATE CLOUD DEPLOYMENT", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (!isUser && message.mode == AssistantMode.BROWSER) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberBackground),
                        border = BorderStroke(1.dp, NeonOrange.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Launch, contentDescription = null, tint = NeonOrange, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("TASKING BROWSER INSTANCE", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeonOrange)
                            }
                            Text("Secure remote session ready for complex task automation and project management.", fontSize = 13.sp, color = TextSecondary)
                            ElevatedButton(
                                onClick = {
                                    com.example.audio.ImmersiveAudioManager.playClickSound()
                                    onBrowserAction()
                                },
                                colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonOrange, contentColor = CyberBackground),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("CONNECT TO REMOTE BROWSER", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Interactive Tasking Help Steps (if present)
                if (message.taskSteps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "INTERACTIVE TASKING CHECKLIST",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonLime
                        )
                        message.taskSteps.forEachIndexed { idx, step ->
                            val isDone = completedStepIndices.contains(idx)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isDone) NeonLime.copy(alpha = 0.14f) else CyberBackground
                                    )
                                    .border(
                                        0.8.dp,
                                        if (isDone) NeonLime else CyberBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        completedStepIndices = if (isDone) {
                                            completedStepIndices - idx
                                        } else {
                                            completedStepIndices + idx
                                        }
                                    }
                                    .padding(10.dp),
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
                                        text = "${idx + 1}. $step",
                                        fontSize = 14.sp,
                                        color = if (isDone) NeonLime else TextPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { onUsePrompt(step) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Run", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Extracted Prompt Box (if creative prompt was refined)
                if (message.extractedPrompt != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CyberBackground)
                            .border(1.dp, NeonMagenta.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ENRICHED PROMPT",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonMagenta
                                )
                                Text(
                                    text = "Ready for Create",
                                    fontSize = 12.sp,
                                    color = TextMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = message.extractedPrompt,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = TextPrimary,
                                fontStyle = FontStyle.Italic
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            ElevatedButton(
                                onClick = { onUsePrompt(message.extractedPrompt) },
                                colors = ButtonDefaults.elevatedButtonColors(
                                    containerColor = NeonMagenta,
                                    contentColor = CyberBackground
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("use_in_create_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Populate in Create Studio", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
        }
    }
}
