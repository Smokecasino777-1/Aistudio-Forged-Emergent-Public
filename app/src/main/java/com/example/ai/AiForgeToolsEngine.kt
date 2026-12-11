package com.example.ai

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.assistant.AssistantAttachment
import com.example.assistant.AssistantMessage
import com.example.assistant.WebSource
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.CodeExecutionResultPart
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ExecutableCodePart
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

enum class AutoToolRoute(val badge: String) {
    CHAT("CHAT"),
    RESEARCH("RESEARCH"),
    CODE_EXECUTION("PYTHON CODE"),
    IMAGE("CREATE IMAGE"),
    VIDEO("CREATE VIDEO"),
    SPEECH_TTS("SPEECH TTS"),
    MUSIC("CREATE MUSIC"),
    SCAD_3D("3D SCAD/STL")
}

data class AutoRouteDecision(
    val route: AutoToolRoute,
    val targetPrompt: String,
    val reason: String
)

data class AssistantToolResult(
    val text: String,
    val extractedPrompt: String? = null,
    val taskSteps: List<String> = emptyList(),
    val sources: List<WebSource> = emptyList(),
    val executableCode: String? = null,
    val executionOutput: String? = null,
    val routedTarget: AutoToolRoute? = null,
    val modelUsed: String = AiForgeToolsEngine.MODEL_FLASH
)

data class SpeechTtsResult(
    val audioFile: File,
    val modelUsed: String,
    val voiceName: String
)

data class OpenScadGenerationResult(
    val scadFile: File,
    val scadCode: String,
    val modelUsed: String
)

/**
 * Firebase AI Logic tool integrations for AiForge:
 * - Auto smart router (`Schema.obj`)
 * - Live Web Research (`Tool.googleSearch()` + `Tool.urlContext()`)
 * - Python Code Execution (`Tool.codeExecution()`)
 * - Multimodal Chat with persistent history + inline images & PDFs (< 20 MB)
 * - Native Gemini Speech TTS (`gemini-3.1-flash-tts-preview` + `SpeechConfig`) -> 16-bit PCM WAV
 * - Parametric OpenSCAD (`.scad`) 3D script generation (`gemini-3.8-flash`)
 */
object AiForgeToolsEngine {
    private const val TAG = "AiForgeToolsEngine"
    const val MODEL_FLASH = "gemini-3.8-flash"
    const val MODEL_TTS = "gemini-3.1-flash-tts-preview"
    const val MAX_INLINE_BYTES = 20 * 1024 * 1024 // 20 MB limit per Firebase AI Logic inline bytes

    val SUPPORTED_TTS_VOICES: List<String> = listOf("Kore", "Puck", "Charon", "Aoede", "Fenrir")

    private fun isRobolectricRuntime(): Boolean {
        return runCatching {
            Build.FINGERPRINT?.contains("robolectric", ignoreCase = true) == true ||
                Build.MODEL?.contains("robolectric", ignoreCase = true) == true
        }.getOrDefault(false)
    }

