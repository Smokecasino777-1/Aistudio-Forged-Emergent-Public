package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiProviderManager
import com.example.ai.AiRoutingMode
import com.example.ai.FlowMusicEngine
import com.example.ai.GeminiForgeEngine
import com.example.ai.VideoSynthesisEngine
import com.example.auth.CustomerAuthManager
import com.example.billing.CreditTransactionManager
import com.example.create.CreateMode
import com.example.viewer3d.Facet
import com.example.viewer3d.Mesh3D
import com.example.viewer3d.PresetMeshes
import com.example.viewer3d.Vector3
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OwnerSecurityAndRealTelemetryRobolectricTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        AiProviderManager.getInstance(context).setRoutingMode(AiRoutingMode.AUTO_WATERFALL)
    }

    @Test
    fun creditLedgerStartsEmptyAndCanClear() {
        val txManager = CreditTransactionManager(context)
        txManager.clearLocalLedger()
        assertTrue("Pre-launch ledger must have zero transactions", txManager.transactions.value.isEmpty())
    }

    @Test
    fun ownerAdminSupportsRegularEmailPasswordAndRejectsLegacyDefaultPin() = runBlocking {
        context.getSharedPreferences("aiforge_admin_vault_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("aiforge_customer_auth_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        val auth = CustomerAuthManager(context)
        auth.logout()

        // Legacy default PIN 7777 must never be valid
        assertFalse("Default PIN must be disabled", auth.isMasterAdminPasskeyValid("7777"))
        assertFalse("Any arbitrary unconfigured PIN must be rejected", auth.isMasterAdminPasskeyValid("9284"))

        // Short PIN login must fail
        val adminPortalPinLogin = auth.loginPortalSessionAwait(
            emailInput = CustomerAuthManager.ADMIN_EMAIL,
            passwordInput = "7777",
            isAdminPortal = true,
            isCreatingNewAccount = false
        )
        assertTrue("Admin portal short PIN login must fail", adminPortalPinLogin.isFailure)
        assertFalse("Failed admin login must not create admin session", auth.isAuthenticatedMasterAdmin())

        // Unregistered admin sign-in (before password setup) must fail
        val unconfiguredAdminLogin = auth.loginPortalSessionAwait(
            emailInput = CustomerAuthManager.ADMIN_EMAIL,
            passwordInput = "AnyPassword123!",
            isAdminPortal = false,
            isCreatingNewAccount = false
        )
        assertTrue("Unconfigured admin password sign-in must fail until created", unconfiguredAdminLogin.isFailure)
        assertFalse(auth.isAuthenticatedMasterAdmin())

        // Unauthenticated privileged owner credential/recovery APIs must fail with SecurityException
        val pinUpdate = auth.updateOwnerCredentials(newPin = "9284", newPassword = "VaultPassword#99")
        assertTrue("Unauthenticated credential update must fail", pinUpdate.isFailure)
        assertTrue(pinUpdate.exceptionOrNull() is SecurityException)

        val recoveryCode = auth.generateOwnerRecoveryCode(CustomerAuthManager.ADMIN_EMAIL)
        assertTrue("Unauthenticated recovery code generation must fail", recoveryCode.isFailure)
        assertTrue(recoveryCode.exceptionOrNull() is SecurityException)

        val recoveryVerify = auth.verifyOwnerRecoveryCodeAndReset(
            recoveryEmail = CustomerAuthManager.ADMIN_EMAIL,
            recoveryCode = "ABCDEFGH",
            newPin = "4812",
            newPassword = "RecoveredPass#2026"
        )
        assertTrue("Unauthenticated recovery reset must fail", recoveryVerify.isFailure)
        assertTrue(recoveryVerify.exceptionOrNull() is SecurityException)

        // Admin first-time email/password setup and regular sign-in succeed
        val adminCreate = auth.loginPortalSessionAwait(
            emailInput = CustomerAuthManager.ADMIN_EMAIL,
            passwordInput = "StrongAdminPass#2026",
            isAdminPortal = false,
            isCreatingNewAccount = true
        )
        assertTrue("Admin regular email/password setup must succeed", adminCreate.isSuccess)
        assertTrue("Admin session must be active", auth.isAuthenticatedMasterAdmin())

        auth.logout()
        assertFalse(auth.isAuthenticatedMasterAdmin())

        val adminWrongPw = auth.loginPortalSessionAwait(
            emailInput = CustomerAuthManager.ADMIN_EMAIL,
            passwordInput = "WrongAdminPass#2026",
            isAdminPortal = false,
            isCreatingNewAccount = false
        )
        assertTrue("Wrong admin password must fail", adminWrongPw.isFailure)
        assertTrue(adminWrongPw.exceptionOrNull() is SecurityException)

        val adminSignIn = auth.loginPortalSessionAwait(
            emailInput = CustomerAuthManager.ADMIN_EMAIL,
            passwordInput = "StrongAdminPass#2026",
            isAdminPortal = false,
            isCreatingNewAccount = false
        )
        assertTrue("Admin regular email/password sign-in must succeed", adminSignIn.isSuccess)
        assertTrue(auth.isAuthenticatedMasterAdmin())

        // Verify bundled HTML assets contain no hardcoded Firebase Web API key or default owner PIN
        val assetHtml = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        val indexHtml = context.assets.open("index.html").bufferedReader().use { it.readText() }
        assertFalse("desktop_web_app.html must not contain hardcoded AIzaSy key", assetHtml.contains("AIzaSy"))
        assertFalse("index.html must not contain hardcoded AIzaSy key", indexHtml.contains("AIzaSy"))
        assertFalse("desktop_web_app.html must not contain DEFAULT_OWNER_PIN", assetHtml.contains("DEFAULT_OWNER_PIN"))
    }

    @Test
    fun webDashboardHas60FpsTimestampAccumulatorAsyncAuthAndSpringCssAndMatchesAsset() {
        val assetHtml = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        assertTrue("60FPS fixed timestep constant must exist", assetHtml.contains("const FIXED_STEP_MS = 1000 / TARGET_FPS;"))
        assertTrue("60FPS timestamp accumulator must exist", assetHtml.contains("frameAccumulatorMs < FIXED_STEP_MS"))
        assertTrue("Async Web Crypto login hashing must exist", assetHtml.contains("async function hashSecretAsync("))
        assertTrue("Async Web login must exist", assetHtml.contains("async function login()"))
        assertTrue("Idempotent TunnelHealth init guard must exist", assetHtml.contains("if (initialized) {\n          return;\n        }"))
        assertTrue("Unified spring easing token must exist", assetHtml.contains("--spring-ease: cubic-bezier(0.34, 1.56, 0.64, 1);"))
        assertTrue("Subtle card hover lift/scale must exist", assetHtml.contains("transform: translateY(-2px) scale(1.015);"))
        assertTrue("Button hover lift/scale must exist", assetHtml.contains("transform: translateY(-2px) scale(1.028);"))
    }

    @Test
    fun videoSynthesisCreatesRealMp4AndAnimatedStoryboardFrames() = runBlocking {
        val videoFile = VideoSynthesisEngine.synthesizeVideoFile(
            context = context,
            title = "Neon Cyber Ocean Drive",
            prompt = "ocean waves at sunset with glowing neon skyline",
            durationSeconds = 5,
            aspectRatio = "16:9"
        )
        assertTrue("Video file must exist", videoFile.exists())
        assertTrue("Video file must be non-empty", videoFile.length() > 1024L)

        val framesDir = File(videoFile.parentFile, "${videoFile.nameWithoutExtension}_frames")
        assertTrue("Companion storyboard frames folder must exist", framesDir.exists() && framesDir.isDirectory)
        val framePngs = framesDir.listFiles { f -> f.extension.equals("png", ignoreCase = true) }?.toList().orEmpty()
        assertTrue("Storyboard should contain multiple animated frames", framePngs.size >= 4)
        assertTrue("Frames should be valid non-empty PNGs", framePngs.all { it.length() > 100L })
    }

    @Test
    fun local3dStlGenerationProducesDistinctMultiPartMeshesAndRepairsDegenerates() = runBlocking {
        AiProviderManager.getInstance(context).setRoutingMode(AiRoutingMode.LOCAL_ENGINE)

        val rocketRes = GeminiForgeEngine.generateCreation(
            context = context,
            mode = CreateMode.MODELS_3D,
            prompt = "aerospace rocket booster",
            paramsDescription = "Format: STL"
        )
        val droneRes = GeminiForgeEngine.generateCreation(
            context = context,
            mode = CreateMode.MODELS_3D,
            prompt = "quadcopter cyber drone",
            paramsDescription = "Format: STL"
        )

        val rocketStl = File(rocketRes.creation.localFilePath).readText()
        val droneStl = File(droneRes.creation.localFilePath).readText()

        val rocketMesh = PresetMeshes.parseBinaryOrAsciiStl(rocketStl.toByteArray(), "Rocket")
        val droneMesh = PresetMeshes.parseBinaryOrAsciiStl(droneStl.toByteArray(), "Drone")

        assertTrue("Rocket STL should contain >20 facets", rocketMesh.facets.size > 20)
        assertTrue("Drone STL should contain >20 facets", droneMesh.facets.size > 20)
        assertNotEquals("Different prompts should generate distinct geometry", rocketStl, droneStl)

        // Verify degenerate triangle removal & print-bed grounding
        val brokenMesh = Mesh3D(
            id = "broken",
            name = "Broken Test",
            description = "Degenerate test",
            facets = listOf(
                Facet(Vector3(0f, -5f, 0f), Vector3(0f, -5f, 0f), Vector3(0f, -5f, 0f)),
                Facet(Vector3(-1f, -2f, 0f), Vector3(1f, -2f, 0f), Vector3(0f, 2f, 0f))
            )
        )
        val (repaired, fixes) = brokenMesh.repairManifoldAndGround()
        assertEquals(1, repaired.facets.size)
        assertTrue(fixes >= 1)
        assertTrue("Repaired mesh should be grounded at y >= 0", repaired.facets.all { f ->
            f.v1.y >= -0.001f && f.v2.y >= -0.001f && f.v3.y >= -0.001f
        })
    }

    @Test
    fun flowMusicEngineProducesPromptReactiveWaveFiles() = runBlocking {
        val trapWav = FlowMusicEngine.synthesizeFlowAudio(
            context = context,
            title = "Trap 808",
            bpm = 140,
            durationSeconds = 5,
            prompt = "heavy dark trap 808 sub bassline"
        )
        val jazzWav = FlowMusicEngine.synthesizeFlowAudio(
            context = context,
            title = "Ambient Jazz",
            bpm = 90,
            durationSeconds = 5,
            prompt = "ambient chill warm jazz melody"
        )

        assertTrue(trapWav.exists() && trapWav.length() > 44L)
        assertTrue(jazzWav.exists() && jazzWav.length() > 44L)
        val trapHeader = trapWav.readBytes().take(12).toByteArray().decodeToString()
        assertTrue("Output must start with RIFF header", trapHeader.startsWith("RIFF"))
        assertTrue("Output must contain WAVE format marker", trapHeader.contains("WAVE"))
    }

    @Test
    fun firebaseAiStrictModeSurfacesHonestErrorWhenUnavailable() = runBlocking {
        val manager = AiProviderManager.getInstance(context)
        manager.setRoutingMode(AiRoutingMode.FIREBASE_AI_LOGIC)

        var failureMessage: String? = null
        try {
            GeminiForgeEngine.generateCreation(
                context = context,
                mode = CreateMode.IMAGES,
                prompt = "futuristic neon skyline",
                allowTestHarnessFallback = false
            )
        } catch (e: Exception) {
            failureMessage = e.message
        } finally {
            manager.setRoutingMode(AiRoutingMode.FIREBASE_AI_LOGIC)
        }

        assertTrue(
            "Strict FIREBASE_AI_LOGIC mode in offline Robolectric harness must surface an honest diagnostic error instead of faking cloud success",
            !failureMessage.isNullOrBlank()
        )
    }

    @Test
    fun billingModalAndCreditTransactionManagerProvide30DayVicoDailyCreditConsumptionBarChart() {
        val txManager = com.example.billing.CreditTransactionManager.getInstance(context)
        txManager.clearLocalLedger()

        val nowMs = 1_763_400_000_000L // deterministic reference timestamp
        val dayMs = 24L * 60L * 60L * 1000L

        // Empty ledger starts at 0 across all 30 days
        val emptySummary = txManager.getLast30DaysCreditConsumption(nowMs)
        assertEquals(30, emptySummary.points.size)
        assertEquals(0, emptySummary.totalCredits30Days)
        assertEquals(0, emptySummary.activeDaysCount)

        // Record real deductions on Today (dayIndex 30) and 4 days ago (dayIndex 26), plus a top-up that should not count as consumption
        txManager.recordTransaction(
            amount = -15,
            category = com.example.billing.TransactionCategory.VIDEO,
            description = "Video Render",
            resultingBalance = 85,
            timestampMs = nowMs - (4 * dayMs)
        )
        txManager.recordTransaction(
            amount = -25,
            category = com.example.billing.TransactionCategory.CAD_3D,
            description = "3D STL Mesh",
            resultingBalance = 60,
            timestampMs = nowMs
        )
        txManager.recordTransaction(
            amount = 200,
            category = com.example.billing.TransactionCategory.TOP_UP,
            description = "Spark Pack Top-Up",
            resultingBalance = 260,
            timestampMs = nowMs
        )

        val populatedSummary = txManager.getLast30DaysCreditConsumption(nowMs)
        assertEquals(30, populatedSummary.points.size)
        assertEquals(40, populatedSummary.totalCredits30Days)
        assertEquals(2, populatedSummary.activeDaysCount)
        assertEquals(25, populatedSummary.peakCreditsUsed)
        assertEquals(15, populatedSummary.points[25].creditsUsed)
        assertEquals(25, populatedSummary.points[29].creditsUsed)

        // Verify web/index.html & desktop_web_app.html include the Vico 30-day bar chart in #billingModal
        val assetText = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        assertTrue(assetText.contains("id=\"billingVicoBarChartCard\""))
        assertTrue(assetText.contains("id=\"billingVicoBarChartBars\""))
        assertTrue(assetText.contains("getLast30DaysCreditConsumption"))
        assertTrue(assetText.contains("renderBillingVicoBarChart"))

        txManager.clearLocalLedger()
    }

    @Test
    fun realMediaSynthesisAndWebStudioParityTest() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Verify FlowMusicEngine writes a valid, non-empty RIFF WAVE file with audible PCM samples
        val writtenWav = com.example.ai.FlowMusicEngine.synthesizeFlowAudio(
            context = context,
            title = "Cyberpunk Synthwave Track",
            bpm = 124,
            durationSeconds = 5,
            scale = com.example.ai.FlowMusicEngine.CYBER_MINOR,
            prompt = "Cyberpunk synthwave track with deep bass and drums"
        )
        assertTrue("Synthesized WAV file should exist on disk", writtenWav.exists())
        assertTrue("Synthesized WAV file should contain PCM audio payload (>100KB)", writtenWav.length() > 100_000L)
        val headerBytes = writtenWav.inputStream().use { stream ->
            val buf = ByteArray(12)
            stream.read(buf)
            String(buf, Charsets.US_ASCII)
        }
        assertTrue("WAV header must start with RIFF and contain WAVE", headerBytes.startsWith("RIFF") && headerBytes.endsWith("WAVE"))

        // 2. Verify GeminiForgeEngine produces real local files for Music and Image modes
        val musicResult = com.example.ai.GeminiForgeEngine.generateCreation(
            context = context,
            mode = com.example.create.CreateMode.MUSIC,
            prompt = "Energetic electronic soundtrack",
            paramsDescription = "Genre: Electronic"
        )
        assertEquals(com.example.data.CreationType.MUSIC.name, musicResult.creation.type)
        assertTrue("Generated music file must exist on disk", File(musicResult.creation.localFilePath).exists())
        assertTrue("Generated music file must be a .wav file", musicResult.creation.localFilePath.endsWith(".wav"))

        val imageResult = com.example.ai.GeminiForgeEngine.generateCreation(
            context = context,
            mode = com.example.create.CreateMode.IMAGES,
            prompt = "Neon cyberpunk skyline at night",
            paramsDescription = "Style: Cyberpunk"
        )
        assertEquals(com.example.data.CreationType.IMAGE.name, imageResult.creation.type)
        assertTrue("Generated image file must exist on disk", File(imageResult.creation.localFilePath).exists())
        assertTrue("Generated image file must be non-empty", File(imageResult.creation.localFilePath).length() > 1024L)

        val avatarResult = com.example.ai.GeminiForgeEngine.generateCreation(
            context = context,
            mode = com.example.create.CreateMode.AVATARS,
            prompt = "Cybernetic operator portrait with neon visor",
            paramsDescription = "Style: Gamer / Cyberpunk, Framing: Headshot"
        )
        assertEquals(com.example.data.CreationType.AVATAR.name, avatarResult.creation.type)
        assertTrue("Generated avatar file must exist on disk", File(avatarResult.creation.localFilePath).exists())
        assertTrue("Generated avatar file must be non-empty", File(avatarResult.creation.localFilePath).length() > 1024L)
        assertNotEquals("Image and Avatar files must be distinct", imageResult.creation.localFilePath, avatarResult.creation.localFilePath)

        // 3. Verify strict modality isolation: IMAGE and AVATAR never route to CAD_MODEL_3D even if prompt mentions STL/mesh/wireframe
        val imageThemeWithStlPrompt = com.example.ai.ThematicArtworkEngine.detectTheme(
            prompt = "Futuristic drone with STL mesh wireframe facets",
            type = "IMAGE"
        )
        assertNotEquals(
            "IMAGE modality must never render as CAD_MODEL_3D wireframe diagram",
            com.example.ai.ThematicArtworkEngine.VisualTheme.CAD_MODEL_3D,
            imageThemeWithStlPrompt
        )
        val cadThemeFor3dModel = com.example.ai.ThematicArtworkEngine.detectTheme(
            prompt = "Any 3D creation",
            type = "MODEL_3D"
        )
        assertEquals(
            "MODEL_3D modality must always use CAD_MODEL_3D theme",
            com.example.ai.ThematicArtworkEngine.VisualTheme.CAD_MODEL_3D,
            cadThemeFor3dModel
        )

        // 4. Verify CreationMediaExporter never collides IMAGE and MODEL_3D files when id == 0 and timestamp matches
        val sharedTs = 1_763_500_000_000L
        val seedImageCreation = com.example.data.local.Creation(
            id = 0,
            title = "Neo-Tokyo Rainy Alleys",
            type = "IMAGE",
            prompt = "Cyberpunk city street at night",
            timestamp = sharedTs,
            localFilePath = "/data/user/0/com.example/files/creations/neo_tokyo_alley_test.png",
            parameters = "16:9",
            previewColorHex = "#00F0FF"
        )
        val seedStlCreation = com.example.data.local.Creation(
            id = 0,
            title = "Hyper-Glider Mark IV",
            type = "MODEL_3D",
            prompt = "Aerodynamic futuristic drone frame",
            timestamp = sharedTs,
            localFilePath = "/data/user/0/com.example/files/creations/hyper_glider_v4_test.stl",
            parameters = "STL",
            previewColorHex = "#8B5CF6"
        )
        val ensuredImgFile = com.example.library.CreationMediaExporter.ensureCreationImageFile(context, seedImageCreation)
        val ensuredStlThumbFile = com.example.library.CreationMediaExporter.ensureCreationImageFile(context, seedStlCreation)
        assertNotEquals(
            "IMAGE and MODEL_3D preview files must never collide on disk",
            ensuredImgFile.absolutePath,
            ensuredStlThumbFile.absolutePath
        )

        // 5. Verify AI Provider slot_image_gen is aligned to image synthesis (not Wan2.2 video)
        val providerConfig = com.example.ai.AiProviderConfigurationService.getInstance(context).state.value
        val imgSlot = providerConfig.customerModels.first { it.slotId == "slot_image_gen" }
        assertEquals("Images & Avatars (Fast 1K)", imgSlot.targetFeature)
        assertTrue(!imgSlot.endpointUrl.contains("Wan2.2", ignoreCase = true))

        // 6. Verify Web Studio includes top mode tabs, ForgeWebMediaSynthesizer, volume slider, and waveform bars
        val assetText = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        assertTrue(assetText.contains("id=\"generatorTopModeTabs\""))
        assertTrue(assetText.contains("ForgeWebMediaSynthesizer"))
        assertTrue(assetText.contains("id=\"showcaseAudioVolumeSlider\""))
        assertTrue(assetText.contains("id=\"showcaseWaveformBars\""))
        assertTrue(assetText.contains("selectGeneratorModeTab"))
    }

    @Test
    fun standalone3dPrintStudioCompletelySeparatedFromMediaCreateAndLibrary() = runBlocking {
        // 1. Media Create Studio mode list must NEVER contain MODELS_3D
        assertFalse(
            "MEDIA_CREATE_MODES must not include MODELS_3D",
            com.example.create.MEDIA_CREATE_MODES.contains(CreateMode.MODELS_3D)
        )
        assertTrue(com.example.create.MEDIA_CREATE_MODES.contains(CreateMode.IMAGES))
        assertTrue(com.example.create.MEDIA_CREATE_MODES.contains(CreateMode.VIDEOS))
        assertTrue(com.example.create.MEDIA_CREATE_MODES.contains(CreateMode.MUSIC))

        // 2. Dedicated standalone 3D Print generator writes valid .stl into 3D Print Queue
        AiProviderManager.getInstance(context).setRoutingMode(AiRoutingMode.LOCAL_ENGINE)
        val stlResult = GeminiForgeEngine.generate3DPrintModel(
            context = context,
            prompt = "Hexagonal drone frame with recessed motor mounts",
            format = "STL",
            meshDensity = "Medium Mesh",
            printerProfile = "FDM Filament"
        )
        assertEquals("MODEL_3D", stlResult.creation.type)
        assertEquals("3D Print Queue", stlResult.creation.folderName)
        assertTrue(
            "Standalone 3D Print generator must write a real .stl file",
            stlResult.creation.localFilePath.endsWith(".stl", ignoreCase = true) &&
                File(stlResult.creation.localFilePath).exists()
        )

        // 3. Images and Videos must NEVER produce .stl or MODEL_3D even when prompt mentions 3D/STL
        val imgResult = GeminiForgeEngine.generateCreation(
            context = context,
            mode = CreateMode.IMAGES,
            prompt = "Sleek futuristic mech helmet on dark studio backdrop"
        )
        assertEquals("IMAGE", imgResult.creation.type)
        assertFalse(imgResult.creation.localFilePath.endsWith(".stl", ignoreCase = true))

        val vidResult = GeminiForgeEngine.generateCreation(
            context = context,
            mode = CreateMode.VIDEOS,
            prompt = "Futuristic recon drone flying through rain canyon"
        )
        assertEquals("VIDEO", vidResult.creation.type)
        assertFalse(vidResult.creation.localFilePath.endsWith(".stl", ignoreCase = true))

        // 4. Web Studio asset removes 3D STL tab from Media Create Card and provides standalone 3D Print Studio + Vault
        val assetHtml = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        assertFalse(
            "Media Create Card must not contain genModeTab_3D_SCENE",
            assetHtml.contains("id=\"genModeTab_3D_SCENE\"")
        )
        assertTrue(
            "Web Studio must expose standalone #printStudio3DCard",
            assetHtml.contains("id=\"printStudio3DCard\"")
        )
        assertTrue(
            "Web Studio must expose isolated #printStudio3DVaultList",
            assetHtml.contains("id=\"printStudio3DVaultList\"")
        )
        assertTrue(
            "Web Studio must expose trigger3DPrintGeneration()",
            assetHtml.contains("function trigger3DPrintGeneration()")
        )
    }
}



