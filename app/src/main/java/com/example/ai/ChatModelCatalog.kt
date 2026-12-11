package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

enum class ChatModelProvider(val displayName: String, val routePath: String?) {
    NVIDIA("NVIDIA", "/ai/nvidia/chat"),
    OLLAMA_CLOUD("Ollama Cloud", "/ai/ollama/chat"),
    GEMINI("Gemini", null)
}

/**
 * Unified chat model picker catalog supporting server-side NVIDIA models,
 * server-side Ollama Cloud models, and the existing Firebase AI Logic Gemini option.
 */
enum class ChatModelOption(
    val modelId: String,
    val label: String,
    val provider: ChatModelProvider,
    val badge: String,
    val acceptsImages: Boolean = false,
    val isFast: Boolean = false,
    val isDefault: Boolean = false
) {
    MISTRAL_LARGE_4(
        modelId = "mistralai/mistral-large-4-1t-a52b",
        label = "Mistral Large 4",
        provider = ChatModelProvider.NVIDIA,
        badge = "Default",
        isDefault = true
    ),
    NEMOTRON_3_ULTRA(
        modelId = "nvidia/nemotron-3-ultra-550b-a55b",
        label = "Nemotron 3 Ultra",
        provider = ChatModelProvider.NVIDIA,
        badge = "NVIDIA"
    ),
    NEMOTRON_3_5_SUPER_VL(
        modelId = "nvidia/nemotron-3.5-super-vl-120b-a12b",
        label = "Nemotron 3.5 Super VL",
        provider = ChatModelProvider.NVIDIA,
        badge = "Accepts images",
        acceptsImages = true
    ),
    MINIMAX_M3_1_FLASH(
        modelId = "minimaxai/minimax-m3.1-flash",
        label = "MiniMax M3.1 Flash",
        provider = ChatModelProvider.NVIDIA,
        badge = "NVIDIA"
    ),
    LAGUNA_XS_2_1(
        modelId = "poolside/laguna-xs-2.1",
        label = "Laguna XS 2.1",
        provider = ChatModelProvider.NVIDIA,
        badge = "Fast",
        isFast = true
    ),
    KIMI_K3_1_PRO_OLLAMA(
        modelId = "kimi-k3.1-pro",
        label = "Kimi K3.1 Pro (Ollama)",
        provider = ChatModelProvider.OLLAMA_CLOUD,
        badge = "Ollama Cloud"
    ),
    GLM_5_3_OLLAMA(
        modelId = "glm-5.3",
        label = "GLM 5.3 (Ollama)",
        provider = ChatModelProvider.OLLAMA_CLOUD,
        badge = "Ollama Cloud"
    ),
    DEEPSEEK_V4_1_FLASH_OLLAMA(
        modelId = "deepseek-v4.1-flash",
        label = "DeepSeek V4.1 Flash (Ollama)",
        provider = ChatModelProvider.OLLAMA_CLOUD,
        badge = "Ollama Cloud"
    ),
    GEMINI(
        modelId = "gemini-3.8-flash",
        label = "Gemini",
        provider = ChatModelProvider.GEMINI,
        badge = "Fallback Only"
    );

    companion object {
        val DEFAULT: ChatModelOption = MISTRAL_LARGE_4
    }
}

data class EncodedChatImage(
    val base64Data: String,
    val mimeType: String
)

/**
 * Server-side chat dispatcher.
 * - Routes NVIDIA and Ollama Cloud models through the backend Cloud Functions proxy.
 * - Firebase AI Logic (Gemini) is strictly the fallback tier: automatically engaged if primary
 *   upstream calls are unavailable, unconfigured, or fail, or if Gemini is directly selected.
 */
object MultiModelChatEngine {

