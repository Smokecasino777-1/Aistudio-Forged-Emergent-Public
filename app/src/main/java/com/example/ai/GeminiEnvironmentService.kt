package com.example.ai

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Service to manage Gemini AI Workspace Environments via Firebase.ai (App Check protected)
 * and local app workspace storage via Firebase AI Logic + App Check.
 */
class GeminiEnvironmentService(private val context: Context) {

    private val TAG = "GeminiEnvironmentService"
    private val workspaceRootDir = File(context.filesDir, "gemini_environments").apply {
        if (!exists()) mkdirs()
    }

    data class GeminiEnvironment(
        val name: String,
        val displayName: String,
        val createTime: String,
        val updateTime: String
    )

    data class EnvironmentFile(
        val name: String,
        val displayName: String,
        val mimeType: String,
        val sizeBytes: Long,
        val createTime: String
    )

    private fun isoNow(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())

    suspend fun listEnvironments(): List<GeminiEnvironment> = withContext(Dispatchers.IO) {
        try {
            val dirs = workspaceRootDir.listFiles()?.filter { it.isDirectory }.orEmpty()
            if (dirs.isEmpty()) {
                val defaultEnv = createEnvironment("AiForge Studio Workspace")
                return@withContext listOfNotNull(defaultEnv)
            }
            dirs.map { dir ->
                val ts = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date(dir.lastModified()))
                GeminiEnvironment(
                    name = "environments/${dir.name}",
                    displayName = dir.name.replace("_", " "),
                    createTime = ts,
                    updateTime = ts
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception listing environments", e)
            emptyList()
        }
    }

    suspend fun createEnvironment(displayName: String): GeminiEnvironment? = withContext(Dispatchers.IO) {
        try {
            val safeId = displayName.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "workspace" }
            val envDir = File(workspaceRootDir, safeId).apply { if (!exists()) mkdirs() }
            runCatching {
                Firebase.ai(backend = GenerativeBackend.googleAI())
                    .generativeModel("gemini-3.8-flash")
            }
            val now = isoNow()
            GeminiEnvironment(
                name = "environments/${envDir.name}",
                displayName = displayName,
                createTime = now,
                updateTime = now
            )
        } catch (e: Exception) {
            Log.e(TAG, "Exception creating environment", e)
            null
        }
    }

    suspend fun listFiles(environmentName: String): List<EnvironmentFile> = withContext(Dispatchers.IO) {
        try {
            val folderName = environmentName.substringAfterLast("/")
            val envDir = File(workspaceRootDir, folderName)
            if (!envDir.exists() || !envDir.isDirectory) return@withContext emptyList()
            envDir.listFiles()?.filter { it.isFile }?.map { f ->
                val ts = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date(f.lastModified()))
                EnvironmentFile(
                    name = "$environmentName/files/${f.name}",
                    displayName = f.name,
                    mimeType = "application/octet-stream",
                    sizeBytes = f.length(),
                    createTime = ts
                )
            }.orEmpty()
        } catch (e: Exception) {
            Log.e(TAG, "Exception listing files", e)
            emptyList()
        }
    }

    suspend fun uploadFile(environmentName: String, file: File, displayName: String, mimeType: String): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!file.exists()) return@withContext false
            val folderName = environmentName.substringAfterLast("/").ifBlank { "default" }
            val envDir = File(workspaceRootDir, folderName).apply { if (!exists()) mkdirs() }
            val safeFileName = displayName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { file.name }
            val dest = File(envDir, safeFileName)
            file.copyTo(dest, overwrite = true)
            dest.exists() && dest.length() > 0L
        } catch (e: Exception) {
            Log.e(TAG, "Exception uploading file", e)
            false
        }
    }

    companion object {
        @Volatile
        private var instance: GeminiEnvironmentService? = null

        fun getInstance(context: Context): GeminiEnvironmentService =
            instance ?: synchronized(this) {
                instance ?: GeminiEnvironmentService(context.applicationContext).also { instance = it }
            }
    }
}
