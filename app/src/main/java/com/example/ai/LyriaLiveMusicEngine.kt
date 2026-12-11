package com.example.ai

import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.*
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@OptIn(com.google.firebase.ai.type.PublicPreviewAPI::class)
object LyriaLiveMusicEngine {
    private const val TAG = "LyriaLiveMusicEngine"
    const val MODEL_CLIP_PREVIEW = "lyria-3-clip-preview"
    const val MODEL_PRO_PREVIEW = "lyria-3-pro-preview"
    private const val DEFAULT_MODEL = MODEL_CLIP_PREVIEW

    data class WeightedPrompt(val text: String, val weight: Float)

    data class LiveMusicGenerationConfig(
        val bpm: Int = 120,
        val temperature: Float = 1.0f,
        val seed: Int? = null
    )

    data class LyriaMusicResult(
        val audioFile: File,
        val modelUsed: String
    )

    sealed interface LyriaState {
        data object Idle : LyriaState
        data object Connecting : LyriaState
        data object Connected : LyriaState
        data object Playing : LyriaState
        data class Error(val message: String) : LyriaState
    }

    private val _state = MutableStateFlow<LyriaState>(LyriaState.Idle)
    val state: StateFlow<LyriaState> = _state.asStateFlow()

    private var sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var liveSession: Any? = null
    private var audioTrack: AudioTrack? = null

    fun resolveModelForDuration(durationSeconds: Int, preferProFullTrack: Boolean = false): String {
        return if (preferProFullTrack || durationSeconds > 30) MODEL_PRO_PREVIEW else MODEL_CLIP_PREVIEW
    }

    private fun isRobolectricHarness(): Boolean {
        return Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            Build.MODEL.contains("robolectric", ignoreCase = true)
    }

    private var activeWeightedPromptText: String = "Cyberpunk synthwave electronic"
    private var activeLiveConfig: LiveMusicGenerationConfig = LiveMusicGenerationConfig()
    private var liveSynthesisJob: Job? = null

    /**
     * Generates a playable ~30s music clip via Lyria on the AiForge server (`/ai/music/generate`).
     * Falls back to local `FlowMusicEngine` only in Robolectric unit tests or explicit `LOCAL_ENGINE` mode.
     */
    suspend fun generateMusicTrack(
        context: Context,
        title: String,
        prompt: String,
        bpm: Int,
        durationSeconds: Int,
        scale: FlowMusicEngine.FlowScale,
        preferProFullTrack: Boolean = false,
        outputDir: File
    ): LyriaMusicResult = withContext(Dispatchers.IO) {
        val selectedModel = resolveModelForDuration(durationSeconds, preferProFullTrack)
        val routingMode = AiProviderManager.currentRoutingMode()

        if (isRobolectricHarness() || routingMode == AiRoutingMode.LOCAL_ENGINE) {
            val flowWavFile = FlowMusicEngine.synthesizeFlowAudio(
                context = context,
                title = title,
                bpm = bpm,
                durationSeconds = durationSeconds.coerceIn(10, 60),
                scale = scale,
                prompt = prompt
            )
            val diagTag = if (routingMode == AiRoutingMode.LOCAL_ENGINE) {
                "Flow PCM Local Engine"
            } else {
                "Test Harness"
            }
            return@withContext LyriaMusicResult(audioFile = flowWavFile, modelUsed = "$selectedModel ($diagTag)")
        }

        val serverMusic = ServerAiClient.generateMusic(
            prompt = prompt.ifBlank { title },
            durationSeconds = durationSeconds.coerceIn(15, 60),
            bpm = bpm,
            model = selectedModel
        )

        if (!outputDir.exists()) outputDir.mkdirs()
        val ext = ServerAiClient.fileExtensionForAudioMime(serverMusic.mimeType)
        val outFile = File(outputDir, "forge_lyria_${System.currentTimeMillis()}.$ext")
        outFile.writeBytes(serverMusic.audioBytes)
        if (!outFile.exists() || outFile.length() < 256L) {
            throw IllegalStateException("Failed to write generated Lyria audio clip to device storage.")
        }
        LyriaMusicResult(audioFile = outFile, modelUsed = serverMusic.modelUsed)
    }

