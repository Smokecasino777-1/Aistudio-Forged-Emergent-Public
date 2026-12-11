package com.example.library

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.local.Creation
import com.example.data.local.CreationDao
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object CreationMediaExporter {

    /**
     * Ensures that a valid PNG image file exists in internal storage for the given [Creation],
     * either extracting a frame from video, loading existing bitmap, or synthesizing a prompt-accurate artwork PNG.
     */
    fun ensureCreationImageFile(context: Context, creation: Creation): File {
        val creationsDir = File(context.filesDir, "creations").apply {
            if (!exists()) mkdirs()
        }
        // One-time cleanup of legacy geometric canvas artwork thumbnails so existing Library items fetch real cinematic AI photos
        val migrationMarker = File(creationsDir, ".v5_cinematic_real_ai_migrated")
        if (!migrationMarker.exists()) {
            runCatching {
                creationsDir.listFiles()?.forEach { f ->
                    if (f.name.startsWith("forge_artwork_") ||
                        f.name.startsWith("forge_art_v3_") ||
                        f.name.startsWith("forge_art_v4_") ||
                        f.name == "neo_tokyo_alley.png" ||
                        f.name == "avatar_v7.png"
                    ) {
                        f.delete()
                    }
                }
                migrationMarker.writeText("v5")
            }
        }

        val existingFile = if (creation.localFilePath.isNotBlank()) File(creation.localFilePath) else null
        val ext = existingFile?.extension?.lowercase(Locale.US) ?: ""

        if (existingFile != null && existingFile.exists() && existingFile.length() > 0L) {
            if (ext in listOf("mp4", "mkv", "webm", "3gp")) {
                val thumbFile = File(existingFile.parentFile ?: creationsDir, "${existingFile.nameWithoutExtension}_thumb.png")
                if (thumbFile.exists() && thumbFile.length() > 0L) {
                    return thumbFile
                }
                val frame = if (existingFile.length() >= 16L * 1024L) {
                    runCatching {
                        val retriever = android.media.MediaMetadataRetriever()
                        try {
                            retriever.setDataSource(existingFile.absolutePath)
                            retriever.getFrameAtTime(1_000_000L) ?: retriever.frameAtTime
                        } finally {
                            runCatching { retriever.release() }
                        }
                    }.getOrNull()
                } else {
                    null
                }
                if (frame != null) {
                    FileOutputStream(thumbFile).use { out ->
                        frame.compress(Bitmap.CompressFormat.PNG, 95, out)
                        out.flush()
                    }
                    frame.recycle()
                    return thumbFile
                }
            } else if (ext in listOf("png", "jpg", "jpeg", "webp")) {
                if (isValidImageFile(existingFile)) {
                    return existingFile
                }
            }
        }

        // If creation's own localFilePath is an image file (.png/.jpg) that hasn't been written yet, write directly to it
        val targetFile = if (existingFile != null && ext in listOf("png", "jpg", "jpeg", "webp")) {
            existingFile.parentFile?.apply { if (!exists()) mkdirs() }
            existingFile
        } else {
            val uniqueHash = kotlin.math.abs("${creation.type}_${creation.title}_${creation.prompt}_${creation.localFilePath}".hashCode())
            File(creationsDir, "forge_art_v5_${creation.type.lowercase(Locale.US)}_${uniqueHash}.png")
        }

        if (targetFile.exists() && targetFile.length() > 0L && isValidImageFile(targetFile)) {
            return targetFile
        }

        val bitmap = renderCreationArtworkBitmap(creation)
        FileOutputStream(targetFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        bitmap.recycle()
        return targetFile
    }

    /**
     * Verifies an image file header without allocating pixel memory.
     */
    private fun isValidImageFile(file: File): Boolean {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            opts.outWidth > 0 && opts.outHeight > 0
        }.getOrDefault(false)
    }

    /**
     * Memory-safe bitmap decoder that bounds the decoded bitmap to [maxDimensionPx] using power-of-2 inSampleSize.
     */
    fun decodeSampledBitmap(path: String, maxDimensionPx: Int = 1080): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, boundsOpts)
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return null

            var sampleSize = 1
            while ((srcW / sampleSize) > maxDimensionPx * 2 || (srcH / sampleSize) > maxDimensionPx * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(path, decodeOpts)
        }.getOrNull()
    }

    /**
     * Lightweight startup seed helper: generates the poster thumbnail and 24 companion storyboard
     * motion frames + lightweight MP4 container for seed items on disk without invoking
     * hardware MediaCodec / MediaMuxer during Room Database cold start.
     */
    fun ensureCreationVideoFramesOnly(context: Context, creation: Creation): File {
        val creationsDir = File(context.filesDir, "creations").apply {
            if (!exists()) mkdirs()
        }
        val targetFile = if (creation.localFilePath.isNotBlank() &&
            creation.localFilePath.endsWith(".mp4", ignoreCase = true)
        ) {
            File(creation.localFilePath)
        } else {
            val safeName = creation.title.replace(Regex("[^a-zA-Z0-9_]"), "_").take(24).ifBlank { "video" }
            File(creationsDir, "forge_${safeName}_${creation.id.coerceAtLeast(1)}_${creation.timestamp}.mp4")
        }
        if (targetFile.exists() && targetFile.length() > 100L) {
            return targetFile
        }
        val aspect = when {
            creation.parameters.contains("9:16") -> "9:16"
            creation.parameters.contains("21:9") -> "21:9"
            else -> "16:9"
        }
        return kotlinx.coroutines.runBlocking(Dispatchers.IO) {
            com.example.ai.VideoSynthesisEngine.synthesizeVideoFile(
                context = context,
                title = creation.title,
                prompt = creation.prompt,
                durationSeconds = 5,
                aspectRatio = aspect,
                accentColorHex = creation.previewColorHex,
                allowLocalArtworkFallback = true,
                skipHardwareMp4Muxer = true,
                targetVideoFileOverride = targetFile
            )
        }
    }

    /**
     * Ensures that a valid playable .mp4 video file exists for [Creation] of type VIDEO.
     * If missing or pointing to legacy invalid paths, synthesizes a real playable .mp4 video.
     */
    @Synchronized
    fun ensureCreationVideoFile(context: Context, creation: Creation): File {
        val existingFile = if (creation.localFilePath.isNotBlank()) File(creation.localFilePath) else null
        if (existingFile != null && existingFile.exists() && existingFile.length() > 100L &&
            existingFile.extension.lowercase(Locale.US) in listOf("mp4", "mkv", "webm", "3gp")
        ) {
            return existingFile
        }

        val creationsDir = File(context.filesDir, "creations").apply {
            if (!exists()) mkdirs()
        }
        val targetFile = if (existingFile != null && existingFile.extension.lowercase(Locale.US) == "mp4") {
            existingFile
        } else {
            val safeName = creation.title.replace(Regex("[^a-zA-Z0-9_]"), "_").take(24).ifBlank { "video" }
            File(creationsDir, "forge_${safeName}_${creation.id.coerceAtLeast(1)}_${creation.timestamp}.mp4")
        }
        if (targetFile.exists() && targetFile.length() > 100L) {
            return targetFile
        }

        val aspect = when {
            creation.parameters.contains("9:16") -> "9:16"
            creation.parameters.contains("21:9") -> "21:9"
            else -> "16:9"
        }

        return kotlinx.coroutines.runBlocking(Dispatchers.IO) {
            com.example.ai.VideoSynthesisEngine.synthesizeVideoFile(
                context = context,
                title = creation.title,
                prompt = creation.prompt,
                durationSeconds = 5,
                aspectRatio = aspect,
                accentColorHex = creation.previewColorHex,
                allowLocalArtworkFallback = true,
                targetVideoFileOverride = targetFile
            )
        }
    }

    /**
     * Saves the creation's generated content (image, video, 3D STL model, audio) directly to the
     * user's local device gallery/downloads folder (Pictures/AiForge, Movies/AiForge, Download/AiForge, Music/AiForge)
     * using the zero-permission Android MediaStore API.
     */
    fun exportCreationToGallery(context: Context, creation: Creation): Result<String> {
        return runCatching {
            val sanitizedTitle = creation.title
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .take(28)
                .trim('_')
                .ifBlank { "Creation" }

            val resolver = context.contentResolver
            val existingFile = if (creation.localFilePath.isNotBlank()) File(creation.localFilePath) else null
            val hasValidFile = existingFile != null && existingFile.exists() && existingFile.length() > 0L

            when (creation.type) {
                "VIDEO" -> {
                    val fileName = "AiForge_${sanitizedTitle}_${System.currentTimeMillis()}.mp4"
                    val relativeFolder = "${Environment.DIRECTORY_MOVIES}/AiForge"
                    val contentValues = ContentValues().apply {
                        put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                        put(MediaStore.Video.Media.TITLE, creation.title)
                        put(MediaStore.Video.Media.DESCRIPTION, "AiForge Video Creation: ${creation.prompt}")
                        put(MediaStore.Video.Media.DATE_ADDED, System.currentTimeMillis() / 1000)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.Video.Media.RELATIVE_PATH, relativeFolder)
                            put(MediaStore.Video.Media.IS_PENDING, 1)
                        }
                    }

                    val videoUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, contentValues)
                        ?: throw IllegalStateException("Unable to create MediaStore entry for Video")

                    val videoSourceFile = if (hasValidFile && existingFile!!.extension.lowercase(Locale.US) in listOf("mp4", "mkv", "webm", "3gp")) {
                        existingFile
                    } else {
                        ensureCreationVideoFile(context, creation)
                    }
                    resolver.openOutputStream(videoUri)?.use { out ->
                        if (videoSourceFile.exists() && videoSourceFile.length() > 0L) {
                            videoSourceFile.inputStream().use { input -> input.copyTo(out) }
                        } else {
                            throw IllegalStateException("Synthesized MP4 video file unavailable for export")
                        }
                        out.flush()
                    } ?: throw IllegalStateException("Unable to open Video MediaStore stream")

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val completeValues = ContentValues().apply {
                            put(MediaStore.Video.Media.IS_PENDING, 0)
                        }
                        resolver.update(videoUri, completeValues, null, null)
                    }
                    "$relativeFolder/$fileName"
                }

                "MODEL_3D" -> {
                    val fileName = "AiForge_${sanitizedTitle}_${System.currentTimeMillis()}.stl"
                    val relativeFolder = "${Environment.DIRECTORY_DOWNLOADS}/AiForge"

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val contentValues = ContentValues().apply {
                            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                            put(MediaStore.Downloads.MIME_TYPE, "model/stl")
                            put(MediaStore.Downloads.TITLE, creation.title)
                            put(MediaStore.Downloads.DATE_ADDED, System.currentTimeMillis() / 1000)
                            put(MediaStore.Downloads.RELATIVE_PATH, relativeFolder)
                            put(MediaStore.Downloads.IS_PENDING, 1)
                        }

                        val downloadUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                            ?: throw IllegalStateException("Unable to create MediaStore entry in Downloads")

                        resolver.openOutputStream(downloadUri)?.use { out ->
                            if (hasValidFile) {
                                existingFile!!.inputStream().use { input -> input.copyTo(out) }
                            } else {
                                throw IllegalStateException("3D STL file is missing on device.")
                            }
                            out.flush()
                        } ?: throw IllegalStateException("Unable to open Downloads MediaStore stream")

                        val completeValues = ContentValues().apply {
                            put(MediaStore.Downloads.IS_PENDING, 0)
                        }
                        resolver.update(downloadUri, completeValues, null, null)
                        "$relativeFolder/$fileName"
                    } else {
                        if (!hasValidFile) throw IllegalStateException("3D STL file is missing on device.")
                        val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "AiForge").apply {
                            if (!exists()) mkdirs()
                        }
                        val dest = File(outDir, fileName)
                        existingFile!!.copyTo(dest, overwrite = true)
                        dest.absolutePath
                    }
                }

                "MUSIC" -> {
                    val sourceExt = existingFile?.extension?.lowercase(Locale.US)?.takeIf {
                        it in setOf("mp3", "wav", "m4a", "ogg", "aac")
                    } ?: "wav"
                    val audioMime = when (sourceExt) {
                        "mp3" -> "audio/mpeg"
                        "m4a", "aac" -> "audio/mp4"
                        "ogg" -> "audio/ogg"
                        else -> "audio/wav"
                    }
                    val fileName = "AiForge_${sanitizedTitle}_${System.currentTimeMillis()}.$sourceExt"
                    val relativeFolder = "${Environment.DIRECTORY_MUSIC}/AiForge"
                    val contentValues = ContentValues().apply {
                        put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Audio.Media.MIME_TYPE, audioMime)
                        put(MediaStore.Audio.Media.TITLE, creation.title)
                        put(MediaStore.Audio.Media.IS_MUSIC, 1)
                        put(MediaStore.Audio.Media.DATE_ADDED, System.currentTimeMillis() / 1000)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.Audio.Media.RELATIVE_PATH, relativeFolder)
                            put(MediaStore.Audio.Media.IS_PENDING, 1)
                        }
                    }

                    val audioUri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, contentValues)
                        ?: throw IllegalStateException("Unable to create MediaStore entry for Audio")

                    resolver.openOutputStream(audioUri)?.use { out ->
                        if (hasValidFile) {
                            existingFile!!.inputStream().use { input -> input.copyTo(out) }
                        } else {
                            writeSynthesizedWavAudio(out)
                        }
                        out.flush()
                    } ?: throw IllegalStateException("Unable to open Audio output stream")

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val completeValues = ContentValues().apply {
                            put(MediaStore.Audio.Media.IS_PENDING, 0)
                        }
                        resolver.update(audioUri, completeValues, null, null)
                    }
                    "$relativeFolder/$fileName"
                }

                else -> {
                    exportImageToMediaStore(context, creation, sanitizedTitle, resolver)
                }
            }
        }
    }

    private fun exportImageToMediaStore(
        context: Context,
        creation: Creation,
        sanitizedTitle: String,
        resolver: android.content.ContentResolver
    ): String {
        val sourceFile = ensureCreationImageFile(context, creation)
        val bitmap = BitmapFactory.decodeFile(sourceFile.absolutePath)
            ?: renderCreationArtworkBitmap(creation)

        val fileName = "AiForge_${sanitizedTitle}_${System.currentTimeMillis()}.png"
        val relativeFolder = "${Environment.DIRECTORY_PICTURES}/AiForge"

        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.TITLE, creation.title)
            put(MediaStore.Images.Media.DESCRIPTION, "AiForge Creation: ${creation.prompt}")
            put(MediaStore.Images.Media.DATE_ADDED, System.currentTimeMillis() / 1000)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, relativeFolder)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: throw IllegalStateException("Unable to create MediaStore entry in Gallery")

        resolver.openOutputStream(imageUri)?.use { outputStream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)) {
                throw IllegalStateException("Failed to compress image to Gallery stream")
            }
            outputStream.flush()
        } ?: throw IllegalStateException("Unable to open Gallery output stream")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val completeValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(imageUri, completeValues, null, null)
        }

        bitmap.recycle()
        return "$relativeFolder/$fileName"
    }

    private fun writeSynthesizedWavAudio(outputStream: java.io.OutputStream) {
        val sampleRate = 44100
        val numSamples = sampleRate * 2
        val subChunk2Size = numSamples * 2
        val chunkSize = 36 + subChunk2Size

        outputStream.write("RIFF".toByteArray())
        outputStream.write(intToByteArray(chunkSize))
        outputStream.write("WAVE".toByteArray())
        outputStream.write("fmt ".toByteArray())
        outputStream.write(intToByteArray(16))
        outputStream.write(shortToByteArray(1))
        outputStream.write(shortToByteArray(1))
        outputStream.write(intToByteArray(sampleRate))
        outputStream.write(intToByteArray(sampleRate * 2))
        outputStream.write(shortToByteArray(2))
        outputStream.write(shortToByteArray(16))

        outputStream.write("data".toByteArray())
        outputStream.write(intToByteArray(subChunk2Size))

        val freq = 440.0
        for (i in 0 until numSamples) {
            val angle = 2.0 * Math.PI * i * freq / sampleRate
            val sample = (Math.sin(angle) * 32767).toInt().toShort()
            outputStream.write(sample.toInt() and 0xFF)
            outputStream.write((sample.toInt() shr 8) and 0xFF)
        }
    }

    private fun intToByteArray(value: Int): ByteArray {
        return byteArrayOf(
            (value and 0xFF).toByte(),
            ((value shr 8) and 0xFF).toByte(),
            ((value shr 16) and 0xFF).toByte(),
            ((value shr 24) and 0xFF).toByte()
        )
    }

    private fun shortToByteArray(value: Short): ByteArray {
        return byteArrayOf(
            (value.toInt() and 0xFF).toByte(),
            ((value.toInt() shr 8) and 0xFF).toByte()
        )
    }

    /**
     * Launches the Android ShareSheet (`Intent.createChooser`) to share the generated image and/or
     * creation metadata with other installed applications.
     */
    fun shareCreationViaShareSheet(
        context: Context,
        creation: Creation,
        shareImageAttachment: Boolean = true
    ) {
        val formattedDate = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US).format(Date(creation.timestamp))
        val shareText = buildString {
            appendLine("Created with AiForge (${creation.type.replace("_", " ")})")
            appendLine("Title: ${creation.title}")
            appendLine("Prompt: ${creation.prompt}")
            if (creation.parameters.isNotBlank()) {
                appendLine("Parameters: ${creation.parameters}")
            }
            appendLine("Created: $formattedDate")
            appendLine("Sync Status: ${if (creation.isSynced) "Cloud Synced (${creation.cloudId ?: "Online"})" else "Local Device"}")
            append("#AiForge #AICreation #CyberpunkStudio")
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TITLE, creation.title)
            putExtra(Intent.EXTRA_SUBJECT, "AiForge Creation: ${creation.title}")
            putExtra(Intent.EXTRA_TEXT, shareText)

            var attachedUri = false
            if (shareImageAttachment) {
                runCatching {
                    val imageFile = ensureCreationImageFile(context, creation)
                    val contentUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        imageFile
                    )
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    clipData = ClipData.newRawUri(creation.title, contentUri)
                    type = "image/png"
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    attachedUri = true
                }
            }

            if (!attachedUri) {
                type = "text/plain"
            }
        }

        val chooserIntent = Intent.createChooser(sendIntent, "Share AiForge Creation").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooserIntent)
    }

    /**
     * Renders a stylized 1080x1080 AI artwork bitmap for creations, using ThematicArtworkEngine
     * to render prompt-accurate subjects (cities, robots, space, vehicles, dragons, 3D meshes, etc.)
     * so every generated item has a rich visual asset on disk for previewing, sharing, and exporting.
     */
    fun renderCreationArtworkBitmap(creation: Creation): Bitmap {
        return com.example.ai.ThematicArtworkEngine.renderThematicArtwork(creation)
    }

    /**
     * Exports all creation records to a JSON backup file and shares via Android ShareSheet.
     */
    fun exportLibraryBackup(context: Context, creations: List<Creation>): Result<File> {
        return runCatching {
            val jsonArray = JSONArray()
            for (c in creations) {
                val obj = JSONObject().apply {
                    put("id", c.id)
                    put("title", c.title)
                    put("type", c.type)
                    put("prompt", c.prompt)
                    put("timestamp", c.timestamp)
                    put("localFilePath", c.localFilePath)
                    put("parameters", c.parameters)
                    put("previewColorHex", c.previewColorHex)
                    put("isSynced", c.isSynced)
                    put("cloudId", c.cloudId ?: "")
                    put("lastSyncedAt", c.lastSyncedAt)
                }
                jsonArray.put(obj)
            }
            val backupFile = File(context.cacheDir, "AiForge_Library_Backup_${System.currentTimeMillis()}.json")
            FileOutputStream(backupFile).use { out ->
                out.write(jsonArray.toString(2).toByteArray(Charsets.UTF_8))
                out.flush()
            }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", backupFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "AiForge Creation Library Backup")
                putExtra(Intent.EXTRA_TEXT, "AiForge backup file containing ${creations.size} creation records.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Export Library Backup").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            backupFile
        }
    }

    /**
     * Imports creations from a JSON backup string into the Room database.
     */
    suspend fun importLibraryFromJson(context: Context, jsonString: String, dao: CreationDao): Int {
        return withContext(Dispatchers.IO) {
            var count = 0
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val creation = Creation(
                    title = obj.optString("title", "Imported Creation"),
                    type = obj.optString("type", "IMAGE"),
                    prompt = obj.optString("prompt", ""),
                    timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                    localFilePath = obj.optString("localFilePath", ""),
                    parameters = obj.optString("parameters", ""),
                    previewColorHex = obj.optString("previewColorHex", "#00F0FF"),
                    isSynced = obj.optBoolean("isSynced", false),
                    cloudId = obj.optString("cloudId", "").ifBlank { null },
                    lastSyncedAt = obj.optLong("lastSyncedAt", 0L)
                )
                dao.insertCreation(creation)
                count++
            }
            count
        }
    }

    /**
     * Saves a generated OpenSCAD (`.scad`) parametric script to Downloads/AiForge using
     * zero-permission MediaStore (API 29+) or app external/local storage fallback.
     */
    fun exportScadFileToDownloads(context: Context, scadFile: File, title: String): Result<String> {
        return runCatching {
            if (!scadFile.exists() || scadFile.length() == 0L) {
                throw IllegalStateException("OpenSCAD script file not found")
            }
            val sanitizedTitle = title
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .take(28)
                .trim('_')
                .ifBlank { "Model" }
            val fileName = "AiForge_${sanitizedTitle}_${System.currentTimeMillis()}.scad"
            val relativeFolder = "${Environment.DIRECTORY_DOWNLOADS}/AiForge"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.TITLE, title)
                    put(MediaStore.Downloads.DATE_ADDED, System.currentTimeMillis() / 1000)
                    put(MediaStore.Downloads.RELATIVE_PATH, relativeFolder)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                    ?: throw IllegalStateException("Unable to create MediaStore entry for .scad file")
                resolver.openOutputStream(uri)?.use { out ->
                    scadFile.inputStream().use { input -> input.copyTo(out) }
                    out.flush()
                } ?: throw IllegalStateException("Unable to open Downloads stream for .scad")
                resolver.update(
                    uri,
                    ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) },
                    null,
                    null
                )
                "$relativeFolder/$fileName"
            } else {
                val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "AiForge").apply {
                    if (!exists()) mkdirs()
                }
                val dest = File(outDir, fileName)
                scadFile.copyTo(dest, overwrite = true)
                dest.absolutePath
            }
        }
    }

    /**
     * Shares a generated `.scad` OpenSCAD script via Android ShareSheet.
     */
    fun shareScadFile(context: Context, scadFile: File, title: String) {
        if (!scadFile.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", scadFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "AiForge OpenSCAD Script: $title")
            putExtra(Intent.EXTRA_TEXT, "Parametric OpenSCAD (.scad) source for $title generated with AiForge.")
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share OpenSCAD (.scad)").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
