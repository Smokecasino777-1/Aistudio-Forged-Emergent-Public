package com.example.history

import android.content.Context
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.Creation
import com.example.data.local.CreationDatabase
import com.example.ui.theme.CelestialBlueGold
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Represents a persisted generation task in the History section,
 * backed by both LocalStorage (SharedPreferences JSON + Room) and Cloud Firestore.
 */
data class GenerationHistoryTask(
    val id: String = "hist_${UUID.randomUUID().toString().take(8)}",
    val title: String,
    val mode: String, // IMAGES, VIDEOS, MODELS_3D, MUSIC, AVATARS
    val prompt: String,
    val parameters: String = "",
    val modelUsed: String = "gemini-nano-banana-2.1",
    val localFilePath: String = "",
    val previewColorHex: String = "#00F0FF",
    val timestamp: Long = System.currentTimeMillis(),
    val isFirestoreSynced: Boolean = false
)

/**
 * Manages persistence of recent AI generation tasks using LocalStorage (SharedPreferences JSON)
 * and Cloud Firestore (`users/{userId}/generation_logs` & `users/{userId}/creations`),
 * allowing users to revisit and reload past creations into the workspace.
 */
object GenerationHistoryManager {
    private const val TAG = "GenerationHistoryMgr"
    private const val PREFS_NAME = "aiforge_generation_history_local_storage"
    private const val KEY_TASKS_JSON = "recent_generation_tasks_json"
    private const val MAX_HISTORY_ITEMS = 40

    private val isRobolectricHarness: Boolean by lazy {
        android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            android.os.Build.MODEL.contains("robolectric", ignoreCase = true)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _historyTasks = MutableStateFlow<List<GenerationHistoryTask>>(emptyList())
    val historyTasks: StateFlow<List<GenerationHistoryTask>> = _historyTasks.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        val cached = loadFromLocalStorage(appContext)
        if (cached.isNotEmpty()) {
            _historyTasks.value = cached
        }
        if (!isRobolectricHarness) {
            scope.launch {
                seedFromRoomIfEmpty(appContext)
                syncFromFirestore(appContext)
            }
        }
    }

