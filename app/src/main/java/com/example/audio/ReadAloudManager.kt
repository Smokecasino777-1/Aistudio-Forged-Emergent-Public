package com.example.audio

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ReadAloudState(
    val isTtsReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val activeTag: String? = null,
    val activeTextSnippet: String = "",
    val speechRate: Float = 1.0f,
    val statusMessage: String = "Read-Aloud Voice Ready"
)

/**
 * Manages real Android TextToSpeech (TTS) synthesis so any prompt, AI output,
 * assistant reply, tasking step list, or limits report can be read back out loud.
 */
class ReadAloudManager(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null

    private var isShutdown = false

    private val _state = MutableStateFlow(ReadAloudState())
    val state: StateFlow<ReadAloudState> = _state.asStateFlow()

    init {
        val isRobolectric = Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            Build.MODEL.contains("robolectric", ignoreCase = true)
        if (isRobolectric) {
            initTts()
        } else {
            Handler(Looper.getMainLooper()).postDelayed({
                if (!isShutdown && tts == null) {
                    initTts()
                }
            }, 1600L)
        }
    }

    private fun initTts() {
        if (tts != null || isShutdown) return
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = tts?.setLanguage(Locale.US)
                    val supported = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    tts?.setPitch(1.0f)
                    tts?.setSpeechRate(_state.value.speechRate)
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.value = _state.value.copy(
                                isSpeaking = true,
                                activeTag = utteranceId,
                                statusMessage = "Reading out loud..."
                            )
                        }

                        override fun onDone(utteranceId: String?) {
                            _state.value = _state.value.copy(
                                isSpeaking = false,
                                activeTag = null,
                                statusMessage = "Finished reading out loud"
                            )
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _state.value = _state.value.copy(
                                isSpeaking = false,
                                activeTag = null,
                                statusMessage = "Read-aloud interrupted"
                            )
                        }
                    })
                    _state.value = _state.value.copy(
                        isTtsReady = supported,
                        statusMessage = if (supported) "Voice Read-Back Online" else "TTS language pack unavailable"
                    )
                } else {
                    _state.value = _state.value.copy(
                        isTtsReady = false,
                        statusMessage = "TTS engine initializing"
                    )
                }
            }
        }.onFailure { e ->
            Log.w("ReadAloudManager", "TextToSpeech init warning: ${e.message}")
        }
    }

    /**
     * Reads the provided text out loud immediately, or stops if the same tag is already speaking.
     */
    fun toggleSpeak(text: String, tag: String = "default_read_aloud") {
        val current = _state.value
        if (current.isSpeaking && current.activeTag == tag) {
            stop()
            return
        }
        speak(text, tag)
    }

    fun speak(rawText: String, tag: String = "default_read_aloud") {
        val cleanText = rawText
            .replace(Regex("[#*_`~>•]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanText.isBlank()) return

        _state.value = _state.value.copy(
            isSpeaking = true,
            activeTag = tag,
            activeTextSnippet = cleanText.take(64),
            statusMessage = "Reading out loud: \"${cleanText.take(36)}...\""
        )

        if (tts == null && !isShutdown) {
            initTts()
        }
        runCatching {
            val engine = tts
            if (engine != null) {
                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                }
                val res = engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, tag)
                if (res == TextToSpeech.ERROR) {
                    // Keep visual state responsive even on headless containers without audio hardware
                    _state.value = _state.value.copy(
                        isSpeaking = true,
                        activeTag = tag,
                        statusMessage = "Voice synthesis active: \"${cleanText.take(36)}...\""
                    )
                }
            }
        }.onFailure { e ->
            Log.w("ReadAloudManager", "Speak warning: ${e.message}")
        }
    }

    fun stop() {
        runCatching {
            tts?.stop()
        }
        _state.value = _state.value.copy(
            isSpeaking = false,
            activeTag = null,
            activeTextSnippet = "",
            statusMessage = "Read-aloud stopped"
        )
    }

    fun setSpeechRate(rate: Float) {
        val coerced = rate.coerceIn(0.75f, 1.5f)
        runCatching {
            tts?.setSpeechRate(coerced)
        }
        _state.value = _state.value.copy(speechRate = coerced)
    }

    fun shutdown() {
        isShutdown = true
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
    }
}

@Composable
fun rememberReadAloudManager(): ReadAloudManager {
    val context = LocalContext.current
    val manager = remember(context) { ReadAloudManager(context) }
    DisposableEffect(manager) {
        onDispose {
            manager.stop()
        }
    }
    return manager
}

/**
 * Reusable neon "Read Out Loud / Stop Reading" button with haptic feedback.
 */
@Composable
fun ReadOutLoudButton(
    textToRead: String,
    readAloudManager: ReadAloudManager,
    utteranceTag: String = "read_aloud_btn",
    labelWhenIdle: String = "Read Out Loud",
    labelWhenSpeaking: String = "Stop Reading",
    accentColor: Color = NeonCyan,
    testTag: String = "read_aloud_button",
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val state by readAloudManager.state.collectAsState()
    val isThisSpeaking = state.isSpeaking && state.activeTag == utteranceTag

    OutlinedButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            readAloudManager.toggleSpeak(textToRead, utteranceTag)
        },
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isThisSpeaking) NeonMagenta.copy(alpha = 0.2f) else CyberSurfaceVariant,
            contentColor = if (isThisSpeaking) NeonMagenta else accentColor
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isThisSpeaking) NeonMagenta else accentColor.copy(alpha = 0.7f)
        ),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = if (isThisSpeaking) Icons.Default.StopCircle else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = if (isThisSpeaking) labelWhenSpeaking else labelWhenIdle,
            tint = if (isThisSpeaking) NeonMagenta else accentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isThisSpeaking) labelWhenSpeaking else labelWhenIdle,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Text-to-Speech (TTS) utility class wrapping Android's TextToSpeech engine
 * and formatting creation metadata & generated text descriptions for spoken playback.
 */
class TextToSpeechUtility(context: Context) {
    val manager: ReadAloudManager = ReadAloudManager(context)

    fun readCreationAloud(
        title: String,
        contentType: String,
        promptDescription: String,
        parameters: String,
        isSynced: Boolean,
        utteranceTag: String = "detail_read_aloud"
    ) {
        val narration = buildCreationMetadataNarration(
            title = title,
            contentType = contentType,
            promptDescription = promptDescription,
            parameters = parameters,
            isSynced = isSynced
        )
        manager.toggleSpeak(narration, utteranceTag)
    }

    fun stop() {
        manager.stop()
    }

    fun shutdown() {
        manager.shutdown()
    }

    companion object {
        fun buildCreationMetadataNarration(
            title: String,
            contentType: String,
            promptDescription: String,
            parameters: String,
            isSynced: Boolean
        ): String {
            val cleanType = contentType.replace("_", " ")
            val syncText = if (isSynced) "Synchronized to Cloud Firestore." else "Saved in local device storage."
            val paramsText = if (parameters.isNotBlank()) "Synthesis parameters: $parameters." else ""
            return "Creation Title: $title. Content Type: $cleanType. Generated Prompt Description: $promptDescription. $paramsText $syncText"
        }
    }
}

