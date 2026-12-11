package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.about.LegalAgreementManager
import com.example.ai.AiForgeToolsEngine
import com.example.ai.AutoToolRoute
import com.example.ai.GeminiForgeEngine
import com.example.assistant.AssistantAttachment
import com.example.assistant.AssistantMode
import com.example.assistant.AssistantScreen
import com.example.auth.CustomerAuthManager
import com.example.billing.DigitalGoodActionType
import com.example.billing.TokenPricingEngine
import com.example.create.CreateMode
import com.example.create.CreateScreen
import com.example.create.MEDIA_CREATE_MODES
import com.example.data.AllowanceManager
import com.example.data.SubscriptionPlan
import com.example.data.TokenPackage
import com.example.data.local.Creation
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.theme.AiForgeEdgePulseController
import com.example.ui.theme.AiForgeTheme
import com.example.ui.theme.BindAiEdgePulseEffect
import com.example.viewer3d.Print3DGeneratorSection
import com.example.viewer3d.parseScadFileFromParameters
import com.example.wallpaper.COLOR_ELECTRIC_BLUE
import com.example.wallpaper.COLOR_MATRIX_GREEN
import com.example.wallpaper.DefaultMatrixLayers
import com.example.wallpaper.MatrixRainEngine
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class AiForgeMatrixAndToolsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var allowanceManager: AllowanceManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        allowanceManager = AllowanceManager(context)
        allowanceManager.wipeAllAllowanceData()

        LegalAgreementManager.recordAgreementAccepted(
            context = context,
            userId = "matrix_test_uid",
            userEmail = "creator@aiforge.dev"
        )

        val authManager = CustomerAuthManager(context)
        runBlocking {
            authManager.loginPortalSessionAwait(
                emailInput = "creator@aiforge.dev",
                passwordInput = "CreatorPass123!",
                isAdminPortal = false,
                isCreatingNewAccount = true
            )
        }
        allowanceManager.bindAccountSession(
            email = "creator@aiforge.dev",
            isLoggedIn = true,
            isAdmin = false
        )
        allowanceManager.selectSubscriptionPlan(SubscriptionPlan.CREATOR_PRO_49_99)
        allowanceManager.purchaseTokenPackage(TokenPackage.SPARKS_1000)
    }

    @Test
    fun matrixRainEngine_hasThreeParallaxLayersAndRendersWithoutError() {
        assertEquals(3, DefaultMatrixLayers.size)
        assertEquals(24f, DefaultMatrixLayers[0].speed, 0.01f)
        assertTrue(DefaultMatrixLayers[0].speed < DefaultMatrixLayers[1].speed)
        assertTrue(DefaultMatrixLayers[1].speed < DefaultMatrixLayers[2].speed)
        assertTrue(DefaultMatrixLayers[0].textPx < DefaultMatrixLayers[1].textPx)
        assertTrue(DefaultMatrixLayers[1].textPx < DefaultMatrixLayers[2].textPx)
        assertTrue(DefaultMatrixLayers[0].density >= 0.80f)
        assertTrue(DefaultMatrixLayers[1].density >= 0.65f)

        val engine = MatrixRainEngine()
        engine.resize(720, 1280)
        // Verify green streams are dialed back (< 25%) with Electric Blue / Ice Cyan / Crimson dominant
        assertTrue(engine.greenStreamRatio() < 0.25f)
        assertEquals(com.example.ui.theme.ElectricBlue, com.example.ui.theme.SolidEdgeGlow)
        assertEquals(com.example.ui.theme.ElectricCyan, com.example.ui.theme.NeonCyan)
        // Advance ~15 seconds across small 0.05s steps so alternating Green -> Blue lightning fires
        repeat(300) {
            engine.update(0.05f)
        }
        assertTrue(engine.totalStrikesTriggered >= 2)
        assertEquals(COLOR_MATRIX_GREEN, engine.strikeColorsHistory[0])
        assertEquals(COLOR_ELECTRIC_BLUE, engine.strikeColorsHistory[1])

        // Trigger a fresh live fractal bolt and verify slow-to-fast stepped leader -> blinding return stroke
        engine.triggerLightningBolt(isBlue = true)
        assertTrue(engine.hasActiveLightning())
        assertTrue(engine.activeSegmentCount >= 16)

        val bmp = Bitmap.createBitmap(720, 1280, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Phase 1: Stepped leader (~0.15s) uses quadratic ease-in (slower initial crawl than linear 0.44f)
        repeat(3) { engine.update(0.05f) }
        val midLeaderFraction = engine.currentRevealedFraction()
        assertTrue(midLeaderFraction > 0.05f && midLeaderFraction < 0.30f)
        engine.draw(canvas)

        // Phase 2: Fast return stroke & double-flicker restrike (0.40s & 0.50s) reaches full 1.0f reach
        repeat(5) { engine.update(0.05f) } // total 0.40s
        assertEquals(1.0f, engine.currentRevealedFraction(), 0.001f)
        engine.draw(canvas)

        repeat(2) { engine.update(0.05f) } // total 0.50s (restrike flicker)
        assertTrue(engine.hasActiveLightning())
        engine.draw(canvas)
    }

    @Test
    fun edgeLightingPulseFrame_activatesWhileThinkingOrGeneratingAndClearsOnStop() {
        AiForgeEdgePulseController.clearAllForTest()
        val isGeneratingState = androidx.compose.runtime.mutableStateOf(false)

        composeTestRule.setContent {
            AiForgeTheme {
                BindAiEdgePulseEffect(active = isGeneratingState.value, label = "Forging Media...")
                AnimatedCyberBackground {
                    androidx.compose.material3.Text("AiForge Pulse Surface")
                }
            }
        }
        composeTestRule.waitForIdle()
        assertFalse(AiForgeEdgePulseController.isAiPulsing.value)
        assertEquals(0, composeTestRule.onAllNodesWithTag("aiforge_active_edge_pulse_frame").fetchSemanticsNodes().size)

        composeTestRule.runOnIdle { isGeneratingState.value = true }
        composeTestRule.waitForIdle()
        assertTrue(AiForgeEdgePulseController.isAiPulsing.value)
        composeTestRule.onNodeWithTag("aiforge_active_edge_pulse_frame").assertIsDisplayed()

        composeTestRule.runOnIdle { isGeneratingState.value = false }
        composeTestRule.waitForIdle()
        assertFalse(AiForgeEdgePulseController.isAiPulsing.value)
        AiForgeEdgePulseController.clearAllForTest()
    }

    @Test
    fun wrapPcm16AsWav_producesValidRiffWaveHeader() {
        val pcm = ByteArray(4800) { (it % 127).toByte() }
        val wav = AiForgeToolsEngine.wrapPcm16AsWav(pcmBytes = pcm, sampleRate = 24000, channels = 1)
        assertEquals(44 + pcm.size, wav.size)
        assertEquals("RIFF", String(wav.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(wav.copyOfRange(8, 12), Charsets.US_ASCII))
        assertEquals("fmt ", String(wav.copyOfRange(12, 16), Charsets.US_ASCII))
        assertEquals("data", String(wav.copyOfRange(36, 40), Charsets.US_ASCII))
    }

    @Test
    fun heuristicAutoRoute_classifiesAllToolsAndMultimodalAttachments() {
        assertEquals(
            AutoToolRoute.RESEARCH,
            AiForgeToolsEngine.heuristicAutoRoute("What is the latest news and price today?").route
        )
        assertEquals(
            AutoToolRoute.CODE_EXECUTION,
            AiForgeToolsEngine.heuristicAutoRoute("Use Python to calculate the regression matrix").route
        )
        assertEquals(
            AutoToolRoute.SCAD_3D,
            AiForgeToolsEngine.heuristicAutoRoute("Design an OpenSCAD mounting bracket for 3D print").route
        )
        assertEquals(
            AutoToolRoute.SPEECH_TTS,
            AiForgeToolsEngine.heuristicAutoRoute("Read aloud a voiceover narration").route
        )
        assertEquals(
            AutoToolRoute.MUSIC,
            AiForgeToolsEngine.heuristicAutoRoute("Compose music synthwave 118 BPM").route
        )
        assertEquals(
            AutoToolRoute.VIDEO,
            AiForgeToolsEngine.heuristicAutoRoute("Generate video of a cybernetic city drone").route
        )
        assertEquals(
            AutoToolRoute.IMAGE,
            AiForgeToolsEngine.heuristicAutoRoute("Create an image of a neon owl").route
        )
        assertEquals(
            AutoToolRoute.CHAT,
            AiForgeToolsEngine.heuristicAutoRoute(
                "Summarize the key points",
                attachments = listOf(
                    AssistantAttachment("spec.pdf", "application/pdf", byteArrayOf(1, 2, 3), "1 KB")
                )
            ).route
        )
    }

    @Test
    fun proceduralOpenScadAnd3DModelGenerationProduceCompanionScadAndStl() = runBlocking {
        val gearScad = AiForgeToolsEngine.buildDefaultProceduralOpenScad("Planetary spur gear", "FDM Filament")
        assertTrue(gearScad.contains("\$fn = 64;"))
        assertTrue(gearScad.contains("module spur_gear"))
        assertTrue(gearScad.contains("difference()"))

        val result = GeminiForgeEngine.generate3DPrintModel(
            context = context,
            prompt = "Parametric planetary gear hub",
            format = "STL",
            meshDensity = "Medium Mesh",
            printerProfile = "FDM Filament"
        )
        val stlFile = File(result.creation.localFilePath)
        assertTrue(stlFile.exists() && stlFile.length() > 0L)
        assertTrue(result.creation.parameters.contains("ScadPath:"))
        val scadFile = parseScadFileFromParameters(result.creation.parameters)
        assertNotNull(scadFile)
        assertTrue(scadFile!!.exists() && scadFile.readText().contains("\$fn"))

        val wavResult = AiForgeToolsEngine.synthesizeSpeechWav(
            context = context,
            scriptText = "Welcome to AiForge Speech Studio.",
            voiceName = "Kore"
        )
        assertTrue(wavResult.audioFile.exists() && wavResult.audioFile.length() > 44L)
        assertEquals("Kore", wavResult.voiceName)
    }

    @Test
    fun print3DGeneratorSection_displaysOpenScadPreviewCopyAndExportCard() {
        val tempDir = File(context.filesDir, "test_scad").apply { mkdirs() }
        val stlFile = File(tempDir, "test_bracket.stl").apply { writeText("solid bracket\nendsolid bracket\n") }
        val scadFile = File(tempDir, "test_bracket.scad").apply {
            writeText("// AiForge OpenSCAD\n\$fn = 64;\nmodule bracket() { cube([20, 20, 4]); }\nbracket();\n")
        }
        val creation = Creation(
            id = 777L,
            title = "Parametric Bracket",
            prompt = "Mounting bracket",
            type = "MODEL_3D",
            parameters = "Format: STL | Printer: FDM Filament | ScadPath: ${scadFile.absolutePath}",
            localFilePath = stlFile.absolutePath,
            timestamp = System.currentTimeMillis()
        )
        var exported = false
        var shared = false

        composeTestRule.setContent {
            AiForgeTheme {
                Print3DGeneratorSection(
                    prompt = "Mounting bracket",
                    onPromptChange = {},
                    format = "STL",
                    onFormatChange = {},
                    density = "Medium Mesh",
                    onDensityChange = {},
                    printerProfile = "FDM Filament",
                    onPrinterProfileChange = {},
                    creditQuote = TokenPricingEngine.calculateQuote(context, DigitalGoodActionType.CREATE_3D_STL),
                    isGenerating = false,
                    generationStage = "",
                    generationProgress = 0f,
                    errorMessage = null,
                    lastGeneratedCreation = creation,
                    onGenerateClick = {},
                    onInspectGeneratedClick = {},
                    onExportGeneratedClick = {},
                    onExportScadClick = { _, _ -> exported = true },
                    onShareScadClick = { _, _ -> shared = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("print3d_openscad_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("print3d_openscad_code_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("print3d_copy_scad_button").performClick()
        composeTestRule.onNodeWithTag("print3d_export_scad_button").performClick()
        composeTestRule.onNodeWithTag("print3d_share_scad_button").performClick()

        assertTrue(exported)
        assertTrue(shared)
    }

    @Test
    fun createScreen_showsExpandedModesSpeechVoicesAndPromptHistoryStrip() {
        assertFalse(MEDIA_CREATE_MODES.contains(CreateMode.MODELS_3D))
        assertTrue(MEDIA_CREATE_MODES.contains(CreateMode.SPEECH))

        val prefs = context.getSharedPreferences("aiforge_create_prompt_history", Context.MODE_PRIVATE)
        prefs.edit().putString("recent_prompts_v1", "Cyberpunk rainy rooftop\nNeural synthwave chase").commit()

        composeTestRule.setContent {
            AiForgeTheme {
                CreateScreen(
                    allowanceManager = allowanceManager,
                    onNavigateToAssistantWithCode = {},
                    onNavigateTo3DViewer = {},
                    onNavigateToLibrary = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        MEDIA_CREATE_MODES.forEach { mode ->
            composeTestRule.onNodeWithTag("tab_${mode.name}").assertIsDisplayed()
        }
        composeTestRule.onNodeWithTag("create_open_3d_print_studio_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_prompt_history_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prompt_history_chip_0").assertIsDisplayed()

        // Switch to Speech mode & check TTS voice pills
        composeTestRule.onNodeWithTag("tab_SPEECH").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("speech_config_card").performScrollTo().assertIsDisplayed()
        AiForgeToolsEngine.SUPPORTED_TTS_VOICES.forEach { voice ->
            composeTestRule.onNodeWithTag("speech_voice_chip_$voice").assertIsDisplayed()
        }
    }

    @Test
    fun assistantScreen_supportsAutoResearchCodeAndMultimodalControls() {
        composeTestRule.setContent {
            AiForgeTheme {
                AssistantScreen(
                    allowanceManager = allowanceManager,
                    onNavigateToCreate = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        AssistantMode.entries.forEach { mode ->
            composeTestRule.onNodeWithTag("mode_chip_${mode.name}").performScrollTo().assertIsDisplayed()
        }
        composeTestRule.onNodeWithTag("assistant_live_wallpaper_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_attach_image_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_attach_pdf_button").assertIsDisplayed()

        // Select RESEARCH mode and send a query -> renders Crimson Sources Card
        composeTestRule.onNodeWithTag("mode_chip_RESEARCH").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("assistant_input_field").performTextReplacement("Firebase AI Logic docs")
        composeTestRule.onNodeWithTag("assistant_send_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000L) {
            composeTestRule.onAllNodesWithTag("research_sources_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("research_sources_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("research_source_link_0").assertIsDisplayed()

        // Switch to CODE mode and run -> renders Python Execution Card
        composeTestRule.onNodeWithTag("mode_chip_CODE").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("assistant_input_field").performTextReplacement("Calculate 12 factorial in Python")
        composeTestRule.onNodeWithTag("assistant_send_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000L) {
            composeTestRule.onAllNodesWithTag("python_execution_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("python_execution_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun electricBlueLightning_hasSharpInitialFlashRapidFlickerOriginBurstAndSyncedEdgePulse() {
        com.example.ui.theme.StormEdgePulseSync.resetForTest()
        val engine = MatrixRainEngine()
        engine.resize(720, 1280)

        // 1. Verify sharper initial flash followed by rapid multi-peak flicker fade-out curve
        val peakFlash = engine.sampleReturnFlashIntensity(0.02f)
        val firstDip = engine.sampleReturnFlashIntensity(0.11f)
        val restrikePeak = engine.sampleReturnFlashIntensity(0.18f)
        val tailFade = engine.sampleReturnFlashIntensity(0.82f)
        assertTrue(peakFlash >= 0.98f)
        assertTrue(firstDip < 0.30f)
        assertTrue(restrikePeak > firstDip * 2.0f)
        assertTrue(tailFade < 0.08f)

        // 2. Verify Electric Blue strike spawns a randomized plasma particle burst at the strike origin
        engine.triggerLightningBolt(isBlue = true)
        assertTrue(engine.activeOriginParticleCount >= 22)
        assertTrue(engine.totalOriginBurstParticlesSpawned >= 22)

        val bmp = Bitmap.createBitmap(720, 1280, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        // Advance into the sharp return stroke (~0.36s) and verify StormEdgePulseSync broadcasts high Electric Blue flash intensity
        repeat(8) { engine.update(0.045f) }
        engine.draw(canvas)
        val peakSync = com.example.ui.theme.StormEdgePulseSync.snapshot.value
        assertTrue(peakSync.flashIntensity > 0.70f)
        assertEquals(COLOR_ELECTRIC_BLUE, peakSync.boltColorArgb)

        // Advance past particle lifetimes (1.1s total) so burst expires cleanly without leaks
        repeat(24) { engine.update(0.05f) }
        assertEquals(0, engine.activeOriginParticleCount)

        // 3. Verify rotating cadence covers 5-9s, 2-8s, 6-10s ("10-6"), and 3-8s windows
        assertEquals(listOf("5-9s", "2-8s", "6-10s", "3-8s"), com.example.ui.theme.StormEdgePulseSync.cadenceLabels)
        assertEquals(
            listOf(5.0f to 9.0f, 2.0f to 8.0f, 6.0f to 10.0f, 3.0f to 8.0f),
            com.example.wallpaper.LIGHTNING_CADENCE_WINDOWS_SEC
        )
        com.example.ui.theme.StormEdgePulseSync.resetForTest()
    }

    @Test
    fun webDashboard_definesElectricStormCssKeyframesSyncedCadencesAndOriginParticleBurst() {
        val html = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        assertTrue(html.contains("@keyframes electricStormEdgePulse"))
        assertTrue(html.contains("@keyframes electricStormViewportEdge"))
        assertTrue(html.contains(".header.storm-edge-sync"))
        assertTrue(html.contains(".card.storm-edge-sync"))
        assertTrue(html.contains("STORM_CADENCE_WINDOWS_SEC"))
        assertTrue(html.contains("[5.0, 9.0]"))
        assertTrue(html.contains("[2.0, 8.0]"))
        assertTrue(html.contains("[6.0, 10.0]"))
        assertTrue(html.contains("[3.0, 8.0]"))
        assertTrue(html.contains("spawnLightningBoltWithOriginBurst"))
        assertTrue(html.contains("triggerCssEdgePulseSync"))
    }

    @Test
    fun safeWebViewAndAdServicesProtection_recoversCleanlyWithoutCrashing() {
        // 1. Merged APK manifest must NOT request AdServices / AD_ID permissions that trigger onNullBinding MEASUREMENT_SERVICE
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        val requested = pkgInfo.requestedPermissions?.toSet() ?: emptySet()
        assertFalse(requested.contains("android.permission.ACCESS_ADSERVICES_ATTRIBUTION"))
        assertFalse(requested.contains("android.permission.ACCESS_ADSERVICES_AD_ID"))
        assertFalse(requested.contains("com.google.android.gms.permission.AD_ID"))

        // 2. AnalyticsTracker.init executes safely
        com.example.analytics.AnalyticsTracker.init(context)

        // 3. SafeWebViewClient handles renderer crashes cleanly and returns true so the host process never terminates
        var recovered = false
        val client = com.example.ui.components.SafeWebViewClient(onRendererGone = { recovered = true })
        val handled = client.onRenderProcessGone(null, null)
        assertTrue(handled)
        assertTrue(recovered)
    }
}


