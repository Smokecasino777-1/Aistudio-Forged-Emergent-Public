package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.workspaceDataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_workspace_state")

/**
 * DataStore preferences layer for persisting the AI Workspace state across app restarts.
 */
data class WorkspaceState(
    val activePrompt: String = "A futuristic cybernetic cityscape with neon cyan reflections, high resolution cinematic 8K shot",
    val negativePrompt: String = "blurred, low resolution, distorted, extra limbs, bad anatomy",
    val selectedModel: String = "Wan2.2-TI2V-5B",
    val selectedCategory: String = "VIDEO",
    val resolutionPreset: String = "704x1280 (16:9 HD)",
    val numFrames: Int = 33,
    val guidanceScale: Float = 5.0f,
    val seed: Long = -1L,
    val activeTab: String = "STUDIO",
    val lastUpdated: Long = System.currentTimeMillis()
)

class WorkspaceStateDataStore(private val context: Context) {

    private object PreferencesKeys {
        val ACTIVE_PROMPT = stringPreferencesKey("active_prompt")
        val NEGATIVE_PROMPT = stringPreferencesKey("negative_prompt")
        val SELECTED_MODEL = stringPreferencesKey("selected_model")
        val SELECTED_CATEGORY = stringPreferencesKey("selected_category")
        val RESOLUTION_PRESET = stringPreferencesKey("resolution_preset")
        val NUM_FRAMES = intPreferencesKey("num_frames")
        val GUIDANCE_SCALE = floatPreferencesKey("guidance_scale")
        val SEED = longPreferencesKey("seed")
        val ACTIVE_TAB = stringPreferencesKey("active_tab")
        val LAST_UPDATED = longPreferencesKey("last_updated")
    }

    val workspaceStateFlow: Flow<WorkspaceState> = context.workspaceDataStore.data.map { preferences ->
        WorkspaceState(
            activePrompt = preferences[PreferencesKeys.ACTIVE_PROMPT] ?: "A futuristic cybernetic cityscape with neon cyan reflections, high resolution cinematic 8K shot",
            negativePrompt = preferences[PreferencesKeys.NEGATIVE_PROMPT] ?: "blurred, low resolution, distorted",
            selectedModel = preferences[PreferencesKeys.SELECTED_MODEL] ?: "Wan2.2-TI2V-5B",
            selectedCategory = preferences[PreferencesKeys.SELECTED_CATEGORY] ?: "VIDEO",
            resolutionPreset = preferences[PreferencesKeys.RESOLUTION_PRESET] ?: "704x1280 (16:9 HD)",
            numFrames = preferences[PreferencesKeys.NUM_FRAMES] ?: 33,
            guidanceScale = preferences[PreferencesKeys.GUIDANCE_SCALE] ?: 5.0f,
            seed = preferences[PreferencesKeys.SEED] ?: -1L,
            activeTab = preferences[PreferencesKeys.ACTIVE_TAB] ?: "STUDIO",
            lastUpdated = preferences[PreferencesKeys.LAST_UPDATED] ?: System.currentTimeMillis()
        )
    }

    suspend fun saveWorkspaceState(state: WorkspaceState) {
        context.workspaceDataStore.edit { preferences ->
            preferences[PreferencesKeys.ACTIVE_PROMPT] = state.activePrompt
            preferences[PreferencesKeys.NEGATIVE_PROMPT] = state.negativePrompt
            preferences[PreferencesKeys.SELECTED_MODEL] = state.selectedModel
            preferences[PreferencesKeys.SELECTED_CATEGORY] = state.selectedCategory
            preferences[PreferencesKeys.RESOLUTION_PRESET] = state.resolutionPreset
            preferences[PreferencesKeys.NUM_FRAMES] = state.numFrames
            preferences[PreferencesKeys.GUIDANCE_SCALE] = state.guidanceScale
            preferences[PreferencesKeys.SEED] = state.seed
            preferences[PreferencesKeys.ACTIVE_TAB] = state.activeTab
            preferences[PreferencesKeys.LAST_UPDATED] = System.currentTimeMillis()
        }
    }

    suspend fun updatePrompt(prompt: String) {
        context.workspaceDataStore.edit { preferences ->
            preferences[PreferencesKeys.ACTIVE_PROMPT] = prompt
            preferences[PreferencesKeys.LAST_UPDATED] = System.currentTimeMillis()
        }
    }

    suspend fun clearWorkspaceState() {
        context.workspaceDataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
