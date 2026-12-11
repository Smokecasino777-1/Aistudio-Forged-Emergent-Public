package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiProviderConfigurationService
import com.example.ai.AiProviderManager
import com.example.ai.AiRoutingMode
import com.example.ai.Art3DLightingRig
import com.example.ai.Art3DMaterial
import com.example.ai.Art3DMode
import com.example.ai.Art3DSculptEngine
import com.example.ai.CinemaCameraConfig
import com.example.ai.CinemaCameraMotion
import com.example.ai.CinemaFilmLook
import com.example.ai.CinemaLens
import com.example.ai.CinemaLighting
import com.example.ai.CinemaQualityTier
import com.example.ai.InteractionsVideoClient
import com.example.create.CreateMode
import com.example.create.MEDIA_CREATE_MODES
import com.example.viewer3d.Print3DStudioTab
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RealisticCinemaAnd3DArtRobolectricTest {

    @Test
    fun cinemaQualityTiers_routeFastDefaultAndProCinema2K4K() {
        assertEquals("gemini-nano-banana-2.1", CinemaQualityTier.FAST_1K.modelName)
        assertEquals("1K", CinemaQualityTier.FAST_1K.imageSize)
        assertEquals("gemini-3-pro-image", CinemaQualityTier.PRO_2K.modelName)
        assertEquals("2K", CinemaQualityTier.PRO_2K.imageSize)
        assertEquals("gemini-3-pro-image", CinemaQualityTier.PRO_4K.modelName)
        assertEquals("4K", CinemaQualityTier.PRO_4K.imageSize)

        val defaultConfig = CinemaCameraConfig()
        assertTrue(defaultConfig.realisticModeEnabled)
        assertEquals(CinemaQualityTier.FAST_1K, defaultConfig.qualityTier)
    }

    @Test
    fun cinemaCameraConfig_buildsPhotorealisticPromptsWithoutCadArtifacts() {
        val config = CinemaCameraConfig(
            realisticModeEnabled = true,
            qualityTier = CinemaQualityTier.PRO_4K,
            lens = CinemaLens.BOKEH_85,
            lighting = CinemaLighting.GOLDEN_HOUR,
            filmLook = CinemaFilmLook.KODAK_35MM,
            aspectRatio = "16:9 (Widescreen)",
            cameraMotion = CinemaCameraMotion.ORBIT_PAN
        )

        assertEquals("16:9", config.normalizedAspectRatio())

        val imgPrompt = config.buildRealisticImagePrompt("A watchmaker inspecting a brass tourbillon")
        assertTrue(imgPrompt.contains("85mm"))
        assertTrue(imgPrompt.contains("golden hour", ignoreCase = true))
        assertTrue(imgPrompt.contains("Kodak Vision3", ignoreCase = true))
        assertTrue(imgPrompt.contains("watchmaker"))
        assertTrue(imgPrompt.contains("zero CAD grids", ignoreCase = true))

        val videoPrompt = config.buildRealisticVideoShotPrompt(
            userPrompt = "Classic sports car cruising coastal cliff highway at sunset",
            shotIndex = 1,
            shotDescription = "Low tracking angle hugging the asphalt"
        )
        assertTrue(videoPrompt.contains("Shot 2 of 3"))
        assertTrue(videoPrompt.contains("Steadicam lateral orbit pan", ignoreCase = true))
        assertTrue(videoPrompt.contains("16:9"))
    }

    @Test
    fun firebaseAiLogic_modelIdsAndLegacyPrefsCleanupWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("gemini-omni-1.2-flash", InteractionsVideoClient.MODEL_NAME)

        // Seed stale SharedPreferences values mimicking an older install with deprecated/fake IDs
        val centralPrefs = context.getSharedPreferences("aiforge_central_provider_config_prefs", Context.MODE_PRIVATE)
        centralPrefs.edit()
            .putString("slot_video_pika_model", "gemini-3.8-flash-video")
            .putString("slot_wan2_2_video_model", "gemini-3.8-flash-video")
            .putString("slot_cad_3d_model", "gemini-3.8-flash-cad")
            .putString("slot_image_gen_model", "gemini-3.8-flash-image")
            .commit()

        val routingPrefs = context.getSharedPreferences("aiforge_ai_engine_power_prefs", Context.MODE_PRIVATE)
        routingPrefs.edit().putString("ai_routing_mode", "CUSTOM_KEYS").commit()

        // Force fresh read against populated prefs
        val freshService = AiProviderConfigurationService::class.java
            .getDeclaredConstructor(Context::class.java)
            .apply { isAccessible = true }
            .newInstance(context)
        val slotsById = freshService.state.value.customerModels.associateBy { it.slotId }

        assertEquals("gemini-omni-1.2-flash", slotsById["slot_video_pika"]?.activeModelName)
        assertEquals("gemini-omni-1.2-flash", slotsById["slot_wan2_2_video"]?.activeModelName)
        assertEquals("gemini-3.8-flash", slotsById["slot_cad_3d"]?.activeModelName)
        assertEquals("gemini-nano-banana-2.1", slotsById["slot_image_gen"]?.activeModelName)
        assertEquals("gemini-3-pro-image", slotsById["slot_image_pro"]?.activeModelName)
        assertEquals("gemini-3.5-transcribe", slotsById["slot_audio_eleven"]?.activeModelName)
        assertEquals("gemini-3.8-live", slotsById["slot_lyria_live"]?.activeModelName)

        assertFalse("Old fake video ID must be cleared from SharedPreferences", centralPrefs.contains("slot_video_pika_model"))
        assertFalse("Old fake CAD ID must be cleared from SharedPreferences", centralPrefs.contains("slot_cad_3d_model"))

        val manager = AiProviderManager(context)
        assertEquals(AiRoutingMode.FIREBASE_AI_LOGIC, manager.engineState.value.routingMode)
    }

    @Test
    fun art3DSculptEngine_textTo3D_writesWatertightStlAndUvObj() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val res = Art3DSculptEngine.generateRealistic3DArt(
            context = context,
            mode = Art3DMode.TEXT_TO_3D,
            prompt = "Classical marble portrait bust in museum lighting",
            material = Art3DMaterial.SCULPTED_MARBLE,
            lightingRig = Art3DLightingRig.MUSEUM_GALLERY,
            qualityTier = CinemaQualityTier.PRO_2K
        )

        assertTrue(Art3DSculptEngine.is3DArtCreation(res.creation))
        assertEquals(Art3DSculptEngine.FOLDER_3D_ART, res.creation.folderName)

        val albedoFile = File(res.albedoFilePath)
        val depthFile = File(res.depthFilePath)
        val stlFile = File(res.stlFilePath)
        val objFile = File(res.objFilePath)

        assertTrue("Albedo PNG must exist", albedoFile.exists() && albedoFile.length() > 100L)
        assertTrue("Depth PNG must exist", depthFile.exists() && depthFile.length() > 100L)
        assertTrue("Watertight STL must exist", stlFile.exists() && stlFile.length() > 500L)
        assertTrue("Textured OBJ must exist", objFile.exists() && objFile.length() > 500L)

        val stlText = stlFile.readText()
        assertTrue(stlText.startsWith("solid "))
        assertTrue(stlText.contains("facet normal"))
        assertTrue(stlText.trimEnd().endsWith("endsolid ${stlText.lineSequence().first().removePrefix("solid ").trim()}"))

        val objText = objFile.readText()
        assertTrue(objText.contains("\nv "))
        assertTrue(objText.contains("\nvt "))
        assertTrue(objText.contains("\nf "))
    }

    @Test
    fun art3DSculptEngine_imageTo3D_sculptsUploadedPhotoIntoPbrAssets() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val photoFile = File(context.cacheDir, "sample_portrait_photo.png")
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        for (y in 0 until 96) {
            for (x in 0 until 96) {
                val dx = x - 48
                val dy = y - 48
                val inside = dx * dx + dy * dy < 30 * 30
                bmp.setPixel(x, y, if (inside) Color.rgb(220, 175, 145) else Color.rgb(18, 22, 32))
            }
        }
        FileOutputStream(photoFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bmp.recycle()

        val res = Art3DSculptEngine.generateRealistic3DArt(
            context = context,
            mode = Art3DMode.IMAGE_TO_3D,
            prompt = "Sculpt portrait relief with warm bronze lighting",
            sourceImagePath = photoFile.absolutePath,
            material = Art3DMaterial.CINEMA_BRONZE,
            lightingRig = Art3DLightingRig.SUNSET_RIM,
            qualityTier = CinemaQualityTier.FAST_1K
        )

        assertTrue(Art3DSculptEngine.is3DArtCreation(res.creation))
        assertTrue(res.creation.title.startsWith("3D Photo Art:"))
        assertEquals(res.albedoFilePath, Art3DSculptEngine.extractMetadataPath(res.creation.parameters, "AlbedoPath"))
        assertEquals(res.depthFilePath, Art3DSculptEngine.extractMetadataPath(res.creation.parameters, "DepthPath"))
        assertEquals(res.objFilePath, Art3DSculptEngine.extractMetadataPath(res.creation.parameters, "ObjPath"))
        assertTrue(File(res.stlFilePath).length() > 500L)
        assertTrue(File(res.objFilePath).length() > 500L)
    }

    @Test
    fun studioTabs_keep3DArtIn3DStudioAndMediaCreateFreeOf3D() {
        assertFalse("Create Studio must remain media-only", MEDIA_CREATE_MODES.contains(CreateMode.MODELS_3D))
        val tabs = Print3DStudioTab.entries
        assertEquals(
            listOf(
                Print3DStudioTab.GENERATE,
                Print3DStudioTab.ART_3D,
                Print3DStudioTab.VIEWER_CAD,
                Print3DStudioTab.VAULT
            ),
            tabs
        )
    }
}
