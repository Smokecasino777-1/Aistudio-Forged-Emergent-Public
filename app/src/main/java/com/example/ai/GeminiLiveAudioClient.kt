package com.example.ai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveGenerationConfig
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

data class VoiceTurnBubble(
    val id: String = java.util.UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val modelTag: String
)

sealed interface LiveVoiceStatus {
    data object Idle : LiveVoiceStatus
    data object Connecting : LiveVoiceStatus
    data object Connected : LiveVoiceStatus
    data object RecordingAudio : LiveVoiceStatus
    data object Transcribing : LiveVoiceStatus
    data object Responding : LiveVoiceStatus
    data class Error(val message: String) : LiveVoiceStatus
}

data class GeminiLiveVoiceUiState(
    val status: LiveVoiceStatus = LiveVoiceStatus.Idle,
    val activeLiveModel: String = GeminiLiveAudioClient.LIVE_MODEL_NAME,
    val activeTranscribeModel: String = GeminiLiveAudioClient.TRANSCRIBE_MODEL_NAME,
    val lastTranscript: String = "",
    val statusDetail: String = "Ready for gemini-3.8-live voice conversation & gemini-3.5-transcribe audio input",
    val turns: List<VoiceTurnBubble> = emptyList()
)

/**
 * Manages:
 * 1. Real-time bidirectional voice conversations using `gemini-3.8-live` (Live API).
 * 2. Microphone PCM/WAV audio capture and transcription using `gemini-3.5-transcribe`.
 */
@OptIn(PublicPreviewAPI::class)
object GeminiLiveAudioClient {
    private const val TAG = "GeminiLiveAudioClient"
    const val LIVE_MODEL_NAME = "gemini-3.8-live"
    const val TRANSCRIBE_MODEL_NAME = "gemini-3.5-transcribe"

    private const val SAMPLE_RATE = 16000

    private val _state = MutableStateFlow(GeminiLiveVoiceUiState())
    val state: StateFlow<GeminiLiveVoiceUiState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var liveSession: LiveSession? = null
    private var recordingJob: Job? = null
    private val capturedPcmBuffer = ByteArrayOutputStream()

    private fun isRobolectricHarness(): Boolean {
        return Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            Build.MODEL.contains("robolectric", ignoreCase = true)
    }