    private const val FUNCTIONS_API_BASE = "https://us-central1-aiforge-15b38.cloudfunctions.net/api"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    suspend fun sendMessage(
        model: ChatModelOption,
        geminiTier: GeminiChatModelTier,
        history: List<MultiTurnChatEntry>,
        userMessage: String,
        role: GeminiChatRole,
        useGoogleSearch: Boolean,
        useGoogleMaps: Boolean,
        attachedImage: EncodedChatImage? = null
    ): GeminiChatResponse {
        // If Gemini is explicitly chosen, route directly to Firebase fallback engine
        if (model.provider == ChatModelProvider.GEMINI) {
            val response = GeminiChatEngine.sendMultiTurnMessage(
                history = history,
                userMessage = userMessage,
                modelTier = geminiTier,
                role = role,
                useGoogleSearch = useGoogleSearch,
                useGoogleMaps = useGoogleMaps
            )
            val fallbackBadges = buildList {
                add("Firebase Fallback")
                addAll(response.groundingBadges)
            }
            return response.copy(
                modelUsed = "${response.modelUsed} (Firebase Fallback)",
                groundingBadges = fallbackBadges
            )
        }

        // Primary: call server-side proxy for NVIDIA or Ollama Cloud models
        val primaryAttempt = runCatching {
            callServerSideProxy(
                model = model,
                history = history,
                userMessage = userMessage,
                role = role,
                attachedImage = if (model.acceptsImages) attachedImage else null
            )
        }

        val primaryResult = primaryAttempt.getOrNull()
        if (primaryResult != null && primaryResult.replyText.isNotBlank()) {
            return primaryResult
        }

        val primaryError = primaryAttempt.exceptionOrNull()
        if (primaryError is CancellationException) throw primaryError

        // Seamless fallback to Firebase AI Logic (Gemini) when primary upstream model fails or is unavailable
        val fallbackResponse = GeminiChatEngine.sendMultiTurnMessage(
            history = history,
            userMessage = userMessage,
            modelTier = geminiTier,
            role = role,
            useGoogleSearch = useGoogleSearch,
            useGoogleMaps = useGoogleMaps
        )

        val errSnippet = primaryError?.localizedMessage?.take(40) ?: "Upstream standby"
        val fallbackBadges = buildList {
            add("Firebase Fallback")
            add("${model.label} ($errSnippet)")
            addAll(fallbackResponse.groundingBadges)
        }

        return fallbackResponse.copy(
            modelUsed = "${model.label} [Fallback -> ${fallbackResponse.modelUsed}]",
            groundingBadges = fallbackBadges
        )
    }

    private suspend fun callServerSideProxy(
        model: ChatModelOption,
        history: List<MultiTurnChatEntry>,
        userMessage: String,
        role: GeminiChatRole,
        attachedImage: EncodedChatImage?
    ): GeminiChatResponse = withContext(Dispatchers.IO) {
        val routePath = model.provider.routePath
            ?: throw IllegalStateException("No server route configured for ${model.label}")

        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            ?: throw IllegalStateException("Please sign in to use ${model.label} via server-side chat.")

        val idToken = runCatching { currentUser.getIdToken(false).await()?.token }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Unable to verify session token. Please sign in again.")

        val historyJson = JSONArray().apply {
            history.takeLast(16).forEach { entry ->
                put(
                    JSONObject().apply {
                        put("role", if (entry.isUser) "user" else "assistant")
                        put("text", entry.text)
                    }
                )
            }
        }

        val payload = JSONObject().apply {
            put("model", model.modelId)
            put("message", userMessage)
            put("systemInstruction", role.systemInstruction)
            put("history", historyJson)
            if (attachedImage != null && model.acceptsImages) {
                put("imageBase64", attachedImage.base64Data)
                put("imageMimeType", attachedImage.mimeType)
            }
        }

        val request = Request.Builder()
            .url("$FUNCTIONS_API_BASE$routePath")
            .addHeader("Authorization", "Bearer $idToken")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val parsed = runCatching { JSONObject(rawBody) }.getOrNull()
                if (!response.isSuccessful) {
                    val serverErr = parsed?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: parsed?.optString("detail")?.takeIf { it.isNotBlank() }
                        ?: "Server returned HTTP ${response.code}"
                    throw IllegalStateException("${model.label}: $serverErr")
                }

                val replyText = parsed?.optString("text")?.trim().orEmpty()
                if (replyText.isBlank()) {
                    throw IllegalStateException("${model.label} returned an empty response.")
                }

                val badges = buildList {
                    add(model.label)
                    add(model.modelId)
                    add(model.provider.displayName)
                    add("Role: ${role.label}")
                    if (attachedImage != null && model.acceptsImages) {
                        add("Image Attached")
                    }
                }

                GeminiChatResponse(
                    replyText = replyText,
                    modelUsed = model.modelId,
                    groundingBadges = badges
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException("${model.label} request failed: ${e.localizedMessage ?: "Network error"}")
        }
    }

    /**
     * Reads and downscales a Photo Picker image URI on IO dispatcher into a compact JPEG Base64 payload.
     */
    suspend fun encodeImageUri(context: Context, uri: Uri): EncodedChatImage? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }

            val maxDim = 1024
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            bitmap.recycle()
            val bytes = out.toByteArray()
            EncodedChatImage(
                base64Data = Base64.encodeToString(bytes, Base64.NO_WRAP),
                mimeType = "image/jpeg"
            )
        }.getOrNull()
    }
}