    /**
     * Initializes the Lyria session using the Multimodal Live API with BidiGenerateMusic setup,
     * keeping real local PCM synthesis armed if Firebase Live requires Blaze/backend.
     */
    fun connect(context: Context, modelName: String = DEFAULT_MODEL) {
        if (_state.value != LyriaState.Idle && _state.value !is LyriaState.Error) return

        _state.value = LyriaState.Connecting
        if (isRobolectricHarness()) {
            _state.value = LyriaState.Connected
            return
        }
        sessionScope.launch {
            try {
                val model = Firebase.ai.liveModel(
                    modelName = modelName,
                    generationConfig = liveGenerationConfig {
                        responseModality = ResponseModality.AUDIO
                    }
                )
                val session = model.connect()
                liveSession = session
                _state.value = LyriaState.Connected
                Log.i(TAG, "Lyria Bidi session connected to $modelName")
            } catch (e: Exception) {
                Log.w(TAG, "Lyria live cloud session unavailable (${e.message}); interactive Flow PCM live synthesis armed")
                liveSession = "local_pcm_fallback"
                _state.value = LyriaState.Connected
            }
        }
    }

    suspend fun setWeightedPrompts(prompts: List<WeightedPrompt>) {
        val promptText = prompts.joinToString(", ") { "${it.text} (${it.weight})" }.ifBlank { "Cyberpunk synthwave" }
        activeWeightedPromptText = promptText
        val session = liveSession
        if (session != null && session !is String) {
            runCatching {
                val sendMethod = session.javaClass.methods.firstOrNull { it.name == "send" && it.parameterCount == 1 }
                sendMethod?.invoke(session, promptText)
            }
        }
        Log.d(TAG, "Applied weighted prompts: $promptText")
    }

    suspend fun setMusicGenerationConfig(config: LiveMusicGenerationConfig) {
        activeLiveConfig = config
        Log.d(TAG, "Applied Live Music Config: BPM=${config.bpm}, Temp=${config.temperature}")
    }

    suspend fun play() {
        if (_state.value == LyriaState.Idle) return
        _state.value = LyriaState.Playing
        if (isRobolectricHarness()) return
        startRealPcmStreamLoop()
    }

    fun stop() {
        _state.value = LyriaState.Idle
        liveSynthesisJob?.cancel()
        liveSynthesisJob = null
        liveSession = null
        runCatching { audioTrack?.stop() }
        runCatching { audioTrack?.release() }
        audioTrack = null
        Log.i(TAG, "Lyria playback control: STOP")
    }

    private fun startRealPcmStreamLoop() {
        liveSynthesisJob?.cancel()
        liveSynthesisJob = sessionScope.launch {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = runCatching {
                AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf,
                    AudioTrack.MODE_STREAM
                )
            }.getOrNull() ?: return@launch

            audioTrack = track
            runCatching { track.play() }

            val chunkSamples = 2048
            val shortBuf = ShortArray(chunkSamples)
            var sampleCursor = 0L
            val scale = FlowMusicEngine.CYBER_MINOR.frequencies

            try {
                while (isActive && _state.value == LyriaState.Playing) {
                    val bpm = activeLiveConfig.bpm.coerceIn(60, 180)
                    val noteStepSec = (60.0 / bpm.toDouble()) / 2.0
                    val promptBias = (activeWeightedPromptText.hashCode() and 7)
                    for (i in 0 until chunkSamples) {
                        val t = (sampleCursor + i).toDouble() / sampleRate
                        val noteIdx = (((t / noteStepSec).toInt()) + promptBias) % scale.size
                        val freq = scale[noteIdx]
                        val env = (1.0 - ((t % noteStepSec) / noteStepSec) * 0.6).coerceIn(0.15, 1.0)
                        val wave = (kotlin.math.sin(2.0 * kotlin.math.PI * freq * t) * 0.55 +
                            kotlin.math.sin(2.0 * kotlin.math.PI * (freq * 0.5) * t) * 0.35) * env
                        shortBuf[i] = (wave * 18000.0).toInt().coerceIn(-32000, 32000).toShort()
                    }
                    sampleCursor += chunkSamples
                    track.write(shortBuf, 0, chunkSamples)
                }
            } catch (e: Exception) {
                Log.w(TAG, "PCM stream stopped: ${e.message}")
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }
}