    fun loadFromLocalStorage(context: Context): List<GenerationHistoryTask> {
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_TASKS_JSON, null) ?: return emptyList()
            val array = JSONArray(raw)
            val list = mutableListOf<GenerationHistoryTask>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    GenerationHistoryTask(
                        id = obj.optString("id", "hist_$i"),
                        title = obj.optString("title", "AI Creation"),
                        mode = obj.optString("mode", "IMAGES"),
                        prompt = obj.optString("prompt", ""),
                        parameters = obj.optString("parameters", ""),
                        modelUsed = obj.optString("modelUsed", "gemini-nano-banana-2.1"),
                        localFilePath = obj.optString("localFilePath", ""),
                        previewColorHex = obj.optString("previewColorHex", "#00F0FF"),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        isFirestoreSynced = obj.optBoolean("isFirestoreSynced", false)
                    )
                )
            }
            list.sortedByDescending { it.timestamp }
        }.getOrDefault(emptyList())
    }

    private fun saveToLocalStorage(context: Context, tasks: List<GenerationHistoryTask>) {
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val array = JSONArray()
            tasks.take(MAX_HISTORY_ITEMS).forEach { task ->
                val obj = JSONObject().apply {
                    put("id", task.id)
                    put("title", task.title)
                    put("mode", task.mode)
                    put("prompt", task.prompt)
                    put("parameters", task.parameters)
                    put("modelUsed", task.modelUsed)
                    put("localFilePath", task.localFilePath)
                    put("previewColorHex", task.previewColorHex)
                    put("timestamp", task.timestamp)
                    put("isFirestoreSynced", task.isFirestoreSynced)
                }
                array.put(obj)
            }
            prefs.edit().putString(KEY_TASKS_JSON, array.toString()).apply()
        }
    }

    private suspend fun seedFromRoomIfEmpty(context: Context) {
        if (_historyTasks.value.isNotEmpty()) return
        runCatching {
            val creations = CreationDatabase.getDatabase(context).creationDao().getAllCreations().first()
            if (creations.isNotEmpty()) {
                val mapped = creations.map { c -> mapCreationToHistoryTask(c) }
                _historyTasks.value = mapped.sortedByDescending { it.timestamp }.take(MAX_HISTORY_ITEMS)
                saveToLocalStorage(context, _historyTasks.value)
            }
        }
    }

    fun mapCreationToHistoryTask(creation: Creation, modelUsed: String = "gemini-nano-banana-2.1"): GenerationHistoryTask {
        val normalizedMode = when (creation.type.uppercase(Locale.US)) {
            "VIDEO", "VIDEOS" -> "VIDEOS"
            "MODEL_3D", "MODELS_3D" -> "MODELS_3D"
            "MUSIC" -> "MUSIC"
            "AVATAR", "AVATARS" -> "AVATARS"
            else -> "IMAGES"
        }
        return GenerationHistoryTask(
            id = if (creation.cloudId != null) "hist_${creation.cloudId}" else "hist_${creation.id}_${creation.timestamp}",
            title = creation.title,
            mode = normalizedMode,
            prompt = creation.prompt,
            parameters = creation.parameters,
            modelUsed = modelUsed,
            localFilePath = creation.localFilePath,
            previewColorHex = creation.previewColorHex,
            timestamp = creation.timestamp,
            isFirestoreSynced = creation.isSynced
        )
    }

    /**
     * Records a new generation task immediately into LocalStorage and syncs it to Cloud Firestore
     * if the user is authenticated.
     */
    fun recordGenerationTask(
        context: Context,
        creation: Creation,
        modeLabel: String,
        modelUsed: String
    ): GenerationHistoryTask {
        val appContext = context.applicationContext
        val task = mapCreationToHistoryTask(creation, modelUsed)
        val updated = (listOf(task) + _historyTasks.value.filterNot {
            it.prompt == task.prompt && it.mode == task.mode && kotlin.math.abs(it.timestamp - task.timestamp) < 2000L
        }).take(MAX_HISTORY_ITEMS)

        _historyTasks.value = updated
        saveToLocalStorage(appContext, updated)

        if (!isRobolectricHarness) {
            scope.launch {
                persistTaskToFirestore(appContext, task, modeLabel)
            }
        }
        return task
    }

    private suspend fun persistTaskToFirestore(
        context: Context,
        task: GenerationHistoryTask,
        modeLabel: String
    ) {
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return
        val uid = currentUser.uid
        try {
            val dbId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val utcMonth = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(task.timestamp))
            val docId = task.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
            val logData = mapOf(
                "userId" to uid,
                "userEmail" to (currentUser.email ?: ""),
                "modeLabel" to modeLabel.take(48).ifBlank { task.mode },
                "promptSummary" to task.prompt.take(300),
                "modelUsed" to task.modelUsed.take(80),
                "utcMonth" to utcMonth,
                "timestamp" to task.timestamp,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(uid)
                .collection("generation_logs")
                .document(docId)
                .set(logData)
                .await()

            val marked = _historyTasks.value.map {
                if (it.id == task.id) it.copy(isFirestoreSynced = true) else it
            }
            _historyTasks.value = marked
            saveToLocalStorage(context, marked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Firestore generation history sync deferred (LocalStorage active): ${e.message}")
        }
    }

    /**
     * Pulls recent generation tasks from Cloud Firestore (`users/{uid}/generation_logs` and `users/{uid}/creations`)
     * and merges them with LocalStorage tasks.
     */
    fun syncFromFirestore(context: Context, onComplete: (Int) -> Unit = {}) {
        if (isRobolectricHarness) {
            onComplete(_historyTasks.value.size)
            return
        }
        val appContext = context.applicationContext
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (currentUser == null) {
            onComplete(_historyTasks.value.size)
            return
        }
        scope.launch {
            _isSyncing.value = true
            try {
                val dbId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val uid = currentUser.uid

                val logsSnap = db.collection("users")
                    .document(uid)
                    .collection("generation_logs")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .limit(25)
                    .get()
                    .await()

                val remoteTasks = logsSnap.documents.mapNotNull { doc ->
                    val prompt = doc.getString("promptSummary") ?: return@mapNotNull null
                    val modeLabel = doc.getString("modeLabel") ?: "Images"
                    val modelUsed = doc.getString("modelUsed") ?: "gemini-nano-banana-2.1"
                    val ts = doc.getLong("timestamp") ?: System.currentTimeMillis()
                    val modeKey = when {
                        modeLabel.contains("Video", ignoreCase = true) -> "VIDEOS"
                        modeLabel.contains("3D", ignoreCase = true) -> "MODELS_3D"
                        modeLabel.contains("Music", ignoreCase = true) -> "MUSIC"
                        modeLabel.contains("Avatar", ignoreCase = true) -> "AVATARS"
                        else -> "IMAGES"
                    }
                    GenerationHistoryTask(
                        id = doc.id,
                        title = "${modeLabel.trim()} • ${prompt.take(28)}",
                        mode = modeKey,
                        prompt = prompt,
                        parameters = "Cloud Synced • $modeLabel",
                        modelUsed = modelUsed,
                        timestamp = ts,
                        isFirestoreSynced = true
                    )
                }

                if (remoteTasks.isNotEmpty()) {
                    val existingById = _historyTasks.value.associateBy { it.id }.toMutableMap()
                    remoteTasks.forEach { r ->
                        existingById[r.id] = r
                    }
                    val merged = existingById.values.sortedByDescending { it.timestamp }.take(MAX_HISTORY_ITEMS)
                    _historyTasks.value = merged
                    saveToLocalStorage(appContext, merged)
                }
                onComplete(_historyTasks.value.size)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Firestore history pull skipped: ${e.message}")
                onComplete(_historyTasks.value.size)
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun clearHistory(context: Context) {
        val appContext = context.applicationContext
        _historyTasks.value = emptyList()
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_TASKS_JSON)
            .apply()
    }
}

/**
 * Interactive 'History' section Composable displaying recent generation tasks persisted in
 * LocalStorage and Cloud Firestore, allowing users to revisit and reload past creations.
 */
@Composable
fun GenerationHistorySection(
    onRevisitTask: (GenerationHistoryTask) -> Unit,
    onOpenInLibrary: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tasks by GenerationHistoryManager.historyTasks.collectAsState()
    val isSyncing by GenerationHistoryManager.isSyncing.collectAsState()
    var selectedFilter by remember { mutableStateOf("ALL") }

    val isRobolectric = remember {
        android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            android.os.Build.MODEL.contains("robolectric", ignoreCase = true)
    }
    val roomCreationsFlow = remember(isRobolectric) {
        if (isRobolectric) {
            kotlinx.coroutines.flow.flowOf(emptyList())
        } else {
            CreationDatabase.getDatabase(context).creationDao().getAllCreations()
        }
    }
    val roomCreations by roomCreationsFlow.collectAsState(initial = emptyList())

    LaunchedEffect(Unit) {
        GenerationHistoryManager.initialize(context)
    }

    // Blend persisted LocalStorage/Firestore media tasks with Room media creations (3D STL models live exclusively in 3D Print Vault)
    val combinedTasks = remember(tasks, roomCreations, selectedFilter) {
        val roomMapped = roomCreations.map { GenerationHistoryManager.mapCreationToHistoryTask(it) }
        val merged = (tasks + roomMapped)
            .filterNot {
                it.mode.equals("MODELS_3D", ignoreCase = true) ||
                    it.localFilePath.endsWith(".stl", ignoreCase = true)
            }
            .distinctBy { "${it.mode}_${it.prompt.trim().lowercase(Locale.US)}" }
            .sortedByDescending { it.timestamp }
        if (selectedFilter == "ALL") {
            merged
        } else {
            merged.filter { it.mode.equals(selectedFilter, ignoreCase = true) }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("generation_history_section"),
        colors = CardDefaults.cardColors(containerColor = CyberSurface.copy(alpha = 0.92f)),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, CelestialBlueGold.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(CelestialBlueGold.copy(alpha = 0.16f), CircleShape)
                            .border(1.dp, CelestialBlueGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Generation History",
                            tint = CelestialBlueGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "RECENT GENERATION HISTORY",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = TextPrimary
                        )
                        Text(
                            text = "Persisted via LocalStorage & Cloud Firestore • Tap to revisit",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            GenerationHistoryManager.syncFromFirestore(context)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("history_sync_firestore_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = "Sync History with Firestore",
                            tint = if (isSyncing) NeonLime else NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (tasks.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    GenerationHistoryManager.clearHistory(context)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("history_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear Local History",
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Mode Filter Chips (Media-only — 3D STL prints live in the standalone 3D Print Vault)
            val filters = listOf(
                "ALL" to "All (${combinedTasks.size})",
                "IMAGES" to "Images",
                "VIDEOS" to "Videos",
                "MUSIC" to "Music",
                "AVATARS" to "Avatars"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filters.forEach { (key, label) ->
                    val selected = selectedFilter == key
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = key },
                        label = {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CelestialBlueGold,
                            selectedLabelColor = CyberBackground,
                            containerColor = CyberSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("history_filter_chip_$key")
                    )
                }
            }

            if (combinedTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No generation tasks in this filter yet. Generate an asset above to record history.",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    combinedTasks.take(6).forEachIndexed { index, item ->
                        GenerationHistoryItemRow(
                            task = item,
                            index = index,
                            onRevisit = { onRevisitTask(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenerationHistoryItemRow(
    task: GenerationHistoryTask,
    index: Int,
    onRevisit: () -> Unit
) {
    val modeColor = when (task.mode) {
        "VIDEOS" -> NeonAmber
        "MODELS_3D" -> NeonViolet
        "MUSIC" -> NeonMagenta
        "AVATARS" -> NeonLime
        else -> NeonCyan
    }
    val modeIcon = when (task.mode) {
        "VIDEOS" -> Icons.Default.Videocam
        "MODELS_3D" -> Icons.Default.ViewInAr
        "MUSIC" -> Icons.Default.MusicNote
        "AVATARS" -> Icons.Default.AccountCircle
        else -> Icons.Default.Image
    }
    val timeLabel = remember(task.timestamp) {
        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(task.timestamp))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CyberSurfaceHighlight.copy(alpha = 0.85f))
            .border(1.dp, modeColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .clickable { onRevisit() }
            .padding(10.dp)
            .testTag("history_task_item_$index"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(modeColor.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                    .border(1.dp, modeColor, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = modeIcon,
                    contentDescription = task.mode,
                    tint = modeColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = task.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = if (task.isFirestoreSynced) Icons.Default.CloudDone else Icons.Default.Storage,
                        contentDescription = if (task.isFirestoreSynced) "Synced to Firestore" else "Saved in LocalStorage",
                        tint = if (task.isFirestoreSynced) NeonLime else NeonCyan,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = timeLabel,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = TextMuted
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = task.prompt,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        OutlinedButton(
            onClick = onRevisit,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = modeColor),
            border = BorderStroke(1.dp, modeColor.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("history_revisit_button_$index")
        ) {
            Icon(
                imageVector = Icons.Default.Replay,
                contentDescription = "Revisit Creation",
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Revisit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
