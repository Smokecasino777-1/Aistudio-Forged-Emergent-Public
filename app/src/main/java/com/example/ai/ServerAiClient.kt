package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Base64
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

data class ServerImageResult(
    val bitmap: Bitmap,
    val modelUsed: String,
    val mimeType: String,
    val aspectRatio: String
)

data class ServerVideoResult(
    val videoBytes: ByteArray,
    val modelUsed: String,
    val mimeType: String,
    val durationSeconds: Int,
    val aspectRatio: String
)

data class ServerMusicResult(
    val audioBytes: ByteArray,
    val modelUsed: String,
    val mimeType: String,
    val durationSeconds: Int
)

data class Server3dStlResult(
    val stlBytes: ByteArray,
    val title: String,
    val modelUsed: String,
    val source: String,
    val triangleCount: Int,
    val dimensionsMm: String,
    val scadCode: String
)

/**
 * Unified Android client for AiForge's server-side AI generation endpoints (`functions/index.js`).
 * Keeps all AI API keys (`GEMINI_API_KEY`, `HUGGINGFACE_API_KEY`, etc.) strictly on the server
 * and authenticates requests with the signed-in user's Firebase Auth ID token.
 */
object ServerAiClient {
    const val BASE_URL = "https://us-central1-aiforge-15b38.cloudfunctions.net/api"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(360, TimeUnit.SECONDS)
            .callTimeout(420, TimeUnit.SECONDS)
            .build()
    }

    fun isRobolectricRuntime(): Boolean {
        return runCatching {
            Build.FINGERPRINT?.contains("robolectric", ignoreCase = true) == true ||
                Build.MODEL?.contains("robolectric", ignoreCase = true) == true
        }.getOrDefault(false)
    }

    private suspend fun requireFirebaseIdToken(): String {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
            ?: throw IllegalStateException("Please sign in to your AiForge account to generate with AI.")
        val token = runCatching { user.getIdToken(false).await()?.token }.getOrNull()
        if (token.isNullOrBlank()) {
            throw IllegalStateException("Could not verify your sign-in session. Please sign in again.")
        }
        return token
    }

    private fun encodeReferenceImage(path: String, maxDim: Int = 1024): Pair<String, String>? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return null
            var sample = 1
            while (srcW / sample > maxDim * 2 || srcH / sample > maxDim * 2) {
                sample *= 2
            }
            val decoded = BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return null
            val scaled = if (decoded.width > maxDim || decoded.height > maxDim) {
                val ratio = maxDim.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(64),
                    (decoded.height * ratio).toInt().coerceAtLeast(64),
                    true
                )
            } else {
                decoded
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            if (scaled !== decoded && !scaled.isRecycled) scaled.recycle()
            if (!decoded.isRecycled) decoded.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP) to "image/jpeg"
        }.getOrNull()
    }

    private fun encodeBitmapForUpload(bitmap: Bitmap, maxDim: Int = 1024): Pair<String, String> {
        val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
            val ratio = maxDim.toFloat() / maxOf(bitmap.width, bitmap.height).toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(64),
                (bitmap.height * ratio).toInt().coerceAtLeast(64),
                true
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
        if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP) to "image/jpeg"
    }

    private suspend fun postAuthedJson(endpointPath: String, payload: JSONObject): JSONObject =
        withContext(Dispatchers.IO) {
            val idToken = requireFirebaseIdToken()
            val req = Request.Builder()
                .url("$BASE_URL$endpointPath")
                .header("Authorization", "Bearer $idToken")
                .header("Accept", "application/json")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(rawBody) }.getOrNull()
                if (!resp.isSuccessful) {
                    val serverErr = json?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: rawBody.take(240).ifBlank { "HTTP ${resp.code}" }
                    throw IllegalStateException(serverErr)
                }
                json ?: throw IllegalStateException("Server returned invalid response for $endpointPath")
            }
        }

    suspend fun generateImage(
        prompt: String,
        aspectRatio: String = "1:1",
        referenceImagePath: String = "",
        referenceBitmap: Bitmap? = null
    ): ServerImageResult = withContext(Dispatchers.IO) {
        val normalizedAspect = aspectRatio.substringBefore(" ").trim().ifBlank { "1:1" }
        val payload = JSONObject().apply {
            put("prompt", prompt.trim())
            put("aspectRatio", normalizedAspect)
            val encodedRef = when {
                referenceBitmap != null && !referenceBitmap.isRecycled -> encodeBitmapForUpload(referenceBitmap)
                referenceImagePath.isNotBlank() -> encodeReferenceImage(referenceImagePath)
                else -> null
            }
            if (encodedRef != null) {
                put("imageBase64", encodedRef.first)
                put("imageMimeType", encodedRef.second)
            }
        }

        val data = postAuthedJson("/ai/images/generate", payload)
        val b64 = data.optString("imageBase64", "").trim()
        if (b64.isBlank()) {
            throw IllegalStateException("Server image generation returned an empty image payload.")
        }
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IllegalStateException("Unable to decode generated image bytes from server.")

        ServerImageResult(
            bitmap = bitmap,
            modelUsed = data.optString("model", "gemini-2.5-flash-image").ifBlank { "gemini-2.5-flash-image" },
            mimeType = data.optString("mimeType", "image/png").ifBlank { "image/png" },
            aspectRatio = data.optString("aspectRatio", normalizedAspect).ifBlank { normalizedAspect }
        )
    }

    suspend fun generateVideo(
        prompt: String,
        aspectRatio: String = "16:9",
        durationSeconds: Int = 6,
        referenceImagePath: String = ""
    ): ServerVideoResult = withContext(Dispatchers.IO) {
        val normalizedAspect = if (aspectRatio.contains("9:16")) "9:16" else "16:9"
        val clampedDur = durationSeconds.coerceIn(4, 8)
        val payload = JSONObject().apply {
            put("prompt", prompt.trim())
            put("aspectRatio", normalizedAspect)
            put("durationSeconds", clampedDur)
            if (referenceImagePath.isNotBlank()) {
                encodeReferenceImage(referenceImagePath, maxDim = 1024)?.let { (b64, mime) ->
                    put("imageBase64", b64)
                    put("imageMimeType", mime)
                }
            }
        }

        val data = postAuthedJson("/ai/videos/generate", payload)
        val b64 = data.optString("videoBase64", "").trim()
        if (b64.isBlank()) {
            throw IllegalStateException("Server Veo video generation returned an empty MP4 payload.")
        }
        val videoBytes = Base64.decode(b64, Base64.DEFAULT)
        if (videoBytes.size < 256) {
            throw IllegalStateException("Server returned an incomplete video file (${videoBytes.size} bytes).")
        }

        ServerVideoResult(
            videoBytes = videoBytes,
            modelUsed = data.optString("model", "veo-3.0-fast-generate-001").ifBlank { "veo-3.0-fast-generate-001" },
            mimeType = data.optString("mimeType", "video/mp4").ifBlank { "video/mp4" },
            durationSeconds = data.optInt("durationSeconds", clampedDur).coerceIn(4, 8),
            aspectRatio = data.optString("aspectRatio", normalizedAspect).ifBlank { normalizedAspect }
        )
    }

    suspend fun generateMusic(
        prompt: String,
        durationSeconds: Int = 30,
        bpm: Int = 120,
        genre: String = "",
        mood: String = "",
        model: String = LyriaLiveMusicEngine.MODEL_CLIP_PREVIEW
    ): ServerMusicResult = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("prompt", prompt.trim())
            put("durationSeconds", durationSeconds.coerceIn(15, 60))
            put("model", model)
            if (bpm in 50..220) put("bpm", bpm)
            if (genre.isNotBlank()) put("genre", genre.trim())
            if (mood.isNotBlank()) put("mood", mood.trim())
        }

        val data = postAuthedJson("/ai/music/generate", payload)
        val b64 = data.optString("audioBase64", "").trim()
        if (b64.isBlank()) {
            throw IllegalStateException("Server Lyria music generation returned empty audio data.")
        }
        val audioBytes = Base64.decode(b64, Base64.DEFAULT)
        if (audioBytes.size < 256) {
            throw IllegalStateException("Server returned an incomplete audio clip (${audioBytes.size} bytes).")
        }

        ServerMusicResult(
            audioBytes = audioBytes,
            modelUsed = data.optString("model", model).ifBlank { model },
            mimeType = data.optString("mimeType", "audio/mpeg").ifBlank { "audio/mpeg" },
            durationSeconds = data.optInt("durationSeconds", 30).coerceAtLeast(10)
        )
    }

    suspend fun generate3dStl(
        prompt: String,
        printerProfile: String = "FDM Filament",
        meshDensity: String = "Medium Mesh"
    ): Server3dStlResult = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("prompt", prompt.trim())
            put("printerProfile", printerProfile)
            put("meshDensity", meshDensity)
        }

        val data = postAuthedJson("/ai/3d/generate", payload)
        val b64 = data.optString("stlBase64", "").trim()
        if (b64.isBlank()) {
            throw IllegalStateException("Server 3D STL generation returned an empty mesh.")
        }
        val stlBytes = Base64.decode(b64, Base64.DEFAULT)
        if (stlBytes.size < 84) {
            throw IllegalStateException("Server returned an invalid binary STL file (${stlBytes.size} bytes).")
        }

        Server3dStlResult(
            stlBytes = stlBytes,
            title = data.optString("title", "3D Model: ${prompt.take(24)}").ifBlank { "3D Model" },
            modelUsed = data.optString("model", "gemini-parametric-stl").ifBlank { "gemini-parametric-stl" },
            source = data.optString("source", "gemini-parametric").ifBlank { "gemini-parametric" },
            triangleCount = data.optInt("triangleCount", ((stlBytes.size - 84) / 50).coerceAtLeast(0)),
            dimensionsMm = data.optString("dimensionsMm", "Auto-scaled").ifBlank { "Auto-scaled" },
            scadCode = data.optString("scadCode", "").trim()
        )
    }

    fun fileExtensionForAudioMime(mimeType: String): String {
        val lower = mimeType.lowercase(Locale.US)
        return when {
            lower.contains("wav") || lower.contains("pcm") -> "wav"
            lower.contains("ogg") -> "ogg"
            lower.contains("mp4") || lower.contains("m4a") || lower.contains("aac") -> "m4a"
            else -> "mp3"
        }
    }
}