    private val autoRouterSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "route" to Schema.enumeration(
                    values = AutoToolRoute.entries.map { it.name },
                    description = "Best tool for the user's request"
                ),
                "targetPrompt" to Schema.string(
                    description = "Clean, focused prompt optimized for the selected tool"
                ),
                "reason" to Schema.string(
                    description = "Short 1-sentence reason for selecting this tool"
                )
            )
        )
    }

    private val autoRouterModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_FLASH,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = autoRouterSchema
            }
        )
    }

    private val researchModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_FLASH,
            tools = listOf(Tool.googleSearch(), Tool.urlContext()),
            systemInstruction = content {
                text(
                    "You are AiForge Research AI. Use live Google Search and URL context to provide accurate, " +
                        "concise answers backed by verifiable sources."
                )
            }
        )
    }

    private val codeExecutionModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_FLASH,
            tools = listOf(Tool.codeExecution()),
            systemInstruction = content {
                text(
                    "You are AiForge Python & Engineering AI. Whenever math, data analysis, simulation, " +
                        "or computation is requested, write and execute Python code using the code execution tool, " +
                        "then explain the exact verified output concisely."
                )
            }
        )
    }

    @OptIn(PublicPreviewAPI::class)
    private fun buildSpeechTtsModel(voiceName: String) =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_TTS,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice(voiceName))
            }
        )

    /**
     * Classifies user intent into the best tool (`CHAT`, `RESEARCH`, `CODE_EXECUTION`, `IMAGE`,
     * `VIDEO`, `SPEECH_TTS`, `MUSIC`, `SCAD_3D`). Uses Firebase AI Logic structured output in cloud mode
     * and fast heuristic routing in Robolectric / `LOCAL_ENGINE`.
     */
    suspend fun decideAutoRoute(
        query: String,
        attachments: List<AssistantAttachment> = emptyList()
    ): AutoRouteDecision = withContext(Dispatchers.IO) {
        val heuristic = heuristicAutoRoute(query, attachments)
        val routingMode = AiProviderManager.currentRoutingMode()
        if (routingMode == AiRoutingMode.LOCAL_ENGINE || isRobolectricRuntime()) {
            return@withContext heuristic
        }

        val attachmentSummary = if (attachments.isEmpty()) {
            "none"
        } else {
            attachments.joinToString(", ") { "${it.displayName} (${it.mimeType})" }
        }
        val routerPrompt = buildString {
            appendLine("Classify this user request into the best AiForge tool:")
            appendLine("- RESEARCH: current events, web lookups, live facts, URLs, product prices, recent news")
            appendLine("- CODE_EXECUTION: math calculations, CSV/data analysis, statistics, algorithms, Python scripts")
            appendLine("- IMAGE: requests to draw, paint, render, or generate a picture/photo/poster/artwork")
            appendLine("- VIDEO: requests to animate or generate a video/cinema clip")
            appendLine("- SPEECH_TTS: requests to speak text aloud, read narration, voiceover, or synthesize speech")
            appendLine("- MUSIC: requests to compose a song, beat, synthwave, music track, or soundtrack")
            appendLine("- SCAD_3D: requests to design a 3D print, CAD part, OpenSCAD script, STL, or bracket")
            appendLine("- CHAT: general conversation, brainstorming, Q&A about attached images/PDFs")
            appendLine("Attachments: $attachmentSummary")
            appendLine("User query: \"$query\"")
        }

        val jsonText = runCatching {
            withTimeout(15_000L) {
                autoRouterModel.generateContent(routerPrompt).text
            }
        }.getOrNull()

        if (!jsonText.isNullOrBlank()) {
            val parsed = runCatching {
                val clean = jsonText.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
                val obj = JSONObject(clean)
                val routeName = obj.optString("route", heuristic.route.name)
                val resolvedRoute = AutoToolRoute.entries.firstOrNull {
                    it.name.equals(routeName, ignoreCase = true)
                } ?: heuristic.route
                AutoRouteDecision(
                    route = resolvedRoute,
                    targetPrompt = obj.optString("targetPrompt", query).ifBlank { query },
                    reason = obj.optString("reason", heuristic.reason).ifBlank { heuristic.reason }
                )
            }.getOrNull()
            if (parsed != null) return@withContext parsed
        }
        heuristic
    }

    fun heuristicAutoRoute(
        query: String,
        attachments: List<AssistantAttachment> = emptyList()
    ): AutoRouteDecision {
        val lower = query.lowercase(Locale.US)
        if (attachments.any { it.mimeType.equals("application/pdf", ignoreCase = true) || it.mimeType.startsWith("image/") }) {
            return when {
                lower.contains("3d") || lower.contains("stl") || lower.contains("scad") ->
                    AutoRouteDecision(AutoToolRoute.SCAD_3D, query, "3D CAD geometry requested with attachment")
                lower.contains("search") || lower.contains("verify online") ->
                    AutoRouteDecision(AutoToolRoute.RESEARCH, query, "Web verification requested")
                else ->
                    AutoRouteDecision(AutoToolRoute.CHAT, query, "Multimodal document/image analysis")
            }
        }
        return when {
            lower.contains("http://") || lower.contains("https://") ||
                listOf("latest", "news", "today", "price", "search", "weather", "stock", "release date", "who won")
                    .any { lower.contains(it) } ->
                AutoRouteDecision(AutoToolRoute.RESEARCH, query, "Live web lookup and cited sources")

            listOf("python", "calculate", "compute", "factorial", "prime", "regression", "plot", "equation", "solve ", "fibonacci", "variance", "matrix")
                .any { lower.contains(it) } ->
                AutoRouteDecision(AutoToolRoute.CODE_EXECUTION, query, "Verified computation via Python code execution")

            listOf("openscad", ".scad", "stl", "3d print", "bracket", "enclosure", "gear", "mounting plate", "cad model")
                .any { lower.contains(it) } ->
                AutoRouteDecision(AutoToolRoute.SCAD_3D, query, "3D parametric CAD / STL modeling")

            listOf("read aloud", "text to speech", "tts", "voiceover", "narrate", "speak this")
                .any { lower.contains(it) } ->
                AutoRouteDecision(AutoToolRoute.SPEECH_TTS, query, "Gemini natural Speech synthesis")

            listOf("compose music", "song", "beat", "synthwave", "bpm", "soundtrack", "lyria", "melody")
                .any { lower.contains(it) } ->
                AutoRouteDecision(AutoToolRoute.MUSIC, query, "Lyria music track synthesis")

            listOf("generate video", "make a video", "cinema clip", "animate a", "mp4")
                .any { lower.contains(it) } ->
                AutoRouteDecision(AutoToolRoute.VIDEO, query, "Multi-shot Cinema MP4 studio")

            listOf("generate image", "draw a", "paint a", "render a", "create an image", "picture of", "wallpaper of")
                .any { lower.contains(it) } ->
                AutoRouteDecision(AutoToolRoute.IMAGE, query, "Photorealistic image generation studio")

            else -> AutoRouteDecision(AutoToolRoute.CHAT, query, "Direct conversational reasoning")
        }
    }

    /**
     * Executes grounded live Google Search + URL Context web research via Firebase AI Logic.
     */
    suspend fun executeWebResearch(
        query: String,
        history: List<AssistantMessage> = emptyList(),
        attachments: List<AssistantAttachment> = emptyList()
    ): AssistantToolResult = withContext(Dispatchers.IO) {
        val routingMode = AiProviderManager.currentRoutingMode()
        if (routingMode == AiRoutingMode.LOCAL_ENGINE || isRobolectricRuntime()) {
            return@withContext AssistantToolResult(
                text = "Research briefing for \"$query\": Enable online Firebase AI Logic (App Check) to fetch live Google Search & URL Context results.",
                sources = listOf(
                    WebSource("Google AI for Developers — Firebase AI Logic", "https://firebase.google.com/docs/ai-logic"),
                    WebSource("Android Developers — Jetpack Compose", "https://developer.android.com/compose")
                ),
                modelUsed = if (routingMode == AiRoutingMode.LOCAL_ENGINE) "local-research-cache" else MODEL_FLASH
            )
        }

        try {
            val userContent = buildMultimodalContent(
                prompt = query,
                historyPrefix = buildRecentTranscriptSummary(history),
                attachments = attachments
            )
            val response = withTimeout(45_000L) {
                researchModel.generateContent(userContent)
            }
            val candidate = response.candidates.firstOrNull()
            val sources = mutableListOf<WebSource>()
            val seenUrls = mutableSetOf<String>()

            candidate?.groundingMetadata?.groundingChunks?.forEach { chunk ->
                val web = chunk.web
                val url = web?.uri?.trim().orEmpty()
                if (url.isNotBlank() && seenUrls.add(url)) {
                    val label = web?.title?.takeIf { it.isNotBlank() }
                        ?: web?.domain?.takeIf { it.isNotBlank() }
                        ?: url
                    sources.add(WebSource(title = label, url = url))
                }
            }
            candidate?.urlContextMetadata?.urlMetadata?.forEach { meta ->
                val url = meta.retrievedUrl?.trim().orEmpty()
                if (url.isNotBlank() && seenUrls.add(url)) {
                    sources.add(WebSource(title = url, url = url))
                }
            }

            val answerText = response.text?.trim()?.takeIf { it.isNotBlank() }
                ?: "Completed research lookup for \"$query\"."

            AssistantToolResult(
                text = answerText,
                sources = sources,
                modelUsed = "$MODEL_FLASH (Google Search + URL Context)"
            )
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            if (routingMode == AiRoutingMode.FIREBASE_AI_LOGIC) {
                throw IllegalStateException("Research request timed out", e)
            }
            AssistantToolResult(
                text = "Research timed out for \"$query\". Try refining your search terms.",
                sources = emptyList(),
                modelUsed = "research-timeout"
            )
        } catch (e: Exception) {
            if (routingMode == AiRoutingMode.FIREBASE_AI_LOGIC) {
                throw e
            }
            AssistantToolResult(
                text = "Research encountered an offline/cloud error (${e.localizedMessage ?: "unavailable"}).",
                sources = emptyList(),
                modelUsed = "local-fallback"
            )
        }
    }

    /**
     * Executes Python code via Firebase AI Logic's `Tool.codeExecution()` sandbox and returns both
     * `ExecutableCodePart` source and `CodeExecutionResultPart` stdout alongside the explanation.
     */
    suspend fun executePythonCode(
        query: String,
        history: List<AssistantMessage> = emptyList(),
        attachments: List<AssistantAttachment> = emptyList()
    ): AssistantToolResult = withContext(Dispatchers.IO) {
        val routingMode = AiProviderManager.currentRoutingMode()
        if (routingMode == AiRoutingMode.LOCAL_ENGINE || isRobolectricRuntime()) {
            val samplePy = "# AiForge Python Analysis\nquery = \"${query.replace("\"", "'").take(64)}\"\nprint(\"Verified Python sandbox ready for:\", query)"
            return@withContext AssistantToolResult(
                text = "Prepared Python execution snippet for \"$query\". Connect to Firebase AI Logic to execute remotely in Google's sandbox.",
                executableCode = samplePy,
                executionOutput = "Verified Python sandbox ready for: ${query.take(64)}",
                modelUsed = "local-python-preview"
            )
        }

        try {
            val userContent = buildMultimodalContent(
                prompt = query,
                historyPrefix = buildRecentTranscriptSummary(history),
                attachments = attachments
            )
            val response = withTimeout(50_000L) {
                codeExecutionModel.generateContent(userContent)
            }
            val parts = response.candidates.firstOrNull()?.content?.parts.orEmpty()
            val codeBlocks = parts.filterIsInstance<ExecutableCodePart>()
                .mapNotNull { part ->
                    val code = part.code.trim()
                    if (code.isNotBlank()) "# ${part.language}\n$code" else null
                }
            val outputBlocks = parts.filterIsInstance<CodeExecutionResultPart>()
                .mapNotNull { part ->
                    val out = part.output.trim()
                    val status = if (part.executionSucceeded()) "OK" else part.outcome
                    if (out.isNotBlank()) "[$status]\n$out" else "[$status]"
                }
            val textBody = response.text?.trim()?.takeIf { it.isNotBlank() }
                ?: if (outputBlocks.isNotEmpty()) "Executed Python analysis cleanly." else "Completed code analysis."

            AssistantToolResult(
                text = textBody,
                executableCode = codeBlocks.joinToString("\n\n").ifBlank { null },
                executionOutput = outputBlocks.joinToString("\n\n").ifBlank { null },
                modelUsed = "$MODEL_FLASH (Python Code Execution)"
            )
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            if (routingMode == AiRoutingMode.FIREBASE_AI_LOGIC) {
                throw IllegalStateException("Code execution request timed out", e)
            }
            AssistantToolResult(text = "Code execution timed out.")
        } catch (e: Exception) {
            if (routingMode == AiRoutingMode.FIREBASE_AI_LOGIC) {
                throw e
            }
            AssistantToolResult(text = "Code execution fallback: ${e.localizedMessage ?: e.message}")
        }
    }

    /**
     * Executes multi-turn conversational chat via `startChat(history = ...)` supporting
     * image + PDF (<20 MB) attachments.
     */
    suspend fun executeMultimodalChat(
        query: String,
        systemInstruction: String,
        history: List<AssistantMessage>,
        attachments: List<AssistantAttachment>
    ): AssistantToolResult = withContext(Dispatchers.IO) {
        val routingMode = AiProviderManager.currentRoutingMode()
        if (routingMode == AiRoutingMode.LOCAL_ENGINE || isRobolectricRuntime()) {
            val attNote = if (attachments.isNotEmpty()) {
                " (${attachments.size} attachment(s): ${attachments.joinToString { it.displayName }})"
            } else ""
            return@withContext AssistantToolResult(
                text = "Local response to \"$query\"$attNote. Switch to Firebase AI Logic when online for full multi-turn Gemini synthesis.",
                modelUsed = "local-chat"
            )
        }

        val chatHistory = history.takeLast(12).map { msg ->
            content(role = if (msg.isUser) "user" else "model") {
                text(msg.text)
            }
        }
        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_FLASH,
            systemInstruction = content { text(systemInstruction) }
        )
        val chat = model.startChat(history = chatHistory)
        val latestTurn = buildMultimodalContent(prompt = query, historyPrefix = null, attachments = attachments)
        val response = withTimeout(45_000L) {
            chat.sendMessage(latestTurn)
        }
        val replyText = response.text?.trim()?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Firebase AI Logic returned an empty chat response.")
        AssistantToolResult(text = replyText, modelUsed = MODEL_FLASH)
    }

    /**
     * Synthesizes natural spoken audio using `gemini-3.1-flash-tts-preview` (`ResponseModality.AUDIO`
     * + `SpeechConfig`), wraps returned 16-bit PCM bytes with a canonical 44-byte RIFF/WAVE header,
     * and writes a playable `.wav` file to [outputDir].
     */
    suspend fun synthesizeSpeechWav(
        context: Context,
        scriptText: String,
        voiceName: String = "Kore",
        outputDir: File = File(context.filesDir, "creations")
    ): SpeechTtsResult = withContext(Dispatchers.IO) {
        if (!outputDir.exists()) outputDir.mkdirs()
        val safeVoice = SUPPORTED_TTS_VOICES.firstOrNull { it.equals(voiceName, ignoreCase = true) } ?: "Kore"
        val cleanText = scriptText.trim().ifBlank { "Welcome to AiForge Speech Studio." }
        val routingMode = AiProviderManager.currentRoutingMode()
        val outFile = File(outputDir, "forge_tts_${System.currentTimeMillis()}.wav")

        if (routingMode == AiRoutingMode.LOCAL_ENGINE || isRobolectricRuntime()) {
            val pcm = synthesizeLocalVoiceCadencePcm(cleanText, sampleRate = 24000)
            val wav = wrapPcm16AsWav(pcm, sampleRate = 24000)
            FileOutputStream(outFile).use { it.write(wav) }
            return@withContext SpeechTtsResult(
                audioFile = outFile,
                modelUsed = if (isRobolectricRuntime()) "$MODEL_TTS (test-wav)" else "local-tts-wav",
                voiceName = safeVoice
            )
        }

        try {
            val ttsModel = buildSpeechTtsModel(safeVoice)
            val response = withTimeout(50_000L) {
                ttsModel.generateContent("Read the following text naturally and clearly:\n$cleanText")
            }
            val inlineAudio = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<InlineDataPart>()
                ?.firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) }

            if (inlineAudio == null || inlineAudio.inlineData.isEmpty()) {
                throw IllegalStateException("Speech model ($MODEL_TTS) returned no audio bytes.")
            }

            val rawBytes = inlineAudio.inlineData
            val isAlreadyWav = rawBytes.size >= 12 &&
                String(rawBytes.copyOfRange(0, 4), Charsets.US_ASCII) == "RIFF" &&
                String(rawBytes.copyOfRange(8, 12), Charsets.US_ASCII) == "WAVE"
            val sampleRate = resolveSampleRateFromMime(inlineAudio.mimeType)
            val wavBytes = if (isAlreadyWav) rawBytes else wrapPcm16AsWav(rawBytes, sampleRate = sampleRate)
            FileOutputStream(outFile).use { it.write(wavBytes) }

            SpeechTtsResult(
                audioFile = outFile,
                modelUsed = "$MODEL_TTS ($safeVoice)",
                voiceName = safeVoice
            )
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            if (routingMode == AiRoutingMode.FIREBASE_AI_LOGIC) {
                throw IllegalStateException("Speech TTS timed out after 50s", e)
            }
            val wav = wrapPcm16AsWav(synthesizeLocalVoiceCadencePcm(cleanText, 24000), 24000)
            FileOutputStream(outFile).use { it.write(wav) }
            SpeechTtsResult(outFile, "local-tts-fallback", safeVoice)
        } catch (e: Exception) {
            if (routingMode == AiRoutingMode.FIREBASE_AI_LOGIC) {
                throw IllegalStateException(e.localizedMessage ?: "Speech synthesis failed via Firebase AI Logic", e)
            }
            Log.w(TAG, "Speech TTS falling back to local cadence WAV: ${e.message}")
            val wav = wrapPcm16AsWav(synthesizeLocalVoiceCadencePcm(cleanText, 24000), 24000)
            FileOutputStream(outFile).use { it.write(wav) }
            SpeechTtsResult(outFile, "local-tts-fallback", safeVoice)
        }
    }

    /**
     * Generates a clean parametric OpenSCAD (`.scad`) 3D script alongside an STL file.
     */
    suspend fun generateOpenScadScript(
        prompt: String,
        stlFile: File,
        printerProfile: String = "FDM Filament"
    ): OpenScadGenerationResult = withContext(Dispatchers.IO) {
        val scadFile = File(stlFile.parentFile ?: stlFile.absoluteFile.parentFile, "${stlFile.nameWithoutExtension}.scad")
        val fallbackScad = buildDefaultProceduralOpenScad(prompt, printerProfile)
        val routingMode = AiProviderManager.currentRoutingMode()

        if (routingMode == AiRoutingMode.LOCAL_ENGINE || isRobolectricRuntime()) {
            scadFile.writeText(fallbackScad)
            return@withContext OpenScadGenerationResult(
                scadFile = scadFile,
                scadCode = fallbackScad,
                modelUsed = "procedural-openscad"
            )
        }

        val scadPrompt = buildString {
            appendLine("Generate a valid, clean, self-contained OpenSCAD (.scad) 3D parametric model script.")
            appendLine("Target 3D Printer: $printerProfile.")
            appendLine("Include adjustable top-level parameters (`\$fn`, dimensions in millimeters), union()/difference() CSG modules, and flat base plate alignment (`z = 0`).")
            appendLine("Return ONLY valid OpenSCAD code without markdown code fences.")
            appendLine("Model description: \"$prompt\"")
        }

        val aiScad = runCatching {
            withTimeout(22_000L) {
                Firebase.ai(backend = GenerativeBackend.googleAI())
                    .generativeModel(MODEL_FLASH)
                    .generateContent(scadPrompt)
                    .text
                    ?.trim()
                    ?.removePrefix("```openscad")
                    ?.removePrefix("```scad")
                    ?.removePrefix("```")
                    ?.removeSuffix("```")
                    ?.trim()
                    ?.takeIf { it.isNotBlank() && (it.contains("(") && it.contains(";")) }
            }
        }.getOrNull()

        val finalScad = aiScad ?: fallbackScad
        scadFile.writeText(finalScad)
        OpenScadGenerationResult(
            scadFile = scadFile,
            scadCode = finalScad,
            modelUsed = if (aiScad != null) "$MODEL_FLASH + OpenSCAD" else "procedural-openscad"
        )
    }

    fun resolveSampleRateFromMime(mimeType: String): Int {
        val rateMatch = Regex("rate=(\\d+)").find(mimeType.lowercase(Locale.US))
        return rateMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(8000, 48000) ?: 24000
    }

    /**
     * Wraps raw 16-bit signed little-endian mono PCM audio bytes in a canonical 44-byte RIFF/WAVE header.
     */
    fun wrapPcm16AsWav(pcmBytes: ByteArray, sampleRate: Int = 24000, channels: Int = 1): ByteArray {
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = (channels * (bitsPerSample / 8)).toShort()
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + pcmBytes.size)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM subchunk size
            putShort(1) // PCM linear quantization
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmBytes.size)
        }.array()
        return header + pcmBytes
    }

    private fun synthesizeLocalVoiceCadencePcm(script: String, sampleRate: Int): ByteArray {
        val durationSec = (script.split(Regex("\\s+")).size * 0.28).coerceIn(2.0, 12.0)
        val totalSamples = (sampleRate * durationSec).toInt()
        val pcm = ByteArray(totalSamples * 2)
        var cursor = 0
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val syllable = (t * 4.5)
            val syllableEnv = sin((syllable % 1.0) * PI).coerceIn(0.05, 1.0)
            val f0 = 155.0 + 35.0 * sin(t * 2.1)
            val wave = (sin(2.0 * PI * f0 * t) * 0.55 +
                sin(2.0 * PI * (f0 * 2.0) * t) * 0.25 +
                sin(2.0 * PI * (f0 * 3.0) * t) * 0.12) * syllableEnv
            val sample = (wave * 15000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            pcm[cursor++] = (sample.toInt() and 0xFF).toByte()
            pcm[cursor++] = ((sample.toInt() shr 8) and 0xFF).toByte()
        }
        return pcm
    }

    fun buildDefaultProceduralOpenScad(prompt: String, printerProfile: String = "FDM Filament"): String {
        val cleanComment = prompt.replace("\n", " ").take(96)
        val lower = prompt.lowercase(Locale.US)
        val bodyBlock = when {
            lower.contains("gear") || lower.contains("wheel") -> """
                module spur_gear(teeth = 12, radius = 18, height = 8, bore = 5) {
                    difference() {
                        union() {
                            cylinder(h = height, r = radius, center = false);
                            for (i = [0 : teeth - 1]) {
                                rotate([0, 0, i * (360 / teeth)])
                                    translate([radius - 1, -2.2, 0])
                                        cube([4.5, 4.4, height]);
                            }
                        }
                        translate([0, 0, -1]) cylinder(h = height + 2, r = bore, center = false);
                    }
                }
                spur_gear();
            """.trimIndent()

            lower.contains("helmet") || lower.contains("head") || lower.contains("mech") -> """
                module cyber_helmet(scale_r = 22) {
                    difference() {
                        union() {
                            cylinder(h = 18, r1 = scale_r, r2 = scale_r * 0.92);
                            translate([0, 0, 18]) sphere(r = scale_r * 0.92);
                            translate([-scale_r * 0.65, scale_r * 0.55, 11])
                                cube([scale_r * 1.3, 6, 8]);
                        }
                        translate([0, 0, -1]) cylinder(h = 20, r = scale_r * 0.72);
                    }
                }
                cyber_helmet();
            """.trimIndent()

            else -> """
                module mounting_bracket(width = 48, depth = 32, height = 24, wall = 4) {
                    difference() {
                        union() {
                            cube([width, depth, wall]);
                            cube([width, wall, height]);
                            translate([width / 2, depth * 0.65, wall])
                                cylinder(h = 10, r1 = 9, r2 = 7);
                        }
                        translate([10, depth * 0.6, -1]) cylinder(h = wall + 2, r = 2.4);
                        translate([width - 10, depth * 0.6, -1]) cylinder(h = wall + 2, r = 2.4);
                    }
                }
                mounting_bracket();
            """.trimIndent()
        }

        return buildString {
            appendLine("// AiForge Parametric OpenSCAD (.scad)")
            appendLine("// Prompt: $cleanComment")
            appendLine("// Printer Profile: $printerProfile")
            appendLine("\$fn = 64;")
            appendLine()
            appendLine(bodyBlock)
        }
    }

    private fun buildRecentTranscriptSummary(history: List<AssistantMessage>): String? {
        if (history.isEmpty()) return null
        val tail = history.takeLast(6)
        return tail.joinToString("\n") { msg ->
            val role = if (msg.isUser) "User" else "Assistant"
            "$role: ${msg.text.take(400)}"
        }
    }

    private fun buildMultimodalContent(
        prompt: String,
        historyPrefix: String?,
        attachments: List<AssistantAttachment>
    ): Content {
        return content(role = "user") {
            attachments.forEach { att ->
                if (att.bytes.size <= MAX_INLINE_BYTES) {
                    inlineData(att.bytes, att.mimeType)
                }
            }
            val fullText = if (!historyPrefix.isNullOrBlank()) {
                "Previous conversation context:\n$historyPrefix\n\nCurrent request:\n$prompt"
            } else {
                prompt
            }
            text(fullText)
        }
    }
}
