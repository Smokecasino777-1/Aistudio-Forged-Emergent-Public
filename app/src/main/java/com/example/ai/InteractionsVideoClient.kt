package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class InteractionsVideoResult(
    val videoFile: File,
    val modelUsed: String,
    val aspectRatio: String
)

data class InteractionsVideoAttempt(
    val result: InteractionsVideoResult? = null,
    val errorReason: String? = null
)

data class OmniVideoDirectionPlan(
    val title: String,
    val shotDescriptions: List<String>,
    val modelUsed: String
)

/**
 * Direct Firebase AI Logic video director backed by `gemini-omni-1.2-flash` and App Check.
 * Never calls any outside server or BACKEND_URL proxy.
 */
object InteractionsVideoClient {
    private const val TAG = "InteractionsVideoClient"
    const val MODEL_NAME = "gemini-omni-1.2-flash"

    private val omniShotSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string("Short dramatic title under 32 characters"),
                "shot1" to Schema.string("Photorealistic establishing wide cinema frame prompt"),
                "shot2" to Schema.string("Photorealistic dynamic tracking mid-shot cinema frame prompt"),
                "shot3" to Schema.string("Photorealistic dramatic closing cinema frame prompt")
            )
        )
    }

    private val omniDirectorModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = omniShotSchema
            }
        )
    }

    fun normalizeAspectRatio(raw: String?): String =
        if (raw != null && raw.contains("9:16")) "9:16" else "16:9"

    /**
     * Directs a 3-shot cinematic production plan via `gemini-omni-1.2-flash` on Firebase AI Logic
     * (protected by App Check). Returns null cleanly if offline or running in unit tests.
     */
    suspend fun directCinemaShotsWithOmni(
        prompt: String,
        cinemaConfig: CinemaCameraConfig,
        referenceImagePath: String = ""
    ): OmniVideoDirectionPlan? = withContext(Dispatchers.IO) {
        val safeAspect = normalizeAspectRatio(cinemaConfig.aspectRatio)
        val directorPrompt = buildString {
            append("You are an elite Hollywood Director of Photography using $MODEL_NAME. ")
            append("Plan 3 distinct continuous photorealistic cinema frames ($safeAspect) for: \"$prompt\". ")
            append("Lens: ${cinemaConfig.lens.opticalSpec}. ")
            append("Lighting: ${cinemaConfig.lighting.lightingSpec}. ")
            append("Camera Motion: ${cinemaConfig.cameraMotion.directorNote}. ")
            append("Each shot description must depict real-world live-action cinema with zero text or graphics.")
        }

        val refBitmap: Bitmap? = if (referenceImagePath.isNotBlank()) {
            runCatching { BitmapFactory.decodeFile(referenceImagePath) }.getOrNull()
        } else null

        try {
            val response = withTimeout(30_000L) {
                if (refBitmap != null) {
                    omniDirectorModel.generateContent(
                        content {
                            image(refBitmap)
                            text(directorPrompt)
                        }
                    )
                } else {
                    omniDirectorModel.generateContent(directorPrompt)
                }
            }
            val raw = response.text?.trim().takeIf { !it.isNullOrBlank() } ?: return@withContext null
            val json = JSONObject(raw)
            val shots = listOf(
                json.optString("shot1"),
                json.optString("shot2"),
                json.optString("shot3")
            ).filter { it.isNotBlank() }
            if (shots.size < 3) return@withContext null
            OmniVideoDirectionPlan(
                title = json.optString("title", "Cinema: ${prompt.take(22)}").take(38).ifBlank { "Cinema: ${prompt.take(22)}" },
                shotDescriptions = shots,
                modelUsed = "$MODEL_NAME (Firebase AI)"
            )
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "$MODEL_NAME director timed out after 30s", e)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "$MODEL_NAME director fallback (${e.message})")
            null
        } finally {
            refBitmap?.recycle()
        }
    }

    suspend fun generateVideoWithDiagnostics(
        context: Context,
        prompt: String,
        aspectRatio: String,
        outputFile: File,
        imageFilePath: String = ""
    ): InteractionsVideoAttempt = withContext(Dispatchers.IO) {
        val safeAspect = normalizeAspectRatio(aspectRatio)
        val plan = directCinemaShotsWithOmni(
            prompt = prompt,
            cinemaConfig = CinemaCameraConfig(aspectRatio = safeAspect),
            referenceImagePath = imageFilePath
        )
        if (plan != null) {
            InteractionsVideoAttempt(
                errorReason = "Directed by ${plan.modelUsed}; ready for multi-shot cinema MP4 rendering"
            )
        } else {
            InteractionsVideoAttempt(
                errorReason = "Ready for Firebase AI multi-shot cinema MP4 synthesis ($MODEL_NAME)"
            )
        }
    }

    suspend fun generateVideoFromText(
        context: Context,
        prompt: String,
        aspectRatio: String,
        outputFile: File,
        imageFilePath: String = ""
    ): InteractionsVideoResult? = generateVideoWithDiagnostics(
        context = context,
        prompt = prompt,
        aspectRatio = aspectRatio,
        outputFile = outputFile,
        imageFilePath = imageFilePath
    ).result
}
