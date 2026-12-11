package com.example.onboarding

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "onboarding_prefs")

/**
 * Manages the onboarding state using AndroidX DataStore.
 */
class OnboardingManager(private val context: Context) {

    companion object {
        private val HAS_SEEN_ONBOARDING = booleanPreferencesKey("has_seen_onboarding")
    }

    val hasSeenOnboarding: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[HAS_SEEN_ONBOARDING] ?: false
        }

    suspend fun setHasSeenOnboarding(seen: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[HAS_SEEN_ONBOARDING] = seen
        }
    }
}

data class CoachMarkStep(
    val title: String,
    val description: String,
    val targetRoute: String? = null,
    val alignment: OnboardingAlignment = OnboardingAlignment.CENTER
)

enum class OnboardingAlignment {
    TOP, CENTER, BOTTOM
}

object OnboardingContent {
    val steps = listOf(
        CoachMarkStep(
            title = "Welcome to AiForge Studio",
            description = "Let's take a quick tour of the pro creative tools available to you.",
            alignment = OnboardingAlignment.CENTER
        ),
        CoachMarkStep(
            title = "Video & Image Editor",
            description = "Apply AI color grading, 3D LUTs, and convert video frames to printable 3D STL meshes.",
            targetRoute = "EDITOR",
            alignment = OnboardingAlignment.TOP
        ),
        CoachMarkStep(
            title = "Creator Zone Dashboard",
            description = "Track your marketplace revenue, token consumption trends, and sales analytics with real-time Vico charts.",
            targetRoute = "SOCIAL_HUB",
            alignment = OnboardingAlignment.BOTTOM
        ),
        CoachMarkStep(
            title = "Voice Commands",
            description = "Use the microphone to export projects or search your library hands-free.",
            alignment = OnboardingAlignment.TOP
        ),
        CoachMarkStep(
            title = "Ready to Create?",
            description = "You're all set. Start generating high-fidelity assets in the Create workspace.",
            alignment = OnboardingAlignment.CENTER
        )
    )
}
