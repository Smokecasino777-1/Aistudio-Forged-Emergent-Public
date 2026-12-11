package com.example.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalInspectionMode
import com.example.auth.CustomerUser
import com.example.data.CreationType
import com.example.data.local.Creation

/**
 * PreviewDataProvider utility that detects LocalInspectionMode.current and returns
 * static mock objects for UI state, allowing the Library and Create screens to render
 * in the Android Studio preview without needing live database or network connections.
 */
object PreviewDataProvider {
    val mockCreations = listOf(
        Creation(
            id = 1,
            title = "Cyberpunk Neo-Tokyo Rain",
            type = CreationType.IMAGE.name,
            prompt = "Cinematic neon-lit rain street with reflections and holograms",
            timestamp = System.currentTimeMillis() - 3600000,
            localFilePath = "",
            parameters = "Aspect: 16:9 | Steps: 30",
            previewColorHex = "#00F0FF",
            isSynced = true,
            cloudId = "cloud_mock_1"
        ),
        Creation(
            id = 2,
            title = "Aerospace Recon Drone X-4",
            type = CreationType.MODEL_3D.name,
            prompt = "High tech drone model with faceted STL mesh topology",
            timestamp = System.currentTimeMillis() - 7200000,
            localFilePath = "",
            parameters = "Format: STL | Facets: 1420",
            previewColorHex = "#8B5CF6",
            isSynced = true,
            cloudId = "cloud_mock_2"
        ),
        Creation(
            id = 3,
            title = "Synthwave Overdrive Track",
            type = CreationType.MUSIC.name,
            prompt = "Energetic driving synthwave audio track with gated drums",
            timestamp = System.currentTimeMillis() - 14400000,
            localFilePath = "",
            parameters = "Genre: Synthwave | 128 BPM",
            previewColorHex = "#E024C3",
            isSynced = false
        )
    )

    fun getMockUser(): CustomerUser {
        return CustomerUser(
            id = "preview_user_999",
            email = "creator_preview@aiforge.app",
            displayName = "AiForge Creator (Preview)",
            isLoggedIn = true,
            isAdmin = false,
            planTier = "Free Starter"
        )
    }

    @Composable
    fun isPreview(): Boolean {
        return LocalInspectionMode.current
    }
}
