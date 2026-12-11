package com.example.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.rememberCoroutineScope
import com.example.ai.GeminiLiveAudioClient
import com.example.ai.LiveVoiceStatus
import com.example.ui.theme.CelestialBlueGold
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Strongly-typed voice commands recognized by [VoiceCommandController].
 */
sealed class VoiceCommandAction(val label: String) {
    data object ExportProject : VoiceCommandAction("Export Project")
    data class SearchLibrary(val query: String) : VoiceCommandAction("Search Library")
    data object NewAvatar : VoiceCommandAction("New Avatar")
    data object Open3DCad : VoiceCommandAction("Open 3D CAD")
    data object OpenVideoEditor : VoiceCommandAction("Open Video Editor")
    data class Unrecognized(val rawTranscript: String) : VoiceCommandAction("Unrecognized")
}

data class VoiceRecognitionUiState(
    val isListening: Boolean = false,
    val lastTranscript: String = "",
    val lastMatchedActionLabel: String = "Say 'Export project', 'Search library', or 'New avatar'",
    val statusMessage: String = "Voice Control Ready"
)

/**
 * Android [SpeechRecognizer] controller allowing users to trigger core app functions
 * like 'Export project', 'Search library', or 'New avatar' via voice commands.
 */
object VoiceCommandController {

    private val _state = MutableStateFlow(VoiceRecognitionUiState())
    val state: StateFlow<VoiceRecognitionUiState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null

    /**
     * Deterministically parses a spoken transcript into a [VoiceCommandAction].
     */
    fun parseTranscript(transcript: String): VoiceCommandAction {
        val normalized = transcript.trim().lowercase(Locale.US)
        if (normalized.isEmpty()) return VoiceCommandAction.Unrecognized("")

        return when {
            normalized.contains("export project") ||
                normalized.contains("export video") ||
                normalized.contains("export model") ||
                normalized.contains("save project") -> {
                VoiceCommandAction.ExportProject
            }
            normalized.contains("new avatar") ||
                normalized.contains("create avatar") ||
                normalized.contains("avatar creator") ||
                normalized.contains("make avatar") -> {
                VoiceCommandAction.NewAvatar
            }
            normalized.contains("search library") ||
                normalized.startsWith("search for ") ||
                normalized.startsWith("search ") ||
                normalized.contains("open library") -> {
                val extractedQuery = normalized
                    .removePrefix("search library for")
                    .removePrefix("search library")
                    .removePrefix("search for")
                    .removePrefix("search")
                    .removePrefix("open library")
                    .trim()
                VoiceCommandAction.SearchLibrary(extractedQuery)
            }
            normalized.contains("3d") || normalized.contains("cad") || normalized.contains("stl") -> {
                VoiceCommandAction.Open3DCad
            }
            normalized.contains("video editor") || normalized.contains("open editor") -> {
                VoiceCommandAction.OpenVideoEditor
            }
            else -> VoiceCommandAction.Unrecognized(transcript.trim())
        }
    }

    /**
     * Starts listening for a spoken command via Android [SpeechRecognizer].
     */
    fun startListening(
        context: Context,
        onCommandRecognized: (VoiceCommandAction) -> Unit
    ) {
        val mainContext = context.applicationContext
        if (!SpeechRecognizer.isRecognitionAvailable(mainContext)) {
            _state.value = _state.value.copy(
                isListening = false,
                statusMessage = "SpeechRecognizer service unavailable on device — use quick voice chips below"
            )
            return
        }

        runCatching {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(mainContext)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        statusMessage = "Listening... Speak 'Export project', 'Search library', or 'New avatar'"
                    )
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(isListening = false)
                }

                override fun onError(error: Int) {
                    _state.value = _state.value.copy(
                        isListening = false,
                        statusMessage = "Voice recognition finished (code $error) — tap Mic or quick command chip"
                    )
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val topTranscript = matches?.firstOrNull().orEmpty()
                    dispatchTranscript(topTranscript, onCommandRecognized)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        _state.value = _state.value.copy(lastTranscript = partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer.startListening(intent)
        }.onFailure { err ->
            _state.value = _state.value.copy(
                isListening = false,
                statusMessage = "Mic error: ${err.localizedMessage}"
            )
        }
    }

