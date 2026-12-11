package com.example.autosave

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AutoSaveProjectStateEntity
import com.example.data.local.CreationDatabase
import com.example.ui.theme.CelestialBlueGold
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonLime
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AutoSaveSnapshotStatus(
    val activeWorkspaceId: String = "VIDEO_TIMELINE",
    val projectTitle: String = "AiForge Active Workspace",
    val workspaceType: String = "VIDEO",
    val serializedPayloadJson: String = "{}",
    val lastSavedTimestamp: Long = 0L,
    val autoSaveCount: Int = 0,
    val isSavingNow: Boolean = false
)

/**
 * Singleton coordinator bridged with [ProjectAutoSaveService] that tracks the live state
 * of the active Video Timeline or 3D CAD Workspace and persists it to the local Room database
 * every 30 seconds (`AUTO_SAVE_INTERVAL_MS = 30_000L`) to prevent data loss.
 */
object ProjectAutoSaveController {
    const val AUTO_SAVE_INTERVAL_MS: Long = 30_000L
    const val WORKSPACE_VIDEO_TIMELINE = "VIDEO_TIMELINE"
    const val WORKSPACE_CAD_3D = "CAD_3D_WORKSPACE"

    private const val TAG = "ProjectAutoSave"

    private val _status = MutableStateFlow(AutoSaveSnapshotStatus())
    val status: StateFlow<AutoSaveSnapshotStatus> = _status.asStateFlow()

    /**
     * Updates the current in-memory draft state for the active project so the 30-second
     * background service loop always persists the latest state to Room.
     */
    fun updateActiveDraft(
        workspaceId: String,
        projectTitle: String,
        workspaceType: String,
        serializedPayloadJson: String
    ) {
        _status.value = _status.value.copy(
            activeWorkspaceId = workspaceId,
            projectTitle = projectTitle,
            workspaceType = workspaceType,
            serializedPayloadJson = serializedPayloadJson
        )
    }

    /**
     * Starts the background [ProjectAutoSaveService] to run the 30-second Room auto-save loop.
     */
    fun startAutoSaveService(context: Context) {
        runCatching {
            val intent = Intent(context.applicationContext, ProjectAutoSaveService::class.java)
            context.applicationContext.startService(intent)
        }.onFailure { err ->
            Log.w(TAG, "Service start fallback to coroutine: ${err.localizedMessage}")
        }
    }

    /**
     * Immediately persists the current active project snapshot into the local Room database.
     */
    suspend fun performRoomAutoSaveNow(context: Context): AutoSaveProjectStateEntity {
        val current = _status.value
        _status.value = current.copy(isSavingNow = true)
        val dao = CreationDatabase.getDatabase(context.applicationContext).creationDao()
        val existing = dao.getAutoSaveState(current.activeWorkspaceId)
        val nextCount = (existing?.autoSaveCount ?: current.autoSaveCount) + 1
        val now = System.currentTimeMillis()
        val entity = AutoSaveProjectStateEntity(
            workspaceId = current.activeWorkspaceId,
            projectTitle = current.projectTitle,
            workspaceType = current.workspaceType,
            serializedPayloadJson = current.serializedPayloadJson,
            lastSavedTimestamp = now,
            autoSaveCount = nextCount
        )
        dao.upsertAutoSaveState(entity)
        _status.value = current.copy(
            lastSavedTimestamp = now,
            autoSaveCount = nextCount,
            isSavingNow = false
        )
        Log.i(
            TAG,
            "Auto-saved [${entity.workspaceId}] '${entity.projectTitle}' (#$nextCount) to Room at $now"
        )
        return entity
    }
}

/**
 * Android Background Service that automatically saves the current state of an active project
 * (Video Timeline or 3D CAD Workspace) to the local Room database every 30 seconds.
 */
class ProjectAutoSaveService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var autoSaveLoopJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        startPeriodicAutoSaveLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (autoSaveLoopJob?.isActive != true) {
            startPeriodicAutoSaveLoop()
        }
        return START_STICKY
    }

    private fun startPeriodicAutoSaveLoop() {
        autoSaveLoopJob?.cancel()
        autoSaveLoopJob = serviceScope.launch {
            // Initial save on workspace attach, followed by strict 30-second interval saves
            runCatching {
                ProjectAutoSaveController.performRoomAutoSaveNow(applicationContext)
            }
            while (isActive) {
                delay(ProjectAutoSaveController.AUTO_SAVE_INTERVAL_MS)
                runCatching {
                    ProjectAutoSaveController.performRoomAutoSaveNow(applicationContext)
                }
            }
        }
    }

    override fun onDestroy() {
        autoSaveLoopJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

/**
 * Compact translucent HUD pill showing real-time 30-second Room database auto-save status
 * inside the Video Editor and 3D CAD Workspace.
 */
@Composable
fun AutoSaveStatusBanner(
    onManualSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val autoSaveState by ProjectAutoSaveController.status.collectAsState()
    val formattedTime = if (autoSaveState.lastSavedTimestamp > 0L) {
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(autoSaveState.lastSavedTimestamp))
    } else {
        "Initializing..."
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(CyberSurfaceVariant.copy(alpha = 0.52f), RoundedCornerShape(10.dp))
            .border(1.2.dp, CelestialBlueGold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("auto_save_status_pill"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (autoSaveState.isSavingNow) Icons.Default.Sync else Icons.Default.CloudDone,
                contentDescription = "Room 30s Auto-Save Status",
                tint = if (autoSaveState.isSavingNow) NeonAmber else NeonLime,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "ROOM AUTO-SAVE (30s) • Saved #$formattedTime (#${autoSaveState.autoSaveCount})",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Default,
                color = TextPrimary
            )
        }

        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .background(CelestialBlueGold.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
                .border(1.dp, CelestialBlueGold, RoundedCornerShape(6.dp))
                .clickable { onManualSaveClick() }
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("manual_room_autosave_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "SAVE NOW",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Default,
                color = CelestialBlueGold
            )
        }
    }
}
