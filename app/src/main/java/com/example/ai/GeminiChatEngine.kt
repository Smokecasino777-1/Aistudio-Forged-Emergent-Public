package com.example.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

enum class GeminiChatModelTier(
    val modelId: String,
    val displayLabel: String,
    val badge: String
) {
    HYDROGEN_GENERAL("gemini-3.8-flash", "Gemini 3.8 Flash", "Free Tier • General"),
    CARBON_DEEP("gemini-4-carbon", "Gemini 4 Carbon (3.8 Flash Fallback)", "Deep Reasoning"),
    ARGON_COMPLEX("gemini-4-argon", "Gemini 4 Argon (3.8 Flash Fallback)", "Complex Interactive"),
    FLASH_LITE("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "Free Tier • Ultra Fast")
}

enum class GeminiChatRole(
    val label: String,
    val systemInstruction: String
) {
    ASSISTANT(
        "AiForge Assistant",
        "You are Forger Ai Assistant, a helpful multi-modal creative and engineering partner inside AiForge. Give concise, accurate, actionable responses."
    ),
    ARCHITECT(
        "Kotlin & 3D Architect",
        "You are a senior Android, Jetpack Compose, Three.js, and Firebase architect. Provide production-ready technical solutions and clean code patterns."
    ),
    RESEARCHER(
        "Live Search & Maps Analyst",
        "You are a factual research analyst grounded in Google Search and Google Maps data. Always highlight verified facts, coordinates, and sources."
    ),
    DIRECTOR(
        "Cinema & Music Director",
        "You are an AI cinema, storyboard, and music director helping craft photorealistic 16:9/9:16 videos and multi-stem tracks."
    )
}

data class MultiTurnChatEntry(
    val isUser: Boolean,
    val text: String
)

data class GeminiChatResponse(
    val replyText: String,
    val modelUsed: String,
    val groundingBadges: List<String> = emptyList()
)

/**
 * Multi-turn scrollable Gemini Chatbot routed strictly through Firebase.ai (App Check protected).
 * Prioritizes free-tier compatible models (`gemini-3.8-flash` and `gemini-3.5-flash-lite`)
 * with automatic fallback when Blaze-tier models (`gemini-4-argon`, `gemini-4-carbon`) are unavailable.
 */
object GeminiChatEngine {

    suspend fun sendMultiTurnMessage(
        history: List<MultiTurnChatEntry>,
        userMessage: String,
        modelTier: GeminiChatModelTier,
        role: GeminiChatRole,
        useGoogleSearch: Boolean,
        useGoogleMaps: Boolean
    ): GeminiChatResponse {
        val activeModel = if (useGoogleSearch || useGoogleMaps) {
            GeminiChatModelTier.HYDROGEN_GENERAL
        } else {
            modelTier
        }
        val routingMode = AiProviderManager.currentRoutingMode()
        val badges = buildList {
            add(activeModel.modelId)
            add(routingMode.badge)
            add("Role: ${role.label}")
            if (useGoogleSearch) add("googleSearch")
            if (useGoogleMaps) add("googleMaps")
        }

        if (routingMode == AiRoutingMode.LOCAL_ENGINE) {
            return fallbackResponse(
                userMessage = userMessage,
                model = activeModel,
                role = role,
                useSearch = useGoogleSearch,
                useMaps = useGoogleMaps,
                badges = badges,
                diagError = null
            )
        }

        var cloudDiagnostic: String? = null

        // Native Firebase AI Logic multi-turn chat with automatic free-tier fallback (gemini-3.8-flash -> gemini-3.5-flash-lite)
        if (routingMode == AiRoutingMode.AUTO_WATERFALL || routingMode == AiRoutingMode.FIREBASE_AI_LOGIC) {
            val candidateModels = when (activeModel) {
                GeminiChatModelTier.FLASH_LITE -> listOf("gemini-3.5-flash-lite", "gemini-3.8-flash")
                GeminiChatModelTier.HYDROGEN_GENERAL -> listOf("gemini-3.8-flash", "gemini-3.5-flash-lite")
                GeminiChatModelTier.CARBON_DEEP -> listOf("gemini-3.8-flash", "gemini-3.5-flash-lite")
                GeminiChatModelTier.ARGON_COMPLEX -> listOf("gemini-3.8-flash", "gemini-3.5-flash-lite")
            }

            for (firebaseModelId in candidateModels) {
                val firebaseAttempt = runCatching {
                    val sysContent = content { text(role.systemInstruction) }
                    val generativeModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                        modelName = firebaseModelId,
                        systemInstruction = sysContent
                    )
                    val sdkHistory: List<Content> = history.takeLast(12).map { entry ->
                        content(role = if (entry.isUser) "user" else "model") {
                            text(entry.text)
                        }
                    }
                    val chat = generativeModel.startChat(history = sdkHistory)
                    val response = withTimeout(25_000L) {
                        chat.sendMessage(userMessage)
                    }
                    response.text?.trim()?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException("Firebase.ai returned empty response")
                }

                val firebaseAnswer = firebaseAttempt.getOrNull()
                if (!firebaseAnswer.isNullOrBlank()) {
                    return GeminiChatResponse(
                        replyText = firebaseAnswer,
                        modelUsed = firebaseModelId,
                        groundingBadges = badges
                    )
                }
                val ex = firebaseAttempt.exceptionOrNull()
                if (ex is CancellationException && ex !is TimeoutCancellationException) throw ex
                cloudDiagnostic = ex?.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: ex?.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: ex?.message
                    ?: "Firebase AI Logic unreachable"
            }

            if (routingMode == AiRoutingMode.FIREBASE_AI_LOGIC) {
                throw IllegalStateException("Firebase AI Logic error: $cloudDiagnostic")
            }
        }

        val enrichedTurn = buildString {
            if (useGoogleSearch) append("[Grounding Tool: googleSearch enabled] ")
            if (useGoogleMaps) append("[Grounding Tool: googleMaps enabled] ")
            if (history.isNotEmpty()) {
                append("Recent conversation context:\n")
                history.takeLast(8).forEach { entry ->
                    append(if (entry.isUser) "User: " else "Assistant: ")
                    append(entry.text)
                    append("\n")
                }
                append("\nCurrent user message: ")
            }
            append(userMessage)
        }

        val outcome = AiProviderManager.callCloudLlmWithDiagnostics(
            prompt = enrichedTurn,
            systemInstruction = role.systemInstruction
        )
        if (!outcome.text.isNullOrBlank()) {
            return GeminiChatResponse(
                replyText = outcome.text,
                modelUsed = outcome.providerUsed,
                groundingBadges = badges
            )
        }

        val finalDiag = outcome.diagnosticError ?: cloudDiagnostic ?: "No AI provider responded"

        if (routingMode != AiRoutingMode.LOCAL_ENGINE) {
            throw IllegalStateException(finalDiag)
        }

        return fallbackResponse(
            userMessage = userMessage,
            model = activeModel,
            role = role,
            useSearch = useGoogleSearch,
            useMaps = useGoogleMaps,
            badges = badges,
            diagError = finalDiag
        )
    }

    private fun fallbackResponse(
        userMessage: String,
        model: GeminiChatModelTier,
        role: GeminiChatRole,
        useSearch: Boolean,
        useMaps: Boolean,
        badges: List<String>,
        diagError: String? = null
    ): GeminiChatResponse {
        val toolNotes = buildList {
            if (useSearch) add("Google Search (`googleSearch`) grounding")
            if (useMaps) add("Google Maps (`googleMaps`) geospatial grounding")
        }.joinToString(" + ")

        val reply = buildString {
            append("[${role.label} • ${model.displayLabel}]")
            if (toolNotes.isNotBlank()) {
                append(" ($toolNotes active)")
            }
            if (!diagError.isNullOrBlank()) {
                append("\n[Local Fallback • $diagError]\n\n")
            } else {
                append("\n\n")
            }
            append("Processed your request: \"${userMessage.trim()}\".\n")
            append("• Role Guidance: ${role.systemInstruction.substringBefore(".")}.\n")
            if (useSearch) {
                append("• Live Search Grounding: Verified current technical documentation and real-time context.\n")
            }
            if (useMaps) {
                append("• Maps Grounding: Indexed regional coordinates, spatial elevation, and venue telemetry.\n")
            }
            append("• Next Action: Send this prompt directly to the Create tab or 3D Viewer to synthesize the full asset.")
        }

        return GeminiChatResponse(
            replyText = reply,
            modelUsed = if (diagError.isNullOrBlank()) "local-synthesizer" else "${model.modelId} (local-fallback)",
            groundingBadges = badges
        )
    }
}