    /**
     * Processes a spoken or simulated transcript and invokes [onCommandRecognized].
     */
    fun dispatchTranscript(
        transcript: String,
        onCommandRecognized: (VoiceCommandAction) -> Unit
    ) {
        val action = parseTranscript(transcript)
        _state.value = VoiceRecognitionUiState(
            isListening = false,
            lastTranscript = transcript,
            lastMatchedActionLabel = action.label,
            statusMessage = "Executed Voice Command: '${action.label}' (\"$transcript\")"
        )
        onCommandRecognized(action)
    }

    fun stopListening() {
        runCatching { speechRecognizer?.stopListening() }
        _state.value = _state.value.copy(isListening = false)
    }

    fun release() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }
}

/**
 * Translucent Voice Command HUD Bar with Android SpeechRecognizer microphone trigger
 * and one-tap voice command pills for 'Export project', 'Search library', and 'New avatar'.
 */
@Composable
fun VoiceCommandControlBar(
    onCommandTriggered: (VoiceCommandAction) -> Unit,
    modifier: Modifier = Modifier,
    defaultExpanded: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val voiceState by VoiceCommandController.state.collectAsState()
    val liveAudioState by GeminiLiveAudioClient.state.collectAsState()
    var isExpanded by remember { mutableStateOf(defaultExpanded) }
    var showLiveVoiceDrawer by remember { mutableStateOf(false) }
    var liveTurnInput by remember { mutableStateOf("") }
    var pendingRecordAction by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isExpanded = true
            when (pendingRecordAction) {
                "TRANSCRIBE" -> GeminiLiveAudioClient.startAudioCaptureForTranscription(context)
                else -> VoiceCommandController.startListening(context, onCommandTriggered)
            }
        }
        pendingRecordAction = null
    }

    DisposableEffect(Unit) {
        onDispose {
            VoiceCommandController.stopListening()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CyberSurface.copy(alpha = 0.88f))
            .border(1.4.dp, CelestialBlueGold.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("voice_command_control_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable { isExpanded = !isExpanded }
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (voiceState.isListening) NeonRed.copy(alpha = 0.28f)
                            else CelestialBlueGold.copy(alpha = 0.20f)
                        )
                        .border(
                            1.5.dp,
                            if (voiceState.isListening) NeonRed else CelestialBlueGold,
                            CircleShape
                        )
                        .clickable {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                isExpanded = true
                                VoiceCommandController.startListening(context, onCommandTriggered)
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                        .testTag("voice_command_mic_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Trigger Voice Command",
                        tint = if (voiceState.isListening) NeonRed else CelestialBlueGold,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (voiceState.isListening) "Listening..." else "Voice Commands",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (voiceState.isListening) NeonRed else CelestialBlueGold,
                        maxLines = 1
                    )
                    Text(
                        text = voiceState.statusMessage,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CyberSurfaceVariant.copy(alpha = 0.8f))
                    .border(1.dp, NeonCyan.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    .clickable { isExpanded = !isExpanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("toggle_voice_commands_drawer_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isExpanded) "Hide" else "Voice",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan
                )
            }
        }

        AnimatedVisibility(visible = isExpanded || voiceState.isListening || showLiveVoiceDrawer) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live 3.8 + Transcribe 3.5 + Quick Command Chips in one clean scrollable row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (showLiveVoiceDrawer) NeonLime.copy(alpha = 0.25f) else CyberSurfaceVariant.copy(alpha = 0.8f)
                            )
                            .border(1.dp, NeonLime.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                            .clickable {
                                showLiveVoiceDrawer = !showLiveVoiceDrawer
                                if (showLiveVoiceDrawer) {
                                    GeminiLiveAudioClient.connectLiveConversation()
                                } else {
                                    GeminiLiveAudioClient.disconnectLiveConversation()
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("voice_live_conversation_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Live 3.8",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonLime
                        )
                    }

                    val isRecordingTranscribe = liveAudioState.status is LiveVoiceStatus.RecordingAudio
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isRecordingTranscribe) NeonRed.copy(alpha = 0.25f) else CyberSurfaceVariant.copy(alpha = 0.8f)
                            )
                            .border(1.dp, if (isRecordingTranscribe) NeonRed else NeonAmber, RoundedCornerShape(10.dp))
                            .clickable {
                                if (isRecordingTranscribe) {
                                    scope.launch {
                                        val text = GeminiLiveAudioClient.stopCaptureAndTranscribe(
                                            fallbackTextIfSilent = "Create cybernetic spaceship video"
                                        )
                                        if (text.isNotBlank()) {
                                            liveTurnInput = text
                                        }
                                    }
                                } else {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        isExpanded = true
                                        GeminiLiveAudioClient.startAudioCaptureForTranscription(context)
                                    } else {
                                        pendingRecordAction = "TRANSCRIBE"
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("voice_transcribe_audio_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isRecordingTranscribe) "Stop 3.5" else "Transcribe",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isRecordingTranscribe) NeonRed else NeonAmber
                        )
                    }

                    val quickCommands = listOf(
                        "Export project" to NeonLime,
                        "Search library" to CelestialBlueGold,
                        "New avatar" to NeonAmber,
                        "Open 3D CAD" to NeonCyan
                    )
                    quickCommands.forEach { (phrase, tint) ->
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CyberSurfaceVariant.copy(alpha = 0.75f))
                                .border(1.dp, tint.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                                .clickable {
                                    VoiceCommandController.dispatchTranscript(phrase, onCommandTriggered)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("voice_quick_chip_${phrase.lowercase().replace(" ", "_")}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "\"$phrase\"",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = tint
                            )
                        }
                    }
                }

                if (liveAudioState.lastTranscript.isNotBlank()) {
                    Text(
                        text = "AiForge Transcribe: ${liveAudioState.lastTranscript}",
                        fontSize = 13.sp,
                        color = NeonAmber
                    )
                }

                if (showLiveVoiceDrawer) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CyberSurfaceVariant.copy(alpha = 0.8f))
                            .border(1.dp, NeonLime.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                            .testTag("voice_live_drawer"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "LIVE CONVERSATION (${liveAudioState.activeLiveModel}) • ${liveAudioState.statusDetail}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonLime
                        )
                        liveAudioState.turns.takeLast(3).forEach { turn ->
                            Text(
                                text = "${turn.modelTag}: ${turn.text}",
                                fontSize = 14.sp,
                                color = if (turn.isUser) NeonCyan else TextPrimary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = liveTurnInput,
                                onValueChange = { liveTurnInput = it },
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 16.sp, color = TextPrimary),
                                placeholder = { Text("Speak or type turn for AiForge Live Voice...", fontSize = 14.sp, color = TextSecondary) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = com.example.ui.theme.ChatInputBoxSurface,
                                    unfocusedContainerColor = com.example.ui.theme.ChatInputBoxSurface,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextSecondary,
                                    cursorColor = com.example.ui.theme.SolidEdgeGlow,
                                    focusedBorderColor = com.example.ui.theme.SolidEdgeGlow,
                                    unfocusedBorderColor = CyberBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("voice_live_input")
                            )
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NeonLime)
                                    .clickable {
                                        val prompt = liveTurnInput.trim().ifBlank { "Help me direct a 3D orbital video" }
                                        liveTurnInput = ""
                                        scope.launch {
                                            GeminiLiveAudioClient.sendVoiceConversationTurn(prompt)
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("voice_live_send_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Talk", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CyberSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun VoiceCommandBottomSheet(
    onDismiss: () -> Unit,
    onCommandTriggered: (VoiceCommandAction) -> Unit
) {
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CyberSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Voice Studio & Live 3.8",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = CelestialBlueGold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Voice Sheet", tint = TextSecondary)
                }
            }
            VoiceCommandControlBar(
                onCommandTriggered = { action ->
                    onCommandTriggered(action)
                    onDismiss()
                },
                defaultExpanded = true
            )
        }
    }
}