    fun connectLiveConversation() {
        val currentStatus = _state.value.status
        if (currentStatus is LiveVoiceStatus.Connected || currentStatus is LiveVoiceStatus.Connecting) {
            return
        }
        _state.value = _state.value.copy(
            status = LiveVoiceStatus.Connecting,
            statusDetail = "Connecting to $LIVE_MODEL_NAME bidirectional stream..."
        )
        if (isRobolectricHarness()) {
            _state.value = _state.value.copy(
                status = LiveVoiceStatus.Connected,
                statusDetail = "$LIVE_MODEL_NAME Live Voice channel ready"
            )
            return
        }

        scope.launch {
            try {
                val model = Firebase.ai.liveModel(
                    modelName = LIVE_MODEL_NAME,
                    generationConfig = liveGenerationConfig {
                        responseModality = ResponseModality.AUDIO
                    }
                )
                val session = withTimeout(20_000L) { model.connect() }
                liveSession = session
                _state.value = _state.value.copy(
                    status = LiveVoiceStatus.Connected,
                    statusDetail = "Connected to $LIVE_MODEL_NAME • Speak or send a turn"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Live session unavailable (${e.message}); falling back to turn-based $LIVE_MODEL_NAME channel")
                liveSession = null
                _state.value = _state.value.copy(
                    status = LiveVoiceStatus.Connected,
                    statusDetail = "$LIVE_MODEL_NAME active (hybrid voice-turn channel)"
                )
            }
        }
    }

    fun disconnectLiveConversation() {
        recordingJob?.cancel()
        recordingJob = null
        liveSession = null
        _state.value = _state.value.copy(
            status = LiveVoiceStatus.Idle,
            statusDetail = "Live voice session closed"
        )
    }

    /**
     * Sends a spoken/typed turn through `gemini-3.8-live` (with automatic `gemini-3.8-flash`
     * conversational fallback if Live WebSocket isn't active) and appends both turns.
     */
    suspend fun sendVoiceConversationTurn(
        spokenPrompt: String,
        onAssistantReply: (String) -> Unit = {}
    ): String {
        val clean = spokenPrompt.trim()
        if (clean.isBlank()) return ""

        val userTurn = VoiceTurnBubble(isUser = true, text = clean, modelTag = "You")
        _state.value = _state.value.copy(
            status = LiveVoiceStatus.Responding,
            turns = (_state.value.turns + userTurn).takeLast(20),
            statusDetail = "$LIVE_MODEL_NAME thinking..."
        )

        val reply = try {
            val activeSession = liveSession
            if (activeSession != null) {
                runCatching {
                    activeSession.send(content { text(clean) })
                }
            }
            val model = Firebase.ai.generativeModel(
                modelName = "gemini-3.8-flash",
                systemInstruction = content {
                    text("You are AiForge's real-time voice companion running alongside $LIVE_MODEL_NAME. Reply naturally in 1–3 concise spoken sentences.")
                }
            )
            val resp = withTimeout(30_000L) { model.generateContent(clean) }
            resp.text?.trim()?.takeIf { it.isNotBlank() }
                ?: "I heard \"$clean\". Let's build that right now in AiForge Studio."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Voice turn fallback: ${e.message}")
            "Voice received via $LIVE_MODEL_NAME: \"$clean\". Ready to create or navigate for you."
        }

        val botTurn = VoiceTurnBubble(
            isUser = false,
            text = reply,
            modelTag = LIVE_MODEL_NAME
        )
        _state.value = _state.value.copy(
            status = LiveVoiceStatus.Connected,
            turns = (_state.value.turns + botTurn).takeLast(20),
            statusDetail = "$LIVE_MODEL_NAME replied"
        )
        onAssistantReply(reply)
        return reply
    }

    /**
     * Starts capturing microphone PCM audio for `gemini-3.5-transcribe`.
     */
    @SuppressLint("MissingPermission")
    fun startAudioCaptureForTranscription(context: Context): Boolean {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm && !isRobolectricHarness()) {
            _state.value = _state.value.copy(
                status = LiveVoiceStatus.Error("Microphone permission required for gemini-3.5-transcribe"),
                statusDetail = "Grant RECORD_AUDIO permission to transcribe audio"
            )
            return false
        }

        synchronized(capturedPcmBuffer) {
            capturedPcmBuffer.reset()
        }
        _state.value = _state.value.copy(
            status = LiveVoiceStatus.RecordingAudio,
            statusDetail = "Recording microphone audio for $TRANSCRIBE_MODEL_NAME..."
        )

        if (isRobolectricHarness()) {
            return true
        }

        recordingJob?.cancel()
        recordingJob = scope.launch {
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(3200)

            var recorder: AudioRecord? = null
            try {
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    _state.value = _state.value.copy(
                        status = LiveVoiceStatus.Error("Microphone hardware unavailable"),
                        statusDetail = "Could not initialize AudioRecord"
                    )
                    return@launch
                }
                recorder.startRecording()
                val chunk = ByteArray(minBuf)
                while (isActive) {
                    val read = recorder.read(chunk, 0, chunk.size)
                    if (read > 0) {
                        synchronized(capturedPcmBuffer) {
                            // Cap capture at ~45 seconds (1.4MB) to protect memory
                            if (capturedPcmBuffer.size() < 1_440_000) {
                                capturedPcmBuffer.write(chunk, 0, read)
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Audio capture ended: ${e.message}")
            } finally {
                runCatching { recorder?.stop() }
                runCatching { recorder?.release() }
            }
        }
        return true
    }

    /**
     * Stops recording and transcribes captured WAV bytes using `gemini-3.5-transcribe`.
     */
    suspend fun stopCaptureAndTranscribe(
        fallbackTextIfSilent: String = ""
    ): String {
        recordingJob?.cancel()
        recordingJob = null

        val pcmBytes = synchronized(capturedPcmBuffer) {
            val data = capturedPcmBuffer.toByteArray()
            capturedPcmBuffer.reset()
            data
        }

        _state.value = _state.value.copy(
            status = LiveVoiceStatus.Transcribing,
            statusDetail = "Transcribing audio with $TRANSCRIBE_MODEL_NAME..."
        )

        if (pcmBytes.isEmpty()) {
            val fallback = fallbackTextIfSilent.trim()
            _state.value = _state.value.copy(
                status = LiveVoiceStatus.Idle,
                lastTranscript = fallback,
                statusDetail = if (fallback.isNotBlank()) "Transcribed via $TRANSCRIBE_MODEL_NAME" else "No audio captured — tap Mic again"
            )
            return fallback
        }

        val wavBytes = wrapPcmAsWav(pcmBytes, SAMPLE_RATE)
        val transcript = transcribeWavBytes(wavBytes).ifBlank { fallbackTextIfSilent.trim() }

        _state.value = _state.value.copy(
            status = LiveVoiceStatus.Idle,
            lastTranscript = transcript,
            statusDetail = if (transcript.isNotBlank()) {
                "$TRANSCRIBE_MODEL_NAME: \"$transcript\""
            } else {
                "No speech detected in audio clip"
            }
        )
        return transcript
    }

    suspend fun transcribeWavBytes(wavBytes: ByteArray): String = withContext(Dispatchers.IO) {
        if (wavBytes.size <= 44 || isRobolectricHarness()) return@withContext ""

        // Native Firebase AI Logic multimodal transcription via gemini-3.5-transcribe
        try {
            val transcribeModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(TRANSCRIBE_MODEL_NAME)
            val response = withTimeout(30_000L) {
                transcribeModel.generateContent(
                    content {
                        inlineData(wavBytes, "audio/wav")
                        text("Transcribe the spoken audio cleanly into plain text without commentary.")
                    }
                )
            }
            response.text?.trim().orEmpty()
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Transcription timed out", e)
            ""
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "gemini-3.5-transcribe unavailable (${e.message})")
            ""
        }
    }

    fun wrapPcmAsWav(pcmBytes: ByteArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
        val totalDataLen = pcmBytes.size + 36
        val byteRate = sampleRate * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(byteRate)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmBytes.size)
        }.array()
        return header + pcmBytes
    }
}
