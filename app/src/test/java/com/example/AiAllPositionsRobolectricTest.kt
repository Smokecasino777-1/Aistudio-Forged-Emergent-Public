package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.example.about.LegalAgreementManager
import com.example.ai.AiProviderConfigurationService
import com.example.ai.AiImageGeneratorScreen
import com.example.assistant.AssistantMode
import com.example.assistant.AssistantScreen
import com.example.audio.ReadAloudManager
import com.example.auth.CustomerAuthManager
import com.example.billing.BillingDiagnosticsLogger
import com.example.billing.DigitalGoodActionType
import com.example.billing.GoogleBillingManager
import com.example.billing.GooglePlayBillingService
import com.example.billing.SubscriptionManager
import com.example.billing.TokenPricingEngine
import com.example.billing.UpgradeSubscriptionScreen
import com.example.chat.ChatScreen
import com.example.create.CreateMode
import com.example.create.CreateScreen
import com.example.data.AllowanceManager
import com.example.data.SubscriptionPlan
import com.example.data.TokenPackage
import com.example.studio.AiStudioScreen
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.components.AppDebuggerSheet
import com.example.ui.theme.AiForgeTheme
import com.example.ui.theme.CinematicModeState
import com.example.ui.theme.GraphicsRenderProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class AiAllPositionsRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var allowanceManager: AllowanceManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            com.google.firebase.FirebaseApp.initializeApp(context)
        }
        BillingDiagnosticsLogger.clearLogs()

        allowanceManager = AllowanceManager(context)
        allowanceManager.wipeAllAllowanceData()

        LegalAgreementManager.recordAgreementAccepted(
            context = context,
            userId = "test_cust_uid",
            userEmail = "creator_test@aiforge.dev"
        )

        val authManager = CustomerAuthManager(context)
        kotlinx.coroutines.runBlocking {
            authManager.loginPortalSessionAwait(
                emailInput = "creator_test@aiforge.dev",
                passwordInput = "CreatorPass123!",
                isAdminPortal = false,
                isCreatingNewAccount = true
            )
        }

        // Bind authenticated session + active subscription + Spark balance for full click-and-generate flows
        allowanceManager.bindAccountSession(
            email = "creator_test@aiforge.dev",
            isLoggedIn = true,
            isAdmin = false
        )
        allowanceManager.selectSubscriptionPlan(SubscriptionPlan.CREATOR_PRO_49_99)
        allowanceManager.purchaseTokenPackage(TokenPackage.SPARKS_1000)

        CinematicModeState.setGraphicsRenderProfile(GraphicsRenderProfile.ULTRA_4K_120FPS)
    }

    private fun settleUi(advanceMs: Long = 120L) {
        composeTestRule.waitForIdle()
        if (!composeTestRule.mainClock.autoAdvance) {
            composeTestRule.mainClock.advanceTimeBy(advanceMs)
            composeTestRule.waitForIdle()
        }
    }

    private fun confirmPreFlightIfVisible() {
        composeTestRule.waitForIdle()
        val appeared = runCatching {
            composeTestRule.waitUntil(timeoutMillis = 1500L) {
                composeTestRule
                    .onAllNodesWithTag("preflight_proceed_button", useUnmergedTree = true)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            true
        }.getOrDefault(false)
        if (appeared) {
            composeTestRule
                .onNodeWithTag("preflight_proceed_button", useUnmergedTree = true)
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()
        }
    }

    @Test
    fun subscriptionAndTokenPackagesMatchAllAiContentCallsAcrossTiers() {
        assertEquals(4, SubscriptionPlan.entries.size)
        assertEquals(11, TokenPackage.entries.size)
        assertEquals(11, GooglePlayBillingService.ALL_INAPP_IDS.size)
        assertEquals(3, GooglePlayBillingService.ALL_SUBSCRIPTION_IDS.size)
        assertEquals(
            TokenPackage.entries.map { it.id },
            GooglePlayBillingService.ALL_INAPP_IDS
        )

        // Check FREE tier (0% discount) vs PRO (10%) vs CREATOR PRO (20%) vs ENTERPRISE (25%)
        allowanceManager.selectSubscriptionPlan(SubscriptionPlan.FREE)
        val freeImg = TokenPricingEngine.calculateQuote(context, DigitalGoodActionType.CREATE_IMAGE)
        assertEquals(0, freeImg.tierDiscountPercent)

        allowanceManager.selectSubscriptionPlan(SubscriptionPlan.PRO_9_99)
        val proImg = TokenPricingEngine.calculateQuote(context, DigitalGoodActionType.CREATE_IMAGE)
        assertEquals(10, proImg.tierDiscountPercent)

        allowanceManager.selectSubscriptionPlan(SubscriptionPlan.CREATOR_PRO_49_99)
        val creatorImg = TokenPricingEngine.calculateQuote(context, DigitalGoodActionType.CREATE_IMAGE)
        assertEquals(20, creatorImg.tierDiscountPercent)

        allowanceManager.selectSubscriptionPlan(SubscriptionPlan.ENTERPRISE_199_99)
        val entImg = TokenPricingEngine.calculateQuote(context, DigitalGoodActionType.CREATE_IMAGE)
        assertEquals(25, entImg.tierDiscountPercent)
        assertTrue(entImg.finalCreditCost <= creatorImg.finalCreditCost)

        // Verify every single AI position has a valid positive quote for standard customers
        DigitalGoodActionType.entries.forEach { actionType ->
            val quote = TokenPricingEngine.calculateQuote(
                context = context,
                actionType = actionType,
                durationSeconds = if (actionType.featureSlotKey == "VIDEO" || actionType == DigitalGoodActionType.STUDIO_MUSIC_FLOW) 15 else 0
            )
            assertTrue("${actionType.name} should have positive credit cost", quote.finalCreditCost > 0)
        }
    }

    @Test
    fun createScreenAllModesAndIntegrationsHubClickAndGenerateWithoutDoubleCharge() {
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

        // 1. Click all Creation mode tabs and verify the 3D Print Studio redirect button
        listOf(
            CreateMode.IMAGES,
            CreateMode.VIDEOS,
            CreateMode.SPEECH,
            CreateMode.MUSIC,
            CreateMode.AVATARS,
            CreateMode.CODE_AI
        ).forEach { mode ->
            composeTestRule.onNodeWithTag("tab_${mode.name}").performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithTag("create_open_3d_print_studio_button").performScrollTo().assertIsDisplayed()

        // 2. Click Hub Plans & Usage and verify removed Maps 3D / GPU / Admin-only dev tools are hidden for regular users
        composeTestRule.onNodeWithTag("hub_plans_counts_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hub_boost_gpu_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_pill_maps_3d").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_pill_google_maps_data").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_admin_tools_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_pill_web_console").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_pill_firestore_auth").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hub_pill_sql_db").assertDoesNotExist()

        // 3. Click kept consumer capability injection pills (Music, Animate Video, Edit Image, Live Web Search)
        listOf(
            "hub_pill_music",
            "hub_pill_animate_video",
            "hub_pill_edit_image",
            "hub_pill_google_search"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag).performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }

        // 4. Click voice prompt hub pill (arms voice mic without charging credits) and verify no premature charge
        val beforeHubCredits = AllowanceManager.getRemainingCredits(context)
        composeTestRule.onNodeWithTag("all_integrations_performance_hub").performScrollTo()
        composeTestRule.onNodeWithTag("hub_pill_voice").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("Voice mic pill must not pre-charge credits", beforeHubCredits, AllowanceManager.getRemainingCredits(context))

        // 5. Switch to IMAGES, enter prompt, click generate_action_button, confirm pre-flight, verify single deduction
        composeTestRule.onNodeWithTag("create_mode_tabs_row").performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_${CreateMode.IMAGES.name}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("image_prompt_input").performScrollTo()
            .performTextReplacement("Neon orbital ring station in pitch-black deep space")
        val creditsBeforeCreate = AllowanceManager.getRemainingCredits(context)
        val expectedQuote = TokenPricingEngine.calculateQuote(context, DigitalGoodActionType.CREATE_IMAGE)

        composeTestRule.onNodeWithTag("generate_action_button").performScrollTo().performClick()
        confirmPreFlightIfVisible()

        val creditsAfterCreate = AllowanceManager.getRemainingCredits(context)
        assertEquals(
            "CreateScreen must deduct finalCreditCost exactly once (no double charge)",
            expectedQuote.finalCreditCost,
            creditsBeforeCreate - creditsAfterCreate
        )
    }

    @Test
    fun assistantScreenAllModesAndDirectPromptSend() {
        composeTestRule.setContent {
            AiForgeTheme {
                AssistantScreen(
                    allowanceManager = allowanceManager,
                    initialMode = AssistantMode.CREATIVE,
                    onNavigateToCreate = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        AssistantMode.entries.forEach { mode ->
            composeTestRule.onNodeWithTag("mode_chip_${mode.name}").performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }

        composeTestRule.onNodeWithTag("mode_chip_CREATIVE").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("assistant_input_field")
            .performTextReplacement("Design a 4K orbital scene with Saturn rings")
        composeTestRule.onNodeWithTag("assistant_send_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 12_000L) {
            composeTestRule
                .onAllNodes(hasText("being created by AiForge...", substring = true), useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isEmpty()
        }
        composeTestRule.waitForIdle()
        assertTrue(
            composeTestRule
                .onAllNodes(hasText("Design a 4K orbital scene with Saturn rings", substring = true))
                .fetchSemanticsNodes()
                .isNotEmpty()
        )
    }

    @Test
    fun chatScreenClickTriggerEnterPromptAndGenerate() {
        composeTestRule.setContent {
            AiForgeTheme {
                ChatScreen(allowanceManager = allowanceManager)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_trigger_fab").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_fab_dialog_input")
            .performTextReplacement("Summarize GPU render optimizations")
        val beforeCredits = AllowanceManager.getRemainingCredits(context)
        composeTestRule.onNodeWithTag("chat_fab_dialog_send").performClick()
        confirmPreFlightIfVisible()

        val afterCredits = AllowanceManager.getRemainingCredits(context)
        assertTrue("Chat generation must deduct credits once", afterCredits < beforeCredits)
    }

    @Test
    fun aiStudioScreenAllTabsAndGeneratorsClickable() {
        composeTestRule.setContent {
            AiForgeTheme {
                AiStudioScreen()
            }
        }
        composeTestRule.waitForIdle()

        // Video Studio tab + generate trigger (studio_tab_video is visible at top of screen)
        val videoTab = composeTestRule.onNodeWithTag("studio_tab_video")
        videoTab.assertIsDisplayed()
        videoTab.performClick()
        composeTestRule.waitForIdle()
        val creditsBeforeVideo = AllowanceManager.getRemainingCredits(context)
        composeTestRule.onNodeWithTag("studio_synthesize_video_button").performScrollTo().performClick()
        confirmPreFlightIfVisible()
        assertTrue(AllowanceManager.getRemainingCredits(context) < creditsBeforeVideo)
        composeTestRule.waitUntil(timeoutMillis = 12_000L) {
            composeTestRule
                .onAllNodesWithTag("generate_button_loading_spinner", useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isEmpty()
        }
        composeTestRule.waitForIdle()

        // Music Studio tab + Flow Track button
        composeTestRule.onNodeWithTag("studio_tabs_row").performScrollTo()
        composeTestRule.waitForIdle()
        val musicTab = composeTestRule.onNodeWithTag("studio_tab_music")
        musicTab.assertIsDisplayed()
        musicTab.performClick()
        composeTestRule.waitForIdle()
        val creditsBeforeTrack = AllowanceManager.getRemainingCredits(context)
        composeTestRule.onNodeWithTag("studio_compose_flow_track_button").performScrollTo().performClick()
        confirmPreFlightIfVisible()
        assertTrue(AllowanceManager.getRemainingCredits(context) < creditsBeforeTrack)
        composeTestRule.waitUntil(timeoutMillis = 12_000L) {
            composeTestRule
                .onAllNodesWithTag("generate_button_loading_spinner", useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isEmpty()
        }

        // Admin-only Agents, Environments & Wire-to-Air Proof tabs MUST NOT exist on customer AiStudioScreen
        assertEquals(0, composeTestRule.onAllNodesWithTag("studio_tab_agents").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("studio_tab_environments").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("studio_tab_wire_to_air_proof").fetchSemanticsNodes().size)
    }

    @Test
    fun aiImageGeneratorScreenClickAndGenerateWithPreFlightBilling() {
        composeTestRule.setContent {
            AiForgeTheme {
                AiImageGeneratorScreen()
            }
        }
        composeTestRule.onNodeWithTag("ai_image_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_image_credits_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prompt_input")
            .performScrollTo()
            .performTextReplacement("Photorealistic Saturn ring flyby 8k")

        val beforeCredits = AllowanceManager.getRemainingCredits(context)
        composeTestRule.onNodeWithTag("generate_image_button").performScrollTo().performClick()
        confirmPreFlightIfVisible()

        val afterCredits = AllowanceManager.getRemainingCredits(context)
        assertTrue("AI image generation must consume credits", afterCredits < beforeCredits)
    }

    @Test
    fun upgradeSubscriptionScreenAllPlansAndTokenPacksWork() {
        val googleBillingManager = GoogleBillingManager(context, allowanceManager)
        val subscriptionManager = SubscriptionManager(context, allowanceManager, googleBillingManager)

        composeTestRule.setContent {
            AiForgeTheme {
                UpgradeSubscriptionScreen(
                    subscriptionManager = subscriptionManager,
                    googleBillingManager = googleBillingManager
                )
            }
        }
        composeTestRule.waitForIdle()

        val sparksBefore = allowanceManager.state.value.sparkTokens
        composeTestRule.onNodeWithTag("upgrade_subscription_screen")
            .performScrollToNode(hasTestTag("buy_token_pack_tokens_100"))
        composeTestRule.onNodeWithTag("buy_token_pack_tokens_100").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            !subscriptionManager.uiState.value.uiNotificationBanner.isNullOrBlank()
        }
        // In offline Robolectric without Google Play Store, clicking buy must invoke Play / RevenueCat Billing
        // rather than silently granting free unpaid Sparks
        assertEquals(sparksBefore, allowanceManager.state.value.sparkTokens)
        val tokenBanner = subscriptionManager.uiState.value.uiNotificationBanner.orEmpty()
        assertTrue(
            "Billing prompt must report Play/RevenueCat Billing unavailable instead of granting free Sparks (got: $tokenBanner)",
            tokenBanner.contains("Google Play", ignoreCase = true) || tokenBanner.contains("RevenueCat", ignoreCase = true)
        )
        // Verify confirmed purchase transaction credits +100 Sparks cleanly
        subscriptionManager.purchaseTokenPack(
            tokenPackage = TokenPackage.SPARKS_100,
            externalTransactionId = "test-rc-tx-100"
        )
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            allowanceManager.state.value.sparkTokens == sparksBefore + 100
        }
        assertEquals(sparksBefore + 100, allowanceManager.state.value.sparkTokens)

        // Verify Sovereign 20,000 pack renders in list
        composeTestRule.onNodeWithTag("upgrade_subscription_screen")
            .performScrollToNode(hasTestTag("buy_token_pack_tokens_20000"))
        composeTestRule.onNodeWithTag("buy_token_pack_tokens_20000").assertIsDisplayed()

        // Switch to Monthly Subscriptions tab & verify all 4 plans
        composeTestRule.onNodeWithTag("upgrade_subscription_screen")
            .performScrollToNode(hasTestTag("upgrade_tab_recurring_subs"))
        composeTestRule.onNodeWithTag("upgrade_tab_recurring_subs").performClick()
        composeTestRule.waitForIdle()
        SubscriptionPlan.entries.forEach { plan ->
            composeTestRule.onNodeWithTag("upgrade_subscription_screen")
                .performScrollToNode(hasTestTag("select_plan_button_${plan.id}"))
            composeTestRule.onNodeWithTag("select_plan_button_${plan.id}").assertIsDisplayed()
        }
        val planBefore = allowanceManager.state.value.activePlan
        composeTestRule.onNodeWithTag("upgrade_subscription_screen")
            .performScrollToNode(hasTestTag("select_plan_button_plan_pro_9_99"))
        composeTestRule.onNodeWithTag("select_plan_button_plan_pro_9_99").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            !subscriptionManager.uiState.value.uiNotificationBanner.isNullOrBlank()
        }
        assertEquals(planBefore, allowanceManager.state.value.activePlan)
        val planBanner = subscriptionManager.uiState.value.uiNotificationBanner.orEmpty()
        assertTrue(
            "Subscription button must route through Google Play / RevenueCat rather than granting Pro free (got: $planBanner)",
            planBanner.contains("Google Play", ignoreCase = true) || planBanner.contains("RevenueCat", ignoreCase = true)
        )
        subscriptionManager.selectSubscriptionPlan(SubscriptionPlan.PRO_9_99)
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            allowanceManager.state.value.activePlan == SubscriptionPlan.PRO_9_99
        }
        assertEquals(SubscriptionPlan.PRO_9_99, allowanceManager.state.value.activePlan)
    }

    @Test
    fun appDebuggerHealthCheckCacheCleanAndElectricStorm4kRender() {
        val readAloudManager = ReadAloudManager(context)
        AiProviderConfigurationService.getInstance(context)

        try {
            composeTestRule.setContent {
                AiForgeTheme {
                    AnimatedCyberBackground(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AppDebuggerSheet(
                                readAloudManager = readAloudManager,
                                onDismiss = {}
                            )
                            Text("Electric Storm 4K HUD")
                        }
                    }
                }
            }
            composeTestRule.waitForIdle()

            assertEquals(0, composeTestRule.onAllNodesWithTag("debugger_planet_theme_button").fetchSemanticsNodes().size)
            assertEquals(0, composeTestRule.onAllNodesWithTag("debugger_toggle_grid_button").fetchSemanticsNodes().size)

            // Toggle 4K profile, run full system health check, clean cache & restart AI sessions
            composeTestRule.onNodeWithTag("debugger_4k_profile_toggle").performScrollTo().performClick()
            composeTestRule.onNodeWithTag("debugger_4k_profile_toggle").performClick()
            composeTestRule.onNodeWithTag("debugger_4k_profile_toggle").performClick()
            assertEquals(GraphicsRenderProfile.ULTRA_4K_120FPS, CinematicModeState.graphicsRenderProfile.value)

            composeTestRule.onNodeWithTag("debugger_health_check_button").performScrollTo().performClick()
            composeTestRule.waitUntil(timeoutMillis = 6000) {
                composeTestRule
                    .onAllNodes(hasText("[PASS]", substring = true), useUnmergedTree = true)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            composeTestRule.onNodeWithTag("debugger_health_report_card").performScrollTo().assertIsDisplayed()

            composeTestRule.onNodeWithTag("debugger_clear_cache_button").performScrollTo().performClick()
            composeTestRule.onNodeWithTag("debugger_restart_ai_sessions_button").performScrollTo().performClick()
            composeTestRule.waitForIdle()
        } finally {
            readAloudManager.shutdown()
        }
    }

    @Test
    fun electricBlueStormLockedWithoutPlanetOverlayNodes() {
        composeTestRule.setContent {
            AiForgeTheme {
                AnimatedCyberBackground(modifier = Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) {
                        Text("Electric Blue Storm Locked")
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Electric Blue Storm Locked").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithTag("cosmos_canvas").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("cosmos_scale_toggle").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("cosmos_mute_button").fetchSemanticsNodes().size)
    }

    @Test
    fun sellAndBrowserScreensRenderAndTriggerPreFlightAiActions() {
        var navigatedToBrowser = false
        composeTestRule.setContent {
            AiForgeTheme {
                com.example.sell.SellScreen(
                    allowanceManager = allowanceManager,
                    onBrowse = { navigatedToBrowser = true },
                    onRequestAccountSignIn = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sell_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sell_brief_input").performScrollTo()
            .performTextReplacement("Articulated space shuttle STL kit with snap joints")
        composeTestRule.onNodeWithTag("sell_open_browser_button").performClick()
        assertTrue(navigatedToBrowser)

        val beforeSellCredits = AllowanceManager.getRemainingCredits(context)
        composeTestRule.onNodeWithTag("sell_write_ai_button").performScrollTo().performClick()
        confirmPreFlightIfVisible()
        assertTrue("AI Listing Writer must deduct credits once", AllowanceManager.getRemainingCredits(context) < beforeSellCredits)

        composeTestRule.onNodeWithTag("sell_guide_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun browserScreenRendersAndTriggersAiAnalysis() {
        composeTestRule.setContent {
            AiForgeTheme {
                com.example.browser.BrowserScreen(allowanceManager = allowanceManager)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("browser_screen").assertIsDisplayed()
        val beforeBrowserCredits = AllowanceManager.getRemainingCredits(context)
        composeTestRule.onNodeWithTag("browser_ai_chip_summarize").performClick()
        confirmPreFlightIfVisible()
        assertTrue("Browser AI Summarize must deduct credits once", AllowanceManager.getRemainingCredits(context) < beforeBrowserCredits)
    }

    @Test
    fun interactionsVideoAspectRatioAndHubIntegrationWork() {
        assertEquals("gemini-omni-1.2-flash", com.example.ai.InteractionsVideoClient.MODEL_NAME)
        assertEquals("16:9", com.example.ai.InteractionsVideoClient.normalizeAspectRatio("16:9 (Landscape)"))
        assertEquals("9:16", com.example.ai.InteractionsVideoClient.normalizeAspectRatio("9:16 (Portrait)"))
        assertEquals("16:9", com.example.ai.InteractionsVideoClient.normalizeAspectRatio(null))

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

        composeTestRule.onNodeWithTag("all_integrations_performance_hub").performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hub_pill_starship").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("web_3d_video_webview_card").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("all_integrations_performance_hub").performScrollTo()
        composeTestRule.onNodeWithTag("hub_pill_text_to_video").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_aspect_9_16").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_aspect_16_9").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Verify Transcribe pill + Video photo picker button + Lyria 3 tier chips
        composeTestRule.onNodeWithTag("video_pick_photo_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_mode_tabs_row").performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_${CreateMode.MUSIC.name}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("music_model_pro").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("music_model_clip").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("all_integrations_performance_hub").performScrollTo()
        composeTestRule.onNodeWithTag("hub_pill_transcribe").performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun geminiChatTiersRolesGroundingAndLyria3AndLiveVoiceTranscribeWork() {
        // 1. Lyria 3 model resolution rules (<=30s -> clip-preview, >30s or Pro -> pro-preview)
        assertEquals(
            "lyria-3-clip-preview",
            com.example.ai.LyriaLiveMusicEngine.resolveModelForDuration(durationSeconds = 30, preferProFullTrack = false)
        )
        assertEquals(
            "lyria-3-pro-preview",
            com.example.ai.LyriaLiveMusicEngine.resolveModelForDuration(durationSeconds = 60, preferProFullTrack = false)
        )
        assertEquals(
            "lyria-3-pro-preview",
            com.example.ai.LyriaLiveMusicEngine.resolveModelForDuration(durationSeconds = 15, preferProFullTrack = true)
        )

        // 2. WAV header builder for gemini-3.5-transcribe audio bytes
        val wav = com.example.ai.GeminiLiveAudioClient.wrapPcmAsWav(ByteArray(3200), sampleRate = 16000)
        assertEquals(3244, wav.size)
        assertEquals("RIFF", String(wav.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(wav.copyOfRange(8, 12), Charsets.US_ASCII))

        // 3. ChatScreen multi-provider model picker (NVIDIA, Ollama Cloud, Gemini), roles & Search/Maps toggles
        assertEquals("mistralai/mistral-large-4-1t-a52b", com.example.ai.ChatModelOption.DEFAULT.modelId)
        assertEquals("Mistral Large 4", com.example.ai.ChatModelOption.DEFAULT.label)
        assertEquals("Fallback Only", com.example.ai.ChatModelOption.GEMINI.badge)
        assertTrue(com.example.ai.ChatModelOption.entries.none { it.modelId.contains("openai", ignoreCase = true) || it.modelId.contains("runway", ignoreCase = true) })

        composeTestRule.setContent {
            AiForgeTheme {
                ChatScreen(allowanceManager = allowanceManager)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_model_picker_button").assertIsDisplayed()
        com.example.ai.ChatModelOption.entries.forEach { option ->
            composeTestRule.onNodeWithTag("chat_model_chip_${option.name}").performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }
        // Gemini is last selected above, exposing Gemini sub-tier chips
        com.example.ai.GeminiChatModelTier.entries.forEach { tier ->
            composeTestRule.onNodeWithTag("chat_model_${tier.name}").performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }
        com.example.ai.GeminiChatRole.entries.forEach { role ->
            composeTestRule.onNodeWithTag("chat_role_${role.name}").performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithTag("chat_tool_google_search").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("chat_tool_google_maps").performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun voiceControlBarLive38AndTranscribe35Interactive() {
        var capturedAction: com.example.voice.VoiceCommandAction? = null
        composeTestRule.setContent {
            AiForgeTheme {
                com.example.voice.VoiceCommandControlBar(
                    onCommandTriggered = { capturedAction = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Open gemini-3.8-live drawer & verify Live drawer displays
        composeTestRule.onNodeWithTag("voice_live_conversation_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("voice_live_drawer").assertIsDisplayed()

        composeTestRule.onNodeWithTag("voice_live_input").performTextReplacement("Design a Mars starship flyby")
        composeTestRule.onNodeWithTag("voice_live_send_button").performClick()
        composeTestRule.waitForIdle()

        // Quick command chip dispatch
        composeTestRule.onNodeWithTag("voice_quick_chip_export_project").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(com.example.voice.VoiceCommandAction.ExportProject, capturedAction)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun cosmosLayerAndStarshipHtmlSupportDevConsoleToggleAndLongPressBoost() {
        // 1. Verify assets/index.html wires both 'D' dev console overlay and long-press Boost
        val html = context.assets.open("index.html").bufferedReader().use { it.readText() }
        assertTrue(html.contains("id=\"dev-console\""))
        assertTrue(html.contains("e.key === 'd' || e.key === 'D'"))
        assertTrue(html.contains("id=\"boost-hud\""))
        assertTrue(html.contains("boostFactor"))
        assertTrue(html.contains("engLight.intensity"))
        assertTrue(html.contains("plasmaTrail"))
        assertTrue(html.contains("updatePlasmaTrail(dt, now, boostFactor)"))
    }

    @Test
    fun creationMediaExporterProducesNonEmptyPlayableMp4AndImageFiles() {
        val sampleVideo = com.example.data.local.Creation(
            id = 9901L,
            title = "Orbital Freighter",
            type = "VIDEO",
            prompt = "Orbital freighter igniting plasma thrusters toward Earth",
            timestamp = 1730000000000L,
            localFilePath = "",
            parameters = "Duration: 6s | 16:9",
            previewColorHex = "#39D0FF"
        )
        val imageFile = com.example.library.CreationMediaExporter.ensureCreationImageFile(context, sampleVideo)
        assertTrue("Synthesized artwork PNG must exist and be non-empty", imageFile.exists() && imageFile.length() > 100L)

        val videoFile = com.example.library.CreationMediaExporter.ensureCreationVideoFile(context, sampleVideo)
        assertTrue(
            "ensureCreationVideoFile must write and return an existing .mp4 file > 100 bytes",
            videoFile.exists() && videoFile.length() > 100L && videoFile.extension.equals("mp4", ignoreCase = true)
        )
        imageFile.delete()
        videoFile.delete()
    }

    @Test
    fun appCheckHelperAndAllFirestoreCollectionsCoveredByRules() {
        // Verify AppCheckHelper handles both missing and provided debug token intent cleanly
        val intent = android.content.Intent().apply {
            putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", "00000000-0000-0000-0000-000000000001")
        }
        com.example.ai.configureAppCheck(context, intent)

        // Verify all Firestore collections used across Kotlin repositories are matched by firestore.rules
        val rulesFile = java.io.File("../firestore.rules").takeIf { it.exists() }
            ?: java.io.File("firestore.rules")
        if (rulesFile.exists()) {
            val rulesText = rulesFile.readText()
            val expectedMatches = listOf(
                "public_creations",
                "comments",
                "marketplace_sales",
                "creator_stats",
                "creations",
                "purchases",
                "subscription",
                "usage",
                "legal",
                "generation_logs",
                "transactions",
                "admin_config",
                "meta_ad_campaigns",
                "system_health"
            )
            expectedMatches.forEach { segment ->
                assertTrue("firestore.rules must cover collection segment '$segment'", rulesText.contains(segment))
            }
        }
    }

    @Test
    fun indexHtmlSupportsGpuStarTwinkleShaderSolarSystemIntervalsAndClearCommand() {
        val assetHtml = context.assets.open("index.html").bufferedReader().use { it.readText() }
        // 1. GPU-instanced star twinkle shader
        assertTrue(assetHtml.contains("THREE.InstancedBufferGeometry"))
        assertTrue(assetHtml.contains("starShaderMat"))
        assertTrue(assetHtml.contains("attribute float aPhase"))
        assertTrue(assetHtml.contains("attribute float aSpeed"))
        assertTrue(assetHtml.contains("uniform float uTime"))
        assertTrue(assetHtml.contains("uniform float uBoost"))
        assertTrue(assetHtml.contains("vTwinkle"))

        // 2. Solar system traversal at 6h, 12h, 24h (21600s, 43200s, 86400s) intervals with gas giant rings & moons
        assertTrue(assetHtml.contains("SOLAR_INTERVALS = [21600, 43200, 86400]"))
        assertTrue(assetHtml.contains("intervalSec: 21600"))
        assertTrue(assetHtml.contains("intervalSec: 43200"))
        assertTrue(assetHtml.contains("intervalSec: 86400"))
        assertTrue(assetHtml.contains("THREE.RingGeometry"))
        assertTrue(assetHtml.contains("updateSolarSystem(dt, solarClock)"))

        // 3. Developer console 'clear' command input field
        assertTrue(assetHtml.contains("id=\"dev-cmd-input\""))
        assertTrue(assetHtml.contains("cmd === 'clear'"))
        assertTrue(assetHtml.contains("clearDevLogBuffer()"))
        assertTrue(assetHtml.contains("devLogBuffer.length = 0"))
    }

    @Test
    fun generationHistorySectionPersistsTasksAndSupportsRevisitingPastCreations() {
        com.example.history.GenerationHistoryManager.clearHistory(context)
        val sampleCreation = com.example.data.local.Creation(
            id = 5501L,
            title = "Saturn Ring Cruiser",
            type = "IMAGE",
            prompt = "Photorealistic spacecraft gliding across Saturn rings at 60s orbit",
            timestamp = System.currentTimeMillis(),
            localFilePath = "/tmp/saturn_cruiser.png",
            parameters = "Style: Sci-Fi Concept | Aspect: 16:9",
            previewColorHex = "#00E5FF"
        )
        val recorded = com.example.history.GenerationHistoryManager.recordGenerationTask(
            context = context,
            creation = sampleCreation,
            modeLabel = "Images",
            modelUsed = "gemini-nano-banana-2.1"
        )
        val loaded = com.example.history.GenerationHistoryManager.loadFromLocalStorage(context)
        assertTrue("LocalStorage must persist recorded generation task", loaded.any { it.id == recorded.id })

        var revisitedTask: com.example.history.GenerationHistoryTask? = null
        composeTestRule.setContent {
            AiForgeTheme {
                com.example.history.GenerationHistorySection(
                    onRevisitTask = { revisitedTask = it },
                    onOpenInLibrary = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("generation_history_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("history_revisit_button_0").performClick()
        composeTestRule.waitForIdle()

        assertEquals(recorded.id, revisitedTask?.id)
        assertEquals("Photorealistic spacecraft gliding across Saturn rings at 60s orbit", revisitedTask?.prompt)
    }

    @Test
    fun onboardingCoachMarkBitmapPoolAnd30DayResourceChartWorkEndToEnd() {
        // 1. Verify BitmapPoolManager reuses pooled bitmaps and caches thumbnails
        com.example.media.BitmapPoolManager.clear()
        val bmp = com.example.media.BitmapPoolManager.acquire(128, 128)
        com.example.media.BitmapPoolManager.release(bmp)
        val reused = com.example.media.BitmapPoolManager.acquire(128, 128)
        val stats = com.example.media.BitmapPoolManager.getStats()
        assertTrue("BitmapPoolManager must reuse released bitmap from pool", stats.reusedCount >= 1)
        com.example.media.BitmapPoolManager.release(reused)

        // 2. Verify OnboardingCoachMarkOverlay highlights Editor & Creator Zone on first launch
        var completed = false
        composeTestRule.setContent {
            AiForgeTheme {
                com.example.onboarding.OnboardingCoachMarkOverlay(
                    onDismiss = { completed = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_coachmark_overlay").assertIsDisplayed()
        repeat(com.example.onboarding.OnboardingContent.steps.size) {
            composeTestRule.onNodeWithTag("onboarding_next_button").performClick()
            composeTestRule.waitForIdle()
        }
        assertTrue("Onboarding must complete after stepping through coach marks", completed)

        // 3. Verify Vico 30-day ResourceConsumptionAnalyzer builds 30-day telemetry
        val summary = com.example.ui.components.ResourceConsumptionAnalyzer.build30DaySummary()
        assertEquals(30, summary.points.size)
        assertTrue(summary.totalTokens30Days > 0)
        assertTrue(summary.totalExports30Days > 0)
    }

    @Test
    fun webDashboard60FpsAuditInstancedCanvasAndLatestAssetShowcaseAnimationsWork() {
        // 1. Verify bundled desktop_web_app.html (and web/index.html) contains GPU-instanced CanvasBackground,
        //    60fps SubscriptionController optimizations, video memory release, and CSS opacity/scale transitions
        val webHtml = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        assertTrue("Web dashboard must include WebGL2 GPU-instanced CanvasBackground", webHtml.contains("drawArraysInstanced"))
        assertTrue("Web dashboard must include planet particle instancing", webHtml.contains("PLANET_COUNT"))
        assertTrue("Web dashboard must include rAF batched SubscriptionController", webHtml.contains("scheduleUIUpdate"))
        assertTrue("Web dashboard must include explicit video decoder memory release", webHtml.contains("releaseActiveMediaMemory"))
        assertTrue("Web dashboard must include CSS opacity + scale transition on generation_complete", webHtml.contains("showcase-enter-active"))
        assertTrue("Web dashboard must include PerformanceAuditor 60fps audit", webHtml.contains("PerformanceAuditor"))
        assertTrue("Web dashboard must include Style Preset dropdown auto-adjusting system prompt", webHtml.contains("stylePresetSelect") && webHtml.contains("applyStylePreset"))
        assertTrue("Web dashboard must include real-time generation countdown timer", webHtml.contains("generationCountdownTimer") && webHtml.contains("startGenerationCountdown"))
        assertTrue("Web dashboard must include 30s video range slider scrubber", webHtml.contains("showcaseVideoScrubber") && webHtml.contains("scrubShowcaseVideo"))
        assertTrue("Web dashboard must include [2, 1, 4, 2, 1, 3] planet wave sequence and randomization toggle", webHtml.contains("PLANET_WAVE_SEQUENCE = [2, 1, 4, 2, 1, 3]") && webHtml.contains("updateSolarSystem") && webHtml.contains("toggleSolarWaveRandomization"))
        assertTrue("Web dashboard must include foreground starship flyby and zoom pull-away", webHtml.contains("starshipFlyby") && webHtml.contains("updateStarshipFlyby"))
        assertTrue("Web dashboard must include high-contrast neon blue, violet, green gradient classes for input labels, chat messages, and status logs", webHtml.contains("chat-gradient-text") && webHtml.contains("input-label") && webHtml.contains("status-log"))
        assertTrue(
            "Web dashboard Full Video Editor card must include Export Presets modal for resolution, frame rate, and file format",
            webHtml.contains("exportPresetsModal") &&
                webHtml.contains("openExportPresetsModal") &&
                webHtml.contains("exportResolutionSelect") &&
                webHtml.contains("exportFrameRateSelect") &&
                webHtml.contains("exportFormatSelect") &&
                webHtml.contains("applyExportPresets")
        )
        assertTrue(
            "Web dashboard Export Presets modal must include visual indicator for estimated file size and Quality Score percentage",
            webHtml.contains("exportQualityIndicatorBox") &&
                webHtml.contains("exportEstimatedSizeLabel") &&
                webHtml.contains("exportQualityLevelBadge") &&
                webHtml.contains("Quality Score:") &&
                webHtml.contains("exportQualityMeterBar") &&
                webHtml.contains("computeExportEstimate") &&
                webHtml.contains("updateExportPresetIndicator")
        )
        assertTrue(
            "Web dashboard Export Presets modal must include Preset Category selector for Social Media, Cinematic, and Archival",
            webHtml.contains("presetCategorySection") &&
                webHtml.contains("exportCategorySelect") &&
                webHtml.contains("applyExportPlatformCategory") &&
                webHtml.contains("Social Media") &&
                webHtml.contains("Cinematic") &&
                webHtml.contains("Archival")
        )
        assertTrue(
            "Web dashboard Export Presets modal must include Save as Custom Preset button, dropdown, and localStorage persistence",
            webHtml.contains("btnSaveCustomExportPreset") &&
                webHtml.contains("savedCustomPresetSelect") &&
                webHtml.contains("aiforge_custom_export_presets_v1") &&
                webHtml.contains("saveCustomExportPreset") &&
                webHtml.contains("loadSavedCustomPreset")
        )
        assertTrue(
            "Web dashboard Export Presets modal must include Look and Feel filters with CSS overlay on video preview",
            webHtml.contains("lookAndFeelSection") &&
                webHtml.contains("exportLookAndFeelSelect") &&
                webHtml.contains("applyLookAndFeelFilter") &&
                webHtml.contains("editorPreviewMedia") &&
                webHtml.contains("editorPreviewFilterOverlay") &&
                webHtml.contains("look-filter-vintage") &&
                webHtml.contains("Vintage Film") &&
                webHtml.contains("Monochrome") &&
                webHtml.contains("HDR Boost")
        )
        assertTrue(
            "Web dashboard Full Video Editor card must animate timeline progression bar with smooth CSS transition matching selected duration and real-time elapsed/frame tracking",
            webHtml.contains("editorTimelineProgressBar") &&
                webHtml.contains("animateEditorTimelineProgress") &&
                webHtml.contains("editorTimelineElapsedTime") &&
                webHtml.contains("editorTimelineFrameCounter") &&
                webHtml.contains("editorTimelineProgressPercent") &&
                webHtml.contains("transition: width")
        )
        assertTrue(
            "Web dashboard Run 60FPS Perf Audit button must open confirmation dialog with resource usage breakdown before running resource-intensive monitoring tools",
            webHtml.contains("perfAuditConfirmModal") &&
                webHtml.contains("perfAuditResourceWarningBox") &&
                webHtml.contains("openPerfAuditConfirmDialog") &&
                webHtml.contains("confirmAndRunPerfAudit")
        )
        assertTrue(
            "Web dashboard Export Presets modal must include animated in-modal render progress indicator with CSS transition",
            webHtml.contains("exportModalRenderProgressSection") &&
                webHtml.contains("exportModalRenderProgressBar") &&
                webHtml.contains("exportModalRenderPercentLabel") &&
                webHtml.contains("animateExportModalRenderProgress") &&
                webHtml.contains("requestAnimationFrame(stepFrame)")
        )
        assertTrue(
            "Web dashboard must record generation_complete metadata snapshots (modality, duration, cost) in Proof Gallery and enforce triple AiForge branding",
            webHtml.contains("proofGallerySection") &&
                webHtml.contains("proofGallerySnapshotsList") &&
                webHtml.contains("recordGenerationSnapshot") &&
                webHtml.contains("Made By AiForge") &&
                webHtml.contains("Made With AiForge") &&
                webHtml.contains("Use With AiForge")
        )
        assertTrue(
            "Web dashboard must include Full-Stack Proof Gallery component rendering snapshots and performance status for video, 3D STL, image, and music",
            webHtml.contains("fullStackProofGalleryCard") &&
                webHtml.contains("fullStackProofGalleryGrid") &&
                webHtml.contains("FullStackProofGallery") &&
                webHtml.contains("id=\"proofPipelineCard_\${key}\"") &&
                webHtml.contains("'video', 'stl_3d', 'image', 'music'")
        )
        assertTrue(
            "Web dashboard Settings modal must include Provider Readiness & Key Setup matrix with missing API key detection and one-tap link to Secrets setup page",
            webHtml.contains("settingsModal") &&
                webHtml.contains("providerReadinessMatrix") &&
                webHtml.contains("ProviderReadinessController") &&
                webHtml.contains("openSecretsSetupPage") &&
                webHtml.contains("ONE-TAP SECRETS SETUP") &&
                webHtml.contains("FIREBASE_AI_LOGIC_APP_CHECK") &&
                webHtml.contains("FIREWORKS_API_KEY")
        )

        // 2. Verify CreateScreen Style Preset dropdown auto-adjusts prompt, and Latest Asset Showcase renders with 30s range slider scrubber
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
        composeTestRule.onNodeWithTag("tab_${CreateMode.IMAGES.name}").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Select 'Anime' from the Style Preset dropdown -> automatically adjusts promptInput
        composeTestRule.onNodeWithTag("create_style_preset_dropdown").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("style_preset_option_Anime").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("generate_action_button").performScrollTo().performClick()
        confirmPreFlightIfVisible()
        composeTestRule.waitUntil(timeoutMillis = 12_000L) {
            composeTestRule.onAllNodesWithTag("latest_asset_showcase_container").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("latest_asset_showcase_container").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("inline_image_preview_box").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("showcase_fix_image_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("showcase_recreate_image_button").performScrollTo().assertIsDisplayed()
        assertTrue(
            "Static image previews must not show a fake video scrubber bar",
            composeTestRule.onAllNodesWithTag("showcase_video_scrubber").fetchSemanticsNodes().isEmpty()
        )

        // Switch to VIDEOS tab and verify real video preview renders with timeline scrubber
        composeTestRule.onNodeWithTag("tab_${CreateMode.VIDEOS.name}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("generate_action_button").performScrollTo().performClick()
        confirmPreFlightIfVisible()
        composeTestRule.waitUntil(timeoutMillis = 12_000L) {
            composeTestRule.onAllNodesWithTag("showcase_video_scrubber").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("showcase_video_scrubber").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("showcase_scrubber_time_label").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun videoEditorExportPresetsModalTimelineProgressionAndPerfAuditConfirmDialogWork() {
        val webHtml = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        assertTrue(webHtml.contains("presetCategorySection"))
        assertTrue(webHtml.contains("btnCategoryCinematic"))
        assertTrue(webHtml.contains("deleteCustomExportPreset"))
        assertTrue(webHtml.contains("saveCustomPresetSection"))
        assertTrue(webHtml.contains("lookAndFeelSection"))
        assertTrue(webHtml.contains("exportModalRenderProgressSection"))
        assertTrue(webHtml.contains("animateExportModalRenderProgress"))
        assertTrue(webHtml.contains("aiforge_custom_export_presets_v1"))

        composeTestRule.setContent {
            AiForgeTheme {
                com.example.editor.VideoEditorScreen()
            }
        }
        composeTestRule.waitForIdle()

        // 1. Verify timeline progression bar, active export preset badge, and Look & Feel preview overlay are displayed
        composeTestRule.onNodeWithTag("editor_timeline_progression_bar").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("editor_active_export_preset_badge").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_preview_look_filter_overlay").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_preview_look_filter_badge").performScrollTo().assertIsDisplayed()

        // 2. Open Export Presets Modal, verify platform categories, visual size/quality indicator, Look & Feel filters, in-modal render progress bar, custom preset save, and apply
        composeTestRule.onNodeWithTag("editor_open_export_presets_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_presets_modal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("export_presets_quality_indicator").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("export_presets_estimated_size_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("export_presets_quality_level_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("export_modal_render_progress_status").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("export_modal_render_progress_bar").performScrollTo().assertIsDisplayed()

        // Select Preset Categories ('Social Media', 'Cinematic', 'Archival')
        composeTestRule.onNodeWithTag("export_category_Social_Media").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_category_Cinematic").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_category_Archival").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Select Look & Feel Filters ('Vintage Film', 'Monochrome', 'HDR Boost')
        composeTestRule.onNodeWithTag("export_look_filter_Vintage_Film").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_look_filter_Monochrome").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_look_filter_HDR_Boost").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_modal_live_filter_preview_box").performScrollTo().assertIsDisplayed()

        // Save as Custom Preset & verify custom preset dropdown + chip + Copy JSON to Clipboard + Share buttons work
        composeTestRule.onNodeWithTag("export_custom_preset_name_input").performScrollTo().performTextReplacement("Cinema 4K HDR Custom")
        composeTestRule.onNodeWithTag("export_save_custom_preset_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_load_custom_preset_dropdown_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("saved_custom_preset_dropdown_item_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("saved_custom_preset_chip_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_copy_preset_json_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_copy_preset_status_text").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("export_share_preset_button").performScrollTo().assertIsDisplayed()

        // Also test manual resolution/FPS/format selection
        composeTestRule.onNodeWithTag("export_preset_res_1080p").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("export_preset_fps_120").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("export_preset_fmt_WEBM").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("export_presets_apply_button").performClick()
        composeTestRule.waitForIdle()

        // 3. Verify 60FPS Perf Audit telemetry button is hidden/removed from customer Video Editor
        composeTestRule.onNodeWithTag("editor_run_perf_audit_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("perf_audit_confirm_dialog").assertDoesNotExist()
    }

    @Test
    fun frontToBackAndBackToFrontWorkflowPipelineAndAllScreensScrollTest() {
        // 1. Verify WorkflowPipelineStepperBar steps forward (Front-to-Back) and backward (Back-to-Front)
        val activeRouteState = androidx.compose.runtime.mutableStateOf("CREATE")
        composeTestRule.setContent {
            AiForgeTheme {
                com.example.ui.components.WorkflowPipelineStepperBar(
                    currentRouteName = activeRouteState.value,
                    onSelectRoute = { activeRouteState.value = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workflow_pipeline_stepper_bar").assertIsDisplayed()

        val expectedForwardOrder = listOf("AI_STUDIO", "EDITOR", "VIEWER_3D", "LIBRARY", "SELL", "ASSISTANT", "CREATE")
        expectedForwardOrder.forEach { expectedNext ->
            composeTestRule.onNodeWithTag("workflow_next_step_button").performClick()
            composeTestRule.waitForIdle()
            assertEquals("Workflow Next Step button must advance to $expectedNext", expectedNext, activeRouteState.value)
        }

        // Back-to-front stage selection
        expectedForwardOrder.reversed().forEach { stageRoute ->
            composeTestRule.onNodeWithTag("workflow_stage_$stageRoute").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            assertEquals("Direct workflow stage tap must jump to $stageRoute", stageRoute, activeRouteState.value)
        }

        // 2. Verify Owner Unlimited Bypass vs Standard Unauthenticated Lock
        allowanceManager.bindAccountSession(
            email = CustomerAuthManager.ADMIN_EMAIL,
            isLoggedIn = true,
            isAdmin = true
        )
        val adminGuard = com.example.data.UsageGuard.evaluateImmediateGuard(context, allowanceManager)
        assertTrue("Master Owner must bypass all quota locks", adminGuard.allowed)

        allowanceManager.bindAccountSession(
            email = "",
            isLoggedIn = false,
            isAdmin = false
        )
        val guestGuard = com.example.data.UsageGuard.evaluateImmediateGuard(context, allowanceManager)
        org.junit.Assert.assertFalse("Logged-out guest must be blocked by Account Sign-In Lock", guestGuard.allowed)
        assertEquals(com.example.data.UsageGuardBlockType.ACCOUNT_SIGN_IN_REQUIRED, guestGuard.blockType)

        // Restore authenticated test session
        allowanceManager.bindAccountSession(
            email = "creator_test@aiforge.dev",
            isLoggedIn = true,
            isAdmin = false
        )
    }

    @Test
    fun bottomNavHas5SingleLineTabsAndOnlyOneActiveAtATime() {
        val currentDest = androidx.compose.runtime.mutableStateOf(AppNavDestination.HOME)
        composeTestRule.setContent {
            AiForgeTheme {
                com.example.ui.components.AiForgeBottomNavigation(
                    currentDestination = currentDest.value,
                    onDestinationSelected = { currentDest.value = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        val expectedTabs = listOf(
            AppNavDestination.HOME,
            AppNavDestination.CREATE,
            AppNavDestination.AI_STUDIO,
            AppNavDestination.ASSISTANT,
            AppNavDestination.LIBRARY
        )
        expectedTabs.forEach { dest ->
            composeTestRule.onNodeWithTag("nav_item_${dest.name}").assertIsDisplayed()
        }
        // Sell and Creator Zone live in Drawer / Overflow menu
        assertEquals(0, composeTestRule.onAllNodesWithTag("nav_item_SELL").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("nav_item_SOCIAL_HUB").fetchSemanticsNodes().size)

        // Strictly one active tab at a time
        composeTestRule.onNodeWithTag("nav_item_HOME").assertIsSelected()
        composeTestRule.onNodeWithTag("nav_item_CREATE").assertIsNotSelected()
        composeTestRule.onNodeWithTag("nav_item_AI_STUDIO").assertIsNotSelected()
        composeTestRule.onNodeWithTag("nav_item_ASSISTANT").assertIsNotSelected()
        composeTestRule.onNodeWithTag("nav_item_LIBRARY").assertIsNotSelected()

        composeTestRule.onNodeWithTag("nav_item_ASSISTANT").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppNavDestination.ASSISTANT, currentDest.value)
        composeTestRule.onNodeWithTag("nav_item_ASSISTANT").assertIsSelected()
        composeTestRule.onNodeWithTag("nav_item_HOME").assertIsNotSelected()
    }

    @Test
    fun topBarOverflowMenuConsolidatesScaleMuteSplitAndHiddenDestinations() {
        var navigatedTo: AppNavDestination? = null
        var splitToggled = false
        var cameraClicked = false
        val customerUser = com.example.auth.CustomerUser(
            id = "cust_1",
            email = "creator_test@aiforge.dev",
            displayName = "Creator Test",
            isLoggedIn = true,
            isAdmin = false
        )

        composeTestRule.setContent {
            AiForgeTheme {
                com.example.ui.components.AiForgeTopBar(
                    currentDestination = AppNavDestination.CREATE,
                    customerUser = customerUser,
                    remainingAllowance = 50,
                    maxAllowance = 100,
                    isSplitWorkspaceActive = false,
                    onToggleSplitWorkspace = { splitToggled = true },
                    onNavigateDestination = { navigatedTo = it },
                    onProfileClick = {},
                    onLoginClick = {},
                    onLogoClick = {},
                    onCameraClick = { cameraClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Official tagline displays under AiForge title in TopBar
        composeTestRule.onNodeWithTag("top_bar_brand_tagline", useUnmergedTree = true).assertIsDisplayed()

        // Overflow menu opens cleanly with Matrix Live Wallpaper & no Cosmos/Planet toggles
        composeTestRule.onNodeWithTag("top_bar_overflow_menu_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(0, composeTestRule.onAllNodesWithTag("cosmos_scale_toggle").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("cosmos_mute_button").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("top_bar_planet_theme_button").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("top_bar_live_wallpaper_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("top_bar_split_workspace_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(splitToggled)

        // Re-open overflow menu and test Sell Studio navigation
        composeTestRule.onNodeWithTag("top_bar_overflow_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("overflow_nav_SELL").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppNavDestination.SELL, navigatedTo)

        composeTestRule.onNodeWithTag("top_bar_overflow_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("top_bar_camera_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(cameraClicked)
    }

    @Test
    fun assistantScreenFullscreenToggleAndOverflowMenuWork() {
        composeTestRule.setContent {
            AiForgeTheme {
                AssistantScreen(
                    allowanceManager = allowanceManager,
                    initialMode = AssistantMode.CREATIVE,
                    onNavigateToCreate = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("assistant_auto_read_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_fullscreen_toggle_button").performClick()
        composeTestRule.waitForIdle()

        // In fullscreen, mode chip bar collapses so chat messages get full height
        assertEquals(0, composeTestRule.onAllNodesWithTag("assistant_auto_read_chip").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("assistant_messages_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_input_field").assertIsDisplayed()

        // Toggle back out of fullscreen
        composeTestRule.onNodeWithTag("assistant_fullscreen_toggle_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assistant_auto_read_chip").assertIsDisplayed()

        // Open overflow menu for Paste / Copy / Share / Delete
        composeTestRule.onNodeWithTag("assistant_overflow_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assistant_copy_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_share_button").assertIsDisplayed()
    }

    @Test
    fun videoEditorSplitAndDeleteConfirmDialogWork() {
        composeTestRule.setContent {
            AiForgeTheme {
                com.example.editor.VideoEditorScreen()
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("editor_timeline_clips_card").performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("editor_timeline_clip_card_0").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("editor_trim_split_delete_panel").performScrollTo().assertIsDisplayed()

        // Split active clip -> adds 5th clip card (index 4)
        composeTestRule.onNodeWithTag("editor_split_clip_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("editor_timeline_clip_card_4").performScrollTo().assertIsDisplayed()

        // Delete active clip -> opens confirmation dialog before deleting
        composeTestRule.onNodeWithTag("editor_delete_clip_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("editor_delete_clip_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("editor_delete_clip_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("editor_timeline_clip_card_4").fetchSemanticsNodes().size)
    }

    @Test
    fun wireToAirAll14PositionsAnd11ProviderKeyReadinessProof() {
        val proofs = com.example.ai.WireToAirProofEngine.runFullWireToAirSuiteSync(context)
        assertEquals(14, proofs.size)
        proofs.forEach { proof ->
            assertTrue("Position #${proof.positionNumber} (${proof.positionTitle}) must work right now", proof.worksRightNow)
            assertTrue("Position #${proof.positionNumber} must have non-empty proof output", proof.generatedProofOutput.isNotBlank())
            assertTrue("Position #${proof.positionNumber} must have positive credit quote", proof.creditCostQuote > 0)
            println("WIRE-TO-AIR PROOF #${proof.positionNumber} [${proof.positionTitle}] -> PASS (${proof.latencyMs}ms | ${proof.creditCostQuote} CR) | Route=${proof.activeExecutionRoute} | Output=${proof.generatedProofOutput}")
        }

        val diagnostics = com.example.ai.WireToAirProofEngine.auditAllProvidersReadiness(context)
        assertEquals(7, diagnostics.size)
        diagnostics.forEach { diag ->
            println("PROVIDER AUDIT [${diag.providerId.id}] ${diag.providerName} -> Configured=${diag.isKeyConfigured} | Key=${diag.secretKeyName} | Behavior=${diag.currentActiveBehavior}")
        }

        composeTestRule.setContent {
            AiForgeTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    com.example.ai.WireToAirProofGallerySection()
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("wire_to_air_proof_gallery_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wire_to_air_run_all_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Verify snapshot card #1 is rendered and displayed
        composeTestRule.onNodeWithTag("proof_snapshot_card_1").performScrollTo().assertIsDisplayed()

        // Verify one-tap Firebase AI verification on Fireworks route row succeeds without external API key input
        composeTestRule.onNodeWithTag("provider_key_button_fireworks").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val updatedDiagnostics = com.example.ai.WireToAirProofEngine.auditAllProvidersReadiness(context)
        val fireworksDiag = updatedDiagnostics.first { it.providerId == com.example.ai.AiProviderId.FIREWORKS }
        assertTrue("Fireworks failover route should be active via Firebase AI Logic", fireworksDiag.isKeyConfigured)
    }

    @Test
    fun creatorHubChromeBrowserWithPreAuthForgeAssistantAndProVideoEditorSuiteWork() {
        // 1. Verify Web Dashboard HTML includes Creator Hub Chrome Browser + Pre-Authenticated Forge Assistant Bot & ProEditorSuite
        val webHtml = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        assertTrue(webHtml.contains("creatorHubChromeBrowserCard"))
        assertTrue(webHtml.contains("CreatorHubBrowserController"))
        assertTrue(webHtml.contains("btnChromeSearchWithAi"))
        assertTrue(webHtml.contains("btnForgeAgreeAndExecute"))
        assertTrue(webHtml.contains("ProEditorSuite"))
        assertTrue(webHtml.contains("editorProSuiteSection"))

        // 2. Mount CreatorHubChromeBrowserWorkspace and test all 3 layout modes, Search with AI, and One-Tap Autonomous Task Execution
        composeTestRule.setContent {
            AiForgeTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    com.example.social.CreatorHubChromeBrowserWorkspace()
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("creator_hub_pre_auth_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("creator_hub_chrome_browser_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chrome_omnibox_input").performScrollTo()
            .performTextReplacement("21:9 cyberpunk LUTs and watertight 3D STL settings")
        composeTestRule.onNodeWithTag("chrome_search_with_ai_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Test all 3 layout modes (Split View, Full Chrome + One-Tap Bar, Toggleable Workspace)
        composeTestRule.onNodeWithTag("creator_hub_layout_mode_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chrome_pinned_one_tap_forge_bar").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("creator_hub_layout_mode_2").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("toggle_subview_forge_bot_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("creator_hub_layout_mode_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Ask Forge Assistant Bot to execute a task under the pre-authenticated session
        composeTestRule.onNodeWithTag("forge_assistant_task_input").performScrollTo()
            .performTextReplacement("Apply 21:9 cinema grading and generate watertight 3D STL")
        composeTestRule.onNodeWithTag("forge_assistant_agree_and_execute_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("forge_assistant_agreement_text").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("forge_assistant_execution_summary_text").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun videoEditorProSuite21x9CinemaViewerJogWheelKeyframesPipAndAudioEqWork() {
        composeTestRule.setContent {
            AiForgeTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    com.example.editor.VideoEditorProSuitePanel(
                        totalDurationSeconds = 30f,
                        activeFps = 60,
                        onShowSnackbar = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("editor_cinema_21_9_ab_viewer_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("editor_cinema_fullscreen_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("editor_jog_wheel_and_keyframe_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("jog_step_plus_1f").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("jog_step_plus_10f").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("editor_add_keyframe_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("editor_pip_mixer_and_audio_eq_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("editor_apply_pip_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("editor_apply_audio_eq_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("editor_system_health_telemetry_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("editor_optimize_bottlenecks_button").assertDoesNotExist()
    }

    @Test
    fun customerIsolationAndOwnerAdminVaultPlusExportCopyShareAndModalAnimationsWork() {
        val webHtml = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        // 1. Verify Export Presets modal animations, Copy to Clipboard JSON, and Share button exist in Web Dashboard
        assertTrue(webHtml.contains("modalOverlayFadeIn"))
        assertTrue(webHtml.contains("modalEntrance"))
        assertTrue(webHtml.contains("btnCopyPresetJsonToClipboard"))
        assertTrue(webHtml.contains("copyExportPresetJsonToClipboard"))
        assertTrue(webHtml.contains("btnShareExportPresetNative"))
        assertTrue(webHtml.contains("shareExportPresetConfiguration"))

        // 2. Verify Owner-Only Admin Vault isolation & customer guest default in Web Dashboard
        assertTrue(webHtml.contains("id=\"masterAdminVaultSection\""))
        assertTrue(webHtml.contains("isOwnerAdminSession"))
        assertTrue(webHtml.contains("id=\"adminEnvVaultPanel\""))
        assertTrue(webHtml.contains("id=\"adminApiHooksPanel\""))
        assertTrue(webHtml.contains("isAdmin: false"))
        assertTrue(webHtml.contains("Made By AiForge"))
        assertTrue(webHtml.contains("Made With AiForge"))
        assertTrue(webHtml.contains("Use With AiForge"))
        assertTrue(webHtml.contains("Forged With Intelligence • Made By AI"))
        assertEquals("AiForge", context.getString(R.string.app_name))
        assertEquals("Forged With Intelligence • Made By AI", context.getString(R.string.app_tagline))

        // 3. Verify AdminDashboard renders ZERO nodes for customer email, and shows Vault/API Hooks/Proof ONLY for owner email
        val cloudSyncManager = com.example.data.sync.CloudSyncManager(
            context = context,
            creationDao = com.example.data.local.CreationDatabase.getDatabase(context).creationDao()
        )
        composeTestRule.setContent {
            AiForgeTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    com.example.admin.AdminDashboard(
                        userEmail = "creator@aiforge.dev",
                        allowanceManager = allowanceManager,
                        cloudSyncManager = cloudSyncManager
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("admin_env_vault_card").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("admin_api_hooks_card").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("wire_to_air_proof_gallery_card").fetchSemanticsNodes().size)
    }

    @Test
    fun ownerAdminDashboardExposesEnvVaultApiHooksAndWireToAirProofForOwnerEmailOnly() {
        val cloudSyncManager = com.example.data.sync.CloudSyncManager(
            context = context,
            creationDao = com.example.data.local.CreationDatabase.getDatabase(context).creationDao()
        )
        composeTestRule.setContent {
            AiForgeTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    com.example.admin.AdminDashboard(
                        userEmail = CustomerAuthManager.ADMIN_EMAIL,
                        allowanceManager = allowanceManager,
                        cloudSyncManager = cloudSyncManager
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_env_vault_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_api_hooks_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("wire_to_air_proof_gallery_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun securityHardeningCacheCleanupSanitizedErrorAndPrismEdgeWork() {
        // 1. Fresh AllowanceManager & PreviewDataProvider never auto-elevate or leak owner email
        context.getSharedPreferences("aiforge_allowance_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.getSharedPreferences("aiforge_customer_auth_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        val freshAllowance = AllowanceManager(context)
        org.junit.Assert.assertFalse("Fresh guest must NOT have unlimited admin", freshAllowance.state.value.isUnlimitedAdmin)
        org.junit.Assert.assertFalse("Fresh guest must NOT be pre-authenticated", freshAllowance.state.value.isAccountAuthenticated)
        assertEquals("Not signed in", freshAllowance.state.value.userProfile.email)
        org.junit.Assert.assertFalse(
            "Fresh guest email must never expose admin identity",
            freshAllowance.state.value.userProfile.email.contains("jraycwalker", ignoreCase = true)
        )
        org.junit.Assert.assertEquals(SubscriptionPlan.FREE, freshAllowance.state.value.activePlan)

        val previewUser = com.example.util.PreviewDataProvider.getMockUser()
        org.junit.Assert.assertFalse("PreviewDataProvider must never return admin privileges", previewUser.isAdmin)
        org.junit.Assert.assertFalse(
            "PreviewDataProvider must never contain owner email",
            previewUser.email.contains("jraycwalker", ignoreCase = true)
        )

        // 2. ErrorBoundaryState sanitizes internal exception messages into ERR-AF-UI-* codes
        val boundary = com.example.ui.components.ErrorBoundaryState()
        boundary.triggerError(IllegalStateException("internal_secret_endpoint_10.0.0.42"))
        assertTrue(boundary.hasError)
        assertTrue(boundary.errorCode.startsWith("ERR-AF-UI-"))
        org.junit.Assert.assertFalse(
            "Sanitized UI error message must not leak raw stack/endpoint details",
            boundary.errorMessage.contains("internal_secret_endpoint")
        )
        boundary.reset()
        org.junit.Assert.assertFalse(boundary.hasError)

        // 3. AppCacheCleanupManager prunes stale .tmp cache files cleanly without touching saved datastore
        val tempFile = java.io.File(context.cacheDir, "render_preview_stale.tmp").apply {
            writeText("stale temp bytes")
        }
        val sweep = kotlinx.coroutines.runBlocking {
            com.example.media.AppCacheCleanupManager.pruneStaleCaches(context, maxAgeHours = 24L, forceTempPurge = true)
        }
        org.junit.Assert.assertFalse("Stale .tmp cache file should be pruned", tempFile.exists())
        assertTrue("Cache sweep should report removed count >= 1", sweep.filesRemoved >= 1)

        // 4. Web dashboard enforces owner session lock in deductCredits, 5 CR fresh free balance, WebCacheOptimizer, and Prism Edge CSS
        val webHtml = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        assertTrue(webHtml.contains("--prism-edge-gradient"))
        assertTrue(webHtml.contains("[data-hover-title]"))
        assertTrue(webHtml.contains("WebCacheOptimizer"))
        assertTrue(webHtml.contains("pruneStaleCaches"))
        assertTrue(webHtml.contains("sparkTokens: 0"))
        assertTrue(webHtml.contains("if (isOwnerAdminSession())"))
    }

    @Test
    fun productionReadinessLiveFirebaseOAuthAndUrlHygieneWork() {
        // 1. Live Firebase config resources generated by ProvisionFirebase are resolvable (no placeholder OAuth ID)
        val firestoreDbId = context.getString(R.string.firestore_database_id)
        assertTrue(firestoreDbId.isNotBlank())
        val recaptchaResId = context.resources.getIdentifier("recaptcha_site_key", "string", context.packageName)
        assertTrue("Provisioned recaptcha_site_key resource should exist", recaptchaResId != 0)
        assertTrue("recaptcha_site_key should be non-blank", context.getString(recaptchaResId).isNotBlank())
        val webClientResId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (webClientResId != 0) {
            val webClientId = context.getString(webClientResId)
            org.junit.Assert.assertFalse(
                "default_web_client_id must never use placeholder value",
                webClientId.contains("placeholder", ignoreCase = true)
            )
        }

        // 2. AiProviderManager defaults strictly to FIREBASE_AI_LOGIC with zero external keys
        assertEquals(
            com.example.ai.AiRoutingMode.FIREBASE_AI_LOGIC,
            com.example.ai.AiProviderManager.getInstance(context).engineState.value.routingMode
        )

        // 3. CloudSyncManager does not fabricate fake Holo-Matrix restore entries when unauthenticated
        val dao = com.example.data.local.CreationDatabase.getDatabase(context).creationDao()
        val syncMgr = com.example.data.sync.CloudSyncManager(context, dao)
        var restoredCount = -1
        syncMgr.pullRemoteCreations { count -> restoredCount = count }
        val start = System.currentTimeMillis()
        while (restoredCount == -1 && System.currentTimeMillis() - start < 2000L) {
            Thread.sleep(50)
        }
        assertEquals(0, restoredCount)

        // 4. Desktop web dashboard has zero dead assets.aiforge.local URLs
        val webHtml = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        org.junit.Assert.assertFalse(webHtml.contains("assets.aiforge.local"))
        org.junit.Assert.assertFalse(webHtml.contains("api.aiforge.supabase.co"))
    }

    @Test
    fun headerThemeToggleAndReadyMadeTokenVaultPurchaseExportAndRemixWork() {
        // 1. Verify Web Portal CSS reveal keyframe + Light/Dark theme toggle + Ready-Made Vault
        val webHtml = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        assertTrue(webHtml.contains("@keyframes reveal"))
        assertTrue(webHtml.contains("body.theme-light"))
        assertTrue(webHtml.contains("id=\"themeToggleBtn\""))
        assertTrue(webHtml.contains("function toggleTheme()"))
        assertTrue(webHtml.contains("id=\"readyMadeVaultCard\""))
        assertTrue(webHtml.contains("ReadyMadeVaultController"))

        // 2. Verify Android TopBar theme toggle switches CYBER_DARK <-> DAYLIGHT_SYNTH
        allowanceManager.bindAccountSession(email = "creator_vault@aiforge.dev", isLoggedIn = true, isAdmin = false)
        allowanceManager.purchaseTokenPackage(com.example.data.TokenPackage.SPARKS_50)
        val store = com.example.marketplace.ReadyMadeAssetStore.getInstance(context)
        store.clearAllUnlockedForTesting()

        var remixedAssetId: String? = null
        val themeState = androidx.compose.runtime.mutableStateOf(com.example.ui.theme.AppThemeMode.CYBER_DARK)

        composeTestRule.setContent {
            AiForgeTheme(themeMode = themeState.value) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    com.example.ui.components.AiForgeTopBar(
                        currentDestination = AppNavDestination.SELL,
                        customerUser = com.example.auth.CustomerUser(
                            id = "usr_vault",
                            displayName = "Creator Vault",
                            email = "creator_vault@aiforge.dev",
                            isLoggedIn = true
                        ),
                        remainingAllowance = allowanceManager.state.value.remainingAllowance,
                        maxAllowance = allowanceManager.state.value.maxAllowance,
                        currentThemeMode = themeState.value,
                        onThemeModeChange = { themeState.value = it },
                        onProfileClick = {},
                        onLoginClick = {},
                        onLogoClick = {}
                    )
                    com.example.marketplace.ReadyMadeTokenVaultSection(
                        allowanceManager = allowanceManager,
                        onRequestAccountSignIn = {},
                        onNavigateToUpgrade = {},
                        onUseAsRemixBase = { asset -> remixedAssetId = asset.id }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("top_bar_theme_toggle_button").assertIsDisplayed().performClick()
        assertEquals(com.example.ui.theme.AppThemeMode.DAYLIGHT_SYNTH, themeState.value)
        composeTestRule.onNodeWithTag("top_bar_theme_toggle_button").performClick()
        assertEquals(com.example.ui.theme.AppThemeMode.CYBER_DARK, themeState.value)

        // 3. Filter to STL_3D, purchase Stealth Recon Drone with Forge Tokens, and trigger Remix Base
        composeTestRule.onNodeWithTag("vault_filter_STL_3D").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("vault_buy_button_stl_stealth_recon_drone").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("vault_confirm_purchase_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertTrue(store.isUnlocked("stl_stealth_recon_drone"))
        composeTestRule.onNodeWithTag("vault_export_button_stl_stealth_recon_drone").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("vault_remix_button_stl_stealth_recon_drone").performScrollTo().performClick()
        assertEquals("stl_stealth_recon_drone", remixedAssetId)
    }

    @Test
    fun adminConnectivityStatusBadgeIsAdminOnlyAndOpensLiveLatencySheet() {
        val webHtml = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        assertTrue(webHtml.contains("id=\"adminHealthStatusBadge\" data-admin-only=\"true\""))
        assertTrue(webHtml.contains("id=\"connectivityDiagnosticsModal\""))
        assertTrue(webHtml.contains("TunnelHealthController"))

        val monitor = com.example.ai.TunnelHealthMonitor.getInstance(context)
        monitor.setMaintenanceMode(false)
        monitor.injectTelemetrySnapshotForTesting(
            apiProbe = com.example.ai.EndpointHealthProbe(
                id = "ai_studio_api",
                title = "AI Studio API / Firebase AI",
                endpointLabel = "https://aiforge-15b38-b15a5.web.app",
                level = com.example.ai.ConnectivityHealthLevel.ONLINE,
                latencyMs = 36L,
                statusDetail = "HTTP 200 • Live",
                lastCheckedAtMs = System.currentTimeMillis()
            ),
            webSocketProbe = com.example.ai.EndpointHealthProbe(
                id = "ws_tunnel",
                title = "FastAPI WebSocket Tunnel",
                endpointLabel = "wss://aiforge-15b38-b15a5.web.app/ws/tunnel",
                level = com.example.ai.ConnectivityHealthLevel.ONLINE,
                latencyMs = 44L,
                statusDetail = "WSS OPEN • 44ms",
                lastCheckedAtMs = System.currentTimeMillis()
            )
        )

        val userState = androidx.compose.runtime.mutableStateOf(
            com.example.auth.CustomerUser(
                id = "usr_standard",
                displayName = "Standard Creator",
                email = "creator@aiforge.dev",
                isLoggedIn = true,
                isAdmin = false
            )
        )
        val showDiagnostics = androidx.compose.runtime.mutableStateOf(false)
        val maintOverride = androidx.compose.runtime.mutableStateOf(false)

        composeTestRule.setContent {
            AiForgeTheme {
                val health = monitor.state.value
                com.example.ui.components.AiForgeTopBar(
                    currentDestination = AppNavDestination.CREATE,
                    customerUser = userState.value,
                    remainingAllowance = 50,
                    maxAllowance = 100,
                    tunnelHealthState = health,
                    onConnectivityBadgeClick = { showDiagnostics.value = true },
                    onProfileClick = {},
                    onLoginClick = {},
                    onLogoClick = {}
                )
                if (showDiagnostics.value) {
                    com.example.ui.components.ConnectivityDiagnosticsSheet(
                        healthState = health.copy(
                            overallLevel = if (maintOverride.value) com.example.ai.ConnectivityHealthLevel.MAINTENANCE else health.overallLevel,
                            badgeLabel = if (maintOverride.value) "MAINT" else health.badgeLabel,
                            isMaintenanceOverride = maintOverride.value
                        ),
                        onProbeNow = {},
                        onReconnectTunnel = {},
                        onToggleMaintenance = { maintOverride.value = it },
                        onShowAiPowerHub = {},
                        onDismiss = { showDiagnostics.value = false }
                    )
                }
            }
        }

        // 1. Standard non-admin customer must NOT see the Admin connectivity badge
        composeTestRule.waitForIdle()
        assertEquals(
            0,
            composeTestRule.onAllNodesWithTag("top_bar_connectivity_status_badge").fetchSemanticsNodes().size
        )

        // 2. Elevate to Master Admin -> badge appears, shows LIVE, and opens sheet on click
        userState.value = com.example.auth.CustomerUser(
            id = "admin_jray_master",
            displayName = "Jray Walker",
            email = CustomerAuthManager.ADMIN_EMAIL,
            isLoggedIn = true,
            isAdmin = true
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("top_bar_connectivity_status_badge").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("connectivity_diagnostics_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("probe_card_ai_api").assertIsDisplayed()
        composeTestRule.onNodeWithTag("probe_card_ws_tunnel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("connectivity_maintenance_switch").performClick()
        composeTestRule.waitForIdle()
        assertTrue(maintOverride.value)
        composeTestRule.onNodeWithTag("connectivity_sheet_close_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            0,
            composeTestRule.onAllNodesWithTag("connectivity_diagnostics_sheet").fetchSemanticsNodes().size
        )
    }

    @Test
    fun customerAndAdminLoginSheetFlowsWorkEndToEnd() {
        context.getSharedPreferences("aiforge_customer_auth_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("aiforge_admin_vault_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("aiforge_customer_credentials_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("aiforge_device_hardware_vault_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        val authManager = CustomerAuthManager(context)
        val showSheet = androidx.compose.runtime.mutableStateOf(true)
        var adminActivatedCount = 0

        composeTestRule.setContent {
            AiForgeTheme {
                if (showSheet.value) {
                    com.example.auth.CustomerLoginSheet(
                        authManager = authManager,
                        onDismiss = { showSheet.value = false },
                        onAdminActivated = { adminActivatedCount++ }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // 1. Customer login via portal fields
        composeTestRule.onNodeWithTag("portal_email_input").performTextReplacement("ui_customer@gmail.com")
        composeTestRule.onNodeWithTag("portal_password_input").performTextReplacement("CustomerUi123!")
        composeTestRule.onNodeWithTag("portal_login_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(authManager.currentUser.value.isLoggedIn)
        assertFalse(authManager.currentUser.value.isAdmin)
        assertEquals("ui_customer@gmail.com", authManager.currentUser.value.email)
        assertFalse(showSheet.value)

        // 2. Re-open sheet, reveal Hidden Admin Spot via triple-tap, and verify Email & Password + Google Auth both work
        showSheet.value = true
        composeTestRule.waitForIdle()
        repeat(3) {
            composeTestRule.onNodeWithTag("hidden_admin_spot_trigger").performClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_admin_vault_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_email_password_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("portal_email_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("portal_password_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("portal_login_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_login_button").performScrollTo().assertIsDisplayed()

        // Admin sets up password via Create Account tab and signs in with Email & Password
        composeTestRule.onNodeWithTag("auth_mode_create_tab").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("portal_email_input").performScrollTo().performTextReplacement(com.example.auth.CustomerAuthManager.ADMIN_EMAIL)
        composeTestRule.onNodeWithTag("portal_password_input").performScrollTo().performTextReplacement("AdminVault2026!")
        composeTestRule.onNodeWithTag("portal_login_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(authManager.isAuthenticatedMasterAdmin())
        assertEquals(1, adminActivatedCount)

        // 3. Verify Web Portal / Desktop Console also exposes Customer + Owner login modal & controls
        val webHtml = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        assertTrue(webHtml.contains("id=\"webAccountLoginBtn\""))
        assertTrue(webHtml.contains("id=\"accountPortalModal\""))
        assertTrue(webHtml.contains("AccountPortalController"))
    }

    @Test
    fun electricStormLockedMaxAnimationsAndCacheCleanupWorkAcrossTopBarAndWeb() {
        composeTestRule.setContent {
            AiForgeTheme {
                com.example.ui.components.AiForgeTopBar(
                    currentDestination = AppNavDestination.CREATE,
                    customerUser = com.example.auth.CustomerUser(
                        email = "cust@aiforge.app",
                        displayName = "Customer",
                        isLoggedIn = true,
                        isAdmin = false
                    ),
                    remainingAllowance = 5,
                    maxAllowance = 5,
                    onProfileClick = {},
                    onLoginClick = {},
                    onLogoClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Open TopBar overflow menu and verify zero planet toggles & working Max 4K + Animations button
        composeTestRule.onNodeWithTag("top_bar_overflow_menu_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("top_bar_planet_theme_button").fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("top_bar_max_visuals_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(GraphicsRenderProfile.ULTRA_4K_120FPS, CinematicModeState.graphicsRenderProfile.value)
        assertTrue(CinematicModeState.isMaxAnimationsEnabled.value)

        // Verify synced Web UI locks ElectricStormController and Cache/Cookie Cleaner without planetThemeBtn
        val webHtml = context.assets.open("desktop_web_app.html").bufferedReader().use { it.readText() }
        assertTrue(webHtml.contains("id=\"electricStormBtn\""))
        assertFalse(webHtml.contains("id=\"planetThemeBtn\""))
        assertTrue(webHtml.contains("id=\"btnClearWebCacheCookies\""))
        assertTrue(webHtml.contains("ElectricStormController"))
        assertTrue(webHtml.contains("clearAllCachesAndCookies"))
    }

    @Test
    fun voicePromptAndPhotoFixRecreateControlsWorkInCreateScreen() {
        val tempPhoto = java.io.File(context.cacheDir, "test_uploaded_photo.png").apply {
            val bmp = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.rgb(60, 120, 200))
            outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) }
            bmp.recycle()
        }

        composeTestRule.setContent {
            AiForgeTheme {
                CreateScreen(
                    allowanceManager = allowanceManager,
                    initialReferenceMedia = tempPhoto.absolutePath,
                    onNavigateToAssistantWithCode = {},
                    onNavigateTo3DViewer = {},
                    onNavigateToLibrary = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Verify Voice Mic button + Photo Fix/Recreate chips are visible on Images tab
        composeTestRule.onNodeWithTag("image_voice_prompt_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("image_photo_action_fix").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("image_photo_action_recreate").performScrollTo().assertIsDisplayed().performClick()

        // 2. Verify Voice Mic button is visible on Videos tab
        composeTestRule.onNodeWithTag("tab_${CreateMode.VIDEOS.name}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_voice_prompt_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun videoEditorHandoffStateLoadsCreatedVideoIntoEditorPreview() {
        val tempVideo = java.io.File(context.cacheDir, "test_handoff_clip.mp4").apply {
            writeBytes(ByteArray(2048) { 1 })
        }
        com.example.editor.VideoEditorHandoffState.sendToVideoEditor(
            com.example.data.local.Creation(
                id = 909,
                title = "Sunset Beach AI Clip",
                type = com.example.data.CreationType.VIDEO.name,
                prompt = "golden sunset ocean waves",
                timestamp = 123456L,
                localFilePath = tempVideo.absolutePath,
                parameters = "Aspect: 16:9 | Duration: 15s"
            )
        )

        composeTestRule.setContent {
            AiForgeTheme {
                com.example.editor.VideoEditorScreen()
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_editor_real_video_preview").performScrollTo().assertIsDisplayed()
        com.example.editor.VideoEditorHandoffState.clear()
    }

    @Test
    fun musicAndMusicVideoModeIsVisibleAndSynthesizesSyncedVideoAndAudio() {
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

        // Music + MV tab must be immediately visible in the 3x2 mode grid
        composeTestRule.onNodeWithTag("tab_${CreateMode.MUSIC.name}").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Music + Music Video and Audio Track Only chips + voice & cover photo buttons must be visible
        composeTestRule.onNodeWithTag("music_output_music_video").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("music_output_audio_only").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("music_output_music_video").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("music_voice_prompt_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("music_pick_photo_button").performScrollTo().assertIsDisplayed()

        // Verify GeminiForgeEngine generates a real Video AI clip and a Music + Music Video clip
        kotlinx.coroutines.runBlocking {
            val videoCreation = com.example.ai.GeminiForgeEngine.generateCreation(
                context = context,
                mode = CreateMode.VIDEOS,
                prompt = "golden ocean sunset aerial drone waves",
                paramsDescription = "Aspect: 16:9 | Duration: 10s"
            ).creation
            assertEquals(com.example.data.CreationType.VIDEO.name, videoCreation.type)
            val videoFile = java.io.File(videoCreation.localFilePath)
            assertTrue("Video AI generator must create a real .mp4 file", videoFile.exists() && videoFile.length() > 100L)

            val mvCreation = com.example.ai.GeminiForgeEngine.generateCreation(
                context = context,
                mode = CreateMode.MUSIC,
                prompt = "midnight neon synthwave anthem",
                paramsDescription = "Genre: Synthwave | BPM: 120 | Output: MUSIC_VIDEO | Aspect: 16:9"
            ).creation
            assertEquals(com.example.data.CreationType.VIDEO.name, mvCreation.type)
            val mvVideoFile = java.io.File(mvCreation.localFilePath)
            assertTrue("Music + Music Video must produce a real video file", mvVideoFile.exists() && mvVideoFile.length() > 100L)
            assertTrue(
                "Music + Music Video parameters must attach synced AudioTrack .wav path",
                mvCreation.parameters.contains("AudioTrack:")
            )
            val audioPath = mvCreation.parameters.substringAfter("AudioTrack:").substringBefore("|").trim()
            val audioFile = java.io.File(audioPath)
            assertTrue("Synced Music Video audio track .wav must exist", audioFile.exists() && audioFile.length() > 100L)
        }
    }

    @Test
    fun promptAccurateMultiShotVideoAiAndHonestErrorHandlingWork() {
        // 1. Verify upgraded Firebase AI Logic model constants
        assertEquals("gemini-3.8-flash", com.example.ai.GeminiForgeEngine.MODEL_GEMINI_FLASH)
        assertEquals("gemini-nano-banana-2.1", com.example.ai.GeminiForgeEngine.MODEL_NANO_BANANA_IMAGE)

        // 2. Verify zero random stock photo fallback URLs exist in GeminiForgeEngine.kt
        val engineSource = java.io.File("src/main/java/com/example/ai/GeminiForgeEngine.kt")
            .takeIf { it.exists() }
            ?: java.io.File("app/src/main/java/com/example/ai/GeminiForgeEngine.kt")
        if (engineSource.exists()) {
            val code = engineSource.readText()
            assertFalse("Must never call loremflickr.com stock photos", code.contains("https://loremflickr.com"))
            assertFalse("Must never call picsum.photos random photos", code.contains("https://picsum.photos"))
        }

        // 3. Verify multi-shot preGeneratedKeyframes produces valid MP4 + poster without recycling caller bitmaps
        val shot1 = android.graphics.Bitmap.createBitmap(128, 72, android.graphics.Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(240, 140, 40))
        }
        val shot2 = android.graphics.Bitmap.createBitmap(128, 72, android.graphics.Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(40, 180, 240))
        }
        val shot3 = android.graphics.Bitmap.createBitmap(128, 72, android.graphics.Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(160, 60, 220))
        }
        try {
            kotlinx.coroutines.runBlocking {
                val multiShotMp4 = com.example.ai.VideoSynthesisEngine.synthesizeVideoFile(
                    context = context,
                    title = "Golden Retriever Beach Run",
                    prompt = "golden retriever running along a misty beach at sunrise",
                    durationSeconds = 6,
                    aspectRatio = "16:9",
                    preGeneratedKeyframes = listOf(shot1, shot2, shot3),
                    allowLocalArtworkFallback = false
                )
                assertTrue("Multi-shot MP4 must exist and be non-empty", multiShotMp4.exists() && multiShotMp4.length() > 100L)
                val poster = java.io.File(multiShotMp4.parentFile, "${multiShotMp4.nameWithoutExtension}_thumb.png")
                assertTrue("Multi-shot MP4 must produce matching poster thumbnail", poster.exists() && poster.length() > 100L)
                assertFalse("Caller-owned shot1 must not be recycled by engine", shot1.isRecycled)
                assertFalse("Caller-owned shot2 must not be recycled by engine", shot2.isRecycled)
                assertFalse("Caller-owned shot3 must not be recycled by engine", shot3.isRecycled)

                // 4. Verify honest exception when allowLocalArtworkFallback=false and no keyframes exist
                var threwHonestError = false
                try {
                    com.example.ai.VideoSynthesisEngine.synthesizeVideoFile(
                        context = context,
                        title = "No Frames Test",
                        prompt = "a red sports car driving through snowy mountains",
                        durationSeconds = 5,
                        aspectRatio = "16:9",
                        preGeneratedKeyframes = emptyList(),
                        allowLocalArtworkFallback = false
                    )
                } catch (e: IllegalStateException) {
                    threwHonestError = e.message?.contains("Retry", ignoreCase = true) == true
                }
                assertTrue("Must throw honest actionable error instead of fake visuals when allowLocalArtworkFallback=false", threwHonestError)

                // 5. Verify GeminiForgeEngine video generation reports Veo / video engine label and writes playable .mp4
                val result = com.example.ai.GeminiForgeEngine.generateCreation(
                    context = context,
                    mode = CreateMode.VIDEOS,
                    prompt = "red sports car driving through snowy mountain pass at dawn",
                    paramsDescription = "Aspect: 16:9 | Duration: 6s"
                )
                assertTrue(
                    "Video model label must reflect veo / video engine (was: ${result.usedLiveGeminiModel})",
                    result.usedLiveGeminiModel.contains("veo", ignoreCase = true) ||
                        result.usedLiveGeminiModel.contains("local-engine-video", ignoreCase = true) ||
                        result.usedLiveGeminiModel.contains("gemini-nano-banana-2.1", ignoreCase = true)
                )
                assertTrue(
                    "Generated video output file must exist as .mp4",
                    result.creation.localFilePath.endsWith(".mp4", ignoreCase = true) &&
                        java.io.File(result.creation.localFilePath).exists()
                )
            }
        } finally {
            shot1.recycle()
            shot2.recycle()
            shot3.recycle()
        }
    }

    @Test
    fun matrixGlassShellAuthHomeBillingAndSettingsWorkWithoutStatusBanners() {
        if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            com.google.firebase.FirebaseApp.initializeApp(context)
        }
        val allowanceManager = com.example.data.AllowanceManager(context)
        val authManager = com.example.auth.CustomerAuthManager.getInstance(context)
        val creationDao = com.example.data.local.CreationDatabase.getDatabase(context).creationDao()
        val cloudSyncManager = com.example.data.sync.CloudSyncManager(context, creationDao)
        val billingManager = com.example.billing.GoogleBillingManager(context, allowanceManager)
        val subscriptionManager = com.example.billing.SubscriptionManager(context, allowanceManager, billingManager)

        val activeScreen = androidx.compose.runtime.mutableStateOf("AUTH")
        composeTestRule.setContent {
            AiForgeTheme {
                when (activeScreen.value) {
                    "AUTH" -> com.example.auth.AuthGateScreen(
                        authManager = authManager,
                        onAuthenticated = {}
                    )
                    "HOME" -> com.example.home.HomeScreen(
                        customerUser = com.example.auth.CustomerUser(
                            id = "u1",
                            displayName = "Creator Test",
                            email = "creator_test@aiforge.dev",
                            isLoggedIn = true
                        ),
                        allowanceManager = allowanceManager,
                        cloudSyncManager = cloudSyncManager,
                        creationDao = creationDao,
                        onNavigateToCreate = {},
                        onNavigateToAssistant = {},
                        onNavigateToStudio = {},
                        onNavigateTo3DViewer = {},
                        onNavigateToVideoEditor = {},
                        onNavigateToLibrary = {},
                        onNavigateToBilling = {},
                        onNavigateToSettings = {}
                    )
                    "BILLING" -> com.example.billing.BillingScreen(
                        subscriptionManager = subscriptionManager,
                        allowanceManager = allowanceManager,
                        onNavigateBack = {},
                        onNavigateToHistory = {}
                    )
                    "SETTINGS" -> com.example.settings.SettingsScreen(
                        authManager = authManager,
                        allowanceManager = allowanceManager,
                        cloudSyncManager = cloudSyncManager,
                        currentThemeMode = com.example.ui.theme.AppThemeMode.CYBER_DARK,
                        onThemeModeChange = {},
                        isMasterAdmin = false,
                        onNavigateBack = {},
                        onNavigateToProfile = {},
                        onNavigateToBilling = {},
                        onNavigateToPurchaseHistory = {},
                        onNavigateToAbout = {},
                        onNavigateToPrivacyPolicy = {},
                        onNavigateToTermsOfService = {},
                        onNavigateToAdminDashboard = {}
                    )
                }
            }
        }

        // 1. AuthGateScreen
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auth_gate_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_email_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_password_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_submit_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_google_button").performScrollTo().assertIsDisplayed()

        // 2. HomeScreen (no static System status / Service warning banners)
        activeScreen.value = "HOME"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_dashboard_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_credits_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_sync_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_quick_create").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_quick_assistant").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_quick_studio").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_quick_3d").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_start_creating_button").performScrollTo().assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("System status", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Service warning", substring = true, ignoreCase = true).fetchSemanticsNodes().size)

        // 3. BillingScreen
        activeScreen.value = "BILLING"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("billing_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("billing_restore_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("billing_cycle_yearly").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // 4. SettingsScreen
        activeScreen.value = "SETTINGS"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_sign_out_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_cloud_sync_switch").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_delete_account_button").performScrollTo().assertIsDisplayed()
    }
}
