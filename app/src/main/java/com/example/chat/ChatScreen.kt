package com.example.chat

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.ChatModelOption
import com.example.ai.GeminiChatEngine
import com.example.ai.GeminiChatModelTier
import com.example.ai.GeminiChatRole
import com.example.ai.GeminiForgeEngine
import com.example.ai.MultiModelChatEngine
import com.example.ai.MultiTurnChatEntry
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
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.components.LottieLoadingIndicator
import com.example.ui.theme.ChatBubbleSurface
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
import com.example.ai.AiEnginePowerHubSheet
import com.example.ai.AiProviderManager
import com.example.ai.AiRoutingMode
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class ChatMessageItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val isUser: Boolean,
    val senderName: String,
    val messageText: String,
    val modelTag: String = "created by AiForge",
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * ChatScreen composable using the Gemini SDK (via Firebase AI Logic) for conversational AI.
 * Displays message history with Forger Ai Assistant and features a Floating Action Button
 * to trigger prompt inputs and live assistant tasking.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    allowanceManager: AllowanceManager? = null,
    readAloudManager: ReadAloudManager? = null,
    onNavigateToCreateWithPrompt: (prompt: String) -> Unit = {},
    isMasterAdmin: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val activeReadAloud = readAloudManager ?: rememberReadAloudManager()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    var isThinking by remember { mutableStateOf(false) }
    var inputText by remember { mutableStateOf("") }
    var showPromptInputDialog by remember { mutableStateOf(false) }
    var pendingChatQuote by remember { mutableStateOf<TokenCostQuote?>(null) }
    var pendingChatQuery by remember { mutableStateOf<String?>(null) }

    var selectedChatModel by remember { mutableStateOf(ChatModelOption.DEFAULT) }
    var selectedModelTier by remember { mutableStateOf(GeminiChatModelTier.HYDROGEN_GENERAL) }
    var selectedChatRole by remember { mutableStateOf(GeminiChatRole.ASSISTANT) }
    var useGoogleSearch by remember { mutableStateOf(true) }
    var useGoogleMaps by remember { mutableStateOf(false) }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }
    var showDeployBackendCard by remember { mutableStateOf(false) }
    var isDeployingEdgeFunction by remember { mutableStateOf(false) }
    var chatErrorMessage by remember { mutableStateOf<String?>(null) }
    var showChatPowerHub by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedImageUri = uri
        }
    }

    val aiProviderManager = remember(context) { AiProviderManager.getInstance(context) }
    val aiEngineState by aiProviderManager.engineState.collectAsState()

    val messageHistory = remember {
        mutableStateListOf(
            ChatMessageItem(
                isUser = false,
                senderName = "Forger Ai Assistant",
                messageText = "Hello! I am Forger Ai Assistant. Pick Mistral Large 4 (default), Nemotron 3 Ultra, Nemotron 3.5 Super VL (with image attachments), MiniMax M3.1 Flash, Laguna XS 2.1, Ollama Cloud models, or Gemini (Firebase fallback only) in the model picker above.",
                modelTag = "${ChatModelOption.DEFAULT.label} • Firebase Fallback Armed"
            ),
            ChatMessageItem(
                isUser = true,
                senderName = "You",
                messageText = "Suggest a 5-minute music video concept created by AiForge."
            ),
            ChatMessageItem(
                isUser = false,
                senderName = "Forger Ai Assistant",
                messageText = "Here is a cinematic concept created by AiForge:\n\n\"A high-speed cybernetic night drive across neon bridges, featuring volumetric rain lighting and anamorphic lens flares, ending in a soaring rooftop drone climax.\""
            )
        )
    }

    LaunchedEffect(messageHistory.size, isThinking) {
        if (messageHistory.isNotEmpty()) {
            listState.animateScrollToItem(messageHistory.size - 1)
        }
    }

    val executeChatSend = { trimmed: String ->
        val activeModel = selectedChatModel
        val imageUriToSend = if (activeModel.acceptsImages) attachedImageUri else null
        val displayPrompt = if (trimmed.isBlank() && imageUriToSend != null) {
            "[Image attached] Analyze this image."
        } else if (imageUriToSend != null) {
            "[Image attached] $trimmed"
        } else {
            trimmed
        }
        val priorTurns = messageHistory.map { entry ->
            MultiTurnChatEntry(isUser = entry.isUser, text = entry.messageText)
        }
        messageHistory.add(
            ChatMessageItem(
                isUser = true,
                senderName = "You",
                messageText = displayPrompt,
                modelTag = activeModel.label
            )
        )
        inputText = ""
        attachedImageUri = null
        showPromptInputDialog = false
        chatErrorMessage = null
        isThinking = true

        scope.launch {
            try {
                val encodedImage = imageUriToSend?.let { uri ->
                    MultiModelChatEngine.encodeImageUri(context, uri)
                }
                val chatResult = MultiModelChatEngine.sendMessage(
                    model = activeModel,
                    geminiTier = selectedModelTier,
                    history = priorTurns,
                    userMessage = trimmed.ifBlank { "Analyze this image." },
                    role = selectedChatRole,
                    useGoogleSearch = useGoogleSearch,
                    useGoogleMaps = useGoogleMaps,
                    attachedImage = encodedImage
                )
                UsageGuard.recordCompletedAiGeneration(
                    context = context,
                    allowanceManager = allowanceManager ?: AllowanceManager(context),
                    modeLabel = "Forger AI Chat (${activeModel.label})",
                    promptSummary = displayPrompt,
                    modelUsed = chatResult.modelUsed,
                    consumeCredit = false
                )
                val newMsg = ChatMessageItem(
                    isUser = false,
                    senderName = "Forger Ai Assistant",
                    messageText = chatResult.replyText,
                    modelTag = chatResult.groundingBadges.joinToString(" • ")
                )
                messageHistory.add(newMsg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val err = e.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: e.message?.takeIf { it.isNotBlank() }
                    ?: "AI chat request failed"
                chatErrorMessage = err
                snackbarHostState.showSnackbar(err)
            } finally {
                isThinking = false
            }
        }
    }

    val sendMessageHandler = { query: String ->
        val trimmed = query.trim()
        val hasImageForVision = selectedChatModel.acceptsImages && attachedImageUri != null
        if ((trimmed.isNotBlank() || hasImageForVision) && !isThinking) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val quote = TokenPricingEngine.calculateQuote(
                context = context,
                actionType = DigitalGoodActionType.CHAT_PROMPT,
                durationSeconds = 0,
                customDescription = "Forger Ai Assistant Prompt (${(trimmed.ifBlank { "Image analysis" }).take(28)})"
            )
            if (quote.isAdminExempt) {
                executeChatSend(trimmed)
            } else {
                pendingChatQuote = quote
                pendingChatQuery = trimmed
            }
        }
    }

    AnimatedCyberBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showPromptInputDialog = true
                    },
                    containerColor = NeonCyan,
                    contentColor = CyberBackground,
                    shape = CircleShape,
                    modifier = Modifier.testTag("chat_trigger_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Trigger Forger Ai Assistant",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Forum,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "FORGER AI ASSISTANT",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Conversational AI • created by AiForge",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .background(NeonCyan.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                            .border(1.dp, NeonCyan, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Ai Forger Active",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Multi-Provider Model Picker (NVIDIA, Ollama Cloud, and Gemini)
                ChatModelPickerBar(
                    selectedModel = selectedChatModel,
                    onSelectModel = { chosen ->
                        selectedChatModel = chosen
                        if (!chosen.acceptsImages && attachedImageUri != null) {
                            attachedImageUri = null
                        }
                    },
                    selectedGeminiTier = selectedModelTier,
                    onSelectGeminiTier = { selectedModelTier = it },
                    useGoogleSearch = useGoogleSearch,
                    onToggleGoogleSearch = { useGoogleSearch = !useGoogleSearch },
                    useGoogleMaps = useGoogleMaps,
                    onToggleGoogleMaps = { useGoogleMaps = !useGoogleMaps },
                    showDeployBackendCard = showDeployBackendCard,
                    onToggleDeployBackendCard = { showDeployBackendCard = !showDeployBackendCard }
                )

                // System Instruction Role Selector Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Role:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                    GeminiChatRole.entries.forEach { role ->
                        androidx.compose.material3.FilterChip(
                            selected = selectedChatRole == role,
                            onClick = { selectedChatRole = role },
                            label = { Text(role.label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("chat_role_${role.name}"),
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonMagenta,
                                selectedLabelColor = CyberBackground,
                                containerColor = CyberSurfaceVariant.copy(alpha = 0.7f),
                                labelColor = TextPrimary
                            )
                        )
                    }
                }

                // Live Code & Prompt Export Card (Firebase AI Logic + Local Clipboard/Share)
                androidx.compose.animation.AnimatedVisibility(visible = showDeployBackendCard) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberSurface.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(3.5.dp, NeonLime)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("LIVE AI EXPORT • FIREBASE AI LOGIC READY", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonLime, fontFamily = FontFamily.Monospace)
                                Text("CLOUD ACTIVE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                            }

                            Text(
                                text = "Copy or share the latest Forger AI response & code blueprint directly to your clipboard or other workspace apps.",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )

                            ElevatedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val latestContent = messageHistory.lastOrNull { !it.isUser }?.messageText
                                        ?: "AiForge — Forged With Intelligence • Made By AI"
                                    clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(latestContent))
                                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(android.content.Intent.EXTRA_SUBJECT, "AiForge Prompt & Blueprint")
                                        putExtra(android.content.Intent.EXTRA_TEXT, latestContent)
                                    }
                                    runCatching {
                                        context.startActivity(android.content.Intent.createChooser(shareIntent, "Share AiForge Blueprint"))
                                    }
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Copied & ready to share (${latestContent.length} chars)!")
                                    }
                                },
                                colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonLime, contentColor = CyberBackground),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy & Share Latest AI Blueprint", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Top Read-Out-Loud + Full Session Action Bar (New Chat, Delete, Share, Copy, Paste, Read Back)
                val latestReplyText = messageHistory.lastOrNull { !it.isUser }?.messageText ?: "Welcome to Forger Ai Assistant."
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReadOutLoudButton(
                        textToRead = latestReplyText,
                        readAloudManager = activeReadAloud,
                        utteranceTag = "chat_latest_reply",
                        labelWhenIdle = "Read Back",
                        labelWhenSpeaking = "Stop",
                        accentColor = NeonCyan,
                        testTag = "chat_read_aloud_top_button"
                    )

                    OutlinedButton(
                        onClick = {
                            ImmersiveAudioManager.playClickSound()
                            activeReadAloud.stop()
                            messageHistory.clear()
                            messageHistory.add(
                                ChatMessageItem(
                                    isUser = false,
                                    senderName = "Forger Ai Assistant",
                                    messageText = "Started a fresh new chat session! How can Forger Ai Assistant help you create today?"
                                )
                            )
                            scope.launch { snackbarHostState.showSnackbar("Started a new chat session") }
                        },
                        border = BorderStroke(1.dp, NeonLime),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("chat_new_session_button")
                    ) {
                        Icon(Icons.Default.AddComment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Chat", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            ImmersiveAudioManager.playClickSound()
                            val clip = clipboardManager.getText()?.text.orEmpty()
                            if (clip.isNotBlank()) {
                                inputText = if (inputText.isBlank()) clip else "$inputText $clip"
                                scope.launch { snackbarHostState.showSnackbar("Pasted from clipboard") }
                            } else {
                                scope.launch { snackbarHostState.showSnackbar("Clipboard is empty") }
                            }
                        },
                        border = BorderStroke(1.dp, NeonAmber),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("chat_paste_button")
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paste", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            ImmersiveAudioManager.playClickSound()
                            clipboardManager.setText(AnnotatedString(latestReplyText))
                            scope.launch { snackbarHostState.showSnackbar("Copied latest reply") }
                        },
                        border = BorderStroke(1.dp, NeonCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("chat_copy_latest_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            ImmersiveAudioManager.playClickSound()
                            val transcript = messageHistory.joinToString("\n\n") { "${it.senderName}: ${it.messageText}" }
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Forger Ai Assistant Chat Transcript")
                                putExtra(Intent.EXTRA_TEXT, transcript)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Chat Transcript"))
                        },
                        border = BorderStroke(1.dp, NeonMagenta),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonMagenta),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("chat_share_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            ImmersiveAudioManager.playClickSound()
                            activeReadAloud.stop()
                            messageHistory.clear()
                            scope.launch { snackbarHostState.showSnackbar("Deleted chat history") }
                        },
                        border = BorderStroke(1.dp, Color(0xFFFF2A6D)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF2A6D)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("chat_delete_history_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (pendingChatQuote != null) {
                    PreFlightCreditConfirmationDialog(
                        quote = pendingChatQuote!!,
                        onConfirmProceed = {
                            val q = pendingChatQuery
                            pendingChatQuote = null
                            pendingChatQuery = null
                            if (q != null) {
                                executeChatSend(q)
                            }
                        },
                        onCancel = {
                            pendingChatQuote = null
                            pendingChatQuery = null
                        }
                    )
                }

                if (!chatErrorMessage.isNullOrBlank()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_error_banner"),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2D1218)),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonAmber)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isMasterAdmin) {
                                    "Chat AI Diagnostic (${aiEngineState.routingMode.displayName}): ${chatErrorMessage}"
                                } else {
                                    chatErrorMessage ?: "Unable to complete response. Please try again."
                                },
                                fontSize = 12.sp,
                                color = NeonAmber,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (isMasterAdmin) {
                                    OutlinedButton(
                                        onClick = {
                                            aiProviderManager.setRoutingMode(AiRoutingMode.LOCAL_ENGINE)
                                            chatErrorMessage = null
                                        },
                                        border = BorderStroke(1.dp, NeonLime),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Use Local Engine", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { showChatPowerHub = true },
                                        border = BorderStroke(1.dp, NeonCyan),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("AI Power Hub", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { chatErrorMessage = null },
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

                LaunchedEffect(isMasterAdmin) {
                    if (!isMasterAdmin) {
                        showChatPowerHub = false
                    }
                }

                if (showChatPowerHub && isMasterAdmin) {
                    AiEnginePowerHubSheet(onDismiss = { showChatPowerHub = false })
                }

                // Message List displaying History
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messageHistory, key = { it.id }) { msg ->
                        ChatMessageBubble(
                            msg = msg,
                            readAloudManager = activeReadAloud,
                            onCopyText = { text ->
                                clipboardManager.setText(AnnotatedString(text))
                                scope.launch { snackbarHostState.showSnackbar("Copied chat message to clipboard") }
                            },
                            onSendToCreate = { promptText ->
                                onNavigateToCreateWithPrompt(promptText)
                            }
                        )
                    }

                    if (isThinking) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(0.9f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LottieLoadingIndicator(modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "being created by AiForge...",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = NeonCyan,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }

                // Vision Attachment Bar for Nemotron 3.5 Super VL
                if (selectedChatModel.acceptsImages) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberSurface.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                            .border(1.dp, NeonLime.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("chat_vision_attachment_bar"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (attachedImageUri != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                AsyncImage(
                                    model = attachedImageUri,
                                    contentDescription = "Attached image preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(1.dp, NeonLime, RoundedCornerShape(6.dp))
                                )
                                Text(
                                    text = "Image attached for ${selectedChatModel.label}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = NeonLime
                                )
                            }
                            IconButton(
                                onClick = { attachedImageUri = null },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_remove_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.chat_remove_image_content_description),
                                    tint = NeonAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.chat_vision_hint),
                                fontSize = 11.sp,
                                color = NeonLime,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                border = BorderStroke(1.dp, NeonLime),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("chat_attach_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = stringResource(R.string.chat_attach_image_content_description),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Attach Image", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Bottom Input Row (Non-clear dark surface exclusively for typing chat text)
                val canSendNow = (inputText.isNotBlank() || (selectedChatModel.acceptsImages && attachedImageUri != null)) && !isThinking
                Card(
                    colors = CardDefaults.cardColors(containerColor = ChatInputBoxSurface),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, NeonCyan),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedChatModel.acceptsImages) {
                            IconButton(
                                onClick = {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_input_attach_image_icon")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = stringResource(R.string.chat_attach_image_content_description),
                                    tint = if (attachedImageUri != null) NeonLime else NeonCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 16.sp),
                            placeholder = {
                                Text(
                                    text = "Ask ${selectedChatModel.label}...",
                                    fontSize = 14.sp,
                                    color = NeonViolet
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ChatInputBoxSurface,
                                unfocusedContainerColor = ChatInputBoxSurface,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = NeonCyan,
                                unfocusedTextColor = NeonGreen,
                                cursorColor = NeonLime
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .testTag("chat_input_text_field"),
                            maxLines = 3
                        )

                        IconButton(
                            onClick = { sendMessageHandler(inputText) },
                            enabled = canSendNow,
                            modifier = Modifier
                                .size(48.dp)
                                .background(if (canSendNow) NeonCyan else CyberSurfaceVariant, CircleShape)
                                .testTag("chat_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send Message",
                                tint = if (canSendNow) CyberBackground else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Floating Action Button Dialog to trigger Ai Forger
        if (showPromptInputDialog) {
            Dialog(
                onDismissRequest = { showPromptInputDialog = false },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CyberSurface,
                    border = BorderStroke(1.5.dp, NeonCyan),
                    modifier = Modifier.fillMaxWidth(0.92f).widthIn(max = 480.dp)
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("TRIGGER FORGER AI ASSISTANT", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                            IconButton(onClick = { showPromptInputDialog = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                            }
                        }

                        Text("Enter your question, creative prompt, or task for Ai Forger:", fontSize = 12.sp, color = TextSecondary)

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 16.sp),
                            placeholder = { Text("What should we create today with AiForge?", fontSize = 14.sp, color = NeonViolet) },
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
                                .testTag("chat_fab_dialog_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showPromptInputDialog = false },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                            ) {
                                Text("Cancel")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            ElevatedButton(
                                onClick = { sendMessageHandler(inputText) },
                                enabled = inputText.isNotBlank() && !isThinking,
                                colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonCyan, contentColor = CyberBackground),
                                modifier = Modifier.testTag("chat_fab_dialog_send")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ask Ai Forger", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ChatMessageBubble(
    msg: ChatMessageItem,
    readAloudManager: ReadAloudManager,
    onCopyText: (String) -> Unit,
    onSendToCreate: (String) -> Unit
) {
    val isUser = msg.isUser
    val alignment = if (isUser) Alignment.End else Alignment.Start

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (isUser) 14.dp else 2.dp,
                bottomEnd = if (isUser) 2.dp else 14.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = ChatBubbleSurface
            ),
            border = BorderStroke(1.2.dp, if (isUser) NeonCyan.copy(alpha = 0.75f) else CyberBorder),
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUser) "YOU" else "FORGER AI ASSISTANT",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isUser) NeonCyan else NeonMagenta,
                        letterSpacing = 1.sp
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReadOutLoudButton(
                            textToRead = msg.messageText,
                            readAloudManager = readAloudManager,
                            utteranceTag = "chat_msg_${msg.id}",
                            labelWhenIdle = "Read Out Loud",
                            labelWhenSpeaking = "Stop",
                            accentColor = NeonCyan,
                            testTag = "chat_read_${msg.id}"
                        )

                        IconButton(
                            onClick = { onCopyText(msg.messageText) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = msg.messageText,
                    fontSize = 16.sp,
                    color = TextPrimary,
                    lineHeight = 22.4.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = msg.modelTag.ifBlank { "created by AiForge" },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = NeonCyan,
                    fontFamily = FontFamily.Monospace
                )

                if (!isUser) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onSendToCreate(msg.messageText) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        border = BorderStroke(0.8.dp, NeonCyan),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create in AiForge", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
